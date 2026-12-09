package com.alexandersv010.asvtools.feature.sensors.bubble

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.SensorsOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.alexandersv010.asvtools.R
import kotlin.math.roundToInt

/**
 * Nivel de burbuja.
 *
 * Pinta un círculo con la burbuja, dos cruces y el centro. La lectura usa la
 * gravedad del móvil; la calibración y los ajustes se guardan en DataStore.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BubbleLevelScreen(
    uiState: BubbleUiState,
    onBack: () -> Unit,
    onScreenVisible: () -> Unit,
    onScreenHidden: () -> Unit,
    onCalibrate: () -> Unit,
    onResetZero: () -> Unit,
    onSensitivityChanged: (Int) -> Unit,
    onFeedbackChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        onScreenVisible()
    }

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
                title = { Text(text = stringResource(id = R.string.bubble_title)) },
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
            item(key = "bubble-intro") {
                Text(
                    text = stringResource(id = R.string.bubble_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (!uiState.hasSensor) {
                item(key = "bubble-no-sensor") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Icon(
                                imageVector = Icons.Outlined.SensorsOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(id = R.string.bubble_no_sensor_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(id = R.string.bubble_no_sensor_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                item(key = "bubble-circle") {
                    BubbleCanvas(uiState = uiState)
                }

                item(key = "bubble-status") {
                    Text(
                        text = when {
                            !uiState.hasReading -> stringResource(id = R.string.bubble_waiting)
                            uiState.centered -> stringResource(id = R.string.bubble_centered)
                            else -> stringResource(id = R.string.bubble_off_center)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = if (uiState.centered) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                item(key = "bubble-readings") {
                    BubbleReadings(uiState = uiState)
                }

                item(key = "bubble-settings") {
                    BubbleSettingsCard(
                        uiState = uiState,
                        onSensitivityChanged = onSensitivityChanged,
                        onFeedbackChanged = onFeedbackChanged,
                    )
                }

                item(key = "bubble-calibration") {
                    BubbleCalibrationCard(
                        uiState = uiState,
                        onCalibrate = onCalibrate,
                        onResetZero = onResetZero,
                    )
                }

                item(key = "bubble-help") {
                    Column {
                        Text(
                            text = stringResource(id = R.string.bubble_help_title),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(id = R.string.bubble_help_body),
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
private fun BubbleCanvas(
    uiState: BubbleUiState,
    modifier: Modifier = Modifier,
) {
    val outline = MaterialTheme.colorScheme.outline
    val ring = MaterialTheme.colorScheme.outlineVariant
    val bubbleColor = if (uiState.centered) {
        MaterialTheme.colorScheme.tertiary
    } else {
        MaterialTheme.colorScheme.primary
    }

    val point = BubbleMath.bubblePoint(
        TiltReading(
            pitchDegrees = uiState.adjustedPitchDegrees,
            rollDegrees = uiState.adjustedRollDegrees,
        ),
    )
    val bubbleX by animateFloatAsState(
        targetValue = point.x,
        animationSpec = tween(durationMillis = 120),
        label = "bubbleX",
    )
    val bubbleY by animateFloatAsState(
        targetValue = point.y,
        animationSpec = tween(durationMillis = 120),
        label = "bubbleY",
    )
    val toleranceFraction = (
        uiState.toleranceDegrees / BubbleMath.MAX_DISPLAY_ANGLE_DEGREES
        ).coerceIn(0.08f, 0.45f)

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .padding(4.dp),
    ) {
        val stroke = 2.dp.toPx()
        val radius = size.minDimension / 2f - stroke
        val center = Offset(size.width / 2f, size.height / 2f)

        drawCircle(
            color = ring,
            radius = radius * 2f / 3f,
            center = center,
            style = Stroke(1.dp.toPx()),
        )
        drawCircle(
            color = ring,
            radius = radius / 3f,
            center = center,
            style = Stroke(1.dp.toPx()),
        )
        drawLine(
            color = ring,
            start = Offset(center.x - radius, center.y),
            end = Offset(center.x + radius, center.y),
            strokeWidth = 1.dp.toPx(),
        )
        drawLine(
            color = ring,
            start = Offset(center.x, center.y - radius),
            end = Offset(center.x, center.y + radius),
            strokeWidth = 1.dp.toPx(),
        )
        drawCircle(color = outline, radius = radius, center = center, style = Stroke(stroke))

        drawCircle(
            color = bubbleColor.copy(alpha = 0.6f),
            radius = radius * toleranceFraction,
            center = center,
            style = Stroke(2.dp.toPx()),
        )

        val bubbleRadius = (radius * 0.11f).coerceAtLeast(10.dp.toPx())
        val maxOffset = (radius - bubbleRadius - 4.dp.toPx()).coerceAtLeast(0f)
        val bubbleCenter = Offset(
            x = center.x + bubbleX * maxOffset,
            y = center.y + bubbleY * maxOffset,
        )
        drawCircle(color = bubbleColor, radius = bubbleRadius, center = bubbleCenter)
        drawCircle(
            color = Color.White.copy(alpha = 0.5f),
            radius = bubbleRadius * 0.3f,
            center = Offset(
                x = bubbleCenter.x - bubbleRadius * 0.25f,
                y = bubbleCenter.y - bubbleRadius * 0.25f,
            ),
        )
    }
}

@Composable
private fun BubbleReadings(
    uiState: BubbleUiState,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ReadingColumn(
            label = stringResource(id = R.string.bubble_axis_x),
            value = BubbleMath.formatDegrees(uiState.adjustedRollDegrees),
            modifier = Modifier.weight(1f),
        )
        ReadingColumn(
            label = stringResource(id = R.string.bubble_axis_y),
            value = BubbleMath.formatDegrees(uiState.adjustedPitchDegrees),
            modifier = Modifier.weight(1f),
        )
        ReadingColumn(
            label = stringResource(id = R.string.bubble_total),
            value = BubbleMath.formatDegrees(uiState.adjustedTotalDegrees),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ReadingColumn(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun BubbleSettingsCard(
    uiState: BubbleUiState,
    onSensitivityChanged: (Int) -> Unit,
    onFeedbackChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.bubble_settings_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(id = R.string.bubble_sensitivity),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = stringResource(
                    id = R.string.bubble_sensitivity_value,
                    uiState.sensitivity,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Slider(
                value = uiState.sensitivity.toFloat(),
                onValueChange = { value -> onSensitivityChanged(value.roundToInt()) },
                valueRange = BubbleMath.MIN_SENSITIVITY.toFloat()..BubbleMath.MAX_SENSITIVITY.toFloat(),
                steps = BubbleMath.MAX_SENSITIVITY - BubbleMath.MIN_SENSITIVITY - 1,
            )
            Text(
                text = stringResource(id = R.string.bubble_sensitivity_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(id = R.string.bubble_feedback),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = stringResource(id = R.string.bubble_feedback_help),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = uiState.feedbackEnabled,
                    onCheckedChange = onFeedbackChanged,
                )
            }
        }
    }
}

@Composable
private fun BubbleCalibrationCard(
    uiState: BubbleUiState,
    onCalibrate: () -> Unit,
    onResetZero: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.bubble_calibration_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(id = R.string.bubble_calibrate_help),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onCalibrate,
                enabled = uiState.hasReading,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(id = R.string.bubble_calibrate))
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onResetZero,
                enabled = uiState.hasZero,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(id = R.string.bubble_reset_zero))
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = if (uiState.hasZero) {
                    stringResource(
                        id = R.string.bubble_zero_active,
                        BubbleMath.formatDegrees(uiState.zeroRollDegrees),
                        BubbleMath.formatDegrees(uiState.zeroPitchDegrees),
                    )
                } else {
                    stringResource(id = R.string.bubble_zero_none)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
