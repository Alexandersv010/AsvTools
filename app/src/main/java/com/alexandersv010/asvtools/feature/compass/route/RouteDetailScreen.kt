package com.alexandersv010.asvtools.feature.compass.route

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.data.local.entity.RouteWithPoints
import com.alexandersv010.asvtools.feature.compass.route.processing.RouteExportFormat
import com.alexandersv010.asvtools.feature.compass.route.ui.RouteMap
import kotlinx.coroutines.launch

/** Detalle de una ruta: mapa, gráficas, estadísticas, exportación y borrado. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouteDetailScreen(
    uiState: RouteDetailUiState,
    onBack: () -> Unit,
    onDeleted: () -> Unit,
    onDeleteRoute: () -> Unit,
    onDeleteErrorDismissed: () -> Unit,
    onShareGpx: () -> Unit,
    onShareCsv: () -> Unit,
    onSaveGpx: () -> Unit,
    onSaveCsv: () -> Unit,
    onShareHandled: () -> Unit,
    onNoticeShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }
    var pendingSave by rememberSaveable { mutableStateOf<RouteExportFormat?>(null) }
    var showStorageDialog by rememberSaveable { mutableStateOf(false) }

    val shareTitle = stringResource(id = R.string.route_detail_share_title)
    val shareError = stringResource(id = R.string.route_detail_share_error)

    LaunchedEffect(uiState.isDeleted) {
        if (uiState.isDeleted) onDeleted()
    }

    // Comparte el archivo ya generado en la caché con el FileProvider.
    val shareRequest = uiState.shareRequest
    LaunchedEffect(shareRequest) {
        val request = shareRequest ?: return@LaunchedEffect
        val send = Intent(Intent.ACTION_SEND).apply {
            type = request.mimeType
            putExtra(Intent.EXTRA_STREAM, request.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(send, shareTitle)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val launched = runCatching { context.startActivity(chooser) }.isSuccess
        onShareHandled()
        if (!launched) snackbarHostState.showSnackbar(shareError)
    }

    LaunchedEffect(uiState.notice) {
        val notice = uiState.notice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(context.getString(notice.messageRes()))
        onNoticeShown()
    }

    // WRITE_EXTERNAL_STORAGE solo hace falta hasta Android 9 para Descargas.
    val storageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val format = pendingSave
        pendingSave = null
        if (granted && format != null) {
            when (format) {
                RouteExportFormat.GPX -> onSaveGpx()
                RouteExportFormat.CSV -> onSaveCsv()
            }
        } else if (!granted) {
            scope.launch {
                snackbarHostState.showSnackbar(
                    context.getString(R.string.route_detail_export_permission),
                )
            }
        }
    }

    val requestSave: (RouteExportFormat) -> Unit = { format ->
        val needsPermission = Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
            ) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) {
            pendingSave = format
            showStorageDialog = true
        } else {
            when (format) {
                RouteExportFormat.GPX -> onSaveGpx()
                RouteExportFormat.CSV -> onSaveCsv()
            }
        }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.route_detail_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showDeleteDialog = true },
                        enabled = uiState.route != null && !uiState.isDeleting,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(id = R.string.route_delete),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when {
                uiState.isLoading -> CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                )

                uiState.isMissing || uiState.route == null -> Text(
                    text = stringResource(id = R.string.route_detail_missing),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )

                else -> RouteDetailContent(
                    route = uiState.route,
                    isExporting = uiState.isExporting,
                    deleteError = uiState.deleteError,
                    onDeleteErrorDismissed = onDeleteErrorDismissed,
                    onShareGpx = onShareGpx,
                    onShareCsv = onShareCsv,
                    onRequestSave = requestSave,
                )
            }
        }
    }

    if (showStorageDialog) {
        AlertDialog(
            onDismissRequest = {
                showStorageDialog = false
                pendingSave = null
            },
            title = { Text(text = stringResource(id = R.string.route_detail_export_permission_title)) },
            text = { Text(text = stringResource(id = R.string.route_detail_export_permission_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showStorageDialog = false
                        storageLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    },
                ) {
                    Text(text = stringResource(id = R.string.route_detail_export_permission_allow))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showStorageDialog = false
                        pendingSave = null
                    },
                ) {
                    Text(text = stringResource(id = R.string.route_cancel))
                }
            },
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(text = stringResource(id = R.string.route_delete_title)) },
            text = { Text(text = stringResource(id = R.string.route_delete_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteRoute()
                    },
                ) {
                    Text(text = stringResource(id = R.string.route_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(text = stringResource(id = R.string.route_cancel))
                }
            },
        )
    }
}

/** Mensaje de cada aviso del detalle. */
private fun RouteDetailNotice.messageRes(): Int = when (this) {
    RouteDetailNotice.NO_POINTS -> R.string.route_detail_export_empty
    RouteDetailNotice.EXPORT_FAILED -> R.string.route_detail_export_failed
    RouteDetailNotice.SAVED_DOWNLOADS -> R.string.route_detail_export_saved
    RouteDetailNotice.SAVE_FAILED -> R.string.route_detail_export_save_failed
    RouteDetailNotice.PERMISSION_DENIED -> R.string.route_detail_export_permission
}

@Composable
private fun RouteDetailContent(
    route: RouteWithPoints,
    isExporting: Boolean,
    deleteError: Boolean,
    onDeleteErrorDismissed: () -> Unit,
    onShareGpx: () -> Unit,
    onShareCsv: () -> Unit,
    onRequestSave: (RouteExportFormat) -> Unit,
) {
    val points = route.points.map { point ->
        RouteMapPoint(point.latitude, point.longitude)
    }
    val entity = route.route
    val hasPoints = route.points.isNotEmpty()
    val hasAltitude = route.points.any { it.altitude != null }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (deleteError) {
            item(key = "route-delete-error") {
                Card(
                    colors = androidx.compose.material3.CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                    ),
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = stringResource(id = R.string.route_delete_error),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        TextButton(onClick = onDeleteErrorDismissed) {
                            Text(text = stringResource(id = R.string.route_dismiss))
                        }
                    }
                }
            }
        }

        item(key = "route-detail-map") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp)
                    .clip(RoundedCornerShape(20.dp)),
            ) {
                RouteMap(
                    points = points,
                    current = null,
                    fitPoints = points.isNotEmpty(),
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        item(key = "route-detail-header") {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = entity.name,
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = formatRouteTimestamp(entity.startedAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(
                            id = R.string.route_detail_summary,
                            formatRouteDistance(entity.distanceMeters),
                            formatRouteDuration(entity.durationMs),
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }
        }

        item(key = "route-detail-charts") {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(id = R.string.route_chart_altitude_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (hasAltitude) {
                        RouteAltitudeChart(points = route.points)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(
                                id = R.string.route_chart_altitude_range,
                                formatRouteAltitude(entity.minAltitudeMeters),
                                formatRouteAltitude(entity.maxAltitudeMeters),
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            text = stringResource(id = R.string.route_chart_no_altitude),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(id = R.string.route_chart_speed_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    if (route.points.size > 1) {
                        RouteSpeedChart(points = route.points)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(
                                id = R.string.route_chart_speed_range,
                                formatRouteSpeed(entity.maxSpeedMps),
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            text = stringResource(id = R.string.route_chart_no_speed),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        item(key = "route-detail-stats") {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(id = R.string.route_detail_stats_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    DetailRow(
                        label = stringResource(id = R.string.route_metric_distance),
                        value = formatRouteDistance(entity.distanceMeters),
                    )
                    DetailRow(
                        label = stringResource(id = R.string.route_metric_duration),
                        value = formatRouteDuration(entity.durationMs),
                    )
                    DetailRow(
                        label = stringResource(id = R.string.route_metric_duration_moving),
                        value = formatRouteDuration(entity.movingDurationMs),
                    )
                    DetailRow(
                        label = stringResource(id = R.string.route_metric_pace),
                        value = formatRoutePace(entity.averageSpeedMps),
                    )
                    DetailRow(
                        label = stringResource(id = R.string.route_metric_pace_best),
                        value = formatRoutePace(entity.bestPaceMps),
                    )
                    DetailRow(
                        label = stringResource(id = R.string.route_metric_speed_average),
                        value = formatRouteSpeed(entity.averageSpeedMps),
                    )
                    DetailRow(
                        label = stringResource(id = R.string.route_metric_speed_max),
                        value = formatRouteSpeed(entity.maxSpeedMps),
                    )
                    DetailRow(
                        label = stringResource(id = R.string.route_metric_speed_final),
                        value = formatRouteSpeed(entity.currentSpeedMps),
                    )
                    DetailRow(
                        label = stringResource(id = R.string.route_metric_elevation),
                        value = formatRouteElevation(entity.elevationGainMeters),
                    )
                    DetailRow(
                        label = stringResource(id = R.string.route_metric_elevation_loss),
                        value = formatRouteElevation(entity.elevationLossMeters),
                    )
                    DetailRow(
                        label = stringResource(id = R.string.route_metric_altitude_min),
                        value = formatRouteAltitude(entity.minAltitudeMeters),
                    )
                    DetailRow(
                        label = stringResource(id = R.string.route_metric_altitude_max),
                        value = formatRouteAltitude(entity.maxAltitudeMeters),
                    )
                    DetailRow(
                        label = stringResource(id = R.string.route_metric_accuracy_average),
                        value = formatRouteAccuracy(entity.averageAccuracyMeters),
                    )
                    DetailRow(
                        label = stringResource(id = R.string.route_metric_signal_lost),
                        value = formatRoutePercent(entity.signalLostPercent),
                    )
                    DetailRow(
                        label = stringResource(id = R.string.route_metric_points),
                        value = entity.pointCount.toString(),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(8.dp))
                    DetailRow(
                        label = stringResource(id = R.string.route_detail_started),
                        value = formatRouteTimestamp(entity.startedAt),
                    )
                    entity.endedAt?.let { endedAt ->
                        DetailRow(
                            label = stringResource(id = R.string.route_detail_ended),
                            value = formatRouteTimestamp(endedAt),
                        )
                    }
                }
            }
        }

        item(key = "route-detail-export") {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(id = R.string.route_detail_export_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    if (!hasPoints) {
                        Text(
                            text = stringResource(id = R.string.route_detail_export_no_points),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = onShareGpx,
                            enabled = hasPoints && !isExporting,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = stringResource(id = R.string.route_export_share_gpx))
                        }
                        OutlinedButton(
                            onClick = onShareCsv,
                            enabled = hasPoints && !isExporting,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = stringResource(id = R.string.route_export_share_csv))
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onRequestSave(RouteExportFormat.GPX) },
                            enabled = hasPoints && !isExporting,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = stringResource(id = R.string.route_export_save_gpx))
                        }
                        OutlinedButton(
                            onClick = { onRequestSave(RouteExportFormat.CSV) },
                            enabled = hasPoints && !isExporting,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = stringResource(id = R.string.route_export_save_csv))
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(id = R.string.route_detail_export_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item(key = "route-detail-note") {
            Text(
                text = stringResource(id = R.string.route_detail_map_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
        )
    }
}
