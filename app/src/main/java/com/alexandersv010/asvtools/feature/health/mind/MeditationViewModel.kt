package com.alexandersv010.asvtools.feature.health.mind

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.repository.MindRepository
import com.alexandersv010.asvtools.feature.health.HealthSound
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MeditationUiState(
    val minutes: Int = 10,
    val remaining: Int = 0,
    val running: Boolean = false,
    val finished: Boolean = false,
    val sessions: List<MeditationSession> = emptyList(),
    val streak: Int = 0,
    val days: Set<Long> = emptySet(),
)

@HiltViewModel
class MeditationViewModel @Inject constructor(
    private val repository: MindRepository,
    private val sound: HealthSound,
) : ViewModel() {

    private val timer = MutableStateFlow(
        MeditationUiState(minutes = 10, remaining = 10 * 60),
    )
    private var ticker: Job? = null

    val uiState: StateFlow<MeditationUiState> = combine(
        repository.observeMeditation(),
        timer,
    ) { sessions, current ->
        current.copy(
            sessions = sessions,
            streak = MindMath.meditationStreak(sessions),
            days = MindMath.meditationDays(sessions),
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MeditationUiState(minutes = 10, remaining = 600),
    )

    fun setMinutes(minutes: Int) {
        if (timer.value.running) return
        val safeMinutes = minutes.coerceIn(
            MindRules.MIN_MEDITATION_MINUTES,
            MindRules.MAX_MEDITATION_MINUTES,
        )
        timer.update { state ->
            state.copy(minutes = safeMinutes, remaining = safeMinutes * 60, finished = false)
        }
    }

    fun start() {
        if (timer.value.running) return
        val minutes = timer.value.minutes
        sound.beep(660.0, 160)
        timer.update { state ->
            state.copy(running = true, finished = false, remaining = minutes * 60)
        }
        val startedAt = System.currentTimeMillis()
        ticker?.cancel()
        ticker = viewModelScope.launch {
            var remaining = minutes * 60
            while (remaining > 0) {
                delay(1_000)
                remaining -= 1
                timer.update { state -> state.copy(remaining = remaining) }
            }
            sound.doubleBeep()
            repository.addMeditation(
                MeditationSession(
                    id = 0,
                    inicio = startedAt,
                    duracionMin = minutes,
                    completada = true,
                ),
            )
            timer.update { state -> state.copy(running = false, finished = true) }
        }
    }

    fun stop() {
        if (!timer.value.running) return
        ticker?.cancel()
        ticker = null
        timer.update { state ->
            state.copy(running = false, remaining = state.minutes * 60, finished = false)
        }
    }

    override fun onCleared() {
        ticker?.cancel()
        super.onCleared()
    }
}
