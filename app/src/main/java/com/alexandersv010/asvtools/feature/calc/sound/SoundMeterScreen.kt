package com.alexandersv010.asvtools.feature.calc.sound

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.OutlinedCard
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.permissions.AsvToolsPermissions
import com.alexandersv010.asvtools.core.permissions.PermissionsExplanationDialog
import com.alexandersv010.asvtools.core.permissions.rememberPermissionsRequest
import com.alexandersv010.asvtools.feature.calc.StatsSnapshot
import com.alexandersv010.asvtools.feature.calc.formatNumber

/**
 * Sonómetro aproximado con el micrófono.
 *
 * La captura solo existe entre Iniciar y Parar, y se corta al pausar o salir.
 * La pantalla no guarda audio: solo pinta el nivel que calcula el ViewModel.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundMeterScreen(
    uiState: SoundMeterUiState,
    onBack: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onResetStats: () -> Unit,
    onCalibrationChanged: (Double) -> Unit,
    onScreenHidden: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val permission = rememberPermissionsRequest(AsvToolsPermissions.microphone)
    var showExplanation by rememberSaveable { mutableStateOf(false) }
    var askedOnEntry by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!permission.allPermissionsGranted && !askedOnEntry) {
            askedOnEntry = true
            showExplanation = true
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        onScreenHidden()
    }

    DisposableEffect(Unit) {
        onDispose { onScreenHidden() }
    }

    if (showExplanation) {
        PermissionsExplanationDialog(
            titleRes = R.string.sound_permission_explanation_title,
            messageRes = R.string.sound_permission_explanation_body,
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
                title = { Text(text = stringResource(id = R.string.sound_title)) },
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
            item(key = "sound-intro") {
                Text(
                    text = stringResource(id = R.string.sound_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (!uiState.hasMicrophone) {
                item(key = "sound-no-mic") {
                    ErrorCard(
                        title = stringResource(id = R.string.sound_no_microphone_title),
                        body = stringResource(id = R.string.sound_no_microphone_body),
                    )
                }
            } else if (!permission.allPermissionsGranted) {
                item(key = "sound-permission") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = stringResource(id = R.string.sound_permission_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(
                                    id = if (permission.shouldShowRationale) {
                                        R.string.sound_permission_rationale
                                    } else {
                                        R.string.sound_permission_body
                                    },
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(onClick = { showExplanation = true }) {
                                Text(text = stringResource(id = R.string.sound_permission_grant))
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedButton(onClick = { openAppSettings(context) }) {
                                Text(text = stringResource(id = R.string.sound_permission_settings))
                            }
                        }
                    }
                }
            } else {
                uiState.error?.let { error ->
                    item(key = "sound-error") {
                        ErrorCard(
                            title = stringResource(id = R.string.sound_error_title),
                            body = stringResource(
                                id = when (error) {
                                    SoundMeterError.PERMISSION_DENIED -> {
                                        R.string.sound_error_permission
                                    }

                                    SoundMeterError.RECORD_FAILED -> R.string.sound_error_body
                                },
                            ),
                        )
                    }
                }

                item(key = "sound-reading") {
                    SoundReadingCard(uiState = uiState)
                }

                item(key = "sound-chart") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = stringResource(id = R.string.sound_chart_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            SoundChart(samples = uiState.samples)
                            Text(
                                text = stringResource(id = R.string.sound_chart_axis),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                item(key = "sound-stats") {
                    StatsCard(stats = uiState.stats)
                }

                item(key = "sound-controls") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = if (uiState.isRunning) onStop else onStart,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = stringResource(
                                    id = if (uiState.isRunning) {
                                        R.string.sound_stop
                                    } else {
                                        R.string.sound_start
                                    },
                                ),
                            )
                        }
                        OutlinedButton(
                            onClick = onResetStats,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !uiState.stats.isEmpty,
                        ) {
                            Text(text = stringResource(id = R.string.sound_reset))
                        }
                    }
                }

                item(key = "sound-calibration") {
                    CalibrationCard(
                        offset = uiState.calibrationOffset,
                        onCalibrationChanged = onCalibrationChanged,
                    )
                }

                item(key = "sound-note") {
                    Text(
                        text = stringResource(id = R.string.sound_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                item(key = "sound-background-note") {
                    Text(
                        text = stringResource(id = R.string.sound_capture_stopped),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SoundReadingCard(
    uiState: SoundMeterUiState,
    modifier: Modifier = Modifier,
) {
    val level = uiState.levelDb
    val band = level?.let { value -> soundBand(value) }
    val color = when (band) {
        SoundBand.QUIET -> QuietColor
        SoundBand.MODERATE -> ModerateColor
        SoundBand.LOUD -> LoudColor
        null -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val bandLabel = when (band) {
        SoundBand.QUIET -> stringResource(id = R.string.sound_band_quiet)
        SoundBand.MODERATE -> stringResource(id = R.string.sound_band_moderate)
        SoundBand.LOUD -> stringResource(id = R.string.sound_band_loud)
        null -> if (uiState.isRunning) {
            stringResource(id = R.string.sound_waiting)
        } else {
            stringResource(id = R.string.sound_stopped)
        }
    }
    val bandHint = when (band) {
        SoundBand.QUIET -> stringResource(id = R.string.sound_band_hint_quiet)
        SoundBand.MODERATE -> stringResource(id = R.string.sound_band_hint_moderate)
        SoundBand.LOUD -> stringResource(id = R.string.sound_band_hint_loud)
        null -> stringResource(id = R.string.sound_band_hint_none)
    }

    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(id = R.string.sound_reading_label),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = level?.let { value -> formatNumber(value, 0) } ?: "—",
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = color,
                )
                Text(
                    text = " dB",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Medium,
                    color = color,
                    modifier = Modifier.padding(bottom = 10.dp),
                )
            }
            Text(
                text = bandLabel,
                style = MaterialTheme.typography.titleMedium,
                color = color,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = bandHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SoundChart(
    samples: List<Double>,
    modifier: Modifier = Modifier,
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val dotColor = when (samples.lastOrNull()?.let { value -> soundBand(value) }) {
        SoundBand.QUIET -> QuietColor
        SoundBand.MODERATE -> ModerateColor
        SoundBand.LOUD -> LoudColor
        null -> lineColor
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(150.dp),
    ) {
        val top = 8.dp.toPx()
        val bottom = 8.dp.toPx()
        val chartHeight = size.height - top - bottom

        repeat(3) { index ->
            val y = top + chartHeight * (index + 1) / 4f
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx(),
            )
        }

        if (samples.isEmpty()) return@Canvas

        val step = size.width / (SOUND_WINDOW_BLOCKS - 1).toFloat()
        val slot = SOUND_WINDOW_BLOCKS - samples.size
        val path = Path()

        samples.forEachIndexed { index, level ->
            val x = (slot + index) * step
            val y = top + chartHeight * (1f - soundChartFraction(level))
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }

        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
        )

        val lastX = (slot + samples.size - 1) * step
        val lastY = top + chartHeight * (1f - soundChartFraction(samples.last()))
        drawCircle(color = dotColor, radius = 4.dp.toPx(), center = Offset(lastX, lastY))
    }
}

@Composable
private fun StatsCard(
    stats: StatsSnapshot,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.sound_stats_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile(
                    label = stringResource(id = R.string.sound_stat_min),
                    value = statValue(stats.minimum),
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    label = stringResource(id = R.string.sound_stat_mean),
                    value = statValue(stats.mean),
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatTile(
                    label = stringResource(id = R.string.sound_stat_max),
                    value = statValue(stats.maximum),
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    label = stringResource(id = R.string.sound_stat_peak),
                    value = statValue(stats.peak),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    OutlinedCard(modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun statValue(value: Double?): String =
    value?.let { db -> "${formatNumber(db, 0)} dB" } ?: "—"

@Composable
private fun CalibrationCard(
    offset: Double,
    onCalibrationChanged: (Double) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.sound_calibration_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(
                    id = R.string.sound_calibration_value,
                    formatSignedDb(offset),
                ),
                style = MaterialTheme.typography.titleMedium,
            )
            Slider(
                value = offset.toFloat(),
                onValueChange = { value -> onCalibrationChanged(value.toDouble()) },
                valueRange = SOUND_CALIBRATION_MIN_DB.toFloat()..SOUND_CALIBRATION_MAX_DB.toFloat(),
                steps = 59,
            )
            Text(
                text = stringResource(id = R.string.sound_calibration_body),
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
    Card(
        modifier = modifier.fillMaxWidth(),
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
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}

private fun formatSignedDb(value: Double): String {
    val rounded = formatNumber(value, 0)
    return if (value > 0) "+$rounded" else rounded
}

private fun openAppSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

private val QuietColor = Color(0xFF2E7D32)
private val ModerateColor = Color(0xFFEF6C00)
private val LoudColor = Color(0xFFC62828)
