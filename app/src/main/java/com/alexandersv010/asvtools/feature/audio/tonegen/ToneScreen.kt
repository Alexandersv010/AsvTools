package com.alexandersv010.asvtools.feature.audio.tonegen

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.alexandersv010.asvtools.R
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Generador de tonos, ruido blanco/rosa y barridos.
 *
 * Una pantalla con tres pestañas. La reproducción la controla el ViewModel:
 * esta pantalla solo pinta el estado, cambia ajustes y para el audio al
 * pausar o salir.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ToneScreen(
    uiState: ToneUiState,
    onBack: () -> Unit,
    onTabSelected: (ToneTab) -> Unit,
    onStartStop: () -> Unit,
    onFrequencyTextChanged: (String) -> Unit,
    onFrequencySliderChanged: (Float) -> Unit,
    onFrequencySliderFinished: () -> Unit,
    onVolumeChanged: (Float) -> Unit,
    onVolumeChangedFinished: () -> Unit,
    onNoiseKindChanged: (NoiseKind) -> Unit,
    onSweepStartChanged: (String) -> Unit,
    onSweepEndChanged: (String) -> Unit,
    onSweepDurationChanged: (Int) -> Unit,
    onSweepLogarithmicChanged: (Boolean) -> Unit,
    onSweepLoopChanged: (Boolean) -> Unit,
    onDismissFocusNotice: () -> Unit,
    onScreenHidden: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        onScreenHidden()
    }

    DisposableEffect(Unit) {
        onDispose { onScreenHidden() }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.tone_title)) },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            ScrollableTabRow(
                selectedTabIndex = uiState.tab.ordinal,
                edgePadding = 0.dp,
            ) {
                ToneTab.entries.forEach { tab ->
                    Tab(
                        selected = uiState.tab == tab,
                        onClick = { onTabSelected(tab) },
                        text = {
                            Text(
                                text = stringResource(id = tab.labelRes()),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.tone_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                when (uiState.tab) {
                    ToneTab.TONE -> ToneSection(
                        uiState = uiState,
                        onFrequencyTextChanged = onFrequencyTextChanged,
                        onFrequencySliderChanged = onFrequencySliderChanged,
                        onFrequencySliderFinished = onFrequencySliderFinished,
                        onStartStop = onStartStop,
                    )

                    ToneTab.NOISE -> NoiseSection(
                        uiState = uiState,
                        onNoiseKindChanged = onNoiseKindChanged,
                        onStartStop = onStartStop,
                    )

                    ToneTab.SWEEP -> SweepSection(
                        uiState = uiState,
                        onSweepStartChanged = onSweepStartChanged,
                        onSweepEndChanged = onSweepEndChanged,
                        onSweepDurationChanged = onSweepDurationChanged,
                        onSweepLogarithmicChanged = onSweepLogarithmicChanged,
                        onSweepLoopChanged = onSweepLoopChanged,
                        onStartStop = onStartStop,
                    )
                }

                uiState.error?.let { error ->
                    ErrorCard(
                        title = stringResource(id = error.titleRes()),
                        body = stringResource(id = error.bodyRes()),
                    )
                }

                if (uiState.focusLost) {
                    FocusLostCard(onDismiss = onDismissFocusNotice)
                }

                VolumeCard(
                    volume = uiState.volume,
                    volumePercent = uiState.volumePercent,
                    playerActive = uiState.isPlaying,
                    onVolumeChanged = onVolumeChanged,
                    onVolumeChangedFinished = onVolumeChangedFinished,
                )

                WarningCard()
            }
        }
    }
}

@Composable
private fun ToneSection(
    uiState: ToneUiState,
    onFrequencyTextChanged: (String) -> Unit,
    onFrequencySliderChanged: (Float) -> Unit,
    onFrequencySliderFinished: () -> Unit,
    onStartStop: () -> Unit,
) {
    val playing = uiState.playingMode == ToneMode.TONE

    Text(
        text = formatFrequency(uiState.frequency),
        style = MaterialTheme.typography.displayMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
    )
    Text(
        text = stringResource(id = R.string.tone_tone_label),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    OutlinedTextField(
        value = uiState.frequencyText,
        onValueChange = onFrequencyTextChanged,
        label = { Text(text = stringResource(id = R.string.tone_frequency_label)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth(),
    )

    Slider(
        value = frequencyToSliderPosition(uiState.frequency),
        onValueChange = onFrequencySliderChanged,
        onValueChangeFinished = onFrequencySliderFinished,
        valueRange = 0f..1f,
    )
    Text(
        text = stringResource(id = R.string.tone_frequency_range),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
        text = stringResource(
            id = when (audibilityHint(uiState.frequency)) {
                AudibilityHint.AUDIBLE -> R.string.tone_audibility_audible
                AudibilityHint.HIGH -> R.string.tone_audibility_high
                AudibilityHint.VERY_HIGH -> R.string.tone_audibility_very_high
            },
        ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.secondary,
    )

    Text(
        text = stringResource(id = R.string.tone_frequency_shortcuts),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FREQUENCY_SHORTCUTS.forEach { frequency ->
            FilterChip(
                selected = abs(uiState.frequency - frequency) < 0.5,
                onClick = { onFrequencyTextChanged(frequency.roundToInt().toString()) },
                label = { Text(text = formatFrequency(frequency)) },
            )
        }
    }

    Text(
        text = stringResource(id = R.string.tone_notes_label),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        NOTE_SHORTCUTS.forEach { note ->
            FilterChip(
                selected = abs(uiState.frequency - note.frequency) < 0.5,
                onClick = { onFrequencyTextChanged(note.frequency.roundToInt().toString()) },
                label = {
                    Text(
                        text = stringResource(
                            id = R.string.tone_note_chip,
                            note.name,
                            formatFrequency(note.frequency),
                        ),
                    )
                },
            )
        }
    }

    StartStopButton(playing = playing, onClick = onStartStop)
    StatusText(playing = playing)
}

@Composable
private fun NoiseSection(
    uiState: ToneUiState,
    onNoiseKindChanged: (NoiseKind) -> Unit,
    onStartStop: () -> Unit,
) {
    val playing = uiState.playingMode == ToneMode.WHITE_NOISE ||
        uiState.playingMode == ToneMode.PINK_NOISE

    Text(
        text = stringResource(
            id = if (uiState.noiseKind == NoiseKind.WHITE) {
                R.string.tone_noise_white
            } else {
                R.string.tone_noise_pink
            },
        ),
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
    )
    Text(
        text = stringResource(
            id = if (uiState.noiseKind == NoiseKind.WHITE) {
                R.string.tone_noise_white_body
            } else {
                R.string.tone_noise_pink_body
            },
        ),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    ChoiceChips(
        labels = listOf(
            stringResource(id = R.string.tone_noise_white),
            stringResource(id = R.string.tone_noise_pink),
        ),
        selectedIndex = uiState.noiseKind.ordinal,
        onSelected = { index -> onNoiseKindChanged(NoiseKind.entries[index]) },
    )

    StartStopButton(playing = playing, onClick = onStartStop)
    StatusText(playing = playing)
}

@Composable
private fun SweepSection(
    uiState: ToneUiState,
    onSweepStartChanged: (String) -> Unit,
    onSweepEndChanged: (String) -> Unit,
    onSweepDurationChanged: (Int) -> Unit,
    onSweepLogarithmicChanged: (Boolean) -> Unit,
    onSweepLoopChanged: (Boolean) -> Unit,
    onStartStop: () -> Unit,
) {
    val playing = uiState.playingMode == ToneMode.SWEEP
    val current = uiState.sweepCurrentHz ?: uiState.sweepConfig.startHz

    Text(
        text = formatFrequency(current),
        style = MaterialTheme.typography.displayMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
    )
    Text(
        text = stringResource(
            id = if (isAscendingSweep(uiState.sweepConfig)) {
                R.string.tone_sweep_ascending
            } else {
                R.string.tone_sweep_descending
            },
        ),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.secondary,
    )

    OutlinedTextField(
        value = uiState.sweepStartText,
        onValueChange = onSweepStartChanged,
        label = { Text(text = stringResource(id = R.string.tone_sweep_from)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = uiState.sweepEndText,
        onValueChange = onSweepEndChanged,
        label = { Text(text = stringResource(id = R.string.tone_sweep_to)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth(),
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(id = R.string.tone_sweep_duration),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = stringResource(
                id = R.string.tone_sweep_duration_value,
                uiState.sweepDurationSeconds,
            ),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
    }
    Slider(
        value = uiState.sweepDurationSeconds.toFloat(),
        onValueChange = { value -> onSweepDurationChanged(value.roundToInt()) },
        valueRange = MIN_SWEEP_SECONDS.toFloat()..MAX_SWEEP_SECONDS.toFloat(),
        steps = MAX_SWEEP_SECONDS - MIN_SWEEP_SECONDS - 1,
    )

    ChoiceChips(
        labels = listOf(
            stringResource(id = R.string.tone_sweep_linear),
            stringResource(id = R.string.tone_sweep_logarithmic),
        ),
        selectedIndex = if (uiState.sweepLogarithmic) 1 else 0,
        onSelected = { index -> onSweepLogarithmicChanged(index == 1) },
    )

    SwitchRow(
        label = stringResource(id = R.string.tone_sweep_loop),
        checked = uiState.sweepLoop,
        onCheckedChange = onSweepLoopChanged,
    )

    StartStopButton(playing = playing, onClick = onStartStop)
    StatusText(playing = playing)

    Text(
        text = stringResource(id = R.string.tone_sweep_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun VolumeCard(
    volume: Float,
    volumePercent: Int,
    playerActive: Boolean,
    onVolumeChanged: (Float) -> Unit,
    onVolumeChangedFinished: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(id = R.string.tone_volume),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(id = R.string.tone_volume_value, volumePercent),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Slider(
                value = volume,
                onValueChange = onVolumeChanged,
                onValueChangeFinished = onVolumeChangedFinished,
                valueRange = 0f..1f,
            )
            Text(
                text = stringResource(
                    id = if (playerActive) {
                        R.string.tone_volume_active
                    } else {
                        R.string.tone_volume_idle
                    },
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun WarningCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.tone_warning_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Text(
                text = stringResource(id = R.string.tone_warning_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}

@Composable
private fun FocusLostCard(onDismiss: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.tone_focus_lost_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            Text(
                text = stringResource(id = R.string.tone_focus_lost_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onTertiaryContainer,
            )
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.tone_focus_lost_dismiss))
            }
        }
    }
}

@Composable
private fun ErrorCard(title: String, body: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}

@Composable
private fun StartStopButton(playing: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp),
    ) {
        Text(
            text = stringResource(
                id = if (playing) R.string.tone_stop else R.string.tone_start,
            ),
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

@Composable
private fun StatusText(playing: Boolean) {
    Text(
        text = stringResource(
            id = if (playing) R.string.tone_playing else R.string.tone_stopped,
        ),
        style = MaterialTheme.typography.labelMedium,
        color = if (playing) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
    )
}

@Composable
private fun ChoiceChips(
    labels: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        labels.forEachIndexed { index, label ->
            FilterChip(
                selected = index == selectedIndex,
                onClick = { onSelected(index) },
                label = { Text(text = label) },
            )
        }
    }
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@StringRes
private fun ToneTab.labelRes(): Int = when (this) {
    ToneTab.TONE -> R.string.tone_tab_tone
    ToneTab.NOISE -> R.string.tone_tab_noise
    ToneTab.SWEEP -> R.string.tone_tab_sweep
}

@StringRes
private fun ToneError.titleRes(): Int = when (this) {
    ToneError.AUDIO_OPEN_FAILED -> R.string.tone_error_open_title
    ToneError.AUDIO_WRITE_FAILED -> R.string.tone_error_write_title
    ToneError.FOCUS_DENIED -> R.string.tone_error_focus_title
}

@StringRes
private fun ToneError.bodyRes(): Int = when (this) {
    ToneError.AUDIO_OPEN_FAILED -> R.string.tone_error_open_body
    ToneError.AUDIO_WRITE_FAILED -> R.string.tone_error_write_body
    ToneError.FOCUS_DENIED -> R.string.tone_error_focus_body
}

private val FREQUENCY_SHORTCUTS = listOf(100.0, 440.0, 1_000.0, 5_000.0, 10_000.0, 15_000.0)
