package com.alexandersv010.asvtools.feature.compass

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.WindowManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.ui.relativeTimeText
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Brújula de AsvTools.
 *
 * La rosa gira con interpolación angular corta para no dar el salto de 359° a
 * 0°. Los sensores se activan en `ON_RESUME` y se paran en `ON_PAUSE` y al
 * salir. La pantalla puede mantenerse encendida con FLAG_KEEP_SCREEN_ON.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompassScreen(
    uiState: CompassUiState,
    onBack: () -> Unit,
    onScreenVisible: () -> Unit,
    onScreenHidden: () -> Unit,
    onTrueNorthChanged: (Boolean) -> Unit,
    onKeepScreenOnChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activity = LocalContext.current.findActivity()
    val animatedHeading = rememberSmoothHeading(
        target = if (uiState.hasReading) uiState.headingDegrees else 0f,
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

    DisposableEffect(uiState.keepScreenOn, activity) {
        val window = activity?.window
        if (uiState.keepScreenOn) {
            window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.compass_title)) },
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
            item(key = "compass-intro") {
                Text(
                    text = stringResource(id = R.string.compass_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (uiState.source == CompassSource.NONE) {
                item(key = "compass-no-sensor") {
                    NoSensorCard()
                }
            } else {
                item(key = "compass-reading") {
                    CompassReadingCard(
                        uiState = uiState,
                        animatedHeading = animatedHeading,
                    )
                }

                item(key = "compass-accuracy") {
                    CompassAccuracyCard(uiState = uiState)
                }

                item(key = "compass-north") {
                    CompassNorthCard(
                        uiState = uiState,
                        onTrueNorthChanged = onTrueNorthChanged,
                    )
                }

                item(key = "compass-screen") {
                    KeepScreenOnCard(
                        keepScreenOn = uiState.keepScreenOn,
                        onKeepScreenOnChanged = onKeepScreenOnChanged,
                    )
                }

                item(key = "compass-note") {
                    Text(
                        text = stringResource(id = R.string.compass_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun CompassReadingCard(
    uiState: CompassUiState,
    animatedHeading: Float,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(id = R.string.compass_heading_label),
                    style = MaterialTheme.typography.titleMedium,
                )
                NorthModeChip(uiState = uiState)
            }

            Spacer(modifier = Modifier.height(8.dp))

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                CompassRose(headingDegrees = animatedHeading)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (uiState.hasReading) {
                            stringResource(
                                id = R.string.compass_heading_value,
                                roundedHeading(uiState.headingDegrees),
                            )
                        } else {
                            "—"
                        },
                        style = MaterialTheme.typography.displayMedium,
                        fontFamily = FontFamily.Monospace,
                    )
                    Text(
                        text = uiState.direction?.label
                            ?: stringResource(id = R.string.compass_waiting_sensor),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (uiState.hasReading) {
                    stringResource(
                        id = R.string.compass_tilt_value,
                        formatAngle(uiState.pitchDegrees),
                        formatAngle(uiState.rollDegrees),
                    )
                } else {
                    stringResource(id = R.string.compass_waiting_sensor)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun NorthModeChip(
    uiState: CompassUiState,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = if (uiState.effectiveTrueNorth) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        },
        shape = MaterialTheme.shapes.extraLarge,
    ) {
        Text(
            text = if (uiState.effectiveTrueNorth) {
                stringResource(id = R.string.compass_north_true)
            } else {
                stringResource(id = R.string.compass_north_magnetic)
            },
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelMedium,
            color = if (uiState.effectiveTrueNorth) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

@Composable
private fun CompassAccuracyCard(
    uiState: CompassUiState,
    modifier: Modifier = Modifier,
) {
    val accuracyColor = when {
        !uiState.hasReading -> MaterialTheme.colorScheme.onSurfaceVariant
        uiState.accuracy == CompassAccuracy.HIGH -> MaterialTheme.colorScheme.primary
        uiState.accuracy == CompassAccuracy.MEDIUM -> MaterialTheme.colorScheme.tertiary
        uiState.accuracy == CompassAccuracy.LOW ||
            uiState.accuracy == CompassAccuracy.UNRELIABLE -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(id = R.string.compass_accuracy_title),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = accuracyLabel(uiState),
                    style = MaterialTheme.typography.labelLarge,
                    color = accuracyColor,
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(
                    id = R.string.compass_sensor_source,
                    stringResource(id = sensorSourceLabel(uiState.source)),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (needsCalibration(uiState)) {
                Spacer(modifier = Modifier.height(12.dp))
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Column {
                            Text(
                                text = stringResource(id = R.string.compass_calibration_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(id = R.string.compass_calibration_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompassNorthCard(
    uiState: CompassUiState,
    onTrueNorthChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(id = R.string.compass_true_north_switch),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = stringResource(
                            id = if (uiState.effectiveTrueNorth) {
                                R.string.compass_true_north_on
                            } else {
                                R.string.compass_true_north_off
                            },
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = uiState.useTrueNorth,
                    onCheckedChange = onTrueNorthChanged,
                    enabled = uiState.hasLocation,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = if (uiState.hasLocation) {
                    stringResource(
                        id = R.string.compass_declination_value,
                        formatDeclination(uiState.declinationDegrees),
                    )
                } else {
                    stringResource(id = R.string.compass_declination_no_location)
                },
                style = MaterialTheme.typography.bodyMedium,
            )

            if (uiState.hasLocation && uiState.locationTimestamp != null) {
                Text(
                    text = stringResource(
                        id = R.string.compass_location_age,
                        relativeTimeText(uiState.locationTimestamp),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(
                        id = if (uiState.hasLocationPermission) {
                            R.string.compass_location_missing
                        } else {
                            R.string.compass_location_permission_missing
                        },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun KeepScreenOnCard(
    keepScreenOn: Boolean,
    onKeepScreenOnChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(id = R.string.compass_keep_screen_on),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = stringResource(id = R.string.compass_keep_screen_on_description),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Switch(
                checked = keepScreenOn,
                onCheckedChange = onKeepScreenOnChanged,
            )
        }
    }
}

@Composable
private fun NoSensorCard(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.compass_no_sensor_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(id = R.string.compass_no_sensor_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}

@Composable
private fun accuracyLabel(uiState: CompassUiState): String = when {
    !uiState.hasReading -> stringResource(id = R.string.compass_accuracy_waiting)
    uiState.accuracy == CompassAccuracy.HIGH -> stringResource(id = R.string.compass_accuracy_high)
    uiState.accuracy == CompassAccuracy.MEDIUM -> {
        stringResource(id = R.string.compass_accuracy_medium)
    }

    uiState.accuracy == CompassAccuracy.LOW -> stringResource(id = R.string.compass_accuracy_low)
    uiState.accuracy == CompassAccuracy.UNRELIABLE -> {
        stringResource(id = R.string.compass_accuracy_unreliable)
    }

    else -> stringResource(id = R.string.compass_accuracy_unknown)
}

private fun sensorSourceLabel(source: CompassSource): Int = when (source) {
    CompassSource.ROTATION_VECTOR -> R.string.compass_sensor_rotation
    CompassSource.ACCELEROMETER_MAGNETOMETER -> R.string.compass_sensor_fallback
    CompassSource.NONE -> R.string.compass_sensor_none
}

private fun needsCalibration(uiState: CompassUiState): Boolean {
    if (!uiState.hasReading) return false
    return uiState.accuracy == CompassAccuracy.LOW ||
        uiState.accuracy == CompassAccuracy.UNRELIABLE ||
        uiState.accuracy == CompassAccuracy.UNKNOWN
}

/** Rosa con giro continuo: acerca el ángulo por frame con el delta más corto. */
@Composable
private fun rememberSmoothHeading(target: Float): Float {
    var smoothed by remember { mutableFloatStateOf(0f) }
    val currentTarget by rememberUpdatedState(target)

    LaunchedEffect(Unit) {
        while (true) {
            withFrameNanos { }
            val delta = shortestAngleDelta(smoothed, currentTarget)
            smoothed = if (abs(delta) < 0.05f) currentTarget else smoothed + delta * 0.18f
        }
    }

    return smoothed
}

private fun roundedHeading(value: Float): Int {
    return ((value.roundToInt() % 360) + 360) % 360
}

private fun formatAngle(value: Float): String {
    return String.format(Locale.getDefault(), "%+.0f°", value)
}

private fun formatDeclination(value: Float): String {
    return String.format(Locale.getDefault(), "%+.1f°", value)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
