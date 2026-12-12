package com.alexandersv010.asvtools.feature.health.mind

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.repository.MindRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Modo del cálculo: desde la hora de despertar o desde la de acostarse. */
enum class SleepMode { WAKE, BED }

data class SleepUiState(
    val mode: SleepMode = SleepMode.WAKE,
    val wakeMinute: Int = 7 * 60,
    val bedMinute: Int = 23 * 60,
    val times: List<Int> = MindMath.bedtimes(7 * 60),
    val reminder: Boolean = false,
    val bedtimeReminder: Int = 23 * 60,
    val habits: Int = 0,
    val checks: List<SleepCheck> = emptyList(),
)

@HiltViewModel
class SleepViewModel @Inject constructor(
    private val repository: MindRepository,
    private val preferences: MindPreferences,
) : ViewModel() {

    private val mode = MutableStateFlow(SleepMode.WAKE)
    private val wakeMinute = MutableStateFlow(7 * 60)
    private val bedMinute = MutableStateFlow(23 * 60)
    private val habits = MutableStateFlow(0)
    private val today = LocalDate.now().toEpochDay()

    init {
        viewModelScope.launch {
            habits.value = repository.sleepCheck(today)?.habitos ?: 0
        }
    }

    val uiState = combine(
        repository.observeSleepChecks(),
        preferences.sleepReminder,
        preferences.bedtimeMinute,
        combine(mode, wakeMinute, bedMinute, habits) { modeValue, wake, bed, mask ->
            SleepUiState(
                mode = modeValue,
                wakeMinute = wake,
                bedMinute = bed,
                habits = mask,
            )
        },
    ) { checks, reminder, bedtime, base ->
        base.copy(
            times = when (base.mode) {
                SleepMode.WAKE -> MindMath.bedtimes(base.wakeMinute)
                SleepMode.BED -> MindMath.wakeTimes(base.bedMinute)
            },
            reminder = reminder,
            bedtimeReminder = bedtime,
            checks = checks,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = SleepUiState(),
    )

    fun setMode(value: SleepMode) {
        mode.value = value
    }

    fun shiftTime(minutes: Int) {
        when (mode.value) {
            SleepMode.WAKE -> wakeMinute.value = ((wakeMinute.value + minutes) % 1_440 + 1_440) % 1_440
            SleepMode.BED -> bedMinute.value = ((bedMinute.value + minutes) % 1_440 + 1_440) % 1_440
        }
    }

    fun toggleHabit(index: Int) {
        habits.value = MindMath.toggleHabit(habits.value, index)
        val mask = habits.value
        viewModelScope.launch { repository.saveSleepCheck(today, mask) }
    }

    fun setReminder(enabled: Boolean) {
        viewModelScope.launch { preferences.setSleepReminder(enabled) }
    }

    fun shiftBedtime(minutes: Int) {
        val value = ((uiState.value.bedtimeReminder + minutes) % 1_440 + 1_440) % 1_440
        viewModelScope.launch { preferences.setBedtime(value) }
    }
}
