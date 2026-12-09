package com.alexandersv010.asvtools.feature.sensors.speedometer

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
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
import androidx.compose.material.icons.outlined.GpsFixed
import androidx.compose.material.icons.outlined.GpsNotFixed
import androidx.compose.material.icons.outlined.GpsOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.permissions.rememberPermissionsRequest

/**
 * Velocímetro HUD.
 *
 * Cifra grande para llevar en el coche, totales del viaje y ajustes de
 * pantalla. El modo espejo voltea el contenido para reflejarlo en el
 * parabrisas. La pantalla se para al salir y no deja servicios activos.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeedometerScreen(
    uiState: SpeedometerUiState,
    onBack: () -> Unit,
    onScreenVisible: () -> Unit,
    onScreenHidden: () -> Unit,
    onUnitChanged: (SpeedUnit) -> Unit,
    onKeepScreenOnChanged: (Boolean) -> Unit,
    onLandscapeChanged: (Boolean) -> Unit,
    onMirrorChanged: (Boolean) -> Unit,
    onResetStats: () -> Unit,
    onRefreshPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val activity = context.findActivity()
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
        onRefreshPermission()
    }

    DisposableEffect(uiState.keepScreenOn) {
        view.keepScreenOn = uiState.keepScreenOn
        onDispose { view.keepScreenOn = false }
    }

    DisposableEffect(uiState.landscape) {
        activity?.requestedOrientation = if (uiState.landscape) {
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.speedometer_title)) },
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
            if (!uiState.hasLocationPermission) {
                item(key = "speedometer-permission") {
                    PermissionCard(onRequestPermission = permissions.onRequestPermissions)
                }
            }

            item(key = "speedometer-hud") {
                HudCard(uiState = uiState)
            }

            item(key = "speedometer-stats") {
                StatsCard(uiState = uiState, onResetStats = onResetStats)
            }

            item(key = "speedometer-settings") {
                SettingsCard(
                    uiState = uiState,
                    onUnitChanged = onUnitChanged,
                    onKeepScreenOnChanged = onKeepScreenOnChanged,
                    onLandscapeChanged = onLandscapeChanged,
                    onMirrorChanged = onMirrorChanged,
                )
            }

            item(key = "speedometer-help") {
                Text(
                    text = stringResource(id = R.string.speedometer_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun HudCard(
    uiState: SpeedometerUiState,
    modifier: Modifier = Modifier,
) {
    val flip = if (uiState.mirror) -1f else 1f

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp)
                .graphicsLayer { scaleX = flip },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = uiState.displaySpeed,
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 80.sp,
                    lineHeight = 88.sp,
                ),
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
            Text(
                text = unitLabel(uiState.unit),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            SignalRow(uiState = uiState)
        }
    }
}

@Composable
private fun SignalRow(
    uiState: SpeedometerUiState,
    modifier: Modifier = Modifier,
) {
    val (icon, label, tint) = when (uiState.signal) {
        SignalQuality.GOOD -> Triple(
            Icons.Outlined.GpsFixed,
            R.string.speedometer_signal_good,
            MaterialTheme.colorScheme.primary,
        )

        SignalQuality.WEAK -> Triple(
            Icons.Outlined.GpsNotFixed,
            R.string.speedometer_signal_weak,
            MaterialTheme.colorScheme.error,
        )

        SignalQuality.SEARCHING -> Triple(
            Icons.Outlined.GpsOff,
            R.string.speedometer_signal_searching,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint)
        Text(
            text = stringResource(id = label),
            style = MaterialTheme.typography.bodyMedium,
            color = tint,
        )
        uiState.accuracyText?.let { accuracy ->
            Text(
                text = accuracy,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun StatsCard(
    uiState: SpeedometerUiState,
    onResetStats: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatColumn(
                    label = stringResource(id = R.string.speedometer_stats_max),
                    value = uiState.displayMax,
                    unit = unitLabel(uiState.unit),
                    modifier = Modifier.weight(1f),
                )
                StatColumn(
                    label = stringResource(id = R.string.speedometer_stats_average),
                    value = uiState.displayAverage,
                    unit = unitLabel(uiState.unit),
                    modifier = Modifier.weight(1f),
                )
                StatColumn(
                    label = stringResource(id = R.string.speedometer_stats_distance),
                    value = uiState.displayDistance,
                    unit = null,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onResetStats) {
                    Text(text = stringResource(id = R.string.speedometer_reset))
                }
            }
        }
    }
}

@Composable
private fun StatColumn(
    label: String,
    value: String,
    unit: String?,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            maxLines = 1,
            textAlign = TextAlign.Center,
        )
        if (unit != null) {
            Text(
                text = unit,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun SettingsCard(
    uiState: SpeedometerUiState,
    onUnitChanged: (SpeedUnit) -> Unit,
    onKeepScreenOnChanged: (Boolean) -> Unit,
    onLandscapeChanged: (Boolean) -> Unit,
    onMirrorChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.speedometer_settings_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(id = R.string.speedometer_unit_label),
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = uiState.unit == SpeedUnit.KMH,
                    onClick = { onUnitChanged(SpeedUnit.KMH) },
                    label = { Text(text = stringResource(id = R.string.speedometer_unit_kmh)) },
                )
                FilterChip(
                    selected = uiState.unit == SpeedUnit.MPH,
                    onClick = { onUnitChanged(SpeedUnit.MPH) },
                    label = { Text(text = stringResource(id = R.string.speedometer_unit_mph)) },
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            OptionRow(
                title = stringResource(id = R.string.speedometer_keep_screen_on),
                description = stringResource(id = R.string.speedometer_keep_screen_on_help),
                checked = uiState.keepScreenOn,
                onCheckedChange = onKeepScreenOnChanged,
            )
            OptionRow(
                title = stringResource(id = R.string.speedometer_landscape),
                description = stringResource(id = R.string.speedometer_landscape_help),
                checked = uiState.landscape,
                onCheckedChange = onLandscapeChanged,
            )
            OptionRow(
                title = stringResource(id = R.string.speedometer_mirror),
                description = stringResource(id = R.string.speedometer_mirror_help),
                checked = uiState.mirror,
                onCheckedChange = onMirrorChanged,
            )
        }
    }
}

@Composable
private fun OptionRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PermissionCard(
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.speedometer_permission_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(id = R.string.speedometer_permission_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(onClick = onRequestPermission) {
                Text(text = stringResource(id = R.string.speedometer_permission_action))
            }
        }
    }
}

@Composable
private fun unitLabel(unit: SpeedUnit): String = stringResource(
    id = when (unit) {
        SpeedUnit.KMH -> R.string.speedometer_unit_kmh
        SpeedUnit.MPH -> R.string.speedometer_unit_mph
    },
)

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
