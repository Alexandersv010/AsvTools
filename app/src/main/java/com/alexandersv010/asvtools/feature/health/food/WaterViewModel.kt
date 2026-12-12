package com.alexandersv010.asvtools.feature.health.food

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.repository.NutritionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class WaterUiState(
    val fecha: Long = LocalDate.now().toEpochDay(),
    val vasos: Int = 0,
    val goal: Int = 8,
    val mlPorVaso: Int = 250,
    val week: List<Int> = List(7) { 0 },
    val reminders: Boolean = false,
    val interval: Int = 2,
)

@HiltViewModel
class WaterViewModel @Inject constructor(
    private val repository: NutritionRepository,
    private val preferences: NutritionPreferences,
) : ViewModel() {

    private val today = LocalDate.now().toEpochDay()

    val uiState = combine(
        repository.observeWater(),
        preferences.waterGoalVasos,
        preferences.waterReminders,
        preferences.waterReminderInterval,
    ) { water, goal, reminders, interval ->
        val todayRow = water.firstOrNull { row -> row.fecha == today }
        val week = (6 downTo 0).map { offset ->
            val date = LocalDate.now().minusDays(offset.toLong()).toEpochDay()
            water.firstOrNull { row -> row.fecha == date }?.vasos ?: 0
        }
        WaterUiState(
            fecha = today,
            vasos = todayRow?.vasos ?: 0,
            goal = goal,
            mlPorVaso = if ((todayRow?.vasos ?: 0) > 0 && todayRow != null) {
                (todayRow.ml / todayRow.vasos).coerceAtLeast(1)
            } else {
                250
            },
            week = week,
            reminders = reminders,
            interval = interval,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = WaterUiState(),
    )

    fun addCup() {
        val state = uiState.value
        val vasos = state.vasos + 1
        viewModelScope.launch {
            repository.setWater(today, vasos, vasos * state.mlPorVaso)
        }
    }

    fun removeCup() {
        val state = uiState.value
        val vasos = (state.vasos - 1).coerceAtLeast(0)
        viewModelScope.launch {
            repository.setWater(today, vasos, vasos * state.mlPorVaso)
        }
    }

    fun setGoal(vasos: Int) {
        viewModelScope.launch { preferences.saveWaterGoal(vasos) }
    }

    fun setReminders(enabled: Boolean) {
        viewModelScope.launch { preferences.setWaterReminders(enabled) }
    }

    fun setInterval(hours: Int) {
        viewModelScope.launch { preferences.saveWaterReminderInterval(hours) }
    }
}
