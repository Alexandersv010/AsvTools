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
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.ui.components.DataRow
import com.alexandersv010.asvtools.core.ui.components.Notice

/**
 * Prueba de forma física.
 *
 * Dos pruebas con cronómetro: marcha de 6 minutos (VO2 máx estimado) y escalón
 * de Harvard (índice y valoración). Cada una guarda su último resultado.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FitnessTestScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FitnessTestViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.health_fitness_title)) },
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
            item(key = "fitness-mode") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = uiState.mode == FitnessMode.WALK,
                        onClick = { viewModel.setMode(FitnessMode.WALK) },
                        label = { Text(text = stringResource(id = R.string.health_fitness_walk)) },
                    )
                    FilterChip(
                        selected = uiState.mode == FitnessMode.HARVARD,
                        onClick = { viewModel.setMode(FitnessMode.HARVARD) },
                        label = { Text(text = stringResource(id = R.string.health_fitness_harvard)) },
                    )
                }
            }

            item(key = "fitness-clock") {
                Column {
                    Text(
                        text = if (uiState.mode == FitnessMode.WALK) {
                            WorkoutMath.formatClock(viewModel.walkRemainingSeconds())
                        } else {
                            WorkoutMath.formatClock(uiState.elapsedSeconds)
                        },
                        style = MaterialTheme.typography.displayMedium,
                        fontFamily = FontFamily.Monospace,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = if (uiState.running) viewModel::stop else viewModel::start,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = stringResource(
                                    id = if (uiState.running) {
                                        R.string.health_fitness_stop
                                    } else {
                                        R.string.health_fitness_start
                                    },
                                ),
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                if (uiState.mode == FitnessMode.WALK) {
                                    viewModel.calculateWalk()
                                } else {
                                    viewModel.calculateHarvard()
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(text = stringResource(id = R.string.health_fitness_save))
                        }
                    }
                }
            }

            if (uiState.mode == FitnessMode.WALK) {
                item(key = "fitness-walk-inputs") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = uiState.stepsText,
                            onValueChange = viewModel::setSteps,
                            label = { Text(text = stringResource(id = R.string.health_fitness_steps)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = uiState.distanceText,
                            onValueChange = viewModel::setDistance,
                            label = {
                                Text(text = stringResource(id = R.string.health_fitness_distance))
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Notice(text = stringResource(id = R.string.health_fitness_walk_hint))
                    }
                }

                if (uiState.walkVo2Max > 0) {
                    item(key = "fitness-walk-result") {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                DataRow(
                                    label = stringResource(id = R.string.health_fitness_walk_distance),
                                    value = "${WorkoutMath.formatKg(uiState.walkDistanceMeters)} m",
                                )
                                DataRow(
                                    label = stringResource(id = R.string.health_fitness_vo2),
                                    value = "${WorkoutMath.formatKg(uiState.walkVo2Max)} ml/kg/min",
                                )
                            }
                        }
                    }
                }

                uiState.lastWalk?.let { last ->
                    item(key = "fitness-walk-last") {
                        Notice(
                            text = stringResource(
                                id = R.string.health_fitness_last_walk,
                                dateLabel(last.date),
                                WorkoutMath.formatKg(last.value),
                                WorkoutMath.formatKg(last.secondary),
                            ),
                        )
                    }
                }
            } else {
                item(key = "fitness-harvard-inputs") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = uiState.pulse1Text,
                                onValueChange = viewModel::setPulse1,
                                label = {
                                    Text(text = stringResource(id = R.string.health_fitness_pulse_end))
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                ),
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedTextField(
                                value = uiState.pulse2Text,
                                onValueChange = viewModel::setPulse2,
                                label = {
                                    Text(
                                        text = stringResource(id = R.string.health_fitness_pulse_three),
                                    )
                                },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                ),
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Notice(text = stringResource(id = R.string.health_fitness_harvard_hint))
                    }
                }

                uiState.harvardIndex?.let { index ->
                    item(key = "fitness-harvard-result") {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                DataRow(
                                    label = stringResource(id = R.string.health_fitness_index),
                                    value = WorkoutMath.formatKg(index),
                                )
                                DataRow(
                                    label = stringResource(id = R.string.health_fitness_level),
                                    value = harvardLevelLabel(FitnessMath.harvardLevel(index)),
                                )
                            }
                        }
                    }
                }

                uiState.lastHarvard?.let { last ->
                    item(key = "fitness-harvard-last") {
                        Notice(
                            text = stringResource(
                                id = R.string.health_fitness_last_harvard,
                                dateLabel(last.date),
                                WorkoutMath.formatKg(last.secondary),
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun harvardLevelLabel(level: HarvardLevel?): String = stringResource(
    id = when (level) {
        HarvardLevel.EXCELLENT -> R.string.health_fitness_level_excellent
        HarvardLevel.GOOD -> R.string.health_fitness_level_good
        HarvardLevel.AVERAGE -> R.string.health_fitness_level_average
        HarvardLevel.LOW -> R.string.health_fitness_level_low
        null -> R.string.health_fitness_level_none
    },
)
