package com.alexandersv010.asvtools.feature.audio.morse

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.permissions.AsvToolsPermissions
import com.alexandersv010.asvtools.core.permissions.rememberPermissionsRequest

/**
 * «Morse con luz y sonido».
 *
 * El texto se convierte a morse internacional; la transmisión usa la linterna,
 * tonos o los dos. Incluye SOS a un toque, progreso, cancelación y la tabla de
 * referencia.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MorseScreen(
    uiState: MorseUiState,
    onBack: () -> Unit,
    onTextChanged: (String) -> Unit,
    onModeSelected: (MorseMode) -> Unit,
    onWpmChanged: (Int) -> Unit,
    onToneChanged: (Float) -> Unit,
    onSos: () -> Unit,
    onStartStop: () -> Unit,
    onCameraPermissionResult: (Boolean) -> Unit,
    onScreenHidden: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val permissions = rememberPermissionsRequest(permissions = AsvToolsPermissions.camera)

    LaunchedEffect(permissions.allPermissionsGranted) {
        onCameraPermissionResult(permissions.allPermissionsGranted)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        onScreenHidden()
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.morse_title)) },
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
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(id = R.string.morse_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            OutlinedTextField(
                value = uiState.text,
                onValueChange = onTextChanged,
                label = { Text(text = stringResource(id = R.string.morse_text_label)) },
                placeholder = { Text(text = stringResource(id = R.string.morse_text_placeholder)) },
                minLines = 3,
                maxLines = 6,
                enabled = !uiState.isPlaying,
                modifier = Modifier.fillMaxWidth(),
            )

            if (uiState.preview.isNotEmpty()) {
                Text(
                    text = stringResource(id = R.string.morse_output_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = uiState.preview,
                    style = MaterialTheme.typography.bodyLarge,
                    fontFamily = FontFamily.Monospace,
                )
            }

            Text(
                text = stringResource(id = R.string.morse_mode_label),
                style = MaterialTheme.typography.titleSmall,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MorseMode.entries.forEach { mode ->
                    FilterChip(
                        selected = uiState.mode == mode,
                        onClick = { onModeSelected(mode) },
                        enabled = !uiState.isPlaying,
                        label = { Text(text = stringResource(id = mode.labelRes())) },
                    )
                }
            }

            Text(
                text = stringResource(id = R.string.morse_tone_value, uiState.toneLabel),
                style = MaterialTheme.typography.bodyMedium,
            )
            Slider(
                value = uiState.toneHz.toFloat(),
                onValueChange = onToneChanged,
                valueRange = MIN_MORSE_TONE_HZ.toFloat()..MAX_MORSE_TONE_HZ.toFloat(),
                steps = 9,
                enabled = uiState.mode != MorseMode.LIGHT,
            )

            Text(
                text = stringResource(id = R.string.morse_speed_value, uiState.wpmLabel),
                style = MaterialTheme.typography.bodyMedium,
            )
            Slider(
                value = uiState.wpm.toFloat(),
                onValueChange = { value -> onWpmChanged(value.toInt()) },
                valueRange = MIN_MORSE_WPM.toFloat()..MAX_MORSE_WPM.toFloat(),
                steps = MAX_MORSE_WPM - MIN_MORSE_WPM - 1,
                enabled = !uiState.isPlaying,
            )
            Text(
                text = stringResource(id = R.string.morse_speed_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Button(
                onClick = onStartStop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
            ) {
                Text(
                    text = stringResource(
                        id = if (uiState.isPlaying) R.string.morse_stop else R.string.morse_start,
                    ),
                    style = MaterialTheme.typography.titleMedium,
                )
            }

            OutlinedButton(
                onClick = onSos,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(id = R.string.morse_sos))
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(
                                id = if (uiState.stepsTotal > 0) {
                                    R.string.morse_progress_value
                                } else {
                                    R.string.morse_progress_idle
                                },
                                uiState.stepsDone,
                                uiState.stepsTotal,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = uiState.currentChar?.toString() ?: "—",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }

                    LinearProgressIndicator(
                        progress = { uiState.progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp),
                    )

                    if (uiState.finished) {
                        Text(
                            text = stringResource(id = R.string.morse_done),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }

            if (uiState.emptyText) {
                Text(
                    text = stringResource(id = R.string.morse_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            if (uiState.needsCameraPermission) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    ),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(id = R.string.morse_light_permission),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                        TextButton(onClick = permissions.onRequestPermissions) {
                            Text(text = stringResource(id = R.string.morse_light_permission_action))
                        }
                    }
                }
            }

            if (!uiState.needsCameraPermission) {
                Text(
                    text = stringResource(id = R.string.morse_light_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (uiState.audioError) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                    ),
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = stringResource(id = R.string.morse_tone_error_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Text(
                            text = stringResource(id = R.string.morse_tone_error_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.morse_table_title),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = stringResource(id = R.string.morse_table_letters),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    MorseTableRows(letters = true)

                    Text(
                        text = stringResource(id = R.string.morse_table_numbers),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    MorseTableRows(letters = false)
                }
            }

            Text(
                text = stringResource(id = R.string.morse_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MorseTableRows(letters: Boolean) {
    val entries = MORSE_TABLE.entries.filter { entry ->
        if (letters) entry.key in 'A'..'Z' else entry.key !in 'A'..'Z'
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        entries.chunked(3).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                row.forEach { entry ->
                    Text(
                        text = "${entry.key} ${entry.value}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.weight(1f),
                    )
                }
                repeat(3 - row.size) {
                    Text(text = "", modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

private fun MorseMode.labelRes(): Int = when (this) {
    MorseMode.LIGHT -> R.string.morse_mode_light
    MorseMode.TONE -> R.string.morse_mode_tone
    MorseMode.BOTH -> R.string.morse_mode_both
}
