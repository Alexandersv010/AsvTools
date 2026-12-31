package com.alexandersv010.asvtools.feature.sensors.metaldetector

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
import androidx.compose.material.icons.outlined.SensorsOff
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import kotlinx.coroutines.delay
import kotlin.math.max

/**
 * Detector de metales con el magnetómetro.
 *
 * Muestra la magnitud total en µT, los niveles nada / cerca / muy cerca, la
 * curva de los últimos 60 s y vibra al pasar el umbral. Si el móvil no tiene
 * magnetómetro, lo explica con claridad.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MetalDetectorScreen(
    uiState: MetalDetectorUiState,
    onBack: () -> Unit,
    onScreenVisible: () -> Unit,
    onScreenHidden: () -> Unit,
    onThresholdChanged: (Float) -> Unit,
    onSetReference: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { onScreenVisible() }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { onScreenHidden() }
    DisposableEffect(Unit) {
        onDispose { onScreenHidden() }
    }

    var flash by remember { mutableStateOf(false) }
    LaunchedEffect(uiState.alertPulse) {
        if (uiState.alertPulse > 0) {
            flash = true
            delay(450)
            flash = false
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.metal_detector_title)) },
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
            item(key = "metal-intro") {
                Text(
                    text = stringResource(id = R.string.metal_detector_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (!uiState.hasSensor) {
                item(key = "metal-no-sensor") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Icon(
                                imageVector = Icons.Outlined.SensorsOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(id = R.string.metal_detector_no_sensor_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(id = R.string.metal_detector_no_sensor_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                item(key = "metal-readout") {
                    MetalReadoutCard(uiState = uiState, flash = flash)
                }

                item(key = "metal-curve") {
                    MetalCurveCard(uiState = uiState)
                }

                item(key = "metal-threshold") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = stringResource(id = R.string.metal_detector_threshold_title),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = stringResource(
                                    id = R.string.metal_detector_threshold_value,
                                    MetalDetectorMath.formatMicroteslas(uiState.thresholdUt.toDouble()),
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Slider(
                                value = uiState.thresholdUt,
                                onValueChange = { value ->
                                    val fraction = (value - MetalDetectorMath.MIN_THRESHOLD_UT.toFloat()) /
                                        (MetalDetectorMath.MAX_THRESHOLD_UT.toFloat() -
                                            MetalDetectorMath.MIN_THRESHOLD_UT.toFloat())
                                    onThresholdChanged(
                                        MetalDetectorMath.thresholdFromFraction(fraction).toFloat(),
                                    )
                                },
                                valueRange = MetalDetectorMath.MIN_THRESHOLD_UT.toFloat()..
                                    MetalDetectorMath.MAX_THRESHOLD_UT.toFloat(),
                                steps = (
                                    (MetalDetectorMath.MAX_THRESHOLD_UT -
                                        MetalDetectorMath.MIN_THRESHOLD_UT) /
                                        MetalDetectorMath.THRESHOLD_STEP_UT
                                    ).toInt() - 1,
                            )
                            Text(
                                text = stringResource(id = R.string.metal_detector_threshold_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                item(key = "metal-actions") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Button(
                                onClick = onSetReference,
                                enabled = uiState.hasReading,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(text = stringResource(id = R.string.metal_detector_set_reference))
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = onReset,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(text = stringResource(id = R.string.metal_detector_reset))
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                text = if (uiState.referenceUt != null) {
                                    stringResource(
                                        id = R.string.metal_detector_reference_active,
                                        MetalDetectorMath.formatMicroteslas(
                                            uiState.referenceUt.toDouble(),
                                        ),
                                    )
                                } else {
                                    stringResource(id = R.string.metal_detector_reference_none)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                item(key = "metal-help") {
                    Column {
                        Text(
                            text = stringResource(id = R.string.metal_detector_help_title),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(id = R.string.metal_detector_help_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetalReadoutCard(
    uiState: MetalDetectorUiState,
    flash: Boolean,
    modifier: Modifier = Modifier,
) {
    val container = when {
        flash || uiState.proximity == MetalProximity.VERY_NEAR ->
            MaterialTheme.colorScheme.errorContainer

        uiState.proximity == MetalProximity.NEAR ->
            MaterialTheme.colorScheme.tertiaryContainer

        else -> MaterialTheme.colorScheme.surface
    }
    val content = when {
        flash || uiState.proximity == MetalProximity.VERY_NEAR ->
            MaterialTheme.colorScheme.onErrorContainer

        uiState.proximity == MetalProximity.NEAR ->
            MaterialTheme.colorScheme.onTertiaryContainer

        else -> MaterialTheme.colorScheme.onSurface
    }
    val proximityText = when (uiState.proximity) {
        MetalProximity.NONE -> stringResource(id = R.string.metal_detector_level_none)
        MetalProximity.NEAR -> stringResource(id = R.string.metal_detector_level_near)
        MetalProximity.VERY_NEAR -> stringResource(id = R.string.metal_detector_level_very_near)
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = container, contentColor = content),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(id = R.string.metal_detector_magnitude),
                style = MaterialTheme.typography.labelMedium,
            )
            Text(
                text = if (uiState.hasReading) {
                    MetalDetectorMath.formatMicroteslas(uiState.magnitudeUt.toDouble())
                } else {
                    stringResource(id = R.string.metal_detector_waiting)
                },
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(
                    id = R.string.metal_detector_delta_value,
                    MetalDetectorMath.formatDelta(uiState.deltaUt.toDouble()),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = {
                    MetalDetectorMath.levelFraction(
                        uiState.deltaUt.toDouble(),
                        uiState.thresholdUt.toDouble(),
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp),
                color = when (uiState.proximity) {
                    MetalProximity.NONE -> MaterialTheme.colorScheme.primary
                    MetalProximity.NEAR -> MaterialTheme.colorScheme.tertiary
                    MetalProximity.VERY_NEAR -> MaterialTheme.colorScheme.error
                },
                trackColor = content.copy(alpha = 0.15f),
                strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
            )
            Text(
                text = proximityText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            if (uiState.alertActive) {
                Text(
                    text = stringResource(id = R.string.metal_detector_alert_visual),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun MetalCurveCard(
    uiState: MetalDetectorUiState,
    modifier: Modifier = Modifier,
) {
    val grid = MaterialTheme.colorScheme.outlineVariant
    val lineColor = MaterialTheme.colorScheme.primary
    val thresholdColor = MaterialTheme.colorScheme.error
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.metal_detector_curve_title),
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
            ) {
                val width = size.width
                val height = size.height
                if (width <= 1f || height <= 1f) return@Canvas
                for (index in 0..3) {
                    val y = height * index / 3f
                    drawLine(
                        color = grid,
                        start = Offset(0f, y),
                        end = Offset(width, y),
                        strokeWidth = 1f,
                    )
                }
                val threshold = uiState.thresholdUt
                val maxDelta = max(
                    threshold * 2f,
                    uiState.samples.maxOfOrNull { sample -> sample.deltaUt } ?: 0f,
                ).coerceAtLeast(1f)
                val thresholdY = height * (1f - (threshold / maxDelta).coerceIn(0f, 1f))
                drawLine(
                    color = thresholdColor,
                    start = Offset(0f, thresholdY),
                    end = Offset(width, thresholdY),
                    strokeWidth = 2f,
                )
                val samples = uiState.samples
                if (samples.size >= 2) {
                    val now = uiState.nowMs
                    val window = MetalDetectorMath.CURVE_WINDOW_MS.toFloat()
                    val path = Path()
                    samples.forEachIndexed { index, sample ->
                        val age = (now - sample.timestamp).coerceIn(0L, MetalDetectorMath.CURVE_WINDOW_MS)
                        val x = width * (1f - age.toFloat() / window)
                        val y = height * (1f - (sample.deltaUt / maxDelta).coerceIn(0f, 1f))
                        if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    drawPath(path = path, color = lineColor, style = Stroke(width = 2.5f))
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(id = R.string.metal_detector_curve_window),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(
                        id = R.string.metal_detector_curve_threshold,
                        MetalDetectorMath.formatMicroteslas(uiState.thresholdUt.toDouble()),
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = thresholdColor,
                )
            }
            if (uiState.samples.size < 2) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(id = R.string.metal_detector_curve_waiting),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
