package com.alexandersv010.asvtools.feature.maps.waypoints

import android.Manifest
import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.permissions.PermissionsExplanationDialog
import com.alexandersv010.asvtools.core.permissions.rememberPermissionsRequest
import com.alexandersv010.asvtools.feature.maps.coordinates.LatLon
import com.alexandersv010.asvtools.feature.maps.coordinates.formatDecimal
import com.alexandersv010.asvtools.feature.maps.coordinates.formatDms
import kotlinx.coroutines.launch

/** Detalle de un waypoint con distancia, rumbo, enlace y QR. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WaypointDetailScreen(
    uiState: WaypointDetailUiState,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDeleted: () -> Unit,
    onRefreshLocation: () -> Unit,
    onGoToMap: () -> Unit,
    onGenerateQr: () -> Unit,
    onShareQr: () -> Unit,
    onShareHandled: () -> Unit,
    onDismissDeleteError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val copiedMessage = stringResource(id = R.string.waypoint_copied)

    val permissions = rememberPermissionsRequest(
        permissions = listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ),
    )
    var showPermissionDialog by rememberSaveable { mutableStateOf(false) }
    var showQrDialog by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    val waypoint = uiState.waypoint
    val latLon = waypoint?.let { LatLon(it.latitude, it.longitude) }

    LaunchedEffect(permissions.allPermissionsGranted) {
        if (permissions.allPermissionsGranted) onRefreshLocation()
    }

    LaunchedEffect(uiState.isDeleted) {
        if (uiState.isDeleted) onDeleted()
    }

    LaunchedEffect(uiState.shareQrUri) {
        val uri = uiState.shareQrUri ?: return@LaunchedEffect
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(send, context.getString(R.string.waypoint_share_qr)),
        )
        onShareHandled()
    }

    if (showPermissionDialog) {
        PermissionsExplanationDialog(
            titleRes = R.string.waypoint_permission_title,
            messageRes = R.string.waypoint_permission_message,
            onConfirm = {
                showPermissionDialog = false
                permissions.onRequestPermissions()
            },
            onDismiss = { showPermissionDialog = false },
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(text = stringResource(id = R.string.waypoints_delete_title)) },
            text = {
                Text(
                    text = stringResource(
                        id = R.string.waypoints_delete_message,
                        waypoint?.name.orEmpty(),
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDelete()
                    },
                ) {
                    Text(text = stringResource(id = R.string.waypoints_delete_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(text = stringResource(id = R.string.waypoints_delete_cancel))
                }
            },
        )
    }

    if (showQrDialog) {
        AlertDialog(
            onDismissRequest = { showQrDialog = false },
            title = { Text(text = stringResource(id = R.string.waypoint_qr_title)) },
            text = {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val bitmap = uiState.qrBitmap
                    if (bitmap != null) {
                        Image(
                            bitmap = bitmap.asImageBitmap(),
                            contentDescription = stringResource(id = R.string.waypoint_qr_title),
                            modifier = Modifier.size(240.dp),
                            contentScale = ContentScale.Fit,
                        )
                    } else if (uiState.qrError) {
                        Text(text = stringResource(id = R.string.waypoint_qr_error))
                    } else {
                        CircularProgressIndicator()
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { onShareQr() },
                    enabled = uiState.qrBitmap != null,
                ) {
                    Text(text = stringResource(id = R.string.waypoint_share_qr))
                }
            },
            dismissButton = {
                TextButton(onClick = { showQrDialog = false }) {
                    Text(text = stringResource(id = R.string.waypoints_delete_cancel))
                }
            },
        )
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.waypoint_detail_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onEdit, enabled = waypoint != null) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = stringResource(id = R.string.waypoints_edit),
                        )
                    }
                    IconButton(
                        onClick = { showDeleteDialog = true },
                        enabled = waypoint != null && !uiState.isDeleting,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(id = R.string.waypoints_delete),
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

                uiState.isMissing || waypoint == null -> Text(
                    text = stringResource(id = R.string.waypoint_missing),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    color = MaterialTheme.colorScheme.error,
                )

                else -> Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = waypoint.name,
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    if (waypoint.notes.isNotBlank()) {
                        Text(
                            text = waypoint.notes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    latLon?.let { point ->
                        CoordinateCard(
                            label = stringResource(id = R.string.coord_output_decimal),
                            value = formatDecimal(point),
                            onCopy = {
                                clipboard.setText(AnnotatedString(formatDecimal(point)))
                                scope.launch { snackbarHostState.showSnackbar(copiedMessage) }
                            },
                        )
                        CoordinateCard(
                            label = stringResource(id = R.string.coord_output_dms),
                            value = formatDms(point),
                            onCopy = {
                                clipboard.setText(AnnotatedString(formatDms(point)))
                                scope.launch { snackbarHostState.showSnackbar(copiedMessage) }
                            },
                        )
                    }

                    LocationCard(
                        uiState = uiState,
                        onRequestPermission = { showPermissionDialog = true },
                        onRefresh = onRefreshLocation,
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                latLon?.let { point ->
                                    val send = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            geoUri(point.latitude, point.longitude, waypoint.name),
                                        )
                                    }
                                    context.startActivity(
                                        Intent.createChooser(
                                            send,
                                            context.getString(R.string.waypoint_share),
                                        ),
                                    )
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Share,
                                contentDescription = null,
                            )
                            Text(
                                text = stringResource(id = R.string.waypoint_share),
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                onGenerateQr()
                                showQrDialog = true
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.QrCode2,
                                contentDescription = null,
                            )
                            Text(
                                text = stringResource(id = R.string.waypoint_show_qr),
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onGoToMap,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Map,
                            contentDescription = null,
                        )
                        Text(
                            text = stringResource(id = R.string.waypoint_go_to_map),
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }

                    if (uiState.deleteError) {
                        Text(
                            text = stringResource(id = R.string.waypoint_delete_error),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                        TextButton(onClick = onDismissDeleteError) {
                            Text(text = stringResource(id = R.string.waypoints_delete_cancel))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CoordinateCard(
    label: String,
    value: String,
    onCopy: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SelectionContainer {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = FontFamily.Monospace,
                        ),
                    )
                }
            }
            IconButton(onClick = onCopy) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = stringResource(id = R.string.coord_copy),
                )
            }
        }
    }
}

@Composable
private fun LocationCard(
    uiState: WaypointDetailUiState,
    onRequestPermission: () -> Unit,
    onRefresh: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(id = R.string.waypoint_from_here),
                style = MaterialTheme.typography.titleSmall,
            )
            when {
                uiState.distanceMeters != null && uiState.bearingDegrees != null -> {
                    Text(
                        text = stringResource(
                            id = R.string.waypoint_distance,
                            formatDistance(uiState.distanceMeters),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = stringResource(
                            id = R.string.waypoint_bearing,
                            formatBearing(uiState.bearingDegrees),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                uiState.locationPermissionMissing -> {
                    Text(
                        text = stringResource(id = R.string.waypoint_location_permission),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Button(onClick = onRequestPermission) {
                        Icon(
                            imageVector = Icons.Outlined.MyLocation,
                            contentDescription = null,
                        )
                        Text(
                            text = stringResource(id = R.string.waypoint_permission_action),
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }

                uiState.locationUnavailable -> {
                    Text(
                        text = stringResource(id = R.string.waypoint_location_unavailable),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(onClick = onRefresh) {
                        Text(text = stringResource(id = R.string.waypoint_refresh_location))
                    }
                }
            }
        }
    }
}
