package com.alexandersv010.asvtools.feature.sensors.altimeter

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.local.PressureReadingDao
import com.alexandersv010.asvtools.data.local.entity.PressureReadingEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Altímetro barométrico con complemento de GPS.
 *
 * Escucha `TYPE_PRESSURE` mientras la pantalla está visible, guarda las
 * muestras de los últimos minutos para la gráfica y la tendencia, y lee la
 * altitud del GPS si hay permiso. Funciona sin GPS y sin permiso de ubicación.
 *
 * Las lecturas que el usuario guarda van a Room (`pressure_readings`).
 */
@HiltViewModel
class AltimeterViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: AltimeterPreferences,
    private val dao: PressureReadingDao,
) : ViewModel() {

    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val pressureSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_PRESSURE)
    private val locationManager = context.getSystemService(LocationManager::class.java)

    private val _uiState = MutableStateFlow(
        AltimeterUiState(
            hasBarometer = pressureSensor != null,
            hasLocationPermission = hasLocationPermission(),
        ),
    )
    val uiState: StateFlow<AltimeterUiState> = _uiState.asStateFlow()

    private val samples = ArrayDeque<PressureSample>()
    private var started = false
    private var recordingJob: Job? = null
    private var trendJob: Job? = null
    private var gpsListening = false

    private val pressureListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            val value = event.values.firstOrNull()?.toDouble() ?: return
            if (!AltimeterMath.isValidPressure(value)) return
            val now = System.currentTimeMillis()
            samples.addLast(PressureSample(now, value))
            prune(now)
            publish(now, value)
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            publishGps(location)
        }

        override fun onProviderDisabled(provider: String) = Unit

        override fun onProviderEnabled(provider: String) = Unit

        @Deprecated("Deprecated in Android")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
    }

    init {
        viewModelScope.launch {
            preferences.seaLevelHpa.collect { reference ->
                _uiState.update { state -> state.copy(seaLevelHpa = reference) }
            }
        }
        viewModelScope.launch {
            dao.observeAll().collect { readings ->
                _uiState.update { state -> state.copy(history = readings) }
            }
        }
    }

    /** La pantalla entra en primer plano: sensor, tendencia y GPS. */
    fun onScreenVisible() {
        startSensor()
        startTrendTicker()
        refreshGps()
        startGpsUpdates()
    }

    /** La pantalla deja de estar visible: deja de leer y de grabar. */
    fun onScreenHidden() {
        stopSensor()
        stopTrendTicker()
        stopGpsUpdates()
        stopRecording()
    }

    /** Actualiza el permiso de ubicación y la última altitud del GPS. */
    fun refreshGps() {
        val granted = hasLocationPermission()
        _uiState.update { state ->
            state.copy(
                hasLocationPermission = granted,
                gpsAltitudeM = if (granted) state.gpsAltitudeM else null,
                gpsAccuracyM = if (granted) state.gpsAccuracyM else null,
            )
        }
        if (granted) readLastKnownGps()
    }

    /** Cambia la presión de referencia al nivel del mar y la guarda. */
    fun applySeaLevelHpa(pressureHpa: Double) {
        if (!AltimeterMath.isValidPressure(pressureHpa)) return
        _uiState.update { state -> state.copy(seaLevelHpa = pressureHpa) }
        viewModelScope.launch { preferences.setSeaLevelHpa(pressureHpa) }
    }

    /** Ajusta la referencia para que la altitud barométrica iguale a la del GPS. */
    fun adjustReferenceWithGps() {
        val state = _uiState.value
        val gpsAltitude = state.gpsAltitudeM ?: return
        if (!state.hasReading) return
        val reference = AltimeterMath.referencePressureForAltitude(
            currentPressureHpa = state.pressureHpa,
            targetAltitudeM = gpsAltitude,
        )
        if (!AltimeterMath.isValidPressure(reference)) return
        applySeaLevelHpa(reference)
    }

    fun onNoteChanged(value: String) {
        _uiState.update { state -> state.copy(note = value.take(MAX_NOTE_LENGTH)) }
    }

    /** Guarda una lectura con la nota actual, si hay sensor y datos. */
    fun saveReading() {
        val state = _uiState.value
        if (!state.hasReading) return
        val note = state.note.trim()
        insertReading(note = note)
        _uiState.update { state -> state.copy(note = "") }
    }

    /** Inicia o detiene la toma automática cada 30 s. */
    fun toggleRecording() {
        if (_uiState.value.isRecording) {
            stopRecording()
            return
        }
        if (!_uiState.value.hasBarometer) return
        _uiState.update { state -> state.copy(isRecording = true) }
        recordingJob?.cancel()
        recordingJob = viewModelScope.launch {
            while (isActive) {
                insertReading(note = "")
                delay(RECORD_INTERVAL_MS)
            }
        }
    }

    fun requestDelete(reading: PressureReadingEntity) {
        _uiState.update { state -> state.copy(deleteTarget = reading) }
    }

    fun dismissDelete() {
        _uiState.update { state -> state.copy(deleteTarget = null) }
    }

    fun confirmDelete() {
        val target = _uiState.value.deleteTarget ?: return
        _uiState.update { state -> state.copy(deleteTarget = null) }
        viewModelScope.launch { runCatching { dao.delete(target.id) } }
    }

    fun requestDeleteAll() {
        _uiState.update { state -> state.copy(confirmDeleteAll = true) }
    }

    fun dismissDeleteAll() {
        _uiState.update { state -> state.copy(confirmDeleteAll = false) }
    }

    fun confirmDeleteAll() {
        _uiState.update { state -> state.copy(confirmDeleteAll = false) }
        viewModelScope.launch { runCatching { dao.deleteAll() } }
    }

    private fun publish(now: Long, pressureHpa: Double) {
        val trend = AltimeterMath.trendFromSamples(samples.toList(), now)
        val rate = AltimeterMath.trendRatePerHour(samples.toList(), now)
        _uiState.update { state ->
            state.copy(
                hasReading = true,
                pressureHpa = pressureHpa,
                samples = samples.toList(),
                trend = trend,
                trendRateHpaPerHour = rate,
            )
        }
    }

    private fun prune(now: Long) {
        val start = now - AltimeterMath.TREND_WINDOW_MILLIS
        while (samples.isNotEmpty() && samples.first().atMillis < start) {
            samples.removeFirst()
        }
        while (samples.size > MAX_SAMPLES) samples.removeFirst()
    }

    private fun insertReading(note: String) {
        val state = _uiState.value
        if (!state.hasReading) return
        val reading = PressureReadingEntity(
            pressureHpa = state.pressureHpa,
            altitudeM = state.altitudeM,
            note = note,
            recordedAt = System.currentTimeMillis(),
        )
        viewModelScope.launch { runCatching { dao.insert(reading) } }
    }

    private fun startSensor() {
        if (started) return
        val manager = sensorManager ?: return
        val sensor = pressureSensor ?: return
        if (!manager.registerListener(pressureListener, sensor, SensorManager.SENSOR_DELAY_UI)) {
            return
        }
        started = true
    }

    private fun stopSensor() {
        if (!started) return
        sensorManager?.unregisterListener(pressureListener)
        started = false
    }

    private fun startTrendTicker() {
        trendJob?.cancel()
        trendJob = viewModelScope.launch {
            while (isActive) {
                delay(TREND_TICK_MS)
                val state = _uiState.value
                if (!state.hasReading) continue
                val snapshot = samples.toList()
                val now = System.currentTimeMillis()
                _uiState.update { current ->
                    current.copy(
                        trend = AltimeterMath.trendFromSamples(snapshot, now),
                        trendRateHpaPerHour = AltimeterMath.trendRatePerHour(snapshot, now),
                    )
                }
            }
        }
    }

    private fun stopTrendTicker() {
        trendJob?.cancel()
        trendJob = null
    }

    private fun stopRecording() {
        recordingJob?.cancel()
        recordingJob = null
        if (_uiState.value.isRecording) {
            _uiState.update { state -> state.copy(isRecording = false) }
        }
    }

    @SuppressLint("MissingPermission")
    private fun startGpsUpdates() {
        if (gpsListening || !hasLocationPermission()) return
        val manager = locationManager ?: return
        val provider = LocationManager.GPS_PROVIDER
        if (!runCatching { manager.isProviderEnabled(provider) }.getOrDefault(false)) return
        val registered = runCatching {
            manager.requestLocationUpdates(provider, GPS_INTERVAL_MS, 0f, locationListener)
        }.isSuccess
        gpsListening = registered
    }

    private fun stopGpsUpdates() {
        if (!gpsListening) return
        runCatching { locationManager?.removeUpdates(locationListener) }
        gpsListening = false
    }

    @SuppressLint("MissingPermission")
    private fun readLastKnownGps() {
        val manager = locationManager ?: return
        if (!hasLocationPermission()) return
        val location = runCatching {
            manager.getLastKnownLocation(LocationManager.GPS_PROVIDER)
        }.getOrNull() ?: return
        publishGps(location)
    }

    private fun publishGps(location: Location) {
        if (!location.hasAltitude()) return
        _uiState.update { state ->
            state.copy(
                gpsAltitudeM = location.altitude,
                gpsAccuracyM = if (location.hasAccuracy()) location.accuracy else null,
            )
        }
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
        stopSensor()
        stopTrendTicker()
        stopGpsUpdates()
        stopRecording()
        super.onCleared()
    }

    private companion object {
        const val RECORD_INTERVAL_MS = 30_000L
        const val TREND_TICK_MS = 10_000L
        const val GPS_INTERVAL_MS = 5_000L
        const val MAX_SAMPLES = 600
        const val MAX_NOTE_LENGTH = 80
    }
}
