package com.alexandersv010.asvtools.feature.maps.offline

import android.Manifest
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Undo
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LifecycleEventEffect
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.onColor
import com.alexandersv010.asvtools.core.permissions.PermissionsExplanationDialog
import com.alexandersv010.asvtools.core.permissions.rememberPermissionsRequest
import com.alexandersv010.asvtools.data.local.entity.WaypointEntity
import com.alexandersv010.asvtools.feature.compass.route.ui.OsmMapConfig
import com.alexandersv010.asvtools.feature.maps.coordinates.LatLon
import com.alexandersv010.asvtools.feature.maps.waypoints.formatBearing
import com.alexandersv010.asvtools.feature.maps.waypoints.formatDistance
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.ScaleBarOverlay

/**
 * Mapa sin conexión con osmdroid: teselas en caché, ubicación, waypoint con
 * flecha de brújula y medidas de distancia y superficie.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflineMapScreen(
    uiState: OfflineMapUiState,
    onBack: () -> Unit,
    onScreenVisible: () -> Unit,
    onScreenHidden: () -> Unit,
    onRefreshPermissions: () -> Unit,
    onSelectWaypoint: (Long?) -> Unit,
    onModeChanged: (MapMeasureMode) -> Unit,
    onMapTap: (LatLon) -> Unit,
    onUndo: () -> Unit,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val permissions = rememberPermissionsRequest(
        permissions = listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ),
    )
    var showPermissionDialog by rememberSaveable { mutableStateOf(false) }
    var centerRequest by remember { mutableIntStateOf(0) }
    var centeredOnce by remember { mutableStateOf(false) }
    var waypointMenuExpanded by rememberSaveable { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { onScreenVisible() }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { onScreenHidden() }
    LaunchedEffect(permissions.allPermissionsGranted) {
        if (permissions.allPermissionsGranted) onRefreshPermissions()
    }

    if (showPermissionDialog) {
        PermissionsExplanationDialog(
            titleRes = R.string.offline_map_permission_title,
            messageRes = R.string.offline_map_permission_message,
            onConfirm = {
                showPermissionDialog = false
                permissions.onRequestPermissions()
            },
            onDismiss = { showPermissionDialog = false },
        )
    }

    val currentTapHandler by rememberUpdatedState(onMapTap)
    val currentMode by rememberUpdatedState(uiState.mode)
    val tapOverlay = remember {
        MapEventsOverlay(
            object : MapEventsReceiver {
                override fun singleTapConfirmedHelper(point: GeoPoint): Boolean {
                    if (currentMode == MapMeasureMode.NONE) return false
                    currentTapHandler(LatLon(point.latitude, point.longitude))
                    return true
                }

                override fun longPressHelper(point: GeoPoint): Boolean = false
            },
        )
    }
    val measureOverlay = remember { MapMeasureOverlay(context) }
    val arrowOverlay = remember { WaypointArrowOverlay(context) }
    val mapView = remember(context) {
        OsmMapConfig.ensureConfigured(context)
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            setTilesScaledToDpi(true)
            setBuiltInZoomControls(false)
            controller.setZoom(15.0)
            overlays.add(measureOverlay)
            overlays.add(arrowOverlay)
            overlays.add(tapOverlay)
        }
    }
    val waypointMarker = remember(mapView) {
        Marker(mapView).apply {
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
            setDefaultIcon()
            setInfoWindow(null)
            isEnabled = false
            mapView.overlays.add(this)
        }
    }
    val scaleBar = remember(mapView) {
        ScaleBarOverlay(mapView).apply {
            setUnitsOfMeasure(ScaleBarOverlay.UnitsOfMeasure.metric)
            setAlignBottom(true)
            setAlignRight(true)
            textPaint.color = android.graphics.Color.WHITE
            setBackgroundPaint(
                android.graphics.Paint().apply {
                    color = 0x99000000.toInt()
                },
            )
        }.also { mapView.overlays.add(0, it) }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        mapView.onResume()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onDetach()
        }
    }

    LaunchedEffect(uiState.location, centerRequest) {
        val location = uiState.location ?: return@LaunchedEffect
        if (centerRequest > 0 || !centeredOnce) {
            mapView.controller.animateTo(GeoPoint(location.latitude, location.longitude))
            mapView.controller.setZoom(16.0)
            centeredOnce = true
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.offline_map_title)) },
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            AndroidView(
                factory = { mapView },
                modifier = Modifier.fillMaxSize(),
                update = { view ->
                    measureOverlay.points = uiState.measurePoints
                    measureOverlay.mode = uiState.mode

                    arrowOverlay.from = uiState.location
                    arrowOverlay.bearingDegrees = uiState.bearingToWaypoint?.toFloat() ?: 0f
                    arrowOverlay.headingDegrees = uiState.headingDegrees ?: 0f
                    arrowOverlay.showArrow = uiState.hasCompass &&
                        uiState.location != null &&
                        uiState.selectedWaypoint != null &&
                        uiState.bearingToWaypoint != null

                    val target = uiState.selectedWaypoint
                    if (target == null) {
                        waypointMarker.isEnabled = false
                    } else {
                        waypointMarker.isEnabled = true
                        waypointMarker.position = GeoPoint(target.latitude, target.longitude)
                    }
                    scaleBar.isEnabled = true
                    view.invalidate()
                },
            )

            Text(
                text = stringResource(id = R.string.route_map_attribution),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .background(Color.Black.copy(alpha = 0.62f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
                style = MaterialTheme.typography.labelSmall,
                color = onColor(Color.Black),
            )

            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .widthIn(max = 360.dp)
                    .fillMaxWidth(0.78f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!uiState.isOnline) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                        ),
                    ) {
                        Text(
                            text = stringResource(id = R.string.offline_map_no_network),
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                    }
                }

                WaypointSelectorCard(
                    waypoints = uiState.waypoints,
                    selected = uiState.selectedWaypoint,
                    expanded = waypointMenuExpanded,
                    onExpandedChange = { waypointMenuExpanded = it },
                    onSelect = { id ->
                        waypointMenuExpanded = false
                        onSelectWaypoint(id)
                    },
                )

                if (!uiState.hasLocationPermission) {
                    Card {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(id = R.string.offline_map_location_needed),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            OutlinedButton(onClick = { showPermissionDialog = true }) {
                                Text(text = stringResource(id = R.string.offline_map_permission_action))
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SmallMapButton(
                    icon = Icons.Outlined.MyLocation,
                    description = stringResource(id = R.string.offline_map_my_location),
                    onClick = { centerRequest += 1 },
                )
                SmallMapButton(
                    icon = Icons.Outlined.Add,
                    description = stringResource(id = R.string.offline_map_zoom_in),
                    onClick = { mapView.controller.zoomIn() },
                )
                SmallMapButton(
                    icon = Icons.Outlined.Remove,
                    description = stringResource(id = R.string.offline_map_zoom_out),
                    onClick = { mapView.controller.zoomOut() },
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 12.dp, end = 12.dp, bottom = 48.dp)
                    .widthIn(max = 560.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                uiState.selectedWaypoint?.let { waypoint ->
                    WaypointInfoCard(uiState = uiState, waypoint = waypoint)
                }

                MeasureCard(
                    uiState = uiState,
                    onModeChanged = onModeChanged,
                    onUndo = onUndo,
                    onClear = onClear,
                )
            }
        }
    }
}

@Composable
private fun SmallMapButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    Card {
        IconButton(onClick = onClick) {
            Icon(imageVector = icon, contentDescription = description)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WaypointSelectorCard(
    waypoints: List<WaypointEntity>,
    selected: WaypointEntity?,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSelect: (Long?) -> Unit,
) {
    Card {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = stringResource(id = R.string.offline_map_waypoint_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = onExpandedChange,
            ) {
                OutlinedTextField(
                    value = selected?.name
                        ?: stringResource(id = R.string.offline_map_waypoint_none),
                    onValueChange = {},
                    readOnly = true,
                    singleLine = true,
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                    },
                    modifier = Modifier
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth(),
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { onExpandedChange(false) },
                ) {
                    DropdownMenuItem(
                        text = { Text(text = stringResource(id = R.string.offline_map_waypoint_none)) },
                        onClick = { onSelect(null) },
                    )
                    waypoints.forEach { waypoint ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = waypoint.name,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            onClick = { onSelect(waypoint.id) },
                        )
                    }
                }
            }
            if (waypoints.isEmpty()) {
                Text(
                    text = stringResource(id = R.string.offline_map_waypoints_empty),
                    modifier = Modifier.padding(top = 6.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun WaypointInfoCard(
    uiState: OfflineMapUiState,
    waypoint: WaypointEntity,
) {
    Card {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(text = waypoint.name, style = MaterialTheme.typography.titleSmall)
            val distance = uiState.distanceToWaypoint
            val bearing = uiState.bearingToWaypoint
            if (distance != null && bearing != null) {
                Text(
                    text = stringResource(
                        id = R.string.offline_map_waypoint_distance,
                        formatDistance(distance),
                        formatBearing(bearing),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                Text(
                    text = stringResource(id = R.string.offline_map_no_location),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!uiState.hasCompass) {
                Text(
                    text = stringResource(id = R.string.offline_map_no_compass),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun MeasureCard(
    uiState: OfflineMapUiState,
    onModeChanged: (MapMeasureMode) -> Unit,
    onUndo: () -> Unit,
    onClear: () -> Unit,
) {
    val totalDistance = totalDistanceMeters(uiState.measurePoints)
    val totalArea = polygonAreaSquareMeters(uiState.measurePoints)
    Card {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                FilterChip(
                    selected = uiState.mode == MapMeasureMode.NONE,
                    onClick = { onModeChanged(MapMeasureMode.NONE) },
                    label = { Text(text = stringResource(id = R.string.offline_map_mode_navigate)) },
                )
                FilterChip(
                    selected = uiState.mode == MapMeasureMode.DISTANCE,
                    onClick = { onModeChanged(MapMeasureMode.DISTANCE) },
                    label = { Text(text = stringResource(id = R.string.offline_map_mode_distance)) },
                )
                FilterChip(
                    selected = uiState.mode == MapMeasureMode.AREA,
                    onClick = { onModeChanged(MapMeasureMode.AREA) },
                    label = { Text(text = stringResource(id = R.string.offline_map_mode_area)) },
                )
            }

            if (uiState.mode != MapMeasureMode.NONE) {
                val summary = when (uiState.mode) {
                    MapMeasureMode.DISTANCE -> stringResource(
                        id = R.string.offline_map_measure_distance_result,
                        uiState.measurePoints.size,
                        formatMeasureDistance(totalDistance),
                    )

                    MapMeasureMode.AREA -> stringResource(
                        id = R.string.offline_map_measure_area_result,
                        uiState.measurePoints.size,
                        formatMeasureArea(totalArea),
                    )

                    MapMeasureMode.NONE -> ""
                }
                Text(
                    text = summary,
                    modifier = Modifier.padding(horizontal = 4.dp),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = onUndo,
                        enabled = uiState.measurePoints.isNotEmpty(),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Undo,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(id = R.string.offline_map_undo),
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    }
                    TextButton(
                        onClick = onClear,
                        enabled = uiState.measurePoints.isNotEmpty(),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(id = R.string.offline_map_clear),
                            modifier = Modifier.padding(start = 4.dp),
                        )
                    }
                }
            }
        }
    }
}
