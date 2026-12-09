package com.alexandersv010.asvtools.feature.maps.offline

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Bundle
import android.os.Looper
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.local.WaypointDao
import com.alexandersv010.asvtools.data.local.entity.WaypointEntity
import com.alexandersv010.asvtools.feature.maps.coordinates.LatLon
import com.alexandersv010.asvtools.feature.maps.waypoints.CurrentLocationReader
import com.alexandersv010.asvtools.feature.maps.waypoints.bearingDegrees
import com.alexandersv010.asvtools.feature.maps.waypoints.distanceMeters
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Estado del mapa sin conexión: ubicación, brújula, waypoint seleccionado y
 * medidas. Los sensores y la ubicación solo se escuchan mientras la pantalla
 * está visible.
 */
@HiltViewModel
class OfflineMapViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val waypointDao: WaypointDao,
    private val locationReader: CurrentLocationReader,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val initialWaypointId: Long = savedStateHandle.get<Long>("waypointId") ?: -1L
    private var initialSelectionApplied = false

    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometer = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    private val locationManager = context.getSystemService(LocationManager::class.java)
    private val connectivityManager = context.getSystemService(ConnectivityManager::class.java)

    private var started = false
    private val registeredProviders = mutableListOf<String>()
    private val gravity = FloatArray(3)
    private val geomagnetic = FloatArray(3)
    private val rotationMatrix = FloatArray(9)
    private val orientation = FloatArray(3)
    private var gravityReady = false
    private var geomagneticReady = false

    private val _uiState = MutableStateFlow(
        OfflineMapUiState(
            hasLocationPermission = locationReader.hasPermission(),
            hasCompass = rotationSensor != null || (accelerometer != null && magnetometer != null),
            isOnline = isOnline(),
        ),
    )
    val uiState: StateFlow<OfflineMapUiState> = _uiState.asStateFlow()

    private val rotationListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            if (event.values.size < 3) return
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
            SensorManager.getOrientation(rotationMatrix, orientation)
            publishHeading(orientation[0])
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    private val fallbackListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            when (event.sensor.type) {
                Sensor.TYPE_ACCELEROMETER -> {
                    lowPass(event.values, gravity, gravityReady)
                    gravityReady = true
                }

                Sensor.TYPE_MAGNETIC_FIELD -> {
                    lowPass(event.values, geomagnetic, geomagneticReady)
                    geomagneticReady = true
                }

                else -> return
            }
            if (!gravityReady || !geomagneticReady) return
            val hasMatrix = SensorManager.getRotationMatrix(
                rotationMatrix,
                null,
                gravity,
                geomagnetic,
            )
            if (!hasMatrix) return
            SensorManager.getOrientation(rotationMatrix, orientation)
            publishHeading(orientation[0])
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            updateLocation(LatLon(location.latitude, location.longitude))
        }

        override fun onProviderDisabled(provider: String) = Unit

        override fun onProviderEnabled(provider: String) = Unit

        @Deprecated("Deprecated in Android")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
    }

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _uiState.update { it.copy(isOnline = true) }
        }

        override fun onLost(network: Network) {
            _uiState.update { it.copy(isOnline = isOnline()) }
        }
    }

    init {
        viewModelScope.launch {
            waypointDao.observeAll().collect { waypoints ->
                _uiState.update { state ->
                    val selected = state.selectedWaypoint?.let { old ->
                        waypoints.firstOrNull { it.id == old.id }
                    } ?: if (!initialSelectionApplied && initialWaypointId > 0L) {
                        waypoints.firstOrNull { it.id == initialWaypointId }
                    } else {
                        null
                    }
                    initialSelectionApplied = true
                    state.copy(waypoints = waypoints, selectedWaypoint = selected).withDerived()
                }
            }
        }
    }

    /** La pantalla entra en primer plano. */
    fun onScreenVisible() {
        if (started) return
        started = true
        _uiState.update { it.copy(hasLocationPermission = locationReader.hasPermission()) }
        startLocation()
        startCompass()
        connectivityManager?.registerDefaultNetworkCallback(networkCallback)
        _uiState.update { it.copy(isOnline = isOnline()) }
    }

    /** La pantalla deja de estar visible. */
    fun onScreenHidden() {
        if (!started) return
        started = false
        stopLocation()
        stopCompass()
        runCatching { connectivityManager?.unregisterNetworkCallback(networkCallback) }
    }

    /** Comprueba otra vez los permisos tras concederlos. */
    fun refreshPermissions() {
        _uiState.update { it.copy(hasLocationPermission = locationReader.hasPermission()) }
        if (started) startLocation()
    }

    fun selectWaypoint(waypointId: Long?) {
        _uiState.update { state ->
            state.copy(
                selectedWaypoint = state.waypoints.firstOrNull { it.id == waypointId },
            ).withDerived()
        }
    }

    fun onModeChanged(mode: MapMeasureMode) {
        _uiState.update {
            it.copy(
                mode = mode,
                measurePoints = if (mode == MapMeasureMode.NONE) emptyList() else it.measurePoints,
            )
        }
    }

    fun onMapTap(point: LatLon) {
        if (!isValidMeasurePoint(point)) return
        _uiState.update { state ->
            if (state.mode == MapMeasureMode.NONE) {
                state
            } else {
                state.copy(measurePoints = state.measurePoints + point)
            }
        }
    }

    fun undoMeasurePoint() {
        _uiState.update { state ->
            state.copy(measurePoints = state.measurePoints.dropLast(1))
        }
    }

    fun clearMeasure() {
        _uiState.update { it.copy(measurePoints = emptyList()) }
    }

    @SuppressLint("MissingPermission")
    private fun startLocation() {
        if (!locationReader.hasPermission()) {
            _uiState.update { it.copy(hasLocationPermission = false) }
            return
        }
        _uiState.update { it.copy(hasLocationPermission = true) }
        locationReader.lastKnown()?.let(::updateLocation)
        val manager = locationManager ?: return
        listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER).forEach { provider ->
            if (provider in registeredProviders) return@forEach
            val requested = runCatching {
                manager.requestLocationUpdates(
                    provider,
                    LOCATION_INTERVAL_MS,
                    LOCATION_MIN_DISTANCE_M,
                    locationListener,
                    Looper.getMainLooper(),
                )
            }.isSuccess
            if (requested) registeredProviders += provider
        }
    }

    @SuppressLint("MissingPermission")
    private fun stopLocation() {
        val manager = locationManager ?: return
        registeredProviders.forEach { provider ->
            runCatching { manager.removeUpdates(locationListener) }
        }
        registeredProviders.clear()
    }

    private fun startCompass() {
        val manager = sensorManager ?: return
        when {
            rotationSensor != null ->
                manager.registerListener(rotationListener, rotationSensor, SensorManager.SENSOR_DELAY_GAME)

            accelerometer != null && magnetometer != null -> {
                manager.registerListener(fallbackListener, accelerometer, SensorManager.SENSOR_DELAY_GAME)
                manager.registerListener(fallbackListener, magnetometer, SensorManager.SENSOR_DELAY_GAME)
            }
        }
    }

    private fun stopCompass() {
        sensorManager?.unregisterListener(rotationListener)
        sensorManager?.unregisterListener(fallbackListener)
    }

    private fun publishHeading(radians: Float) {
        val degrees = ((Math.toDegrees(radians.toDouble()) % 360.0) + 360.0) % 360.0
        _uiState.update { it.copy(headingDegrees = degrees.toFloat()) }
    }

    private fun updateLocation(point: LatLon) {
        _uiState.update { it.copy(location = point).withDerived() }
    }

    private fun OfflineMapUiState.withDerived(): OfflineMapUiState {
        val target = selectedWaypoint ?: return copy(
            distanceToWaypoint = null,
            bearingToWaypoint = null,
        )
        val here = location ?: return copy(
            distanceToWaypoint = null,
            bearingToWaypoint = null,
        )
        val targetPoint = LatLon(target.latitude, target.longitude)
        return copy(
            distanceToWaypoint = distanceMeters(here, targetPoint),
            bearingToWaypoint = bearingDegrees(here, targetPoint),
        )
    }

    private fun lowPass(input: FloatArray, output: FloatArray, initialized: Boolean) {
        if (!initialized) {
            input.copyInto(output, endIndex = 3)
            return
        }
        for (index in 0 until 3) {
            output[index] += LOW_PASS_ALPHA * (input[index] - output[index])
        }
    }

    private fun isOnline(): Boolean {
        val manager = connectivityManager ?: return false
        val network = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    override fun onCleared() {
        onScreenHidden()
        super.onCleared()
    }

    private companion object {
        const val LOCATION_INTERVAL_MS = 2_000L
        const val LOCATION_MIN_DISTANCE_M = 1f
        const val LOW_PASS_ALPHA = 0.15f
    }
}
