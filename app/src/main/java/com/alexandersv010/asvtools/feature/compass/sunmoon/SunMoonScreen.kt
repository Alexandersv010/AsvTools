package com.alexandersv010.asvtools.feature.compass.sunmoon

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.permissions.rememberPermissionsRequest
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupCard
import com.alexandersv010.asvtools.core.ui.components.SettingsHint
import com.alexandersv010.asvtools.core.ui.components.SettingsSwitchRow
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.cos
import kotlin.math.sin

/**
 * Rumbo del sol y de la luna.
 *
 * Con la hora y la ubicación calcula acimut y elevación, y pinta una brújula
 * de aguja hacia cada astro. No usa el magnetómetro: la aguja es una
 * referencia geográfica calculada, útil con la brújula del móvil averiada o
 * dentro de un coche. Las horas de salida y puesta se dan en hora local.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SunMoonScreen(
    uiState: SunMoonUiState,
    onBack: () -> Unit,
    onScreenVisible: () -> Unit,
    onScreenHidden: () -> Unit,
    onPermissionChanged: () -> Unit,
    onUse24HourChanged: (Boolean) -> Unit,
    onShowMoonChanged: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onCloseSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val permissions = rememberPermissionsRequest(
        permissions = listOf(android.Manifest.permission.ACCESS_FINE_LOCATION),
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
        onPermissionChanged()
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.sunmoon_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(id = R.string.sunmoon_settings_title),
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
            contentPadding = PaddingValues(
                start = Spacing.lg,
                top = Spacing.sm,
                end = Spacing.lg,
                bottom = Spacing.xl,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            item(key = "sunmoon-intro") {
                Text(
                    text = stringResource(id = R.string.sunmoon_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item(key = "sunmoon-no-magnetometer") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(Spacing.lg)) {
                        Text(
                            text = stringResource(id = R.string.sunmoon_no_magnetometer_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(modifier = Modifier.height(Spacing.xs))
                        Text(
                            text = stringResource(id = R.string.sunmoon_no_magnetometer_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (!permissions.allPermissionsGranted) {
                item(key = "sunmoon-permission") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(Spacing.lg)) {
                            Text(
                                text = stringResource(id = R.string.sunmoon_permission_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(modifier = Modifier.height(Spacing.xs))
                            Text(
                                text = stringResource(id = R.string.sunmoon_permission_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(Spacing.md))
                            Button(onClick = permissions.onRequestPermissions) {
                                Text(text = stringResource(id = R.string.sunmoon_permission_action))
                            }
                        }
                    }
                }
            } else {
                val location = uiState.location
                if (location == null) {
                    item(key = "sunmoon-waiting") {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(Spacing.lg)) {
                                Text(
                                    text = stringResource(id = R.string.sunmoon_waiting_location),
                                    style = MaterialTheme.typography.titleMedium,
                                )
                                Spacer(modifier = Modifier.height(Spacing.xs))
                                Text(
                                    text = stringResource(id = R.string.sunmoon_waiting_location_body),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    item(key = "sunmoon-location") {
                        Text(
                            text = stringResource(
                                id = R.string.sunmoon_location_value,
                                String.format(Locale.ROOT, "%.5f", location.latitudeDeg),
                                String.format(Locale.ROOT, "%.5f", location.longitudeDeg),
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    uiState.sun?.let { sun ->
                        item(key = "sunmoon-sun") {
                            CelestialCard(
                                title = stringResource(id = R.string.sunmoon_sun_title),
                                position = sun,
                                accent = MaterialTheme.colorScheme.tertiary,
                            )
                        }
                    }

                    if (uiState.showMoon) {
                        uiState.moon?.let { moon ->
                            item(key = "sunmoon-moon") {
                                CelestialCard(
                                    title = stringResource(id = R.string.sunmoon_moon_title),
                                    position = moon,
                                    accent = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }

                    uiState.sunRiseSet?.let { riseSet ->
                        item(key = "sunmoon-riseset") {
                            RiseSetCard(riseSet = riseSet, use24Hour = uiState.use24Hour)
                        }
                    }
                }
            }
        }
    }

    if (uiState.settingsOpen) {
        ModalBottomSheet(
            onDismissRequest = onCloseSettings,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = Spacing.lg, end = Spacing.lg, bottom = Spacing.xl),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text = stringResource(id = R.string.sunmoon_settings_title),
                    style = MaterialTheme.typography.titleLarge,
                )
                SettingsGroupCard {
                    SettingsSwitchRow(
                        title = stringResource(id = R.string.sunmoon_settings_moon),
                        subtitle = stringResource(id = R.string.sunmoon_settings_moon_body),
                        checked = uiState.showMoon,
                        onCheckedChange = onShowMoonChanged,
                    )
                    SettingsSwitchRow(
                        title = stringResource(id = R.string.sunmoon_settings_24h),
                        subtitle = stringResource(id = R.string.sunmoon_settings_24h_body),
                        checked = uiState.use24Hour,
                        onCheckedChange = onUse24HourChanged,
                    )
                }
                SettingsHint(text = stringResource(id = R.string.sunmoon_settings_hint))
                Button(
                    onClick = onCloseSettings,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.sunmoon_settings_done))
                }
            }
        }
    }
}

@Composable
private fun CelestialCard(
    title: String,
    position: HorizontalPosition,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Spacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(Spacing.sm))
            CompassDial(azimuthDeg = position.azimuthDeg, accent = accent)
            Spacer(modifier = Modifier.height(Spacing.sm))
            Text(
                text = stringResource(
                    id = R.string.sunmoon_azimuth_value,
                    SunMoonMath.formatAzimuth(position.azimuthDeg),
                    SunMoonMath.cardinalDirection(position.azimuthDeg),
                ),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = stringResource(
                    id = R.string.sunmoon_elevation_value,
                    SunMoonMath.formatElevation(position.elevationDeg),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!SunMoonMath.isAboveHorizon(position.elevationDeg)) {
                Text(
                    text = stringResource(id = R.string.sunmoon_below_horizon),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun CompassDial(
    azimuthDeg: Double,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    val outline = MaterialTheme.colorScheme.outlineVariant
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier.size(200.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = (size.minDimension / 2f) - 14.dp.toPx()
            val center = Offset(size.width / 2f, size.height / 2f)
            drawCircle(
                color = outline,
                radius = radius,
                center = center,
                style = Stroke(width = 2.dp.toPx()),
            )
            drawCircle(
                color = outline,
                radius = radius * 0.62f,
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )

            val radians = Math.toRadians(azimuthDeg - 90.0)
            val tip = Offset(
                x = center.x + (radius * 0.82f * cos(radians)).toFloat(),
                y = center.y + (radius * 0.82f * sin(radians)).toFloat(),
            )
            drawLine(
                color = accent,
                start = center,
                end = tip,
                strokeWidth = 5.dp.toPx(),
                cap = StrokeCap.Round,
            )
            drawCircle(color = accent, radius = 8.dp.toPx(), center = tip)
            drawCircle(color = accent, radius = 4.dp.toPx(), center = center)
        }

        Text(
            text = "N",
            style = MaterialTheme.typography.labelMedium,
            color = labelColor,
            modifier = Modifier.align(Alignment.TopCenter),
        )
        Text(
            text = "S",
            style = MaterialTheme.typography.labelMedium,
            color = labelColor,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
        Text(
            text = "E",
            style = MaterialTheme.typography.labelMedium,
            color = labelColor,
            modifier = Modifier.align(Alignment.CenterEnd),
        )
        Text(
            text = "O",
            style = MaterialTheme.typography.labelMedium,
            color = labelColor,
            modifier = Modifier.align(Alignment.CenterStart),
        )
    }
}

@Composable
private fun RiseSetCard(
    riseSet: SunRiseSet,
    use24Hour: Boolean,
    modifier: Modifier = Modifier,
) {
    val timeZone = TimeZone.getDefault()
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(Spacing.lg)) {
            Text(
                text = stringResource(id = R.string.sunmoon_riseset_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(Spacing.sm))
            when {
                riseSet.polarDay -> Text(
                    text = stringResource(id = R.string.sunmoon_polar_day),
                    style = MaterialTheme.typography.bodyMedium,
                )

                riseSet.polarNight -> Text(
                    text = stringResource(id = R.string.sunmoon_polar_night),
                    style = MaterialTheme.typography.bodyMedium,
                )

                riseSet.riseUtcMillis != null && riseSet.setUtcMillis != null -> {
                    RiseSetRow(
                        label = stringResource(id = R.string.sunmoon_rise_label),
                        value = SunMoonMath.formatLocalTime(
                            riseSet.riseUtcMillis,
                            timeZone,
                            use24Hour,
                        ),
                    )
                    RiseSetRow(
                        label = stringResource(id = R.string.sunmoon_set_label),
                        value = SunMoonMath.formatLocalTime(
                            riseSet.setUtcMillis,
                            timeZone,
                            use24Hour,
                        ),
                    )
                }

                else -> Text(
                    text = stringResource(id = R.string.sunmoon_riseset_unavailable),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun RiseSetRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
        )
    }
}
