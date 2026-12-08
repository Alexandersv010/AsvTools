package com.alexandersv010.asvtools.feature.compass.route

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.data.local.entity.RouteWithPoints
import com.alexandersv010.asvtools.feature.compass.route.ui.RouteMap

/** Detalle de una ruta: mapa, estadísticas y borrado con confirmación. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouteDetailScreen(
    uiState: RouteDetailUiState,
    onBack: () -> Unit,
    onDeleted: () -> Unit,
    onDeleteRoute: () -> Unit,
    onDeleteErrorDismissed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState.isDeleted) {
        if (uiState.isDeleted) onDeleted()
    }

    Scaffold(
        modifier = modifier,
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
                    deleteError = uiState.deleteError,
                    onDeleteErrorDismissed = onDeleteErrorDismissed,
                )
            }
        }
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

@Composable
private fun RouteDetailContent(
    route: RouteWithPoints,
    deleteError: Boolean,
    onDeleteErrorDismissed: () -> Unit,
) {
    val points = route.points.map { point ->
        RouteMapPoint(point.latitude, point.longitude)
    }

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
                        text = route.route.name,
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Text(
                        text = formatRouteTimestamp(route.route.startedAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = stringResource(
                            id = R.string.route_detail_summary,
                            formatRouteDistance(route.route.distanceMeters),
                            formatRouteDuration(route.route.durationMs),
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontFamily = FontFamily.Monospace,
                    )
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
                        value = formatRouteDistance(route.route.distanceMeters),
                    )
                    DetailRow(
                        label = stringResource(id = R.string.route_metric_duration),
                        value = formatRouteDuration(route.route.durationMs),
                    )
                    DetailRow(
                        label = stringResource(id = R.string.route_metric_pace),
                        value = formatRoutePace(route.route.averageSpeedMps),
                    )
                    DetailRow(
                        label = stringResource(id = R.string.route_metric_speed_max),
                        value = formatRouteSpeed(route.route.maxSpeedMps),
                    )
                    DetailRow(
                        label = stringResource(id = R.string.route_metric_speed_average),
                        value = formatRouteSpeed(route.route.averageSpeedMps),
                    )
                    DetailRow(
                        label = stringResource(id = R.string.route_metric_elevation),
                        value = formatRouteElevation(route.route.elevationGainMeters),
                    )
                    DetailRow(
                        label = stringResource(id = R.string.route_metric_points),
                        value = route.route.pointCount.toString(),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(8.dp))
                    DetailRow(
                        label = stringResource(id = R.string.route_detail_started),
                        value = formatRouteTimestamp(route.route.startedAt),
                    )
                    route.route.endedAt?.let { endedAt ->
                        DetailRow(
                            label = stringResource(id = R.string.route_detail_ended),
                            value = formatRouteTimestamp(endedAt),
                        )
                    }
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
