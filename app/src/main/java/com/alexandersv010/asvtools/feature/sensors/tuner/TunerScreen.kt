package com.alexandersv010.asvtools.feature.sensors.tuner

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.permissions.AsvToolsPermissions
import com.alexandersv010.asvtools.core.permissions.PermissionsExplanationDialog
import com.alexandersv010.asvtools.core.permissions.rememberPermissionsRequest
import kotlin.math.roundToInt

/**
 * Afinador cromático, de guitarra y de bajo.
 *
 * Muestra la nota, la frecuencia, los cents y una aguja de −50 a +50. El
 * estado «Afinado» lleva icono y texto, no solo color. La captura solo existe
 * entre Iniciar y Parar, y se corta al pausar o salir.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TunerScreen(
    uiState: TunerUiState,
    onBack: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onReferenceChanged: (Double) -> Unit,
    onReferenceCommitted: () -> Unit,
    onInstrumentChanged: (Instrument) -> Unit,
    onScreenHidden: () -> Unit,
    onRefreshPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val permission = rememberPermissionsRequest(AsvToolsPermissions.microphone)
    var showExplanation by rememberSaveable { mutableStateOf(false) }
    var askedOnEntry by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!permission.allPermissionsGranted && !askedOnEntry) {
            askedOnEntry = true
            showExplanation = true
        }
    }

    LaunchedEffect(permission.allPermissionsGranted) {
        onRefreshPermission()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        onScreenHidden()
    }

    DisposableEffect(Unit) {
        onDispose { onScreenHidden() }
    }

    if (showExplanation) {
        PermissionsExplanationDialog(
            titleRes = R.string.tuner_permission_explanation_title,
            messageRes = R.string.tuner_permission_explanation_body,
            onConfirm = {
                showExplanation = false
                permission.onRequestPermissions()
            },
            onDismiss = { showExplanation = false },
        )
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.tuner_title)) },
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "tuner-intro") {
                Text(
                    text = stringResource(id = R.string.tuner_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (!uiState.hasMicrophone) {
                item(key = "tuner-no-mic") {
                    ErrorCard(
                        title = stringResource(id = R.string.tuner_no_microphone_title),
                        body = stringResource(id = R.string.tuner_no_microphone_body),
                    )
                }
            } else if (!permission.allPermissionsGranted) {
                item(key = "tuner-permission") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = stringResource(id = R.string.tuner_permission_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(
                                    id = if (permission.shouldShowRationale) {
                                        R.string.tuner_permission_rationale
                                    } else {
                                        R.string.tuner_permission_body
                                    },
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(onClick = { showExplanation = true }) {
                                Text(text = stringResource(id = R.string.tuner_permission_grant))
                            }
                        }
                    }
                }
            }

            if (uiState.error == TunerError.RECORD_FAILED) {
                item(key = "tuner-record-error") {
                    ErrorCard(
                        title = stringResource(id = R.string.tuner_error_record_title),
                        body = stringResource(id = R.string.tuner_error_record_body),
                    )
                }
            }

            item(key = "tuner-start") {
                Button(
                    onClick = if (uiState.isRunning) onStop else onStart,
                    enabled = uiState.hasMicrophone && permission.allPermissionsGranted,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(
                            id = if (uiState.isRunning) {
                                R.string.tuner_stop
                            } else {
                                R.string.tuner_start
                            },
                        ),
                    )
                }
            }

            item(key = "tuner-note") {
                NoteCard(uiState = uiState)
            }

            item(key = "tuner-volume") {
                VolumeCard(uiState = uiState)
            }

            item(key = "tuner-instrument") {
                InstrumentCard(
                    uiState = uiState,
                    onInstrumentChanged = onInstrumentChanged,
                )
            }

            item(key = "tuner-reference") {
                ReferenceCard(
                    referenceA4 = uiState.referenceA4,
                    onReferenceChanged = onReferenceChanged,
                    onReferenceCommitted = onReferenceCommitted,
                )
            }

            item(key = "tuner-help") {
                Text(
                    text = stringResource(id = R.string.tuner_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun NoteCard(
    uiState: TunerUiState,
    modifier: Modifier = Modifier,
) {
    val note = uiState.note
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(id = R.string.tuner_note_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = note?.displayName ?: "—",
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 72.sp,
                    lineHeight = 80.sp,
                ),
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
            )
            Text(
                text = when {
                    note != null -> TunerMath.formatFrequency(note.frequencyHz)
                    uiState.isRunning -> stringResource(id = R.string.tuner_no_note)
                    else -> stringResource(id = R.string.tuner_stopped)
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))

            StatusBadge(status = uiState.status)

            if (note != null) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(
                        id = R.string.tuner_target,
                        TunerMath.formatFrequency(note.targetFrequencyHz),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            CentsNeedle(cents = note?.cents ?: 0.0, hasNote = note != null)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = note?.let { TunerMath.formatCents(it.cents) }
                    ?: stringResource(id = R.string.tuner_cents_empty),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
private fun StatusBadge(
    status: TuningStatus?,
    modifier: Modifier = Modifier,
) {
    val icon = when (status) {
        TuningStatus.IN_TUNE -> Icons.Outlined.CheckCircle
        TuningStatus.FLAT -> Icons.Outlined.KeyboardArrowDown
        TuningStatus.SHARP -> Icons.Outlined.KeyboardArrowUp
        null -> Icons.Outlined.CheckCircle
    }
    val label = when (status) {
        TuningStatus.IN_TUNE -> R.string.tuner_in_tune
        TuningStatus.FLAT -> R.string.tuner_flat
        TuningStatus.SHARP -> R.string.tuner_sharp
        null -> R.string.tuner_waiting_note
    }
    val tint = when (status) {
        TuningStatus.IN_TUNE -> MaterialTheme.colorScheme.tertiary
        TuningStatus.FLAT, TuningStatus.SHARP -> MaterialTheme.colorScheme.secondary
        null -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = stringResource(id = label),
            style = MaterialTheme.typography.titleSmall,
            color = tint,
        )
    }
}

@Composable
private fun CentsNeedle(
    cents: Double,
    hasNote: Boolean,
    modifier: Modifier = Modifier,
) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val zoneColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)
    val tickColor = MaterialTheme.colorScheme.outline
    val needleColor = if (!hasNote) {
        MaterialTheme.colorScheme.onSurfaceVariant
    } else if (TunerMath.tuningStatus(cents) == TuningStatus.IN_TUNE) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.primary
    }
    val fraction = TunerMath.needleFraction(cents)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp),
        ) {
            val centerY = size.height / 2f
            val trackHeight = 10.dp.toPx()
            val top = centerY - trackHeight / 2f

            drawRoundRect(
                color = trackColor,
                topLeft = Offset(0f, top),
                size = Size(size.width, trackHeight),
                cornerRadius = CornerRadius(trackHeight / 2f),
            )

            // Zona de afinado: ±5 cents sobre el rango total de ±50.
            val toleranceHalf = size.width * (TunerMath.CENTS_TOLERANCE / 100.0).toFloat()
            drawRect(
                color = zoneColor,
                topLeft = Offset(size.width / 2f - toleranceHalf, top),
                size = Size(toleranceHalf * 2f, trackHeight),
            )

            for (position in 0..4) {
                val x = size.width * position / 4f
                drawLine(
                    color = tickColor,
                    start = Offset(x, top - 6.dp.toPx()),
                    end = Offset(x, top + trackHeight + 6.dp.toPx()),
                    strokeWidth = 1.dp.toPx(),
                )
            }

            val needleX = size.width * fraction
            drawLine(
                color = needleColor,
                start = Offset(needleX, centerY - 22.dp.toPx()),
                end = Offset(needleX, centerY + 22.dp.toPx()),
                strokeWidth = 3.dp.toPx(),
            )
            drawCircle(
                color = needleColor,
                radius = 4.dp.toPx(),
                center = Offset(needleX, centerY),
                style = Stroke(width = 2.dp.toPx()),
            )
        }

        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "-50",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "0",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "+50",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun VolumeCard(
    uiState: TunerUiState,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(id = R.string.tuner_volume_label),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = if (uiState.hasSignal) {
                        stringResource(id = R.string.tuner_volume_ok)
                    } else {
                        stringResource(id = R.string.tuner_volume_low)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { uiState.volumeFraction.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun InstrumentCard(
    uiState: TunerUiState,
    onInstrumentChanged: (Instrument) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.tuner_instrument_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                InstrumentChip(
                    instrument = Instrument.CHROMATIC,
                    labelRes = R.string.tuner_instrument_chromatic,
                    selected = uiState.instrument == Instrument.CHROMATIC,
                    onInstrumentChanged = onInstrumentChanged,
                    modifier = Modifier.weight(1f),
                )
                InstrumentChip(
                    instrument = Instrument.GUITAR,
                    labelRes = R.string.tuner_instrument_guitar,
                    selected = uiState.instrument == Instrument.GUITAR,
                    onInstrumentChanged = onInstrumentChanged,
                    modifier = Modifier.weight(1f),
                )
                InstrumentChip(
                    instrument = Instrument.BASS,
                    labelRes = R.string.tuner_instrument_bass,
                    selected = uiState.instrument == Instrument.BASS,
                    onInstrumentChanged = onInstrumentChanged,
                    modifier = Modifier.weight(1f),
                )
            }

            if (uiState.strings.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(
                        id = R.string.tuner_strings,
                        uiState.strings.joinToString(" · ") { string -> string.label },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val nearest = uiState.nearestString
                if (nearest != null) {
                    Text(
                        text = stringResource(
                            id = R.string.tuner_nearest_string,
                            nearest.label,
                            TunerMath.formatFrequency(nearest.frequencyHz),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun InstrumentChip(
    instrument: Instrument,
    labelRes: Int,
    selected: Boolean,
    onInstrumentChanged: (Instrument) -> Unit,
    modifier: Modifier = Modifier,
) {
    FilterChip(
        selected = selected,
        onClick = { onInstrumentChanged(instrument) },
        label = {
            Text(
                text = stringResource(id = labelRes),
                maxLines = 1,
            )
        },
        modifier = modifier,
    )
}

@Composable
private fun ReferenceCard(
    referenceA4: Double,
    onReferenceChanged: (Double) -> Unit,
    onReferenceCommitted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.tuner_reference_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(
                    id = R.string.tuner_reference_value,
                    TunerMath.formatFrequency(referenceA4),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            Slider(
                value = referenceA4.toFloat(),
                onValueChange = { value -> onReferenceChanged(value.roundToInt().toDouble()) },
                onValueChangeFinished = onReferenceCommitted,
                valueRange = TunerMath.MIN_A4_HZ.toFloat()..TunerMath.MAX_A4_HZ.toFloat(),
                steps = (TunerMath.MAX_A4_HZ - TunerMath.MIN_A4_HZ - 1).toInt(),
            )
            Text(
                text = stringResource(id = R.string.tuner_reference_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ErrorCard(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.error,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
