package com.alexandersv010.asvtools.feature.health

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.ui.components.DataRow
import com.alexandersv010.asvtools.core.ui.components.Notice

/**
 * Calculadora de fuerza.
 *
 * Estima el 1RM con Epley y Brzycki, muestra la tabla de porcentajes, calcula
 * los discos por lado y el peso para un número de repeticiones.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StrengthCalcScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var weight by rememberSaveable { mutableStateOf("") }
    var reps by rememberSaveable { mutableStateOf("5") }
    var barText by rememberSaveable { mutableStateOf("20") }
    var targetReps by rememberSaveable { mutableStateOf("8") }

    val weightKg = weight.replace(',', '.').toDoubleOrNull() ?: 0.0
    val repsValue = reps.toIntOrNull() ?: 0
    val parsedBar = barText.replace(',', '.').toDoubleOrNull()?.takeIf { value -> value > 0.0 }
    val bar = parsedBar ?: 20.0
    val oneRepMax = StrengthMath.averageEstimate(weightKg, repsValue)
    val plates = StrengthMath.platesPerSide(oneRepMax, bar)
    val nearestLoads = if (plates == null) StrengthMath.nearestLoads(oneRepMax, bar) else null
    val targetWeight = StrengthMath.weightForReps(oneRepMax, targetReps.toIntOrNull() ?: 0)

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.health_strength_title)) },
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
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "strength-inputs") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = weight,
                        onValueChange = { text -> weight = decimal(text) },
                        label = { Text(text = stringResource(id = R.string.health_strength_weight)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = reps,
                        onValueChange = { text -> reps = text.filter { it.isDigit() }.take(2) },
                        label = { Text(text = stringResource(id = R.string.health_strength_reps)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item(key = "strength-result") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = stringResource(id = R.string.health_strength_1rm),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = if (oneRepMax > 0) {
                                "${WorkoutMath.formatKg(oneRepMax)} kg"
                            } else {
                                "—"
                            },
                            style = MaterialTheme.typography.displaySmall,
                            fontFamily = FontFamily.Monospace,
                        )
                        if (weightKg > 0 && repsValue in StrengthMath.MIN_REPS..StrengthMath.MAX_REPS) {
                            DataRow(
                                label = "Epley",
                                value = "${WorkoutMath.formatKg(StrengthMath.epley(weightKg, repsValue))} kg",
                            )
                            DataRow(
                                label = "Brzycki",
                                value = "${WorkoutMath.formatKg(StrengthMath.brzycki(weightKg, repsValue))} kg",
                            )
                        }
                    }
                }
            }

            if (oneRepMax > 0) {
                item(key = "strength-bar") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = stringResource(id = R.string.health_strength_bar),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StrengthMath.BAR_WEIGHTS.forEach { candidate ->
                                FilterChip(
                                    selected = parsedBar == candidate,
                                    onClick = { barText = candidate.toInt().toString() },
                                    label = { Text(text = "${candidate.toInt()} kg") },
                                )
                            }
                        }
                        OutlinedTextField(
                            value = barText,
                            onValueChange = { text -> barText = decimal(text) },
                            label = { Text(text = stringResource(id = R.string.health_strength_bar_input)) },
                            singleLine = true,
                            isError = barText.isNotBlank() && parsedBar == null,
                            supportingText = {
                                when {
                                    barText.isNotBlank() && parsedBar == null -> Text(
                                        text = stringResource(id = R.string.health_strength_bar_invalid),
                                    )

                                    parsedBar != null && parsedBar !in StrengthMath.BAR_WEIGHTS -> Text(
                                        text = stringResource(
                                            id = R.string.health_strength_bar_nearest,
                                            WorkoutMath.formatKg(StrengthMath.nearestBar(parsedBar)),
                                        ),
                                    )

                                    else -> {}
                                }
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                item(key = "strength-plates") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = stringResource(id = R.string.health_strength_plates),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            if (plates == null) {
                                Text(
                                    text = stringResource(id = R.string.health_strength_plates_none),
                                    style = MaterialTheme.typography.bodyLarge,
                                )
                                val nearest = nearestLoads
                                if (nearest != null) {
                                    val lowerPlates = StrengthMath.platesPerSide(nearest.first, bar)
                                    val upperPlates = StrengthMath.platesPerSide(nearest.second, bar)
                                    if (lowerPlates != null) {
                                        Text(
                                            text = stringResource(
                                                id = R.string.health_strength_plates_below,
                                                WorkoutMath.formatKg(nearest.first),
                                                StrengthMath.formatPlates(lowerPlates),
                                            ),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontFamily = FontFamily.Monospace,
                                        )
                                    }
                                    if (upperPlates != null) {
                                        Text(
                                            text = stringResource(
                                                id = R.string.health_strength_plates_above,
                                                WorkoutMath.formatKg(nearest.second),
                                                StrengthMath.formatPlates(upperPlates),
                                            ),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontFamily = FontFamily.Monospace,
                                        )
                                    }
                                }
                            } else {
                                Text(
                                    text = if (plates.isEmpty()) {
                                        stringResource(id = R.string.health_strength_plates_bar)
                                    } else {
                                        StrengthMath.formatPlates(plates) + " kg"
                                    },
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                        }
                    }
                }

                item(key = "strength-table") {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(id = R.string.health_strength_table),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        StrengthMath.percentTable(oneRepMax).forEach { row ->
                            DataRow(
                                label = "${row.percent} %",
                                value = "${WorkoutMath.formatKg(row.weightKg)} kg",
                            )
                        }
                    }
                }

                item(key = "strength-target") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = targetReps,
                            onValueChange = { text ->
                                targetReps = text.filter { it.isDigit() }.take(2)
                            },
                            label = {
                                Text(text = stringResource(id = R.string.health_strength_target_reps))
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (targetWeight > 0) {
                            Text(
                                text = stringResource(
                                    id = R.string.health_strength_target_weight,
                                    WorkoutMath.formatKg(targetWeight),
                                ),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                    }
                }
            }

            item(key = "strength-hint") {
                Notice(text = stringResource(id = R.string.health_strength_hint))
            }
        }
    }
}

private fun decimal(value: String): String =
    value.filter { it.isDigit() || it == ',' || it == '.' }.take(6)
