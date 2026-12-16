package com.alexandersv010.asvtools.feature.health.food

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.Checkbox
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.ui.components.Notice
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/** Planificador semanal y lista de la compra. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MealPlanScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MealPlanViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var addingDate by remember { mutableStateOf<LocalDate?>(null) }
    var newItem by remember { mutableStateOf("") }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.food_plan_title)) },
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
            uiState.days.forEachIndexed { index, day ->
                val epoch = day.toEpochDay()
                val dayMeals = uiState.plan.filter { meal -> meal.fecha == epoch }
                item(key = "day-$epoch") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Text(
                                    text = dayTitle(day, index),
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = stringResource(
                                        id = R.string.food_plan_day_kcal,
                                        uiState.planTotals[epoch] ?: 0,
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                            dayMeals.forEach { meal ->
                                Row(
                                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${mealLabel(meal.comida)} · ${meal.nombre}",
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                        if (meal.calorias > 0) {
                                            Text(
                                                text = "${meal.calorias} kcal",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    IconButton(onClick = { viewModel.delete(meal.id) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.DeleteOutline,
                                            contentDescription = stringResource(id = R.string.action_delete),
                                        )
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = { addingDate = day },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(text = stringResource(id = R.string.food_plan_add_meal))
                            }
                        }
                    }
                }
            }
            item(key = "generate") {
                Button(
                    onClick = viewModel::generateShopping,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.food_plan_generate))
                }
            }
            item(key = "shopping-title") {
                Text(
                    text = stringResource(id = R.string.food_plan_shopping),
                    style = MaterialTheme.typography.titleLarge,
                )
            }
            item(key = "shopping-add") {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newItem,
                        onValueChange = { newItem = it },
                        label = { Text(text = stringResource(id = R.string.food_plan_shopping_new)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = {
                            viewModel.addShoppingItem(newItem)
                            newItem = ""
                        },
                    ) {
                        Text(text = stringResource(id = R.string.action_add))
                    }
                }
            }
            if (uiState.shopping.isEmpty()) {
                item(key = "shopping-empty") {
                    Text(
                        text = stringResource(id = R.string.food_plan_shopping_empty),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            items(items = uiState.shopping, key = { item -> item.id }) { item ->
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Checkbox(
                        checked = item.marcado,
                        onCheckedChange = { checked -> viewModel.toggleShopping(item.id, checked) },
                    )
                    Text(text = item.nombre, modifier = Modifier.weight(1f))
                    IconButton(onClick = { viewModel.deleteShopping(item.id) }) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(id = R.string.action_delete),
                        )
                    }
                }
            }
            item(key = "shopping-actions") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val text = uiState.shopping.joinToString("\n") { item ->
                                (if (item.marcado) "[x] " else "[ ] ") + item.nombre
                            }
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, text)
                            }
                            context.startActivity(Intent.createChooser(intent, null))
                        },
                        enabled = uiState.shopping.isNotEmpty(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = stringResource(id = R.string.food_plan_share))
                    }
                    OutlinedButton(
                        onClick = viewModel::clearMarked,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = stringResource(id = R.string.food_plan_clear_marked))
                    }
                }
            }
            item(key = "notice") {
                Notice(text = stringResource(id = R.string.food_plan_notice))
            }
        }
    }

    addingDate?.let { day ->
        AddPlanDialog(
            day = day,
            savedMeals = uiState.savedMeals,
            onDismiss = { addingDate = null },
            onConfirm = { slot, nombre, kcal ->
                viewModel.add(day.toEpochDay(), slot, nombre, kcal)
                addingDate = null
            },
        )
    }
}

@Composable
private fun dayTitle(day: LocalDate, index: Int): String = when (index) {
    0 -> stringResource(id = R.string.food_plan_today)
    1 -> stringResource(id = R.string.food_plan_tomorrow)
    else -> day.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault())
        .replaceFirstChar { char -> char.uppercase() } + " " + day.dayOfMonth
}

@Composable
private fun AddPlanDialog(
    day: LocalDate,
    savedMeals: List<String>,
    onDismiss: () -> Unit,
    onConfirm: (MealSlot, String, Int) -> Unit,
) {
    var nombre by remember { mutableStateOf("") }
    var kcal by remember { mutableStateOf("") }
    var slot by remember { mutableStateOf(MealSlot.LUNCH) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(id = R.string.food_plan_add_meal)) },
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
                                    text = mealLabel(option),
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
                if (savedMeals.isNotEmpty()) {
                    Text(
                        text = stringResource(id = R.string.food_plan_reuse),
                        style = MaterialTheme.typography.labelMedium,
                    )
                    savedMeals.take(6).forEach { meal ->
                        AssistChip(
                            onClick = { nombre = meal },
                            label = { Text(text = meal) },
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
                    value = kcal,
                    onValueChange = { text -> kcal = text.filter(Char::isDigit) },
                    label = { Text(text = stringResource(id = R.string.food_field_kcal)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(slot, nombre, kcal.toIntOrNull() ?: 0) },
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
