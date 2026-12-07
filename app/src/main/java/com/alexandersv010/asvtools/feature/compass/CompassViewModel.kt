package com.alexandersv010.asvtools.feature.compass

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Brújula basada en los sensores del móvil.
 *
 * Usa `TYPE_ROTATION_VECTOR` como fuente principal y, si no existe, combina
 * acelerómetro y magnetómetro con `getRotationMatrix`/`getOrientation`. La
 * declinación se calcula con la última ubicación conocida; si no hay ninguna
 * se usa 0 y la pantalla lo indica.
 *
 * Los sensores se registran solo mientras la pantalla está en primer plano. La
 * pantalla llama a [onScreenVisible] y [onScreenHidden]; [onCleared] repite la
 * parada como última garantía.
 */
@HiltViewModel
class CompassViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometer = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    private val locationManager = context.getSystemService(LocationManager::class.java)

    private val initialSource = when {
        rotationSensor != null -> CompassSource.ROTATION_VECTOR
        accelerometer != null && magnetometer != null -> {
            CompassSource.ACCELEROMETER_MAGNETOMETER
        }

        else -> CompassSource.NONE
    }

    private val _uiState = MutableStateFlow(
        CompassUiState(
            source = initialSource,
            hasLocationPermission = hasLocationPermission(),
            useTrueNorth = false,
        ),
    )
    val uiState: StateFlow<CompassUiState> = _uiState.asStateFlow()

    private var started = false
    private var accelerometerAccuracy = SensorManager.SENSOR_STATUS_UNRELIABLE
    private var magnetometerAccuracy = SensorManager.SENSOR_STATUS_UNRELIABLE
    private var gravityReady = false
    private var geomagneticReady = false

    private val gravity = FloatArray(3)
    private val geomagnetic = FloatArray(3)
    private val rotationMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)

    private val rotationListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            if (event.values.size < 3) return
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
            SensorManager.getOrientation(rotationMatrix, orientationAngles)
            publishOrientation(
                accuracy = accuracyFromStatus(event.accuracy),
                source = CompassSource.ROTATION_VECTOR,
            )
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    private val fallbackListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            when (event.sensor.type) {
                Sensor.TYPE_ACCELEROMETER -> {
                    accelerometerAccuracy = event.accuracy
                    lowPass(event.values, gravity, gravityReady)
                    gravityReady = true
                }

                Sensor.TYPE_MAGNETIC_FIELD -> {
                    magnetometerAccuracy = event.accuracy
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

            SensorManager.getOrientation(rotationMatrix, orientationAngles)
            publishOrientation(
                accuracy = accuracyFromStatus(
                    worstAccuracy(accelerometerAccuracy, magnetometerAccuracy),
                ),
                source = CompassSource.ACCELEROMETER_MAGNETOMETER,
            )
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    init {
        refreshLocation()
    }

    /** La pantalla entra en primer plano: sensores y última ubicación. */
    fun onScreenVisible() {
        refreshLocation()
        start()
    }

    /** La pantalla deja de estar visible: se dejan de escuchar los sensores. */
    fun onScreenHidden() {
        stop()
    }

    /** Conmuta entre norte verdadero y magnético. */
    fun onTrueNorthChanged(enabled: Boolean) {
        _uiState.update { state ->
            state.copy(useTrueNorth = enabled).recalculateHeading()
        }
    }

    /** Activa o desactiva FLAG_KEEP_SCREEN_ON mientras la pantalla está visible. */
    fun onKeepScreenOnChanged(enabled: Boolean) {
        _uiState.update { state -> state.copy(keepScreenOn = enabled) }
    }

    /**
     * Relee la última ubicación conocida. No pide permisos: si no están
     * concedidos, la declinación se queda en 0 y la UI lo explica.
     */
    @SuppressLint("MissingPermission")
    fun refreshLocation() {
        val hasPermission = hasLocationPermission()
        if (!hasPermission) {
            _uiState.update { state ->
                state.copy(
                    hasLocationPermission = false,
                    hasLocation = false,
                    declinationDegrees = 0f,
                    locationTimestamp = null,
                ).recalculateHeading()
            }
            return
        }

        val location = lastKnownLocation()
        if (location == null) {
            _uiState.update { state ->
                state.copy(
                    hasLocationPermission = true,
                    hasLocation = false,
                    declinationDegrees = 0f,
                    locationTimestamp = null,
                ).recalculateHeading()
            }
            return
        }

        val field = GeomagneticField(
            location.latitude.toFloat(),
            location.longitude.toFloat(),
            if (location.hasAltitude()) location.altitude.toFloat() else 0f,
            System.currentTimeMillis(),
        )
        _uiState.update { state ->
            state.copy(
                hasLocationPermission = true,
                hasLocation = true,
                declinationDegrees = field.declination,
                locationTimestamp = location.time,
            ).recalculateHeading()
        }
    }

    private fun start() {
        if (started) return
        val manager = sensorManager ?: return

        when (initialSource) {
            CompassSource.ROTATION_VECTOR -> {
                val sensor = rotationSensor ?: return
                if (!manager.registerListener(rotationListener, sensor, SensorManager.SENSOR_DELAY_GAME)) {
                    return
                }
            }

            CompassSource.ACCELEROMETER_MAGNETOMETER -> {
                val accel = accelerometer ?: return
                val mag = magnetometer ?: return
                if (!manager.registerListener(
                        fallbackListener,
                        accel,
                        SensorManager.SENSOR_DELAY_GAME,
                    )
                ) {
                    return
                }
                if (!manager.registerListener(
                        fallbackListener,
                        mag,
                        SensorManager.SENSOR_DELAY_GAME,
                    )
                ) {
                    manager.unregisterListener(fallbackListener, accel)
                    return
                }
            }

            CompassSource.NONE -> return
        }
        started = true
    }

    private fun stop() {
        if (!started) return
        sensorManager?.unregisterListener(rotationListener)
        sensorManager?.unregisterListener(fallbackListener)
        started = false
    }

    private fun publishOrientation(accuracy: CompassAccuracy, source: CompassSource) {
        val magneticHeading = normalizeDegrees(
            Math.toDegrees(orientationAngles[0].toDouble()).toFloat(),
        )
        val pitch = Math.toDegrees(orientationAngles[1].toDouble()).toFloat()
        val roll = Math.toDegrees(orientationAngles[2].toDouble()).toFloat()

        _uiState.update { state ->
            state.copy(
                magneticHeadingDegrees = magneticHeading,
                pitchDegrees = pitch,
                rollDegrees = roll,
                accuracy = accuracy,
                source = source,
                hasReading = true,
            ).recalculateHeading()
        }
    }

    private fun CompassUiState.recalculateHeading(): CompassUiState {
        val corrected = normalizeDegrees(
            magneticHeadingDegrees +
                if (useTrueNorth && hasLocation) declinationDegrees else 0f,
        )
        return copy(
            headingDegrees = corrected,
            direction = if (hasReading) CompassDirection.fromDegrees(corrected) else null,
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

    private fun worstAccuracy(first: Int, second: Int): Int {
        return if (accuracyRank(first) <= accuracyRank(second)) first else second
    }

    private fun accuracyRank(status: Int): Int = when (status) {
        SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> 3
        SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> 2
        SensorManager.SENSOR_STATUS_ACCURACY_LOW -> 1
        else -> 0
    }

    private fun accuracyFromStatus(status: Int): CompassAccuracy = when (status) {
        SensorManager.SENSOR_STATUS_ACCURACY_HIGH -> CompassAccuracy.HIGH
        SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM -> CompassAccuracy.MEDIUM
        SensorManager.SENSOR_STATUS_ACCURACY_LOW -> CompassAccuracy.LOW
        SensorManager.SENSOR_STATUS_UNRELIABLE,
        SensorManager.SENSOR_STATUS_NO_CONTACT -> CompassAccuracy.UNRELIABLE

        else -> CompassAccuracy.UNKNOWN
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

    @SuppressLint("MissingPermission")
    private fun lastKnownLocation(): Location? {
        val manager = locationManager ?: return null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
        )
        return providers
            .mapNotNull { provider ->
                runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
            }
            .maxByOrNull { location -> location.time }
    }

    override fun onCleared() {
        stop()
        super.onCleared()
    }

    private companion object {
        const val LOW_PASS_ALPHA = 0.15f
    }
}
