package com.alexandersv010.asvtools.feature.health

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

/** Estado de los estiramientos guiados. */
data class StretchingUiState(
    val routine: StretchRoutine = StretchingCatalog.routines.first(),
    val index: Int = 0,
    val remainingSeconds: Int = StretchingCatalog.routines.first().steps.first().seconds,
    val running: Boolean = false,
    val finished: Boolean = false,
)

/**
 * Estiramientos guiados con cuenta atrás.
 *
 * Cada estiramiento dura 30 segundos. Al empezar uno suena un pitido y la voz
 * dice su nombre; al acabar la rutina, la voz dice «fin». Se puede pausar,
 * saltar o reiniciar sin perder la rutina elegida.
 */
@HiltViewModel
class StretchingViewModel @Inject constructor(
    private val sound: HealthSound,
    private val voice: HealthVoice,
) : ViewModel() {

    private val _uiState = MutableStateFlow(StretchingUiState())
    val uiState: StateFlow<StretchingUiState> = _uiState.asStateFlow()

    private var ticker: Job? = null

    fun selectRoutine(routine: StretchRoutine) {
        stopTicker()
        voice.stop()
        _uiState.value = StretchingUiState(routine = routine)
    }

    fun start() {
        val state = _uiState.value
        if (state.finished) {
            restart()
            return
        }
        if (state.running) return
        _uiState.update { current -> current.copy(running = true) }
        announce(state.routine.steps[state.index])
        ticker = viewModelScope.launch {
            while (true) {
                delay(1_000)
                val current = _uiState.value
                if (!current.running) break
                val remaining = current.remainingSeconds - 1
                if (remaining <= 0) {
                    if (!advance()) break
                } else {
                    _uiState.update { value -> value.copy(remainingSeconds = remaining) }
                }
            }
        }
    }

    fun pause() {
        stopTicker()
        _uiState.update { state -> state.copy(running = false) }
        voice.stop()
    }

    fun skip() {
        stopTicker()
        _uiState.update { state ->
            val next = state.index + 1
            if (next >= state.routine.steps.size) {
                state.copy(running = false, finished = true, remainingSeconds = 0)
            } else {
                state.copy(
                    index = next,
                    remainingSeconds = state.routine.steps[next].seconds,
                    running = false,
                )
            }
        }
    }

    fun restart() {
        stopTicker()
        val routine = _uiState.value.routine
        _uiState.value = StretchingUiState(routine = routine)
    }

    /** Pasa al siguiente estiramiento; false si la rutina ha terminado. */
    private fun advance(): Boolean {
        val state = _uiState.value
        val next = state.index + 1
        if (next >= state.routine.steps.size) {
            stopTicker()
            _uiState.update { current ->
                current.copy(running = false, finished = true, remainingSeconds = 0)
            }
            voice.speak("fin")
            sound.doubleBeep()
            return false
        }

        _uiState.update { current ->
            current.copy(index = next, remainingSeconds = current.routine.steps[next].seconds)
        }
        announce(state.routine.steps[next])
        return true
    }

    private fun announce(step: StretchStep) {
        sound.beep(880.0, 120)
        voice.speak(step.name)
    }

    private fun stopTicker() {
        ticker?.cancel()
        ticker = null
    }

    override fun onCleared() {
        stopTicker()
        voice.stop()
        super.onCleared()
    }
}
