package com.alexandersv010.asvtools.feature.compass.route

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import com.alexandersv010.asvtools.data.local.entity.RouteEntity
import com.alexandersv010.asvtools.data.local.entity.RoutePointEntity
import com.alexandersv010.asvtools.data.repository.RouteRepository
import com.alexandersv010.asvtools.feature.compass.route.data.RoutePreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Motor de grabación de rutas.
 *
 * Usa `LocationManager` directamente (GPS + red, sin Google Play Services),
 * guarda cada fix en Room y publica el estado que comparten la pantalla y el
 * servicio en primer plano. La distancia no avanza mientras la ruta está en
 * pausa. El id de la ruta activa se guarda en DataStore para poder recuperar
 * una grabación interrumpida.
 */
@Singleton
class RouteRecorder @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: RouteRepository,
    private val preferences: RoutePreferences,
) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val locationManager = context.getSystemService(LocationManager::class.java)
    private val restoreMutex = Mutex()
    private val processMutex = Mutex()

    private val _state = MutableStateFlow(RouteTrackingState())
    val state: StateFlow<RouteTrackingState> = _state.asStateFlow()

    private var restored = false
    private var locationUpdatesRegistered = false
    private var tickerJob: Job? = null

    private var baseDurationMs = 0L
    private var segmentStartedAt = 0L
    private var lastFixAt = 0L
    private var lastPointTimestamp = 0L
    private var lastPointIndex = -1
    private var lastLocation: Location? = null

    init {
        scope.launch { restoreActiveRoute() }
    }

    /** Espera a que termine la recuperación antes de empezar o reanudar. */
    suspend fun ensureRestored() {
        restoreActiveRoute()
    }

    /**
     * Crea una ruta nueva o reanuda la que ya estaba activa. Devuelve false si
     * falta permiso o la ubicación está desactivada.
     */
    suspend fun start(routeName: String): Boolean {
        ensureRestored()
        if (_state.value.status == RouteTrackingStatus.RECORDING) return true
        if (!hasLocationPermission()) {
            reportError(RouteRecordingError.PERMISSION)
            return false
        }
        if (!isLocationEnabled()) {
            reportError(RouteRecordingError.LOCATION_DISABLED)
            return false
        }

        val current = _state.value
        val resumedRoute = current.routeId?.takeIf { current.isActive }
        val now = System.currentTimeMillis()
        val routeId = if (resumedRoute != null) {
            resumedRoute
        } else {
            val id = runCatching {
                repository.insertRoute(
                    RouteEntity(
                        name = routeName.trim().ifBlank { defaultRouteName(now) },
                        startedAt = now,
                        endedAt = null,
                        durationMs = 0L,
                        distanceMeters = 0.0,
                        elevationGainMeters = 0.0,
                        maxSpeedMps = 0.0,
                        averageSpeedMps = 0.0,
                        pointCount = 0,
                    ),
                )
            }.getOrNull()
            if (id == null) {
                reportError(RouteRecordingError.START_FAILED)
                return false
            }
            preferences.setActiveRouteId(id)
            baseDurationMs = 0L
            lastFixAt = 0L
            lastPointTimestamp = 0L
            lastPointIndex = -1
            lastLocation = null
            id
        }

        val existing = _state.value
        segmentStartedAt = now
        baseDurationMs = if (resumedRoute != null) existing.durationMs else 0L
        val route = if (resumedRoute != null) existing else {
            RouteTrackingState(
                routeId = routeId,
                routeName = routeName.trim().ifBlank { defaultRouteName(now) },
                startedAt = now,
                isRestoring = false,
                isApproximate = !hasFineLocationPermission(),
                serviceActive = true,
            )
        }

        _state.value = route.copy(
            status = RouteTrackingStatus.RECORDING,
            routeId = routeId,
            startedAt = route.startedAt ?: now,
            isRestoring = false,
            isRecovered = false,
            serviceActive = true,
            durationMs = baseDurationMs,
            currentSpeedMps = null,
            isSignalLost = false,
            error = null,
            isApproximate = !hasFineLocationPermission(),
        )
        seedLastKnownLocation()
        registerLocationUpdates()
        startTicker()
        return true
    }

    /** Pausa la grabación: se dejan de escuchar fixes y no se suma distancia. */
    fun pause() {
        val current = _state.value
        if (current.status != RouteTrackingStatus.RECORDING) return
        baseDurationMs = currentDurationMs()
        segmentStartedAt = 0L
        stopLocationUpdates()
        _state.update { state ->
            state.copy(
                status = RouteTrackingStatus.PAUSED,
                durationMs = baseDurationMs,
                currentSpeedMps = null,
                isSignalLost = false,
            )
        }
    }

    /** Reanuda una ruta pausada o recuperada. */
    fun resume() {
        val current = _state.value
        if (current.status != RouteTrackingStatus.PAUSED) return
        if (!hasLocationPermission()) {
            reportError(RouteRecordingError.PERMISSION)
            return
        }
        if (!isLocationEnabled()) {
            reportError(RouteRecordingError.LOCATION_DISABLED)
            return
        }
        segmentStartedAt = System.currentTimeMillis()
        baseDurationMs = current.durationMs
        _state.update { state ->
            state.copy(
                status = RouteTrackingStatus.RECORDING,
                isRecovered = false,
                serviceActive = true,
                isApproximate = !hasFineLocationPermission(),
                error = null,
            )
        }
        seedLastKnownLocation()
        registerLocationUpdates()
        startTicker()
    }

    /**
     * Cierra la ruta activa y la guarda. Se puede llamar sin servicio cuando
     * una ruta recuperada se termina desde la pantalla.
     */
    suspend fun finish() {
        val before = _state.value
        if (!before.isActive) return
        val runningDurationMs = currentDurationMs().coerceAtLeast(0L)
        _state.update {
            it.copy(
                status = RouteTrackingStatus.PAUSED,
                durationMs = runningDurationMs,
                currentSpeedMps = null,
                isSignalLost = false,
            )
        }
        stopLocationUpdates()
        tickerJob?.cancel()
        tickerJob = null

        processMutex.withLock {
            val current = _state.value
            val routeId = current.routeId ?: return
            val endedAt = System.currentTimeMillis()
            val durationMs = runningDurationMs
            val averageSpeedMps = if (durationMs > 0L) {
                current.distanceMeters * 1_000.0 / durationMs
            } else {
                0.0
            }
            val saved = runCatching {
                repository.finishRoute(
                    routeId = routeId,
                    endedAt = endedAt,
                    durationMs = durationMs,
                    distanceMeters = current.distanceMeters,
                    elevationGainMeters = current.elevationGainMeters,
                    maxSpeedMps = current.maxSpeedMps,
                    averageSpeedMps = averageSpeedMps,
                    pointCount = current.pointCount,
                )
            }.isSuccess
            if (!saved) {
                reportError(RouteRecordingError.SAVE_FAILED)
                return
            }
            preferences.setActiveRouteId(null)
            baseDurationMs = durationMs
            segmentStartedAt = 0L
            _state.update { state ->
                state.copy(
                    status = RouteTrackingStatus.FINISHED,
                    durationMs = durationMs,
                    averageSpeedMps = averageSpeedMps,
                    currentSpeedMps = null,
                    serviceActive = false,
                    isRecovered = false,
                    isSignalLost = false,
                    error = null,
                )
            }
        }
    }

    /** El servicio pasa a estar activo o deja de estarlo. */
    fun setServiceActive(active: Boolean) {
        _state.update { state -> state.copy(serviceActive = active) }
    }

    /** Si el servicio se destruye sin terminar, la ruta queda recuperable. */
    fun onServiceDestroyed() {
        stopLocationUpdates()
        tickerJob?.cancel()
        tickerJob = null
        val current = _state.value
        if (current.status == RouteTrackingStatus.RECORDING) {
            baseDurationMs = currentDurationMs()
            segmentStartedAt = 0L
            _state.update { state ->
                state.copy(
                    status = RouteTrackingStatus.PAUSED,
                    durationMs = baseDurationMs,
                    currentSpeedMps = null,
                    isSignalLost = false,
                    serviceActive = false,
                    isRecovered = true,
                )
            }
        } else {
            _state.update { state -> state.copy(serviceActive = false) }
        }
    }

    /** Muestra un error de arranque que no procede de una ruta ya activa. */
    fun reportError(error: RouteRecordingError) {
        _state.update { state -> state.copy(error = error, isRestoring = false) }
    }

    fun dismissError() {
        _state.update { state -> state.copy(error = null) }
    }

    private suspend fun restoreActiveRoute() {
        restoreMutex.withLock {
            if (restored) return
            restored = true
            if (_state.value.status != RouteTrackingStatus.IDLE) return

            val activeId = runCatching { preferences.activeRouteId.first() }.getOrNull()
            if (activeId == null) {
                _state.update { state -> state.copy(isRestoring = false) }
                seedLastKnownLocation()
                return
            }
            val saved = runCatching { repository.getRoute(activeId) }.getOrNull()
            if (saved == null || saved.route.endedAt != null) {
                preferences.setActiveRouteId(null)
                _state.update { state -> state.copy(isRestoring = false) }
                seedLastKnownLocation()
                return
            }

            val points = saved.points
            val lastPoint = points.lastOrNull()
            baseDurationMs = saved.route.durationMs
            segmentStartedAt = 0L
            lastPointIndex = lastPoint?.pointIndex ?: -1
            lastPointTimestamp = lastPoint?.timestamp ?: 0L
            lastFixAt = lastPointTimestamp
            lastLocation = lastPoint?.let { point ->
                Location("route-recovery").apply {
                    latitude = point.latitude
                    longitude = point.longitude
                    time = point.timestamp
                    if (point.altitude != null) {
                        altitude = point.altitude
                    }
                    if (point.speedMps != null) {
                        speed = point.speedMps.toFloat()
                    }
                    if (point.bearing != null) {
                        bearing = point.bearing.toFloat()
                    }
                    accuracy = point.accuracy.toFloat()
                }
            }
            _state.value = RouteTrackingState(
                status = RouteTrackingStatus.PAUSED,
                routeId = saved.route.id,
                routeName = saved.route.name,
                points = points,
                distanceMeters = saved.route.distanceMeters,
                durationMs = saved.route.durationMs,
                elevationGainMeters = saved.route.elevationGainMeters,
                maxSpeedMps = saved.route.maxSpeedMps,
                averageSpeedMps = saved.route.averageSpeedMps,
                pointCount = points.size,
                accuracyMeters = lastPoint?.accuracy,
                currentPoint = lastPoint?.let { point ->
                    RouteMapPoint(point.latitude, point.longitude)
                },
                startedAt = saved.route.startedAt,
                isAccuracyPoor = (lastPoint?.accuracy ?: 0.0) > ACCURACY_WARNING_METERS,
                isApproximate = !hasFineLocationPermission(),
                isRestoring = false,
                serviceActive = false,
                isRecovered = true,
            )
        }
    }

    private fun startTicker() {
        tickerJob?.cancel()
        tickerJob = scope.launch {
            while (true) {
                val current = _state.value
                if (current.status == RouteTrackingStatus.FINISHED ||
                    current.status == RouteTrackingStatus.IDLE
                ) {
                    return@launch
                }
                val now = System.currentTimeMillis()
                if (current.status == RouteTrackingStatus.RECORDING) {
                    val reference = if (lastFixAt > 0L) lastFixAt else segmentStartedAt
                    val signalLost = reference > 0L && now - reference > SIGNAL_LOST_MILLIS
                    _state.update { state ->
                        if (state.status != RouteTrackingStatus.RECORDING) {
                            state
                        } else {
                            state.copy(
                                durationMs = currentDurationMs(),
                                isSignalLost = signalLost,
                            )
                        }
                    }
                }
                delay(1_000L)
            }
        }
    }

    private fun registerLocationUpdates() {
        stopLocationUpdates()
        val manager = locationManager ?: return
        if (!hasLocationPermission()) return

        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
        )
        var registered = false
        providers.forEach { provider ->
            if (!runCatching { manager.isProviderEnabled(provider) }.getOrDefault(false)) {
                return@forEach
            }
            runCatching {
                @Suppress("DEPRECATION")
                manager.requestLocationUpdates(
                    provider,
                    1_000L,
                    1f,
                    locationListener,
                    Looper.getMainLooper(),
                )
                registered = true
            }
        }
        locationUpdatesRegistered = registered
    }

    private fun stopLocationUpdates() {
        if (!locationUpdatesRegistered) return
        runCatching { locationManager?.removeUpdates(locationListener) }
        locationUpdatesRegistered = false
    }

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            scope.launch {
                processMutex.withLock { processLocation(location) }
            }
        }

        @Deprecated("Deprecated in the Android framework")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

        override fun onProviderEnabled(provider: String) = Unit

        override fun onProviderDisabled(provider: String) = Unit
    }

    private suspend fun processLocation(location: Location) {
        val current = _state.value
        if (current.status != RouteTrackingStatus.RECORDING) return
        if (!hasLocationPermission()) return
        if (lastPointTimestamp > 0L && location.time <= lastPointTimestamp) return

        val previous = lastLocation
        val addedDistance = if (previous != null) {
            val results = FloatArray(1)
            Location.distanceBetween(
                previous.latitude,
                previous.longitude,
                location.latitude,
                location.longitude,
                results,
            )
            results[0].toDouble().takeIf { it.isFinite() && it >= MIN_DISTANCE_STEP_METERS } ?: 0.0
        } else {
            0.0
        }
        val addedElevation = if (
            previous != null &&
            previous.hasAltitude() &&
            location.hasAltitude()
        ) {
            (location.altitude - previous.altitude).coerceAtLeast(0.0)
        } else {
            0.0
        }

        lastLocation = location
        lastFixAt = location.time
        lastPointTimestamp = location.time
        val pointIndex = lastPointIndex + 1
        val accuracy = if (location.hasAccuracy()) location.accuracy.toDouble() else 0.0
        val speed = if (location.hasSpeed()) location.speed.toDouble() else null
        val point = RoutePointEntity(
            routeId = current.routeId ?: return,
            pointIndex = pointIndex,
            latitude = location.latitude,
            longitude = location.longitude,
            altitude = if (location.hasAltitude()) location.altitude else null,
            accuracy = accuracy,
            speedMps = speed,
            bearing = if (location.hasBearing()) location.bearing.toDouble() else null,
            timestamp = location.time,
        )
        val inserted = runCatching { repository.insertPoint(point) }.isSuccess
        if (!inserted) {
            reportError(RouteRecordingError.SAVE_FAILED)
            return
        }

        lastPointIndex = pointIndex
        val newPoints = current.points + point
        val distance = current.distanceMeters + addedDistance
        val elevation = current.elevationGainMeters + addedElevation
        val duration = currentDurationMs()
        val average = if (duration > 0L) distance * 1_000.0 / duration else 0.0
        val maxSpeed = maxOf(current.maxSpeedMps, speed ?: 0.0)
        _state.update { state ->
            if (state.status != RouteTrackingStatus.RECORDING) {
                state
            } else {
                state.copy(
                    points = newPoints,
                    pointCount = newPoints.size,
                    distanceMeters = distance,
                    durationMs = duration,
                    elevationGainMeters = elevation,
                    averageSpeedMps = average,
                    maxSpeedMps = maxSpeed,
                    currentSpeedMps = speed,
                    altitudeMeters = if (location.hasAltitude()) location.altitude else null,
                    accuracyMeters = accuracy,
                    currentPoint = RouteMapPoint(location.latitude, location.longitude),
                    isSignalLost = false,
                    isAccuracyPoor = accuracy > ACCURACY_WARNING_METERS,
                    error = null,
                )
            }
        }
        runCatching {
            repository.updateLiveSummary(
                routeId = point.routeId,
                durationMs = duration,
                distanceMeters = distance,
                elevationGainMeters = elevation,
                maxSpeedMps = maxSpeed,
                averageSpeedMps = average,
                pointCount = newPoints.size,
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun seedLastKnownLocation() {
        if (!hasLocationPermission()) return
        val manager = locationManager ?: return
        val last = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
        ).mapNotNull { provider ->
            runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { location -> location.time } ?: return

        _state.update { state ->
            if (state.currentPoint != null) {
                state
            } else {
                state.copy(
                    currentPoint = RouteMapPoint(last.latitude, last.longitude),
                    altitudeMeters = if (last.hasAltitude()) last.altitude else null,
                    accuracyMeters = if (last.hasAccuracy()) last.accuracy.toDouble() else null,
                )
            }
        }
    }

    private fun currentDurationMs(): Long {
        if (_state.value.status != RouteTrackingStatus.RECORDING || segmentStartedAt <= 0L) {
            return baseDurationMs
        }
        return baseDurationMs +
            (System.currentTimeMillis() - segmentStartedAt).coerceAtLeast(0L)
    }

    private fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    private fun hasFineLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED

    private fun isLocationEnabled(): Boolean {
        val manager = locationManager ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            manager.isLocationEnabled
        } else {
            @Suppress("DEPRECATION")
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }
    }

    private companion object {
        const val MIN_DISTANCE_STEP_METERS = 0.5
        const val SIGNAL_LOST_MILLIS = 10_000L
        const val ACCURACY_WARNING_METERS = 30.0
    }
}
