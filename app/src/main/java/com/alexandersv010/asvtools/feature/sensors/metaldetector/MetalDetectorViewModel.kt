package com.alexandersv010.asvtools.feature.sensors.metaldetector

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * ViewModel del detector de metales.
 *
 * Escucha el magnetómetro mientras la pantalla está visible, suaviza la señal,
 * calcula la magnitud total y la diferencia con la referencia (puesta a cero),
 * guarda la curva de los últimos 60 s y vibra al pasar el umbral.
 */
@HiltViewModel
class MetalDetectorViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val magnetometer = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private val _uiState = MutableStateFlow(
        MetalDetectorUiState(hasSensor = magnetometer != null),
    )
    val uiState: StateFlow<MetalDetectorUiState> = _uiState.asStateFlow()

    private var started = false
    private var armed = true
    private var hasFiltered = false
    private var lastEmission = 0L
    private var vibrator: Vibrator? = null
    private val filtered = FloatArray(3)
    private val samples = ArrayDeque<MetalSample>()

    private val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            val values = event.values
            if (values.size < 3) return
            if (!hasFiltered) {
                filtered[0] = values[0]
                filtered[1] = values[1]
                filtered[2] = values[2]
                hasFiltered = true
            } else {
                for (index in 0..2) {
                    filtered[index] += SMOOTH_ALPHA * (values[index] - filtered[index])
                }
            }
            val now = SystemClock.elapsedRealtime()
            if (_uiState.value.hasReading && now - lastEmission < EMIT_INTERVAL_MS) return
            lastEmission = now
            publish(filtered[0], filtered[1], filtered[2], now)
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    /** La pantalla entra en primer plano: escucha el magnetómetro. */
    fun onScreenVisible() {
        if (started) return
        val manager = sensorManager ?: return
        val sensor = magnetometer ?: return
        if (!manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)) return
        started = true
    }

    /** La pantalla deja de estar visible: suelta el sensor y la vibración. */
    fun onScreenHidden() {
        if (started) {
            sensorManager?.unregisterListener(listener)
            started = false
        }
        vibrator?.cancel()
    }

    /** Ajusta el umbral en µT. */
    fun setThreshold(thresholdUt: Float) {
        val safe = thresholdUt.coerceIn(
            MetalDetectorMath.MIN_THRESHOLD_UT.toFloat(),
            MetalDetectorMath.MAX_THRESHOLD_UT.toFloat(),
        )
        _uiState.update { state ->
            val delta = state.deltaUt.toDouble()
            val alert = MetalDetectorMath.evaluateAlert(delta, safe.toDouble(), armed)
            armed = alert.nextArmed
            state.copy(
                thresholdUt = safe,
                proximity = MetalDetectorMath.proximity(delta, safe.toDouble()),
            )
        }
    }

    /** Toma la magnitud actual como referencia (puesta a cero). */
    fun setReference() {
        val state = _uiState.value
        if (!state.hasReading) return
        val reference = state.magnitudeUt
        samples.clear()
        armed = true
        _uiState.update { current ->
            current.copy(
                referenceUt = reference,
                deltaUt = 0f,
                proximity = MetalProximity.NONE,
                samples = emptyList(),
            )
        }
    }

    /** Reinicia la referencia, el umbral, la curva y la vibración. */
    fun reset() {
        samples.clear()
        armed = true
        vibrator?.cancel()
        _uiState.update { state ->
            state.copy(
                referenceUt = null,
                deltaUt = 0f,
                thresholdUt = MetalDetectorMath.DEFAULT_THRESHOLD_UT.toFloat(),
                proximity = MetalProximity.NONE,
                samples = emptyList(),
                alertPulse = 0,
            )
        }
    }

    private fun publish(x: Float, y: Float, z: Float, now: Long) {
        val magnitude = MetalDetectorMath.magnitude(x, y, z)
        val state = _uiState.value
        val delta = MetalDetectorMath.delta(magnitude, state.referenceUt?.toDouble())
        val threshold = state.thresholdUt.toDouble()
        val alert = MetalDetectorMath.evaluateAlert(delta, threshold, armed)
        armed = alert.nextArmed
        val proximity = MetalDetectorMath.proximity(delta, threshold)

        samples.addLast(MetalSample(timestamp = now, deltaUt = delta.toFloat()))
        while (samples.isNotEmpty() && samples.first().timestamp < now - MetalDetectorMath.CURVE_WINDOW_MS) {
            samples.removeFirst()
        }
        val snapshot = MetalDetectorMath.trimSamples(samples.toList(), now)
        var pulse = state.alertPulse
        if (alert.trigger) {
            pulse += 1
            vibrate()
        }
        _uiState.update { current ->
            current.copy(
                hasReading = true,
                magnitudeUt = magnitude.toFloat(),
                deltaUt = delta.toFloat(),
                proximity = proximity,
                samples = snapshot,
                nowMs = now,
                alertPulse = pulse,
            )
        }
    }

    private fun vibrate() {
        val device = ensureVibrator() ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                device.vibrate(
                    VibrationEffect.createOneShot(
                        VIBRATION_MS,
                        VibrationEffect.DEFAULT_AMPLITUDE,
                    ),
                )
            } else {
                @Suppress("DEPRECATION")
                device.vibrate(VIBRATION_MS)
            }
        }
    }

    private fun ensureVibrator(): Vibrator? {
        if (vibrator == null) {
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Vibrator::class.java)
            }?.takeIf { device -> device.hasVibrator() }
        }
        return vibrator
    }

    override fun onCleared() {
        onScreenHidden()
        super.onCleared()
    }

    private companion object {
        const val SMOOTH_ALPHA = 0.25f
        const val EMIT_INTERVAL_MS = 80L
        const val VIBRATION_MS = 140L
    }
}
