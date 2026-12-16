package com.alexandersv010.asvtools.feature.health.food

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R

/** Recetario con buscador, favoritas y macros por ración. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipesScreen(
    onBack: () -> Unit,
    onAddRecipe: () -> Unit,
    onEditRecipe: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RecipesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var rationRecipe by remember { mutableStateOf<Recipe?>(null) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.food_recipes_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddRecipe) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(id = R.string.food_recipes_new),
                )
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "search") {
                OutlinedTextField(
                    value = uiState.query,
                    onValueChange = viewModel::setQuery,
                    label = { Text(text = stringResource(id = R.string.food_recipes_search)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item(key = "filter") {
                AssistChip(
                    onClick = viewModel::toggleFavoritesOnly,
                    label = { Text(text = stringResource(id = R.string.food_recipes_favorites)) },
                    leadingIcon = if (uiState.favoritesOnly) {
                        { Text(text = "✓") }
                    } else {
                        null
                    },
                )
            }
            if (uiState.recipes.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = stringResource(id = R.string.food_recipes_empty),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            items(items = uiState.recipes, key = { recipe -> recipe.id }) { recipe ->
                val totals = NutritionMath.recipeTotals(recipe.items)
                val serving = NutritionMath.perServing(totals, recipe.raciones)
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            Text(
                                text = recipe.nombre,
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(onClick = { viewModel.toggleFavorite(recipe) }) {
                                Icon(
                                    imageVector = if (recipe.favorita) {
                                        Icons.Outlined.Star
                                    } else {
                                        Icons.Outlined.StarBorder
                                    },
                                    contentDescription = stringResource(
                                        id = R.string.food_recipes_favorites,
                                    ),
                                )
                            }
                            IconButton(onClick = { viewModel.delete(recipe) }) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = stringResource(id = R.string.action_delete),
                                )
                            }
                        }
                        Text(
                            text = stringResource(
                                id = R.string.food_recipes_per_serving,
                                serving.calorias,
                                NutritionMath.formatGrams(serving.proteinas),
                                NutritionMath.formatGrams(serving.grasas),
                                NutritionMath.formatGrams(serving.carbohidratos),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = stringResource(
                                id = R.string.food_recipes_servings,
                                recipe.raciones,
                                recipe.items.size,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { rationRecipe = recipe },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(text = stringResource(id = R.string.food_recipes_add_diary))
                            }
                            OutlinedButton(
                                onClick = { onEditRecipe(recipe.id) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(text = stringResource(id = R.string.food_recipes_edit))
                            }
                        }
                    }
                }
            }
        }
    }

    rationRecipe?.let { recipe ->
        var slot by remember { mutableStateOf(MealSlot.LUNCH) }
        AlertDialog(
            onDismissRequest = { rationRecipe = null },
            title = { Text(text = stringResource(id = R.string.food_recipes_add_diary)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MealSlot.entries.forEach { option ->
                        AssistChip(
                            onClick = { slot = option },
                            label = { Text(text = mealLabel(option)) },
                            leadingIcon = if (slot == option) {
                                { Text(text = "✓") }
                            } else {
                                null
                            },
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.addRation(recipe, slot)
                        rationRecipe = null
                    },
                ) {
                    Text(text = stringResource(id = R.string.action_add))
                }
            },
            dismissButton = {
                TextButton(onClick = { rationRecipe = null }) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            },
        )
    }
}
