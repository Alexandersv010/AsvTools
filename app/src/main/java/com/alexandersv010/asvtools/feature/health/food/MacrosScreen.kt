package com.alexandersv010.asvtools.feature.health.food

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
import androidx.compose.material3.AssistChip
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
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.ui.components.Notice
import java.util.Locale

/** Macros, IMC, metabolismo basal y gasto total. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MacrosScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MacrosViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val profile = uiState.profile
    var weightText by rememberSaveable { mutableStateOf(NutritionMath.formatGrams(profile.pesoKg)) }
    var heightText by rememberSaveable { mutableStateOf(NutritionMath.formatGrams(profile.alturaCm)) }
    var ageText by rememberSaveable { mutableStateOf(profile.edad.toString()) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.food_macros_title)) },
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
            item(key = "inputs") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = weightText,
                            onValueChange = { text ->
                                weightText = text
                                text.replace(',', '.').toDoubleOrNull()?.let { value ->
                                    viewModel.update { current -> current.copy(pesoKg = value) }
                                }
                            },
                            label = { Text(text = stringResource(id = R.string.food_field_weight)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = heightText,
                            onValueChange = { text ->
                                heightText = text
                                text.replace(',', '.').toDoubleOrNull()?.let { value ->
                                    viewModel.update { current -> current.copy(alturaCm = value) }
                                }
                            },
                            label = { Text(text = stringResource(id = R.string.food_field_height)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = ageText,
                            onValueChange = { text ->
                                ageText = text
                                text.toIntOrNull()?.let { value ->
                                    viewModel.update { current -> current.copy(edad = value) }
                                }
                            },
                            label = { Text(text = stringResource(id = R.string.food_field_age)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = stringResource(id = R.string.food_field_sex),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Sex.entries.forEach { option ->
                                AssistChip(
                                    onClick = {
                                        viewModel.update { current -> current.copy(sexo = option) }
                                    },
                                    label = {
                                        Text(
                                            text = if (option == Sex.MALE) {
                                                stringResource(id = R.string.food_sex_male)
                                            } else {
                                                stringResource(id = R.string.food_sex_female)
                                            },
                                        )
                                    },
                                    leadingIcon = if (profile.sexo == option) {
                                        { Text(text = "✓") }
                                    } else {
                                        null
                                    },
                                )
                            }
                        }
                        Text(
                            text = stringResource(id = R.string.food_field_activity),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        ActivityLevel.entries.forEach { level ->
                            val selected = profile.actividad == level
                            AssistChip(
                                onClick = {
                                    viewModel.update { current -> current.copy(actividad = level) }
                                },
                                label = { Text(text = activityLabel(level)) },
                                leadingIcon = if (selected) {
                                    { Text(text = "✓") }
                                } else {
                                    null
                                },
                            )
                        }
                        Text(
                            text = stringResource(id = R.string.food_field_goal),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MacroGoal.entries.forEach { goal ->
                                AssistChip(
                                    onClick = {
                                        viewModel.update { current -> current.copy(objetivo = goal) }
                                    },
                                    label = { Text(text = goalLabel(goal)) },
                                    leadingIcon = if (profile.objetivo == goal) {
                                        { Text(text = "✓") }
                                    } else {
                                        null
                                    },
                                )
                            }
                        }
                    }
                }
            }
            item(key = "results") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(
                                id = R.string.food_macros_imc,
                                String.format(Locale.getDefault(), "%.1f", uiState.imc),
                                imcLabel(uiState.imcLevel),
                            ),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = stringResource(id = R.string.food_macros_bmr, uiState.bmr),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = stringResource(id = R.string.food_macros_tdee, uiState.tdee),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = stringResource(
                                id = R.string.food_macros_goal,
                                uiState.macros.calorias,
                            ),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = stringResource(
                                id = R.string.food_macros_split,
                                uiState.macros.proteinasG,
                                uiState.macros.grasasG,
                                uiState.macros.carbohidratosG,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            item(key = "actions") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = viewModel::save,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = stringResource(id = R.string.food_macros_save))
                    }
                    OutlinedButton(
                        onClick = viewModel::useAsTarget,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = stringResource(id = R.string.food_macros_use_target))
                    }
                    if (uiState.saved) {
                        Text(
                            text = stringResource(id = R.string.food_macros_saved),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
            item(key = "notice") {
                Notice(text = stringResource(id = R.string.food_macros_notice))
            }
        }
    }
}

@Composable
private fun activityLabel(level: ActivityLevel): String = when (level) {
    ActivityLevel.SEDENTARY -> stringResource(id = R.string.food_activity_sedentary)
    ActivityLevel.LIGHT -> stringResource(id = R.string.food_activity_light)
    ActivityLevel.MODERATE -> stringResource(id = R.string.food_activity_moderate)
    ActivityLevel.HIGH -> stringResource(id = R.string.food_activity_high)
    ActivityLevel.VERY_HIGH -> stringResource(id = R.string.food_activity_very_high)
}

@Composable
private fun goalLabel(goal: MacroGoal): String = when (goal) {
    MacroGoal.MAINTAIN -> stringResource(id = R.string.food_goal_maintain)
    MacroGoal.LOSE -> stringResource(id = R.string.food_goal_lose)
    MacroGoal.GAIN -> stringResource(id = R.string.food_goal_gain)
}

@Composable
private fun imcLabel(level: ImcLevel?): String = when (level) {
    ImcLevel.LOW -> stringResource(id = R.string.food_imc_low)
    ImcLevel.NORMAL -> stringResource(id = R.string.food_imc_normal)
    ImcLevel.OVERWEIGHT -> stringResource(id = R.string.food_imc_overweight)
    ImcLevel.OBESE -> stringResource(id = R.string.food_imc_obese)
    null -> stringResource(id = R.string.food_imc_unknown)
}
