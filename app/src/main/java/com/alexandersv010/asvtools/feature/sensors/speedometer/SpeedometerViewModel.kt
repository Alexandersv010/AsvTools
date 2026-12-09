package com.alexandersv010.asvtools.feature.sensors.speedometer

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Velocímetro por GPS.
 *
 * Escucha `LocationManager` con intervalo corto mientras la pantalla está
 * visible. Si el proveedor no da velocidad, la calcula con la distancia y el
 * tiempo entre posiciones. Una media móvil suaviza la cifra grande y la
 * distancia se acumula por tramos válidos.
 *
 * No usa servicios ni notificaciones: al salir de la pantalla se para.
 */
@HiltViewModel
class SpeedometerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: SpeedometerPreferences,
) : ViewModel() {

    private val locationManager = context.getSystemService(LocationManager::class.java)

    private val _uiState = MutableStateFlow(
        SpeedometerUiState(hasLocationPermission = hasLocationPermission()),
    )
    val uiState: StateFlow<SpeedometerUiState> = _uiState.asStateFlow()

    private val recentSpeeds = ArrayDeque<Double>()
    private var previousLocation: Location? = null
    private var sessionStartElapsed = 0L
    private var listening = false

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            handleLocation(location)
        }

        override fun onProviderDisabled(provider: String) = Unit

        override fun onProviderEnabled(provider: String) = Unit

        @Deprecated("Deprecated in Android")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
    }

    init {
        viewModelScope.launch {
            preferences.settings.collect { settings ->
                _uiState.update { state ->
                    state.copy(
                        unit = settings.unit,
                        keepScreenOn = settings.keepScreenOn,
                        landscape = settings.landscape,
                        mirror = settings.mirror,
                    )
                }
            }
        }
    }

    /** La pantalla entra en primer plano: se piden posiciones. */
    fun onScreenVisible() {
        val granted = hasLocationPermission()
        _uiState.update { it.copy(hasLocationPermission = granted) }
        if (granted) startUpdates()
    }

    /** La pantalla deja de estar visible: se para todo y no queda nada activo. */
    fun onScreenHidden() {
        stopUpdates()
    }

    /** Relee el permiso tras concederlo o denegarlo. */
    fun refreshPermission() {
        val granted = hasLocationPermission()
        _uiState.update { state ->
            state.copy(
                hasLocationPermission = granted,
                hasFix = if (granted) state.hasFix else false,
                accuracyMeters = if (granted) state.accuracyMeters else null,
            )
        }
        if (granted) startUpdates() else stopUpdates()
    }

    fun setUnit(unit: SpeedUnit) {
        _uiState.update { state -> state.copy(unit = unit) }
        viewModelScope.launch { preferences.setUnit(unit) }
    }

    fun setKeepScreenOn(enabled: Boolean) {
        _uiState.update { state -> state.copy(keepScreenOn = enabled) }
        viewModelScope.launch { preferences.setKeepScreenOn(enabled) }
    }

    fun setLandscape(enabled: Boolean) {
        _uiState.update { state -> state.copy(landscape = enabled) }
        viewModelScope.launch { preferences.setLandscape(enabled) }
    }

    fun setMirror(enabled: Boolean) {
        _uiState.update { state -> state.copy(mirror = enabled) }
        viewModelScope.launch { preferences.setMirror(enabled) }
    }

    /** Vuelve a cero la máxima, la media y la distancia; no toca la velocidad. */
    fun resetStats() {
        previousLocation = null
        sessionStartElapsed = 0L
        recentSpeeds.clear()
        _uiState.update { state ->
            state.copy(
                maxSpeedMps = 0.0,
                averageSpeedMps = 0.0,
                distanceMeters = 0.0,
            )
        }
    }

    private fun handleLocation(location: Location) {
        val nowElapsed = location.elapsedRealtimeNanos / 1_000_000L
        val previous = previousLocation

        var segmentMeters = 0.0
        var derivedSpeed: Double? = null
        if (previous != null) {
            val elapsedMillis = (location.elapsedRealtimeNanos - previous.elapsedRealtimeNanos) / 1_000_000L
            if (elapsedMillis in MIN_INTERVAL_BETWEEN_FIXES_MS..MAX_INTERVAL_BETWEEN_FIXES_MS) {
                val distance = previous.distanceTo(location).toDouble()
                derivedSpeed = SpeedometerMath.derivedSpeedMps(distance, elapsedMillis)
                if (derivedSpeed != null && derivedSpeed >= SpeedometerMath.MIN_MOVING_SPEED_MPS) {
                    segmentMeters = distance
                }
            }
        }

        val rawSpeed = when {
            location.hasSpeed() && SpeedometerMath.isValidSpeed(location.speed.toDouble()) ->
                location.speed.toDouble()

            derivedSpeed != null -> derivedSpeed
            else -> 0.0
        }

        recentSpeeds.addLast(rawSpeed)
        while (recentSpeeds.size > SpeedometerMath.DEFAULT_SMOOTHING_SAMPLES) {
            recentSpeeds.removeFirst()
        }
        val smoothed = SpeedometerMath.movingAverage(
            recentSpeeds.toList(),
            SpeedometerMath.DEFAULT_SMOOTHING_SAMPLES,
        )

        if (sessionStartElapsed == 0L) sessionStartElapsed = nowElapsed
        previousLocation = location

        _uiState.update { state ->
            val distance = SpeedometerMath.accumulateDistance(
                previousMeters = state.distanceMeters,
                segmentMeters = segmentMeters,
            )
            val elapsed = (nowElapsed - sessionStartElapsed).coerceAtLeast(0L)
            state.copy(
                hasLocationPermission = true,
                hasFix = true,
                speedMps = smoothed,
                maxSpeedMps = SpeedometerMath.updateMax(state.maxSpeedMps, rawSpeed),
                averageSpeedMps = SpeedometerMath.averageSpeedMps(distance, elapsed),
                distanceMeters = distance,
                accuracyMeters = if (location.hasAccuracy()) location.accuracy else null,
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun startUpdates() {
        if (listening || !hasLocationPermission()) return
        val manager = locationManager ?: return
        if (!runCatching { manager.isProviderEnabled(LocationManager.GPS_PROVIDER) }
                .getOrDefault(false)
        ) {
            return
        }
        val registered = runCatching {
            manager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                UPDATE_INTERVAL_MS,
                UPDATE_MIN_DISTANCE_METERS,
                locationListener,
            )
        }.isSuccess
        listening = registered
        if (!registered) {
            _uiState.update { it.copy(hasFix = false) }
        }
    }

    private fun stopUpdates() {
        if (!listening) return
        runCatching { locationManager?.removeUpdates(locationListener) }
        listening = false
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

    override fun onCleared() {
        stopUpdates()
        super.onCleared()
    }

    private companion object {
        const val UPDATE_INTERVAL_MS = 1_000L
        const val UPDATE_MIN_DISTANCE_METERS = 1f
        const val MIN_INTERVAL_BETWEEN_FIXES_MS = 200L
        const val MAX_INTERVAL_BETWEEN_FIXES_MS = 10_000L
    }
}
