package com.alexandersv010.asvtools.feature.health.food

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.repository.NutritionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class RecipesUiState(
    val recipes: List<Recipe> = emptyList(),
    val query: String = "",
    val favoritesOnly: Boolean = false,
)

@HiltViewModel
class RecipesViewModel @Inject constructor(
    private val repository: NutritionRepository,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val favoritesOnly = MutableStateFlow(false)

    val uiState = combine(
        repository.observeRecipes(),
        query,
        favoritesOnly,
    ) { recipes, text, onlyFavorites ->
        val filtered = recipes
            .filter { recipe -> !onlyFavorites || recipe.favorita }
            .filter { recipe ->
                text.isBlank() ||
                    recipe.nombre.contains(text, ignoreCase = true) ||
                    recipe.items.any { item -> item.nombre.contains(text, ignoreCase = true) }
            }
        RecipesUiState(recipes = filtered, query = text, favoritesOnly = onlyFavorites)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = RecipesUiState(),
    )

    fun setQuery(text: String) {
        query.value = text
    }

    fun toggleFavoritesOnly() {
        favoritesOnly.value = !favoritesOnly.value
    }

    fun toggleFavorite(recipe: Recipe) {
        viewModelScope.launch { repository.setRecipeFavorite(recipe.id, !recipe.favorita) }
    }

    fun delete(recipe: Recipe) {
        viewModelScope.launch { repository.deleteRecipe(recipe.id) }
    }

    /** Añade una ración de la receta al diario de hoy. */
    fun addRation(recipe: Recipe, slot: MealSlot) {
        val totals = NutritionMath.recipeTotals(recipe.items)
        val serving = NutritionMath.perServing(totals, recipe.raciones)
        viewModelScope.launch {
            repository.addEntry(
                FoodEntry(
                    fecha = LocalDate.now().toEpochDay(),
                    comida = slot,
                    nombre = recipe.nombre,
                    cantidad = "1 ración",
                    calorias = serving.calorias,
                    proteinas = serving.proteinas,
                    grasas = serving.grasas,
                    carbohidratos = serving.carbohidratos,
                ),
            )
        }
    }
}
