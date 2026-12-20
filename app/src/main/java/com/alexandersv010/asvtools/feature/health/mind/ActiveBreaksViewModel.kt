package com.alexandersv010.asvtools.feature.health.mind

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.repository.MindRepository
import com.alexandersv010.asvtools.feature.health.HealthSound
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ActiveBreaksUiState(
    val countToday: Int = 0,
    val enabled: Boolean = false,
    val interval: Int = 60,
    val windowStart: Int = 8,
    val windowEnd: Int = 22,
    val minutes: Int = 2,
    val remaining: Int = 0,
    val running: Boolean = false,
    val step: Int = 0,
    val finished: Boolean = false,
)

@HiltViewModel
class ActiveBreaksViewModel @Inject constructor(
    private val repository: MindRepository,
    private val preferences: MindPreferences,
    private val sound: HealthSound,
) : ViewModel() {

    private val today = LocalDate.now().toEpochDay()
    private val timer = MutableStateFlow(ActiveBreaksUiState())
    private var ticker: Job? = null

    val uiState = combine(
        repository.observeBreaks(),
        preferences.breaksEnabled,
        preferences.breakInterval,
        preferences.breakWindow,
        timer,
    ) { breaks, enabled, interval, window, current ->
        current.copy(
            countToday = breaks.count { entry -> entry.fecha == today },
            enabled = enabled,
            interval = interval,
            windowStart = window.first,
            windowEnd = window.second,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ActiveBreaksUiState(),
    )

    fun setEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setBreaksEnabled(enabled) }
    }

    fun setInterval(minutes: Int) {
        viewModelScope.launch { preferences.setBreakInterval(minutes) }
    }

    fun setWindow(start: Int, end: Int) {
        viewModelScope.launch { preferences.setBreakWindow(start, end) }
    }

    fun setMinutes(minutes: Int) {
        if (timer.value.running) return
        timer.value = timer.value.copy(
            minutes = minutes.coerceIn(
                MindRules.MIN_BREAK_MINUTES,
                MindRules.MAX_BREAK_MINUTES,
            ),
            finished = false,
        )
    }

    fun start() {
        if (timer.value.running) return
        val minutes = timer.value.minutes
        sound.beep(660.0, 120)
        timer.value = timer.value.copy(
            running = true,
            finished = false,
            remaining = minutes * 60,
            step = 0,
        )
        ticker?.cancel()
        ticker = viewModelScope.launch {
            var remaining = minutes * 60
            val total = remaining.coerceAtLeast(1)
            while (remaining > 0) {
                val step = ((total - remaining) * activeBreakSteps.size / total)
                timer.value = timer.value.copy(remaining = remaining, step = step)
                delay(1_000)
                remaining -= 1
            }
            sound.doubleBeep()
            repository.addBreak(today)
            timer.updateFinished(minutes)
        }
    }

    fun stop() {
        ticker?.cancel()
        ticker = null
        timer.value = timer.value.copy(running = false, remaining = 0, step = 0)
    }

    private fun MutableStateFlow<ActiveBreaksUiState>.updateFinished(minutes: Int) {
        value = value.copy(running = false, finished = true, remaining = 0, minutes = minutes)
    }

    override fun onCleared() {
        ticker?.cancel()
        super.onCleared()
    }
}
