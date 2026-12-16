package com.alexandersv010.asvtools.feature.health.food

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.ui.components.Notice

/** Diario de comidas con totales del día, objetivo y semana. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodDiaryScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FoodDiaryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showAdd by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.food_diary_title)) },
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "summary") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(
                                id = R.string.food_diary_day_total,
                                uiState.totals.calorias,
                                uiState.target,
                            ),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        LinearProgressIndicator(
                            progress = {
                                if (uiState.target <= 0) 0f
                                else (uiState.totals.calorias.toFloat() / uiState.target)
                                    .coerceIn(0f, 1f)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = stringResource(
                                id = R.string.food_diary_macros,
                                NutritionMath.formatGrams(uiState.totals.proteinas),
                                NutritionMath.formatGrams(uiState.totals.grasas),
                                NutritionMath.formatGrams(uiState.totals.carbohidratos),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        val remaining = uiState.target - uiState.totals.calorias
                        Text(
                            text = if (remaining >= 0) {
                                stringResource(id = R.string.food_diary_remaining, remaining)
                            } else {
                                stringResource(id = R.string.food_diary_over, -remaining)
                            },
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
            item(key = "week") {
                WeekChart(days = uiState.week)
            }
            item(key = "add") {
                Button(
                    onClick = { showAdd = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.food_diary_add))
                }
            }
            MealSlot.entries.forEach { slot ->
                val slotEntries = uiState.entries.filter { entry -> entry.comida == slot }
                item(key = "header-${slot.token}") {
                    Text(
                        text = slotLabel(slot),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
                if (slotEntries.isEmpty()) {
                    item(key = "empty-${slot.token}") {
                        Text(
                            text = stringResource(id = R.string.food_diary_empty_meal),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(items = slotEntries, key = { entry -> entry.id }) { entry ->
                    FoodEntryRow(entry = entry, onDelete = { viewModel.delete(entry.id) })
                }
            }
            item(key = "notice") {
                Notice(text = stringResource(id = R.string.food_diary_notice))
            }
        }
    }

    if (showAdd) {
        AddEntryDialog(
            onDismiss = { showAdd = false },
            onConfirm = { slot, nombre, cantidad, kcal, prot, gras, carbs ->
                viewModel.add(slot, nombre, cantidad, kcal, prot, gras, carbs)
                showAdd = false
            },
        )
    }
}

@Composable
private fun slotLabel(slot: MealSlot): String = when (slot) {
    MealSlot.BREAKFAST -> stringResource(id = R.string.food_meal_breakfast)
    MealSlot.LUNCH -> stringResource(id = R.string.food_meal_lunch)
    MealSlot.DINNER -> stringResource(id = R.string.food_meal_dinner)
    MealSlot.SNACK -> stringResource(id = R.string.food_meal_snack)
}

@Composable
private fun FoodEntryRow(entry: FoodEntry, onDelete: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = entry.nombre, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = "${entry.cantidad} · ${entry.calorias} kcal",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Outlined.DeleteOutline,
                contentDescription = stringResource(id = R.string.action_delete),
            )
        }
    }
}

@Composable
private fun WeekChart(days: List<DayTotal>) {
    if (days.isEmpty()) return
    val max = days.maxOf { day -> day.kcal }.coerceAtLeast(1)
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(id = R.string.food_diary_week_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                days.forEach { day ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .height(((day.kcal.toFloat() / max) * 60f).dp.coerceAtLeast(2.dp))
                                .fillMaxWidth()
                                .background(
                                    color = if (day.isToday) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                                    },
                                    shape = RoundedCornerShape(4.dp),
                                ),
                        )
                        Text(text = day.label, style = MaterialTheme.typography.labelSmall)
                        Text(
                            text = day.kcal.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddEntryDialog(
    onDismiss: () -> Unit,
    onConfirm: (MealSlot, String, String, Int, Double, Double, Double) -> Unit,
) {
    var nombre by remember { mutableStateOf("") }
    var cantidad by remember { mutableStateOf("") }
    var kcal by remember { mutableStateOf("") }
    var prot by remember { mutableStateOf("") }
    var gras by remember { mutableStateOf("") }
    var carbs by remember { mutableStateOf("") }
    var slot by remember { mutableStateOf(MealSlot.BREAKFAST) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(id = R.string.food_diary_add)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MealSlot.entries.forEach { option ->
                        AssistChip(
                            onClick = { slot = option },
                            label = {
                                Text(
                                    text = slotLabel(option),
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            },
                            leadingIcon = if (slot == option) {
                                { Text(text = "✓") }
                            } else {
                                null
                            },
                        )
                    }
                }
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
                    onValueChange = { kcal = it.filter(Char::isDigit) },
                    label = { Text(text = stringResource(id = R.string.food_field_kcal)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MacroField(
                        value = prot,
                        onChange = { prot = it },
                        label = stringResource(id = R.string.food_field_protein),
                        modifier = Modifier.weight(1f),
                    )
                    MacroField(
                        value = gras,
                        onChange = { gras = it },
                        label = stringResource(id = R.string.food_field_fat),
                        modifier = Modifier.weight(1f),
                    )
                    MacroField(
                        value = carbs,
                        onChange = { carbs = it },
                        label = stringResource(id = R.string.food_field_carbs),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onConfirm(
                        slot,
                        nombre,
                        cantidad,
                        kcal.toIntOrNull() ?: 0,
                        prot.replace(',', '.').toDoubleOrNull() ?: 0.0,
                        gras.replace(',', '.').toDoubleOrNull() ?: 0.0,
                        carbs.replace(',', '.').toDoubleOrNull() ?: 0.0,
                    )
                },
                enabled = nombre.isNotBlank(),
            ) {
                Text(text = stringResource(id = R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.action_cancel))
            }
        },
    )
}

@Composable
internal fun MacroField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { text -> onChange(text.filter { it.isDigit() || it == ',' || it == '.' }) },
        label = { Text(text = label, style = MaterialTheme.typography.labelSmall) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier.width(96.dp),
    )
}

/** Botón secundario reutilizado por las pantallas de alimentación. */
@Composable
internal fun SecondaryAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(onClick = onClick, modifier = modifier) {
        Text(text = text)
    }
}
