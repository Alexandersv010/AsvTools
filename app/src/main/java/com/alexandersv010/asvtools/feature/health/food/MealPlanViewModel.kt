package com.alexandersv010.asvtools.feature.health.food

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.repository.NutritionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MealPlanUiState(
    val plan: List<PlannedMeal> = emptyList(),
    val shopping: List<ShoppingItem> = emptyList(),
    val days: List<LocalDate> = emptyList(),
    val savedMeals: List<String> = emptyList(),
    val planTotals: Map<Long, Int> = emptyMap(),
)

@HiltViewModel
class MealPlanViewModel @Inject constructor(
    private val repository: NutritionRepository,
) : ViewModel() {

    private val savedMeals = MutableStateFlow<List<String>>(emptyList())

    init {
        viewModelScope.launch { savedMeals.value = repository.savedMeals() }
    }

    val uiState = combine(
        repository.observePlan(),
        repository.observeShopping(),
        savedMeals,
    ) { plan, shopping, meals ->
        val days = (0 until 7).map { offset -> LocalDate.now().plusDays(offset.toLong()) }
        MealPlanUiState(
            plan = plan,
            shopping = shopping,
            days = days,
            savedMeals = meals.take(12),
            planTotals = plan.groupBy { meal -> meal.fecha }
                .mapValues { (_, dayMeals) -> dayMeals.sumOf { meal -> meal.calorias } },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MealPlanUiState(),
    )

    fun add(fecha: Long, slot: MealSlot, nombre: String, calorias: Int) {
        if (nombre.isBlank()) return
        viewModelScope.launch {
            repository.addPlan(fecha, slot, nombre, calorias)
            if (!savedMeals.value.contains(nombre)) {
                savedMeals.value = savedMeals.value + nombre
            }
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch { repository.deletePlan(id) }
    }

    fun generateShopping() {
        val names = NutritionMath.shoppingNames(uiState.value.plan)
        if (names.isEmpty()) return
        viewModelScope.launch { repository.addShopping(names) }
    }

    fun addShoppingItem(nombre: String) {
        if (nombre.isBlank()) return
        viewModelScope.launch { repository.addShopping(listOf(nombre)) }
    }

    fun toggleShopping(id: Long, marked: Boolean) {
        viewModelScope.launch { repository.setShoppingMarked(id, marked) }
    }

    fun deleteShopping(id: Long) {
        viewModelScope.launch { repository.deleteShopping(id) }
    }

    fun clearMarked() {
        viewModelScope.launch { repository.clearMarkedShopping() }
    }
}
