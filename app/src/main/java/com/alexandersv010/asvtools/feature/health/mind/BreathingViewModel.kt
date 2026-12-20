package com.alexandersv010.asvtools.feature.health.mind

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BreathingUiState(
    val pattern: BreathPattern = BreathingMath.fourSevenEight,
    val minutes: Int = 3,
    val customInhale: Int = 4,
    val customHold: Int = 4,
    val customExhale: Int = 6,
    val running: Boolean = false,
    val elapsed: Int = 0,
    val position: BreathPosition? = null,
    val breaths: Int = 0,
    val finished: Boolean = false,
    val sound: Boolean = true,
    val eyesClosed: Boolean = false,
)

@HiltViewModel
class BreathingViewModel @Inject constructor(
    private val sound: com.alexandersv010.asvtools.feature.health.HealthSound,
    private val voice: com.alexandersv010.asvtools.feature.health.HealthVoice,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BreathingUiState())
    val uiState: StateFlow<BreathingUiState> = _uiState.asStateFlow()

    private var ticker: Job? = null
    private var lastPhase: BreathPhase? = null

    fun selectPattern(pattern: BreathPattern) {
        stop()
        _uiState.update { state ->
            state.copy(pattern = pattern, elapsed = 0, position = null, breaths = 0, finished = false)
        }
    }

    fun setMinutes(minutes: Int) {
        stop()
        val safeMinutes = minutes.coerceIn(
            MindRules.MIN_BREATHING_MINUTES,
            MindRules.MAX_BREATHING_MINUTES,
        )
        _uiState.update { state ->
            state.copy(minutes = safeMinutes, elapsed = 0, breaths = 0, finished = false)
        }
    }

    fun setCustom(inhale: Int, hold: Int, exhale: Int) {
        _uiState.update { state ->
            val pattern = BreathingMath.custom(inhale, hold, exhale)
            state.copy(
                customInhale = inhale,
                customHold = hold,
                customExhale = exhale,
                pattern = if (state.pattern.id == "custom") pattern else state.pattern,
            )
        }
    }

    fun toggleSound() {
        _uiState.update { state -> state.copy(sound = !state.sound) }
    }

    fun toggleEyesClosed() {
        _uiState.update { state -> state.copy(eyesClosed = !state.eyesClosed) }
    }

    fun start() {
        if (_uiState.value.running) return
        val state = _uiState.value
        lastPhase = null
        if (state.sound) sound.beep(660.0, 160)
        _uiState.update { current ->
            current.copy(running = true, finished = false, elapsed = 0, breaths = 0)
        }
        ticker?.cancel()
        ticker = viewModelScope.launch {
            var elapsed = 0
            val total = _uiState.value.minutes * 60
            while (elapsed <= total) {
                val pattern = _uiState.value.pattern
                val position = BreathingMath.positionAt(pattern, elapsed)
                val breaths = BreathingMath.cyclesIn(pattern, 0) +
                    (elapsed / pattern.cycleSeconds.coerceAtLeast(1))
                _uiState.update { current ->
                    current.copy(elapsed = elapsed, position = position, breaths = breaths)
                }
                if (position != null && position.fase != lastPhase) {
                    lastPhase = position.fase
                    val state = _uiState.value
                    if (state.sound) {
                        when (position.fase) {
                            BreathPhase.INHALE -> sound.beep(880.0, 80)
                            BreathPhase.EXHALE -> sound.beep(440.0, 80)
                            else -> sound.beep(660.0, 60)
                        }
                    }
                    if (state.eyesClosed) {
                        voice.speak(BreathingMath.phaseLabel(position.fase))
                    }
                }
                if (elapsed >= total) break
                delay(1_000)
                elapsed += 1
            }
            if (_uiState.value.sound) sound.doubleBeep()
            _uiState.update { current ->
                current.copy(
                    running = false,
                    finished = true,
                    position = null,
                    breaths = BreathingMath.breathsIn(current.pattern, current.minutes),
                )
            }
        }
    }

    fun stop() {
        ticker?.cancel()
        ticker = null
        voice.stop()
        _uiState.update { state -> state.copy(running = false, position = null) }
    }

    fun reset() {
        stop()
        _uiState.update { state ->
            state.copy(elapsed = 0, breaths = 0, finished = false, position = null)
        }
    }

    override fun onCleared() {
        ticker?.cancel()
        super.onCleared()
    }
}
