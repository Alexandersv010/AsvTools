package com.alexandersv010.asvtools.feature.health

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado del temporizador de intervalos. */
data class IntervalUiState(
    val profile: IntervalProfile = IntervalMath.HIIT,
    val custom: IntervalProfile = IntervalPreferencesDefaults.custom,
    val isCustom: Boolean = false,
    val running: Boolean = false,
    val finished: Boolean = false,
    val phase: IntervalPhase = IntervalPhase.WORK,
    val stepNumber: Int = 0,
    val totalSteps: Int = 0,
    val round: Int = 0,
    val totalRounds: Int = 0,
    val remainingSeconds: Int = 0,
    val isLastRound: Boolean = false,
)

/** Valores por defecto del perfil personalizado, sin abrir DataStore. */
object IntervalPreferencesDefaults {
    val custom: IntervalProfile = IntervalPrefs.DEFAULT_CUSTOM
}

/**
 * Temporizador de intervalos con voz, pitido y vibración.
 *
 * La secuencia sale de [IntervalMath], así la pantalla solo pinta el paso
 * actual. Al cambiar de fase suena un pitido, vibra y la voz dice «trabajo»,
 * «descanso» o «última serie». El perfil elegido se guarda en DataStore.
 */
@HiltViewModel
class IntervalTimerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val preferences: HealthPreferences,
    private val sound: HealthSound,
    private val voice: HealthVoice,
    private val notifier: HealthNotifier,
) : ViewModel() {

    private val _uiState = MutableStateFlow(IntervalUiState())
    val uiState: StateFlow<IntervalUiState> = _uiState.asStateFlow()

    private var steps: List<IntervalStep> = IntervalMath.steps(IntervalMath.HIIT)
    private var stepIndex = 0
    private var remaining = 0
    private var ticker: Job? = null

    init {
        viewModelScope.launch {
            val prefs = preferences.interval.first()
            val custom = prefs.custom
            val selected = IntervalMath.presets.firstOrNull { preset ->
                preset.id == prefs.lastProfileId
            } ?: if (prefs.lastProfileId == IntervalMath.CUSTOM_ID) {
                custom
            } else {
                IntervalMath.HIIT
            }
            selectProfile(selected, custom)
        }
    }

    /** Cambia de perfil sin mover el guardado si solo se está explorando. */
    fun selectProfile(profile: IntervalProfile, custom: IntervalProfile) {
        stopTicker()
        val isCustom = profile.id == IntervalMath.CUSTOM_ID
        val clean = IntervalMath.sanitize(profile)
        steps = IntervalMath.steps(clean)
        stepIndex = 0
        remaining = steps.first().seconds
        _uiState.value = IntervalUiState(
            profile = clean,
            custom = custom,
            isCustom = isCustom,
            phase = steps.first().phase,
            stepNumber = 1,
            totalSteps = steps.size - 1,
            round = steps.first().round,
            totalRounds = IntervalMath.totalRounds(clean),
            remainingSeconds = remaining,
            isLastRound = steps.first().isLast,
        )
    }

    fun selectPreset(profile: IntervalProfile) {
        val current = _uiState.value
        selectProfile(profile, current.custom)
        viewModelScope.launch { preferences.setLastProfile(profile.id) }
    }

    fun selectCustom() {
        val current = _uiState.value
        selectProfile(current.custom, current.custom)
        viewModelScope.launch { preferences.setLastProfile(IntervalMath.CUSTOM_ID) }
    }

    fun updateCustom(custom: IntervalProfile) {
        val clean = IntervalMath.sanitize(custom)
        val wasCustom = _uiState.value.isCustom
        if (wasCustom) {
            selectProfile(clean, clean)
        } else {
            _uiState.update { state -> state.copy(custom = clean) }
        }
        viewModelScope.launch { preferences.setCustomProfile(clean) }
    }

    fun start() {
        if (_uiState.value.running) return
        if (_uiState.value.finished) restart()
        _uiState.update { state -> state.copy(running = true, finished = false) }
        announce(steps[stepIndex])
        ticker = viewModelScope.launch {
            while (true) {
                delay(1000)
                if (!_uiState.value.running) break
                remaining -= 1
                if (remaining <= 0) {
                    if (!advance()) break
                } else {
                    _uiState.update { state -> state.copy(remainingSeconds = remaining) }
                    updateNotification()
                }
            }
        }
    }

    fun pause() {
        stopTicker()
        _uiState.update { state -> state.copy(running = false) }
        voice.stop()
        notifier.clear()
    }

    fun reset() {
        stopTicker()
        selectProfile(_uiState.value.profile, _uiState.value.custom)
        notifier.clear()
    }

    private fun restart() {
        stepIndex = 0
        remaining = steps.first().seconds
        _uiState.update { state ->
            state.copy(
                phase = steps.first().phase,
                stepNumber = 1,
                round = steps.first().round,
                remainingSeconds = remaining,
                isLastRound = steps.first().isLast,
                finished = false,
            )
        }
    }

    /** Pasa al siguiente paso; false cuando la secuencia ha terminado. */
    private fun advance(): Boolean {
        stepIndex += 1
        val step = steps.getOrNull(stepIndex) ?: return false
        if (step.phase == IntervalPhase.DONE) {
            stopTicker()
            _uiState.update { state ->
                state.copy(running = false, finished = true, remainingSeconds = 0)
            }
            voice.speak("fin")
            sound.doubleBeep()
            notifier.clear()
            return false
        }

        remaining = step.seconds
        _uiState.update { state ->
            state.copy(
                phase = step.phase,
                stepNumber = stepIndex + 1,
                round = step.round,
                remainingSeconds = remaining,
                isLastRound = step.isLast,
            )
        }
        announce(step)
        updateNotification()
        return true
    }

    private fun announce(step: IntervalStep) {
        sound.beep(
            frequencyHz = if (step.phase == IntervalPhase.WORK) 1046.0 else 660.0,
            durationMs = 140,
        )
        voice.speak(IntervalMath.voiceText(step))
        vibrate()
        updateNotification()
    }

    private fun vibrate() {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(VibratorManager::class.java)
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Vibrator::class.java)
            } ?: return
            if (!vibrator.hasVibrator()) return
            vibrator.vibrate(
                VibrationEffect.createOneShot(180, VibrationEffect.DEFAULT_AMPLITUDE),
            )
        }
    }

    private fun updateNotification() {
        val state = _uiState.value
        val phaseText = when (state.phase) {
            IntervalPhase.WORK -> if (state.isLastRound) "Última serie" else "Trabajo"
            IntervalPhase.REST -> "Descanso"
            IntervalPhase.DONE -> "Fin"
        }
        notifier.update(
            title = "Serie ${state.round} de ${state.totalRounds}",
            text = "$phaseText · ${IntervalMath.formatClock(state.remainingSeconds)}",
        )
    }

    private fun stopTicker() {
        ticker?.cancel()
        ticker = null
    }

    override fun onCleared() {
        stopTicker()
        voice.stop()
        notifier.clear()
        super.onCleared()
    }
}
