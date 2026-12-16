package com.alexandersv010.asvtools.feature.health

import android.view.WindowManager
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import com.alexandersv010.asvtools.core.ui.components.Button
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.ui.components.Notice
import com.alexandersv010.asvtools.core.ui.findActivity

/**
 * Temporizador de intervalos.
 *
 * Perfiles listos y personalizado, cronómetro grande, voz, pitido, vibración,
 * pantalla encendida mientras corre y aviso en la notificación.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IntervalTimerScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: IntervalTimerViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activity = LocalContext.current.findActivity()

    DisposableEffect(uiState.running, activity) {
        val window = activity?.window
        if (uiState.running) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.health_interval_title)) },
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
            item(key = "interval-profiles") {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IntervalMath.presets.forEach { preset ->
                        FilterChip(
                            selected = !uiState.isCustom && uiState.profile.id == preset.id,
                            onClick = { viewModel.selectPreset(preset) },
                            label = { Text(text = preset.label) },
                        )
                    }
                    FilterChip(
                        selected = uiState.isCustom,
                        onClick = viewModel::selectCustom,
                        label = { Text(text = stringResource(id = R.string.health_interval_custom)) },
                    )
                }
            }

            if (uiState.isCustom) {
                item(key = "interval-custom") {
                    CustomProfileFields(
                        initial = uiState.custom,
                        onApply = { profile ->
                            viewModel.updateCustom(profile)
                            viewModel.selectCustom()
                        },
                    )
                }
            }

            item(key = "interval-clock") {
                Column(horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                    Text(
                        text = phaseLabel(uiState.phase, uiState.isLastRound),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = IntervalMath.formatClock(uiState.remainingSeconds),
                        style = MaterialTheme.typography.displayLarge,
                        fontFamily = FontFamily.Monospace,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = stringResource(
                            id = R.string.health_interval_series,
                            uiState.round,
                            uiState.totalRounds,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item(key = "interval-controls") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = if (uiState.running) viewModel::pause else viewModel::start,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = stringResource(
                                id = when {
                                    uiState.finished -> R.string.health_interval_again
                                    uiState.running -> R.string.health_interval_pause
                                    else -> R.string.health_interval_start
                                },
                            ),
                        )
                    }
                    OutlinedButton(
                        onClick = viewModel::reset,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = stringResource(id = R.string.health_interval_reset))
                    }
                }
            }

            item(key = "interval-hint") {
                Notice(text = stringResource(id = R.string.health_interval_hint))
            }
        }
    }
}

@Composable
private fun CustomProfileFields(
    initial: IntervalProfile,
    onApply: (IntervalProfile) -> Unit,
) {
    var work by rememberSaveable(initial.workSeconds) {
        mutableStateOf(initial.workSeconds.toString())
    }
    var rest by rememberSaveable(initial.restSeconds) {
        mutableStateOf(initial.restSeconds.toString())
    }
    var rounds by rememberSaveable(initial.rounds) {
        mutableStateOf(initial.rounds.toString())
    }
    var extra by rememberSaveable(initial.extraRounds) {
        mutableStateOf(initial.extraRounds.toString())
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberField(
                value = work,
                label = stringResource(id = R.string.health_interval_work),
                onValueChange = { work = it },
                modifier = Modifier.weight(1f),
            )
            NumberField(
                value = rest,
                label = stringResource(id = R.string.health_interval_rest),
                onValueChange = { rest = it },
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            NumberField(
                value = rounds,
                label = stringResource(id = R.string.health_interval_rounds),
                onValueChange = { rounds = it },
                modifier = Modifier.weight(1f),
            )
            NumberField(
                value = extra,
                label = stringResource(id = R.string.health_interval_extra),
                onValueChange = { extra = it },
                modifier = Modifier.weight(1f),
            )
        }
        OutlinedButton(
            onClick = {
                onApply(
                    IntervalProfile(
                        id = IntervalMath.CUSTOM_ID,
                        label = "Personalizado",
                        workSeconds = work.toIntOrNull() ?: 60,
                        restSeconds = rest.toIntOrNull() ?: 30,
                        rounds = rounds.toIntOrNull() ?: 6,
                        extraRounds = extra.toIntOrNull() ?: 0,
                    ),
                )
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(id = R.string.health_interval_apply))
        }
    }
}

@Composable
private fun NumberField(
    value: String,
    label: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = { text -> onValueChange(text.filter { it.isDigit() }.take(4)) },
        label = { Text(text = label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier,
    )
}

@Composable
private fun phaseLabel(phase: IntervalPhase, isLast: Boolean): String = stringResource(
    id = when (phase) {
        IntervalPhase.WORK -> if (isLast) {
            R.string.health_interval_last_set
        } else {
            R.string.health_interval_work_label
        }
        IntervalPhase.REST -> R.string.health_interval_rest_label
        IntervalPhase.DONE -> R.string.health_interval_done
    },
)
