package com.alexandersv010.asvtools.feature.maps.mbtiles

import android.Manifest
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold as MaterialScaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.onColor
import com.alexandersv010.asvtools.core.permissions.PermissionsExplanationDialog
import com.alexandersv010.asvtools.core.permissions.rememberPermissionsRequest
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Mapa offline desde un archivo MBTiles local.
 *
 * Dibuja las teselas ráster del archivo activo con arrastre y zoom, muestra la
 * ubicación y el rumbo de la brújula, y permite añadir, cambiar o borrar
 * archivos sin conexión.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MbTilesMapScreen(
    uiState: MbTilesUiState,
    onBack: () -> Unit,
    onScreenVisible: () -> Unit,
    onScreenHidden: () -> Unit,
    onRefreshPermissions: () -> Unit,
    onImportFile: (Uri) -> Unit,
    onSelectFile: (String) -> Unit,
    onDeleteFile: (String) -> Unit,
    onPan: (Float, Float) -> Unit,
    onZoomBy: (Float) -> Unit,
    onCenterLocation: () -> Unit,
    onRequestTiles: (List<MbTileKey>) -> Unit,
    onNoticeShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val snackbarHostState = remember { SnackbarHostState() }
    val permissions = rememberPermissionsRequest(
        permissions = listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ),
    )
    var showPermissionDialog by rememberSaveable { mutableStateOf(false) }
    var showFileDialog by rememberSaveable { mutableStateOf(false) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    val pickFile = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) onImportFile(uri)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { onScreenVisible() }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { onScreenHidden() }
    LaunchedEffect(permissions.allPermissionsGranted) {
        if (permissions.allPermissionsGranted) onRefreshPermissions()
    }

    val noticeText = uiState.notice?.let { notice -> noticeMessage(notice) }
    LaunchedEffect(uiState.notice) {
        if (noticeText != null) {
            snackbarHostState.showSnackbar(noticeText)
            onNoticeShown()
        }
    }

    LaunchedEffect(uiState.center, uiState.zoom, canvasSize, uiState.activeFile) {
        if (uiState.activeFile != null && canvasSize.width > 0 && canvasSize.height > 0) {
            val keys = MbTilesMath.visibleTileKeys(
                center = uiState.center,
                zoom = uiState.zoom,
                width = canvasSize.width / density.toDouble(),
                height = canvasSize.height / density.toDouble(),
            )
            onRequestTiles(keys)
        }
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

    if (showFileDialog) {
        AlertDialog(
            onDismissRequest = { showFileDialog = false },
            title = { Text(text = stringResource(id = R.string.mbtiles_files_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (uiState.files.isEmpty()) {
                        Text(
                            text = stringResource(id = R.string.mbtiles_files_empty),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    uiState.files.forEach { file ->
                        val selected = file.name == uiState.activeFile
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectFile(file.name)
                                    showFileDialog = false
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = file.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = MbTilesMath.formatSize(file.sizeBytes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(onClick = { onDeleteFile(file.name) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = stringResource(id = R.string.mbtiles_delete_file),
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showFileDialog = false
                        pickFile.launch(arrayOf("*/*"))
                    },
                ) {
                    Text(text = stringResource(id = R.string.mbtiles_add_file))
                }
            },
            dismissButton = {
                TextButton(onClick = { showFileDialog = false }) {
                    Text(text = stringResource(id = R.string.mbtiles_close))
                }
            },
        )
    }

    MaterialScaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.mbtiles_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { pickFile.launch(arrayOf("*/*")) }) {
                        Icon(
                            imageVector = Icons.Outlined.FolderOpen,
                            contentDescription = stringResource(id = R.string.mbtiles_add_file),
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
            val surfaceVariant = MaterialTheme.colorScheme.surfaceVariant
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { size -> canvasSize = size }
                    .pointerInput(uiState.activeFile) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            if (uiState.activeFile != null) {
                                onPan(pan.x / density, pan.y / density)
                                if (zoom != 1f) onZoomBy(zoom)
                            }
                        }
                    },
            ) {
                drawRect(color = surfaceVariant)
                if (uiState.activeFile == null) return@Canvas
                val zoom = uiState.zoom
                val tileZoom = kotlin.math.floor(zoom).toInt()
                val scale = 2.0.pow(zoom - tileZoom).toFloat()
                val tilePx = 256f * scale * density
                val centerWorldX = MbTilesMath.worldX(uiState.center.longitude, zoom)
                val centerWorldY = MbTilesMath.worldY(uiState.center.latitude, zoom)
                val originX = size.width / 2f - centerWorldX.toFloat() * density
                val originY = size.height / 2f - centerWorldY.toFloat() * density
                val tileDst = (tilePx + 1.5f).roundToInt()
                uiState.tiles.forEach { (id, bitmap) ->
                    val parts = id.split('/')
                    if (parts.size != 3) return@forEach
                    val keyZoom = parts[0].toIntOrNull() ?: return@forEach
                    if (keyZoom != tileZoom) return@forEach
                    val tx = parts[1].toIntOrNull() ?: return@forEach
                    val ty = parts[2].toIntOrNull() ?: return@forEach
                    val left = originX + tx * tilePx
                    val top = originY + ty * tilePx
                    if (left > size.width || top > size.height || left + tilePx < 0f || top + tilePx < 0f) {
                        return@forEach
                    }
                    drawImage(
                        image = bitmap,
                        dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
                        dstSize = IntSize(tileDst, tileDst),
                    )
                }
                uiState.location?.let { location ->
                    val pointX = (MbTilesMath.worldX(location.longitude, zoom) - centerWorldX)
                        .toFloat() * density + size.width / 2f
                    val pointY = (MbTilesMath.worldY(location.latitude, zoom) - centerWorldY)
                        .toFloat() * density + size.height / 2f
                    val marker = 9.dp.toPx()
                    drawCircle(
                        color = Color.White,
                        radius = marker + 3.dp.toPx(),
                        center = Offset(pointX, pointY),
                    )
                    drawCircle(
                        color = Color(0xFF1976D2),
                        radius = marker,
                        center = Offset(pointX, pointY),
                    )
                    val heading = uiState.headingDegrees
                    if (uiState.hasCompass && heading != null) {
                        val arrow = Path().apply {
                            moveTo(0f, -marker * 2.4f)
                            lineTo(-marker * 1.1f, -marker * 0.6f)
                            lineTo(0f, -marker * 1.1f)
                            lineTo(marker * 1.1f, -marker * 0.6f)
                            close()
                        }
                        rotate(degrees = heading, pivot = Offset(pointX, pointY)) {
                            drawPath(path = arrow, color = Color(0xFF1976D2))
                        }
                    }
                }
            }

            if (uiState.isLoading) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.TopCenter),
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .widthIn(max = 360.dp)
                    .fillMaxWidth(0.82f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (uiState.activeFile == null) {
                    Card {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(id = R.string.mbtiles_no_file_title),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = stringResource(id = R.string.mbtiles_no_file_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(
                                onClick = {
                                    if (uiState.files.isEmpty()) {
                                        pickFile.launch(arrayOf("*/*"))
                                    } else {
                                        showFileDialog = true
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(text = stringResource(id = R.string.mbtiles_pick_file))
                            }
                        }
                    }
                } else {
                    Card {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = stringResource(id = R.string.mbtiles_active_file),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = uiState.activeFile,
                                style = MaterialTheme.typography.titleSmall,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val title = uiState.info.title
                            if (title.isNotBlank() && title != uiState.activeFile) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = stringResource(
                                    id = R.string.mbtiles_info_zoom,
                                    uiState.info.minZoom,
                                    uiState.info.maxZoom,
                                    uiState.info.format.uppercase(),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            val bounds = uiState.info.bounds
                            if (bounds != null) {
                                Text(
                                    text = stringResource(
                                        id = R.string.mbtiles_info_bounds,
                                        formatCoordinate(bounds.minLat),
                                        formatCoordinate(bounds.minLon),
                                        formatCoordinate(bounds.maxLat),
                                        formatCoordinate(bounds.maxLon),
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                            ) {
                                TextButton(onClick = { showFileDialog = true }) {
                                    Text(text = stringResource(id = R.string.mbtiles_change_file))
                                }
                                TextButton(onClick = { onDeleteFile(uiState.activeFile) }) {
                                    Text(text = stringResource(id = R.string.mbtiles_delete_file))
                                }
                            }
                        }
                    }
                }

                if (!uiState.hasLocationPermission) {
                    Card {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(id = R.string.mbtiles_location_needed),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            Button(onClick = { showPermissionDialog = true }) {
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
                    onClick = onCenterLocation,
                )
                SmallMapButton(
                    icon = Icons.Outlined.Add,
                    description = stringResource(id = R.string.offline_map_zoom_in),
                    onClick = { onZoomBy(2f) },
                )
                SmallMapButton(
                    icon = Icons.Outlined.Remove,
                    description = stringResource(id = R.string.offline_map_zoom_out),
                    onClick = { onZoomBy(0.5f) },
                )
            }

            val attribution = uiState.info.attribution
            if (uiState.activeFile != null) {
                Text(
                    text = if (attribution.isNotBlank()) {
                        attribution
                    } else {
                        stringResource(id = R.string.mbtiles_offline_note)
                    },
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                        .background(Color.Black.copy(alpha = 0.58f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = onColor(Color.Black),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (uiState.activeFile != null && !uiState.hasCompass) {
                Card(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    ),
                ) {
                    Text(
                        text = stringResource(id = R.string.offline_map_no_compass),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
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

@Composable
private fun noticeMessage(notice: MbTilesNotice): String = when (notice) {
    MbTilesNotice.IMPORT_OK -> stringResource(id = R.string.mbtiles_notice_import_ok)
    MbTilesNotice.IMPORT_EMPTY -> stringResource(id = R.string.mbtiles_notice_empty)
    MbTilesNotice.IMPORT_NOT_SQLITE -> stringResource(id = R.string.mbtiles_notice_not_sqlite)
    MbTilesNotice.IMPORT_NO_TILES -> stringResource(id = R.string.mbtiles_notice_no_tiles)
    MbTilesNotice.IMPORT_FAILED -> stringResource(id = R.string.mbtiles_notice_failed)
    MbTilesNotice.FILE_DELETED -> stringResource(id = R.string.mbtiles_notice_deleted)
    MbTilesNotice.LOCATION_UNAVAILABLE -> stringResource(id = R.string.mbtiles_notice_no_location)
    MbTilesNotice.NO_FILES -> stringResource(id = R.string.mbtiles_files_empty)
}

private fun formatCoordinate(value: Double): String =
    String.format(java.util.Locale.US, "%.3f", value).replace('.', ',')
