package com.alexandersv010.asvtools.feature.sensors.altimeter

import android.Manifest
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.TrendingFlat
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.permissions.rememberPermissionsRequest
import com.alexandersv010.asvtools.core.ui.relativeTimeText
import com.alexandersv010.asvtools.data.local.entity.PressureReadingEntity

/**
 * Altímetro y barómetro.
 *
 * Muestra la altitud barométrica con su referencia, la presión en dos unidades,
 * la tendencia y una gráfica de los últimos minutos. El GPS solo ajusta la
 * referencia: la pantalla funciona sin ubicación y sin barómetro.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AltimeterScreen(
    uiState: AltimeterUiState,
    onBack: () -> Unit,
    onScreenVisible: () -> Unit,
    onScreenHidden: () -> Unit,
    onNoteChanged: (String) -> Unit,
    onSaveReading: () -> Unit,
    onToggleRecording: () -> Unit,
    onSeaLevelChanged: (Double) -> Unit,
    onAdjustWithGps: () -> Unit,
    onRefreshGps: () -> Unit,
    onDeleteReading: (PressureReadingEntity) -> Unit,
    onConfirmDelete: () -> Unit,
    onDismissDelete: () -> Unit,
    onRequestDeleteAll: () -> Unit,
    onConfirmDeleteAll: () -> Unit,
    onDismissDeleteAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val permissions = rememberPermissionsRequest(
        permissions = listOf(Manifest.permission.ACCESS_FINE_LOCATION),
    )

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        onScreenVisible()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        onScreenHidden()
    }

    DisposableEffect(Unit) {
        onDispose { onScreenHidden() }
    }

    LaunchedEffect(permissions.allPermissionsGranted) {
        onRefreshGps()
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.altimeter_title)) },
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
            item(key = "altimeter-intro") {
                Text(
                    text = stringResource(id = R.string.altimeter_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (!uiState.hasBarometer) {
                item(key = "altimeter-no-barometer") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Icon(
                                imageVector = Icons.Outlined.Warning,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(id = R.string.altimeter_no_barometer_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(id = R.string.altimeter_no_barometer_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                item(key = "altimeter-headline") {
                    AltitudeCard(uiState = uiState)
                }

                item(key = "altimeter-chart") {
                    PressureChartCard(samples = uiState.samples)
                }
            }

            item(key = "altimeter-gps") {
                GpsCard(
                    uiState = uiState,
                    hasPermission = permissions.allPermissionsGranted,
                    onRequestPermission = permissions.onRequestPermissions,
                    onAdjustWithGps = onAdjustWithGps,
                )
            }

            if (uiState.hasBarometer) {
                item(key = "altimeter-reference") {
                    ReferenceCard(
                        seaLevelHpa = uiState.seaLevelHpa,
                        onSeaLevelChanged = onSeaLevelChanged,
                    )
                }

                item(key = "altimeter-recording") {
                    RecordingCard(
                        uiState = uiState,
                        onNoteChanged = onNoteChanged,
                        onSaveReading = onSaveReading,
                        onToggleRecording = onToggleRecording,
                    )
                }
            }

            item(key = "altimeter-history-header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(id = R.string.altimeter_history_title),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = onRequestDeleteAll,
                        enabled = uiState.history.isNotEmpty(),
                    ) {
                        Text(text = stringResource(id = R.string.altimeter_history_delete_all))
                    }
                }
            }

            if (uiState.history.isEmpty()) {
                item(key = "altimeter-history-empty") {
                    Text(
                        text = stringResource(id = R.string.altimeter_history_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(items = uiState.history, key = { reading -> reading.id }) { reading ->
                    HistoryRow(
                        reading = reading,
                        onDelete = { onDeleteReading(reading) },
                    )
                }
            }
        }
    }

    val deleteTarget = uiState.deleteTarget
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = onDismissDelete,
            title = { Text(text = stringResource(id = R.string.altimeter_delete_title)) },
            text = { Text(text = stringResource(id = R.string.altimeter_delete_message)) },
            confirmButton = {
                TextButton(onClick = onConfirmDelete) {
                    Text(text = stringResource(id = R.string.altimeter_delete_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDelete) {
                    Text(text = stringResource(id = R.string.altimeter_delete_cancel))
                }
            },
        )
    }

    if (uiState.confirmDeleteAll) {
        AlertDialog(
            onDismissRequest = onDismissDeleteAll,
            title = { Text(text = stringResource(id = R.string.altimeter_delete_all_title)) },
            text = {
                Text(
                    text = stringResource(
                        id = R.string.altimeter_delete_all_message,
                        uiState.history.size,
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmDeleteAll) {
                    Text(text = stringResource(id = R.string.altimeter_delete_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDeleteAll) {
                    Text(text = stringResource(id = R.string.altimeter_delete_cancel))
                }
            },
        )
    }
}

@Composable
private fun AltitudeCard(
    uiState: AltimeterUiState,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.altimeter_altitude_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (uiState.hasReading) {
                    AltimeterMath.formatAltitude(uiState.altitudeM)
                } else {
                    stringResource(id = R.string.altimeter_waiting)
                },
                style = MaterialTheme.typography.displaySmall,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (uiState.hasReading) {
                    "${AltimeterMath.formatHpa(uiState.pressureHpa)} · " +
                        AltimeterMath.formatMmHg(uiState.pressureHpa)
                } else {
                    stringResource(id = R.string.altimeter_pressure_waiting)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(12.dp))
            TrendRow(uiState = uiState)
        }
    }
}

@Composable
private fun TrendRow(
    uiState: AltimeterUiState,
    modifier: Modifier = Modifier,
) {
    val (icon, labelRes, tint) = when (uiState.trend) {
        PressureTrend.RISING -> Triple(
            Icons.Outlined.TrendingUp,
            R.string.altimeter_trend_rising,
            MaterialTheme.colorScheme.primary,
        )

        PressureTrend.FALLING -> Triple(
            Icons.Outlined.TrendingDown,
            R.string.altimeter_trend_falling,
            MaterialTheme.colorScheme.secondary,
        )

        PressureTrend.STORM -> Triple(
            Icons.Outlined.Warning,
            R.string.altimeter_trend_storm,
            MaterialTheme.colorScheme.error,
        )

        PressureTrend.STEADY -> Triple(
            Icons.Outlined.TrendingFlat,
            R.string.altimeter_trend_steady,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint)
        Text(
            text = stringResource(id = labelRes),
            style = MaterialTheme.typography.bodyMedium,
            color = tint,
            modifier = Modifier.weight(1f),
        )
        val rate = AltimeterMath.formatTrendRate(uiState.trendRateHpaPerHour)
        if (rate != null) {
            Text(
                text = rate,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun PressureChartCard(
    samples: List<PressureSample>,
    modifier: Modifier = Modifier,
) {
    val window = remember(samples) {
        AltimeterMath.windowSamples(samples, System.currentTimeMillis())
    }
    val lineColor = MaterialTheme.colorScheme.primary
    val accent = MaterialTheme.colorScheme.tertiary

    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.altimeter_chart_title),
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (window.size < 2) {
                Text(
                    text = stringResource(id = R.string.altimeter_chart_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                return@Column
            }

            val minimum = window.minOf { sample -> sample.pressureHpa }
            val maximum = window.maxOf { sample -> sample.pressureHpa }

            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = AltimeterMath.formatHpa(maximum),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = AltimeterMath.formatHpa(minimum),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
            ) {
                val pad = 8.dp.toPx()
                val startTime = window.first().atMillis
                val span = (window.last().atMillis - startTime).coerceAtLeast(1L)
                val range = (maximum - minimum).coerceAtLeast(0.5)
                val usableWidth = (size.width - 2 * pad).coerceAtLeast(1f)
                val usableHeight = (size.height - 2 * pad).coerceAtLeast(1f)

                fun xOf(sample: PressureSample): Float =
                    pad + usableWidth * ((sample.atMillis - startTime).toFloat() / span)

                fun yOf(sample: PressureSample): Float =
                    size.height - pad -
                        usableHeight * ((sample.pressureHpa - minimum) / range).toFloat()

                val path = Path()
                window.forEachIndexed { index, sample ->
                    if (index == 0) {
                        path.moveTo(xOf(sample), yOf(sample))
                    } else {
                        path.lineTo(xOf(sample), yOf(sample))
                    }
                }
                drawPath(
                    path = path,
                    color = lineColor,
                    style = Stroke(
                        width = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
                val last = window.last()
                drawCircle(
                    color = accent,
                    radius = 3.dp.toPx(),
                    center = Offset(xOf(last), yOf(last)),
                )
            }
        }
    }
}

@Composable
private fun GpsCard(
    uiState: AltimeterUiState,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onAdjustWithGps: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.altimeter_gps_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))

            val gpsAltitude = uiState.gpsAltitudeM
            Text(
                text = if (gpsAltitude != null) {
                    AltimeterMath.formatAltitude(gpsAltitude)
                } else {
                    stringResource(id = R.string.altimeter_gps_missing)
                },
                style = MaterialTheme.typography.titleLarge,
                color = if (gpsAltitude != null) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            val accuracy = uiState.gpsAccuracyM
            if (gpsAltitude != null && accuracy != null) {
                Text(
                    text = stringResource(
                        id = R.string.altimeter_gps_accuracy,
                        AltimeterMath.formatAltitude(accuracy.toDouble()),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (!hasPermission) {
                Spacer(modifier = Modifier.height(8.dp))
                Button(onClick = onRequestPermission) {
                    Text(text = stringResource(id = R.string.altimeter_gps_permission))
                }
            } else if (uiState.canAdjustWithGps) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = onAdjustWithGps) {
                    Text(text = stringResource(id = R.string.altimeter_gps_adjust))
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(id = R.string.altimeter_gps_adjust_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ReferenceCard(
    seaLevelHpa: Double,
    onSeaLevelChanged: (Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    var text by rememberSaveable { mutableStateOf(AltimeterMath.formatHpaValue(seaLevelHpa)) }
    var applied by rememberSaveable { mutableStateOf(seaLevelHpa) }

    // La referencia puede cambiar desde el GPS: se refleja en el campo.
    LaunchedEffect(seaLevelHpa) {
        if (seaLevelHpa != applied) {
            applied = seaLevelHpa
            text = AltimeterMath.formatHpaValue(seaLevelHpa)
        }
    }

    val parsed = AltimeterMath.parsePressure(text)
    val valid = parsed != null && AltimeterMath.isValidPressure(parsed)

    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.altimeter_reference_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(id = R.string.altimeter_reference_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = text,
                onValueChange = { value -> text = value },
                label = { Text(text = stringResource(id = R.string.altimeter_reference_label)) },
                singleLine = true,
                isError = !valid,
                supportingText = if (!valid) {
                    {
                        Text(text = stringResource(id = R.string.altimeter_reference_error))
                    }
                } else {
                    null
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        val value = parsed ?: return@Button
                        applied = value
                        onSeaLevelChanged(value)
                    },
                    enabled = valid,
                ) {
                    Text(text = stringResource(id = R.string.altimeter_reference_apply))
                }
                OutlinedButton(
                    onClick = {
                        applied = AltimeterMath.STANDARD_SEA_LEVEL_HPA
                        text = AltimeterMath.formatHpaValue(applied)
                        onSeaLevelChanged(applied)
                    },
                ) {
                    Text(text = stringResource(id = R.string.altimeter_reference_default))
                }
            }
        }
    }
}

@Composable
private fun RecordingCard(
    uiState: AltimeterUiState,
    onNoteChanged: (String) -> Unit,
    onSaveReading: () -> Unit,
    onToggleRecording: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.altimeter_recording_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = uiState.note,
                onValueChange = onNoteChanged,
                label = { Text(text = stringResource(id = R.string.altimeter_recording_note)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onSaveReading,
                    enabled = uiState.hasReading,
                ) {
                    Text(text = stringResource(id = R.string.altimeter_recording_save))
                }
                OutlinedButton(onClick = onToggleRecording) {
                    Text(
                        text = stringResource(
                            id = if (uiState.isRecording) {
                                R.string.altimeter_recording_stop
                            } else {
                                R.string.altimeter_recording_start
                            },
                        ),
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(id = R.string.altimeter_recording_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun HistoryRow(
    reading: PressureReadingEntity,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, end = 4.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = reading.note.ifBlank {
                        stringResource(id = R.string.altimeter_history_untitled)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = "${AltimeterMath.formatHpa(reading.pressureHpa)} · " +
                        stringResource(
                            id = R.string.altimeter_history_altitude,
                            AltimeterMath.formatAltitude(reading.altitudeM),
                        ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = relativeTimeText(reading.recordedAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = stringResource(id = R.string.altimeter_delete_action),
                )
            }
        }
    }
}
