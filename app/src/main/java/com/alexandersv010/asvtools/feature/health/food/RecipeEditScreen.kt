package com.alexandersv010.asvtools.feature.health.food

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.ui.components.Notice

/** Alta y edición de una receta con macros por ración. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipeEditScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RecipeEditViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var addingItem by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.saved) {
        if (uiState.saved) onBack()
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (uiState.recipeId > 0) {
                            stringResource(id = R.string.food_recipes_edit)
                        } else {
                            stringResource(id = R.string.food_recipes_new)
                        },
                    )
                },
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
    ) { innerPadding ->
        val totals = NutritionMath.recipeTotals(uiState.items)
        val serving = NutritionMath.perServing(totals, uiState.raciones)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "fields") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = uiState.nombre,
                        onValueChange = viewModel::setName,
                        label = { Text(text = stringResource(id = R.string.food_field_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = uiState.raciones.toString(),
                        onValueChange = { text ->
                            text.toIntOrNull()?.let(viewModel::setServings)
                        },
                        label = { Text(text = stringResource(id = R.string.food_recipes_servings_field)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = uiState.pasos,
                        onValueChange = viewModel::setSteps,
                        label = { Text(text = stringResource(id = R.string.food_recipes_steps)) },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            item(key = "summary") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(
                                id = R.string.food_recipes_total,
                                totals.calorias,
                                NutritionMath.formatGrams(totals.proteinas),
                                NutritionMath.formatGrams(totals.grasas),
                                NutritionMath.formatGrams(totals.carbohidratos),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = stringResource(
                                id = R.string.food_recipes_per_serving,
                                serving.calorias,
                                NutritionMath.formatGrams(serving.proteinas),
                                NutritionMath.formatGrams(serving.grasas),
                                NutritionMath.formatGrams(serving.carbohidratos),
                            ),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }
            item(key = "items-title") {
                Text(
                    text = stringResource(id = R.string.food_recipes_ingredients),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            itemsIndexed(items = uiState.items) { index, item ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${item.nombre} · ${item.cantidad}",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = "${item.calorias} kcal · "
                                .plus("P ${NutritionMath.formatGrams(item.proteinas)} ")
                                .plus("G ${NutritionMath.formatGrams(item.grasas)} ")
                                .plus("C ${NutritionMath.formatGrams(item.carbohidratos)}"),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { viewModel.removeItem(index) }) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(id = R.string.action_delete),
                        )
                    }
                }
            }
            item(key = "add-item") {
                OutlinedButton(
                    onClick = { addingItem = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.food_recipes_add_ingredient))
                }
            }
            item(key = "save") {
                Button(
                    onClick = viewModel::save,
                    enabled = uiState.nombre.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.action_save))
                }
            }
            item(key = "notice") {
                Notice(text = stringResource(id = R.string.food_recipes_notice))
            }
        }
    }

    if (addingItem) {
        AddIngredientDialog(
            onDismiss = { addingItem = false },
            onConfirm = { item ->
                viewModel.addItem(item)
                addingItem = false
            },
        )
    }
}

@Composable
private fun AddIngredientDialog(
    onDismiss: () -> Unit,
    onConfirm: (RecipeIngredient) -> Unit,
) {
    var nombre by remember { mutableStateOf("") }
    var cantidad by remember { mutableStateOf("") }
    var kcal by remember { mutableStateOf("") }
    var prot by remember { mutableStateOf("") }
    var gras by remember { mutableStateOf("") }
    var carbs by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(id = R.string.food_recipes_add_ingredient)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = nombre,
                    onValueChange = { nombre = it },
                    label = { Text(text = stringResource(id = R.string.food_field_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = cantidad,
                    onValueChange = { cantidad = it },
                    label = { Text(text = stringResource(id = R.string.food_field_quantity)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = kcal,
                    onValueChange = { text -> kcal = text.filter(Char::isDigit) },
                    label = { Text(text = stringResource(id = R.string.food_field_kcal)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MacroField(prot, { prot = it }, stringResource(id = R.string.food_field_protein))
                    MacroField(gras, { gras = it }, stringResource(id = R.string.food_field_fat))
                    MacroField(carbs, { carbs = it }, stringResource(id = R.string.food_field_carbs))
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(
                        RecipeIngredient(
                            nombre = nombre,
                            cantidad = cantidad,
                            calorias = kcal.toIntOrNull() ?: 0,
                            proteinas = prot.replace(',', '.').toDoubleOrNull() ?: 0.0,
                            grasas = gras.replace(',', '.').toDoubleOrNull() ?: 0.0,
                            carbohidratos = carbs.replace(',', '.').toDoubleOrNull() ?: 0.0,
                        ),
                    )
                },
                enabled = nombre.isNotBlank(),
            ) {
                Text(text = stringResource(id = R.string.action_add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.action_cancel))
            }
        },
    )
}
