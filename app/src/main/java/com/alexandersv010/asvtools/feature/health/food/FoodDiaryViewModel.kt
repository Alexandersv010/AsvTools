package com.alexandersv010.asvtools.feature.health.food

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.repository.NutritionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Un día de la semana en la gráfica. */
data class DayTotal(val label: String, val kcal: Int, val isToday: Boolean)

data class FoodDiaryUiState(
    val today: Long = LocalDate.now().toEpochDay(),
    val entries: List<FoodEntry> = emptyList(),
    val totals: NutritionTotals = NutritionTotals(),
    val target: Int = 2_200,
    val week: List<DayTotal> = emptyList(),
)

@HiltViewModel
class FoodDiaryViewModel @Inject constructor(
    private val repository: NutritionRepository,
    preferences: NutritionPreferences,
) : ViewModel() {

    private val today = MutableStateFlow(LocalDate.now().toEpochDay())

    val uiState = combine(
        repository.observeEntries(),
        preferences.profile,
        today,
    ) { entries, profile, day ->
        val todayEntries = entries.filter { entry -> entry.fecha == day }.reversed()
        val byDay = NutritionMath.totalsByDay(entries)
        val week = (6 downTo 0).map { offset ->
            val date = LocalDate.now().minusDays(offset.toLong())
            DayTotal(
                label = date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault())
                    .uppercase(Locale.getDefault()),
                kcal = byDay[date.toEpochDay()]?.calorias ?: 0,
                isToday = offset == 0,
            )
        }
        FoodDiaryUiState(
            today = day,
            entries = todayEntries,
            totals = NutritionMath.totals(todayEntries),
            target = profile.objetivoCalorias,
            week = week,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FoodDiaryUiState(),
    )

    fun add(
        slot: MealSlot,
        nombre: String,
        cantidad: String,
        calorias: Int,
        proteinas: Double,
        grasas: Double,
        carbohidratos: Double,
    ) {
        if (nombre.isBlank()) return
        viewModelScope.launch {
            repository.addEntry(
                FoodEntry(
                    fecha = today.value,
                    comida = slot,
                    nombre = nombre,
                    cantidad = cantidad.ifBlank { "1 ración" },
                    calorias = calorias,
                    proteinas = proteinas,
                    grasas = grasas,
                    carbohidratos = carbohidratos,
                ),
            )
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch { repository.deleteEntry(id) }
    }
}
