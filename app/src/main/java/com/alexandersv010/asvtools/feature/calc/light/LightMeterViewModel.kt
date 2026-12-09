package com.alexandersv010.asvtools.feature.calc.light

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.SystemClock
import androidx.lifecycle.ViewModel
import com.alexandersv010.asvtools.feature.calc.MeasurementStats
import com.alexandersv010.asvtools.feature.calc.StatsSnapshot
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * ViewModel del medidor de luz.
 *
 * Usa `TYPE_LIGHT`, que no necesita permisos. El sensor se registra solo
 * mientras la pantalla está visible: al pausar o salir se da de baja para no
 * dejar fugas ni consumir batería. Si el móvil no tiene el sensor, el estado
 * lo indica y no se registra nada.
 */
@HiltViewModel
class LightMeterViewModel @Inject constructor(
    @ApplicationContext context: Context,
) : ViewModel() {

    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val lightSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT)
    private val stats = MeasurementStats()

    private var started = false
    private var lastSampleMs = 0L

    private val _uiState = MutableStateFlow(
        LightMeterUiState(hasSensor = lightSensor != null),
    )
    val uiState: StateFlow<LightMeterUiState> = _uiState.asStateFlow()

    private val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            val lux = event.values.firstOrNull()?.toDouble() ?: return
            val now = SystemClock.elapsedRealtime()
            if (started && now - lastSampleMs < LIGHT_SAMPLE_INTERVAL_MS) return
            lastSampleMs = now
            publish(lux.coerceAtLeast(0.0), now)
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    /** La pantalla entra en primer plano: se registra el sensor. */
    fun onScreenVisible() {
        start()
    }

    /** La pantalla deja de estar visible: se da de baja el sensor. */
    fun onScreenHidden() {
        stop()
    }

    fun reset() {
        stats.reset()
        _uiState.update { state ->
            state.copy(
                samples = emptyList(),
                stats = StatsSnapshot(),
                lux = null,
            )
        }
    }

    private fun start() {
        if (started) return
        val manager = sensorManager ?: return
        val sensor = lightSensor ?: return
        if (manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)) {
            started = true
            _uiState.update { state -> state.copy(isMeasuring = true) }
        }
    }

    private fun stop() {
        if (!started) return
        sensorManager?.unregisterListener(listener)
        started = false
        _uiState.update { state -> state.copy(isMeasuring = false) }
    }

    private fun publish(lux: Double, nowMs: Long) {
        stats.add(lux)
        _uiState.update { state ->
            val samples = trimLightSamples(
                samples = state.samples + LightSample(lux = lux, elapsedMs = nowMs),
                nowMs = nowMs,
            )
            state.copy(
                lux = lux,
                samples = samples,
                stats = stats.snapshot(),
            )
        }
    }

    override fun onCleared() {
        stop()
        super.onCleared()
    }
}
