package com.alexandersv010.asvtools.feature.maps.area

import android.Manifest
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.core.ui.components.AsvPanelCard
import com.alexandersv010.asvtools.core.ui.components.AsvResultPanel
import com.alexandersv010.asvtools.core.ui.components.AsvTaskScaffold
import com.alexandersv010.asvtools.core.ui.components.Notice
import com.alexandersv010.asvtools.core.ui.components.hubToolKey
import com.alexandersv010.asvtools.core.ui.components.panelAccent
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import java.util.Locale

/** Área por GPS: recorre el perímetro, añade puntos y calcula superficie. */
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun GpsAreaScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val accent = panelAccent(ToolId.MAPS_GPS)
    val permission = rememberPermissionState(Manifest.permission.ACCESS_FINE_LOCATION)
    val granted = permission.status.isGranted
    var currentPoint by remember { mutableStateOf<GeoAreaPoint?>(null) }
    var locationError by remember { mutableStateOf(false) }
    val points = remember { mutableStateListOf<GeoAreaPoint>() }

    DisposableEffect(granted) {
        if (!granted) return@DisposableEffect onDispose {}
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (manager == null) {
            locationError = true
            return@DisposableEffect onDispose {}
        }
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .filter { provider -> runCatching { manager.isProviderEnabled(provider) }.getOrDefault(false) }
        if (providers.isEmpty()) {
            locationError = true
            return@DisposableEffect onDispose {}
        }
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                currentPoint = location.toGeoAreaPoint()
                locationError = false
            }

            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
            override fun onProviderEnabled(provider: String) = Unit
            override fun onProviderDisabled(provider: String) = Unit
        }
        providers.forEach { provider ->
            runCatching {
                manager.requestLocationUpdates(provider, 1_000L, 0f, listener, Looper.getMainLooper())
            }
        }
        val last = providers.mapNotNull { provider ->
            runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { location -> location.time }
        if (last != null) currentPoint = last.toGeoAreaPoint()
        onDispose { manager.removeUpdates(listener) }
    }

    val result = GpsAreaMath.calculate(points)
    val hasResult = points.size >= 3
    val warning = GpsAreaMath.hasSmallPlotWarning(points)
    val areaText = format2(result.areaM2)
    val supporting = if (hasResult) {
        stringResource(
            id = R.string.gps_area_result_supporting,
            format4(result.areaHectares),
            format4(result.areaAcres),
            points.size,
        )
    } else {
        stringResource(id = R.string.gps_area_min_points)
    }
    val copyText = if (hasResult) {
        buildString {
            appendLine(stringResource(id = R.string.maps_tool_area_title))
            appendLine("${stringResource(id = R.string.gps_area_area_label)}: $areaText m²")
            appendLine(
                "${stringResource(id = R.string.gps_area_perimeter_label)}: " +
                    "${format2(result.perimeterM)} m",
            )
            appendLine(supporting)
        }.trim()
    } else {
        ""
    }

    AsvTaskScaffold(
        toolId = ToolId.MAPS_GPS,
        title = stringResource(id = R.string.maps_tool_area_title),
        onBack = onBack,
        modifier = modifier,
        favoriteKey = hubToolKey(ToolId.MAPS_GPS, R.string.maps_tool_area_title),
        bottomPanel = {
            AsvResultPanel(
                label = stringResource(id = R.string.gps_area_area_label),
                value = if (hasResult) areaText else "",
                unit = "m²",
                supporting = supporting,
                accent = accent,
                copyText = copyText,
                onClear = { points.clear() },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(horizontal = Spacing.lg, vertical = Spacing.xs),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Text(
                text = stringResource(id = R.string.gps_area_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (!granted) {
                Notice(text = stringResource(id = R.string.gps_area_permission_body))
                Button(
                    onClick = { permission.launchPermissionRequest() },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.gps_area_permission_grant))
                }
            }
            AsvPanelCard {
                Text(
                    text = stringResource(id = R.string.gps_area_current_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                val point = currentPoint
                when {
                    locationError -> Text(
                        text = stringResource(id = R.string.gps_area_no_fix),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )

                    point == null -> Text(
                        text = stringResource(id = R.string.gps_area_locating),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    else -> Text(
                        text = stringResource(
                            id = R.string.gps_area_current_point,
                            format6(point.latitude),
                            format6(point.longitude),
                            format1(point.accuracyM),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Button(
                    onClick = {
                        currentPoint?.let { point -> points += point }
                    },
                    enabled = granted && currentPoint != null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.gps_area_add_point))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    OutlinedButton(
                        onClick = { if (points.isNotEmpty()) points.removeAt(points.lastIndex) },
                        enabled = points.isNotEmpty(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = stringResource(id = R.string.gps_area_undo))
                    }
                    OutlinedButton(
                        onClick = { points.clear() },
                        enabled = points.isNotEmpty(),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = stringResource(id = R.string.gps_area_clear))
                    }
                }
            }
            if (warning) {
                Notice(text = stringResource(id = R.string.gps_area_warning))
            }
            if (points.isNotEmpty()) {
                Text(
                    text = stringResource(id = R.string.gps_area_points, points.size),
                    style = MaterialTheme.typography.titleMedium,
                )
                AsvPanelCard {
                    points.forEachIndexed { index, point ->
                        Text(
                            text = stringResource(
                                id = R.string.gps_area_point_row,
                                index + 1,
                                format6(point.latitude),
                                format6(point.longitude),
                                format1(point.accuracyM),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
            Text(
                text = stringResource(id = R.string.gps_area_perimeter_result, format2(result.perimeterM)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun Location.toGeoAreaPoint(): GeoAreaPoint =
    GeoAreaPoint(latitude = latitude, longitude = longitude, accuracyM = accuracy.toDouble())

private fun format1(value: Double): String = String.format(Locale.getDefault(), "%.1f", value)

private fun format2(value: Double): String = String.format(Locale.getDefault(), "%.2f", value)

private fun format4(value: Double): String = String.format(Locale.getDefault(), "%.4f", value)

private fun format6(value: Double): String = String.format(Locale.getDefault(), "%.6f", value)
