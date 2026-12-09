package com.alexandersv010.asvtools.feature.sensors.bubble

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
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
 * Nivel de burbuja basado en la gravedad del móvil.
 *
 * Usa `TYPE_GRAVITY` cuando existe y, si no, `TYPE_ACCELEROMETER`. El vector se
 * suaviza con un filtro paso bajo cuyo factor depende de la sensibilidad. Los
 * sensores se escuchan solo mientras la pantalla está visible.
 *
 * El cero se guarda en DataStore y se aplica a la lectura. El aviso al centrar
 * suena y vibra una vez por entrada en el centro, nunca en bucle.
 */
@HiltViewModel
class BubbleLevelViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: BubblePreferences,
) : ViewModel() {

    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val gravitySensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GRAVITY)
    private val levelSensor: Sensor? = gravitySensor ?: accelerometer

    private val _uiState = MutableStateFlow(
        BubbleUiState(hasSensor = levelSensor != null),
    )
    val uiState: StateFlow<BubbleUiState> = _uiState.asStateFlow()

    private var started = false
    private var hasFiltered = false
    private var wasCentered = false
    private var lastEmission = 0L
    private var lastFeedback = 0L
    private var toneGenerator: ToneGenerator? = null
    private var vibrator: Vibrator? = null

    private val filtered = FloatArray(3)

    private val listener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            val values = event.values
            if (values.size < 3) return

            val alpha = BubbleMath.sensitivityAlpha(_uiState.value.sensitivity)
            if (!hasFiltered) {
                values.copyInto(filtered, destinationOffset = 0, startIndex = 0, endIndex = 3)
                hasFiltered = true
            } else {
                for (index in 0..2) {
                    filtered[index] += alpha * (values[index] - filtered[index])
                }
            }

            val now = SystemClock.elapsedRealtime()
            if (_uiState.value.hasReading && now - lastEmission < EMIT_INTERVAL_MS) return
            lastEmission = now
            publish(filtered[0], filtered[1], filtered[2])
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    init {
        viewModelScope.launch {
            preferences.settings.collect { settings ->
                _uiState.update { state ->
                    state.copy(
                        zeroPitchDegrees = settings.zeroPitchDegrees,
                        zeroRollDegrees = settings.zeroRollDegrees,
                        hasZero = settings.hasZero,
                        sensitivity = settings.sensitivity,
                        feedbackEnabled = settings.feedbackEnabled,
                    )
                }
                // El cero cambia el centro: no se avisa por un cambio de ajustes.
                wasCentered = _uiState.value.centered
            }
        }
    }

    /** La pantalla entra en primer plano: se escucha el sensor. */
    fun onScreenVisible() {
        start()
    }

    /** La pantalla deja de estar visible: se para el sensor y el aviso. */
    fun onScreenHidden() {
        stop()
        releaseFeedback()
    }

    /** Toma la inclinación actual como cero y la guarda. */
    fun calibrate() {
        val state = _uiState.value
        if (!state.hasReading) return
        val pitch = state.pitchDegrees
        val roll = state.rollDegrees
        _uiState.update { current ->
            current.copy(
                zeroPitchDegrees = pitch,
                zeroRollDegrees = roll,
                hasZero = true,
            )
        }
        wasCentered = _uiState.value.centered
        viewModelScope.launch {
            preferences.setZero(pitchDegrees = pitch, rollDegrees = roll)
        }
    }

    /** Vuelve al cero de fábrica: el móvil plano. */
    fun resetZero() {
        _uiState.update { current ->
            current.copy(zeroPitchDegrees = 0f, zeroRollDegrees = 0f, hasZero = false)
        }
        wasCentered = _uiState.value.centered
        viewModelScope.launch { preferences.clearZero() }
    }

    /** Cambia el nivel de sensibilidad y lo guarda. */
    fun setSensitivity(level: Int) {
        val safe = level.coerceIn(BubbleMath.MIN_SENSITIVITY, BubbleMath.MAX_SENSITIVITY)
        if (_uiState.value.sensitivity == safe) return
        _uiState.update { current -> current.copy(sensitivity = safe) }
        wasCentered = _uiState.value.centered
        viewModelScope.launch { preferences.setSensitivity(safe) }
    }

    /** Activa o apaga el aviso sonoro y la vibración al centrar. */
    fun setFeedbackEnabled(enabled: Boolean) {
        _uiState.update { current -> current.copy(feedbackEnabled = enabled) }
        if (!enabled) vibrator?.cancel()
        viewModelScope.launch { preferences.setFeedbackEnabled(enabled) }
    }

    private fun publish(x: Float, y: Float, z: Float) {
        val tilt = BubbleMath.tiltFromAcceleration(x, y, z)
        val total = BubbleMath.totalTiltDegrees(x, y, z)
        _uiState.update { state ->
            state.copy(
                hasReading = true,
                pitchDegrees = tilt.pitchDegrees,
                rollDegrees = tilt.rollDegrees,
                rawTotalDegrees = total,
            )
        }
        publishFeedbackIfNeeded()
    }

    private fun publishFeedbackIfNeeded() {
        val state = _uiState.value
        val centered = state.centered
        val now = SystemClock.elapsedRealtime()
        if (centered && !wasCentered && state.feedbackEnabled && now - lastFeedback >= FEEDBACK_INTERVAL_MS) {
            lastFeedback = now
            playFeedback()
        }
        wasCentered = centered
    }

    private fun start() {
        if (started) return
        val manager = sensorManager ?: return
        val sensor = levelSensor ?: return
        if (!manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)) return
        started = true
    }

    private fun stop() {
        if (!started) return
        sensorManager?.unregisterListener(listener)
        started = false
        hasFiltered = false
    }

    private fun playFeedback() {
        if (!isSilentMode()) {
            runCatching {
                ensureTone()?.startTone(ToneGenerator.TONE_PROP_BEEP, TONE_DURATION_MS)
            }
        }
        val device = ensureVibrator() ?: return
        runCatching {
            device.vibrate(
                VibrationEffect.createOneShot(
                    VIBRATION_DURATION_MS,
                    VibrationEffect.DEFAULT_AMPLITUDE,
                ),
            )
        }
    }

    private fun ensureTone(): ToneGenerator? {
        if (toneGenerator == null) {
            toneGenerator = runCatching {
                ToneGenerator(AudioManager.STREAM_MUSIC, TONE_VOLUME)
            }.getOrNull()
        }
        return toneGenerator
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

    private fun isSilentMode(): Boolean {
        val audio = context.getSystemService(AudioManager::class.java) ?: return false
        return audio.ringerMode != AudioManager.RINGER_MODE_NORMAL
    }

    private fun releaseFeedback() {
        toneGenerator?.release()
        toneGenerator = null
        vibrator?.cancel()
        vibrator = null
    }

    override fun onCleared() {
        stop()
        releaseFeedback()
        super.onCleared()
    }

    private companion object {
        const val EMIT_INTERVAL_MS = 50L
        const val FEEDBACK_INTERVAL_MS = 1_000L
        const val TONE_VOLUME = 80
        const val TONE_DURATION_MS = 120
        const val VIBRATION_DURATION_MS = 60L
    }
}
