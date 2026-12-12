package com.alexandersv010.asvtools.feature.health.food

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.repository.NutritionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class RecipeEditUiState(
    val recipeId: Long = -1L,
    val nombre: String = "",
    val pasos: String = "",
    val raciones: Int = 2,
    val items: List<RecipeIngredient> = emptyList(),
    val loaded: Boolean = false,
    val saved: Boolean = false,
)

@HiltViewModel
class RecipeEditViewModel @Inject constructor(
    private val repository: NutritionRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val recipeId: Long = savedStateHandle.get<Long>("recipeId") ?: -1L

    private val _uiState = MutableStateFlow(
        RecipeEditUiState(recipeId = recipeId, loaded = recipeId <= 0),
    )
    val uiState: StateFlow<RecipeEditUiState> = _uiState.asStateFlow()

    init {
        if (recipeId > 0) {
            viewModelScope.launch {
                val recipe = repository.recipe(recipeId)
                if (recipe != null) {
                    _uiState.update { state ->
                        state.copy(
                            nombre = recipe.nombre,
                            pasos = recipe.pasos,
                            raciones = recipe.raciones,
                            items = recipe.items,
                            loaded = true,
                        )
                    }
                } else {
                    _uiState.update { state -> state.copy(loaded = true) }
                }
            }
        }
    }

    fun setName(value: String) {
        _uiState.update { state -> state.copy(nombre = value, saved = false) }
    }

    fun setSteps(value: String) {
        _uiState.update { state -> state.copy(pasos = value, saved = false) }
    }

    fun setServings(value: Int) {
        _uiState.update { state -> state.copy(raciones = value.coerceIn(1, 20), saved = false) }
    }

    fun addItem(item: RecipeIngredient) {
        if (item.nombre.isBlank()) return
        _uiState.update { state -> state.copy(items = state.items + item, saved = false) }
    }

    fun removeItem(index: Int) {
        _uiState.update { state ->
            if (index !in state.items.indices) state
            else state.copy(items = state.items.filterIndexed { i, _ -> i != index }, saved = false)
        }
    }

    fun save() {
        val state = _uiState.value
        if (state.nombre.isBlank()) return
        viewModelScope.launch {
            repository.saveRecipe(
                Recipe(
                    id = state.recipeId,
                    nombre = state.nombre,
                    pasos = state.pasos,
                    favorita = false,
                    raciones = state.raciones,
                    items = state.items,
                ),
            )
            _uiState.update { current -> current.copy(saved = true) }
        }
    }

    fun totals(): NutritionTotals = NutritionMath.recipeTotals(_uiState.value.items)
}
