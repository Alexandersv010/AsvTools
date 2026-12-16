package com.alexandersv010.asvtools.feature.bluetooth.tracker

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.permissions.AsvToolsPermissions
import com.alexandersv010.asvtools.feature.bluetooth.UNKNOWN_BLE_NAME
import com.alexandersv010.asvtools.core.permissions.rememberPermissionsRequest
import kotlin.math.roundToInt

/**
 * Detector de rastreadores.
 *
 * La vigilancia es de primer plano: escanea 30 s, descansa 30 s y se detiene a
 * los 60 min o al salir. La pantalla se mantiene encendida mientras vigila.
 * El aviso de «probable» se muestra aquí y, si hay permiso, como notificación
 * local. Esta herramienta no puede detectar todos los rastreadores: muchas
 * etiquetas cambian de MAC y algunas redes no son visibles.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BtTrackerScreen(
    uiState: TrackerDetectorUiState,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onStartWatch: () -> Unit,
    onStopWatch: () -> Unit,
    onMarkAsMine: (String) -> Unit,
    onDismissAlert: (String) -> Unit,
    onMovedToBackground: () -> Unit,
    onLeftScreen: () -> Unit,
    onRefreshBluetooth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val permissions = rememberPermissionsRequest(permissions = AsvToolsPermissions.bluetooth)

    var showPermissionExplanation by rememberSaveable { mutableStateOf(false) }
    var showNotificationDialog by rememberSaveable { mutableStateOf(false) }
    var locationEnabled by remember { mutableStateOf(isLocationEnabled(context)) }
    var notificationsGranted by remember { mutableStateOf(notificationsGranted(context)) }

    val bluetoothEnabler = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        onRefreshBluetooth()
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notificationsGranted = granted
        onStartWatch()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        locationEnabled = isLocationEnabled(context)
        notificationsGranted = notificationsGranted(context)
        onRefreshBluetooth()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        onMovedToBackground()
    }

    DisposableEffect(Unit) {
        onDispose { onLeftScreen() }
    }

    DisposableEffect(uiState.isRunning) {
        view.keepScreenOn = uiState.isRunning
        onDispose { view.keepScreenOn = false }
    }

    LaunchedEffect(permissions.allPermissionsGranted) {
        if (permissions.allPermissionsGranted) {
            locationEnabled = isLocationEnabled(context)
            onRefreshBluetooth()
        }
    }

    val readyToWatch = permissions.allPermissionsGranted &&
        uiState.hasBluetooth &&
        uiState.bluetoothEnabled &&
        locationEnabled

    val startAction: () -> Unit = {
        if (uiState.isRunning) {
            onStopWatch()
        } else if (!permissions.allPermissionsGranted) {
            showPermissionExplanation = true
        } else if (!uiState.hasBluetooth) {
            // La tarjeta de aviso ya explica que no hay hardware BLE.
        } else if (!uiState.bluetoothEnabled) {
            runCatching {
                bluetoothEnabler.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
            }
        } else if (!locationEnabled) {
            openSystemSettings(context, Settings.ACTION_LOCATION_SOURCE_SETTINGS)
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !notificationsGranted
        ) {
            showNotificationDialog = true
        } else {
            onStartWatch()
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.bt_tracker_title)) },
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
                            contentDescription = stringResource(
                                id = R.string.bt_tracker_ignored_settings,
                            ),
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
            item(key = "intro") {
                Text(
                    text = stringResource(id = R.string.bt_tracker_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item(key = "limitations") {
                TrackerInfoCard(
                    title = stringResource(id = R.string.bt_tracker_limitations_title),
                    body = stringResource(id = R.string.bt_tracker_limitations_body),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                )
            }

            if (!uiState.hasBluetooth) {
                item(key = "no-bluetooth") {
                    TrackerInfoCard(
                        title = stringResource(id = R.string.bt_no_hardware_title),
                        body = stringResource(id = R.string.bt_no_hardware_body),
                    )
                }
            } else if (!permissions.allPermissionsGranted) {
                item(key = "permission") {
                    TrackerPermissionCard(
                        onRequest = { showPermissionExplanation = true },
                        onOpenSettings = {
                            openSystemSettings(
                                context,
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                packageUri = true,
                            )
                        },
                    )
                }
            } else if (!uiState.bluetoothEnabled) {
                item(key = "bluetooth-off") {
                    TrackerActionCard(
                        title = stringResource(id = R.string.bt_off_title),
                        body = stringResource(id = R.string.bt_tracker_bluetooth_off_body),
                        action = stringResource(id = R.string.bt_off_action),
                        onAction = {
                            runCatching {
                                bluetoothEnabler.launch(
                                    Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE),
                                )
                            }
                        },
                    )
                }
            } else if (!locationEnabled) {
                item(key = "location-off") {
                    TrackerActionCard(
                        title = stringResource(id = R.string.bt_location_title),
                        body = stringResource(id = R.string.bt_location_body),
                        action = stringResource(id = R.string.bt_location_action),
                        onAction = {
                            openSystemSettings(
                                context,
                                Settings.ACTION_LOCATION_SOURCE_SETTINGS,
                            )
                        },
                    )
                }
            }

            item(key = "control") {
                TrackerControlCard(
                    uiState = uiState,
                    readyToWatch = readyToWatch,
                    onStartClick = startAction,
                )
            }

            if (uiState.isRunning || uiState.devices.isNotEmpty()) {
                item(key = "list-header") {
                    Text(
                        text = stringResource(
                            id = R.string.bt_tracker_devices_header,
                            uiState.devices.size,
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (uiState.devices.isEmpty()) {
                    item(key = "empty") {
                        TrackerInfoCard(
                            title = stringResource(id = R.string.bt_tracker_empty_title),
                            body = stringResource(id = R.string.bt_tracker_empty_body),
                        )
                    }
                }

                items(
                    items = uiState.devices,
                    key = { device -> device.address },
                ) { device ->
                    TrackerDeviceCard(device = device)
                }
            }

            item(key = "privacy") {
                Text(
                    text = stringResource(id = R.string.bt_tracker_privacy_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (showPermissionExplanation) {
        AlertDialog(
            onDismissRequest = { showPermissionExplanation = false },
            title = { Text(text = stringResource(id = R.string.bt_permission_title)) },
            text = { Text(text = stringResource(id = R.string.bt_permission_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPermissionExplanation = false
                        permissions.onRequestPermissions()
                    },
                ) {
                    Text(text = stringResource(id = R.string.bt_permission_allow))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPermissionExplanation = false }) {
                    Text(text = stringResource(id = R.string.permission_dialog_dismiss))
                }
            },
        )
    }

    if (showNotificationDialog) {
        AlertDialog(
            onDismissRequest = { showNotificationDialog = false },
            title = {
                Text(text = stringResource(id = R.string.bt_tracker_notification_permission_title))
            },
            text = {
                Text(text = stringResource(id = R.string.bt_tracker_notification_permission_message))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showNotificationDialog = false
                        notificationPermissionLauncher.launch(
                            Manifest.permission.POST_NOTIFICATIONS,
                        )
                    },
                ) {
                    Text(
                        text = stringResource(
                            id = R.string.bt_tracker_notification_permission_allow,
                        ),
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showNotificationDialog = false
                        onStartWatch()
                    },
                ) {
                    Text(
                        text = stringResource(
                            id = R.string.bt_tracker_notification_permission_skip,
                        ),
                    )
                }
            },
        )
    }

    uiState.pendingAlerts.firstOrNull()?.let { alert ->
        TrackerAlertDialog(
            device = alert,
            onMarkAsMine = { onMarkAsMine(alert.address) },
            onStop = {
                onDismissAlert(alert.address)
                onStopWatch()
            },
            onDismiss = { onDismissAlert(alert.address) },
        )
    }
}

@Composable
private fun TrackerControlCard(
    uiState: TrackerDetectorUiState,
    readyToWatch: Boolean,
    onStartClick: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(id = uiState.phase.labelRes()),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(
                            id = R.string.bt_tracker_elapsed,
                            formatDuration(uiState.elapsedSeconds),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (uiState.isRunning) {
                        Text(
                            text = stringResource(
                                id = R.string.bt_tracker_phase_remaining,
                                uiState.phaseRemainingSeconds,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Button(
                    onClick = onStartClick,
                    enabled = uiState.isRunning || readyToWatch,
                ) {
                    Icon(
                        imageVector = if (uiState.isRunning) {
                            Icons.Outlined.Stop
                        } else {
                            Icons.Outlined.PlayArrow
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            id = if (uiState.isRunning) {
                                R.string.bt_tracker_stop
                            } else {
                                R.string.bt_tracker_start
                            },
                        ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = stringResource(id = R.string.bt_tracker_window_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (uiState.isRunning) {
                Text(
                    text = stringResource(id = R.string.bt_tracker_screen_on_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!uiState.motionSensorAvailable) {
                Text(
                    text = stringResource(id = R.string.bt_tracker_no_motion_sensor),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            val stopReason = uiState.stopReason
            if (stopReason != null) {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(id = stopReason.messageRes()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            val error = uiState.error
            if (error != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(id = error.messageRes()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun TrackerDeviceCard(
    device: TrackerDeviceUi,
    modifier: Modifier = Modifier,
) {
    val containerColor = when (device.verdict) {
        TrackerVerdict.PROBABLE -> MaterialTheme.colorScheme.errorContainer
        TrackerVerdict.SUSPICIOUS -> MaterialTheme.colorScheme.secondaryContainer
        TrackerVerdict.OBSERVING -> MaterialTheme.colorScheme.surfaceVariant
    }
    val evidence = device.evidence
    val hintLabels = device.hints.map { hint -> stringResource(id = hint.labelRes()) }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = device.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = device.address,
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = stringResource(
                        id = device.verdict.labelRes(),
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(
                    id = R.string.bt_tracker_evidence,
                    evidence.sessions,
                    evidence.presentMinutes,
                    evidence.meanRssi.roundToInt(),
                ),
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = stringResource(
                    id = R.string.bt_tracker_score,
                    evidence.score,
                ),
                style = MaterialTheme.typography.labelMedium,
            )
            Text(
                text = stringResource(
                    id = if (evidence.rssiStable) {
                        R.string.bt_tracker_rssi_stable
                    } else {
                        R.string.bt_tracker_rssi_unstable
                    },
                ),
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = movementText(evidence),
                style = MaterialTheme.typography.bodySmall,
            )

            if (device.hints.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(
                        id = R.string.bt_tracker_hints,
                        hintLabels.joinToString(),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            device.manufacturerName?.let { manufacturer ->
                Text(
                    text = stringResource(
                        id = R.string.bt_tracker_manufacturer,
                        manufacturer,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!device.connectable) {
                Text(
                    text = stringResource(id = R.string.bt_not_connectable),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun TrackerAlertDialog(
    device: TrackerDeviceUi,
    onMarkAsMine: () -> Unit,
    onStop: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(id = R.string.bt_tracker_alert_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(
                        id = R.string.bt_tracker_alert_body,
                        device.name.takeUnless { it == UNKNOWN_BLE_NAME } ?: device.address,
                    ),
                )
                Text(
                    text = stringResource(id = R.string.bt_tracker_alert_advice),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onMarkAsMine) {
                Text(text = stringResource(id = R.string.bt_tracker_alert_mine))
            }
        },
        dismissButton = {
            TextButton(onClick = onStop) {
                Text(text = stringResource(id = R.string.bt_tracker_alert_stop))
            }
        },
    )
}

@Composable
private fun TrackerPermissionCard(
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.bt_permission_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(id = R.string.bt_permission_message),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onRequest) {
                    Text(text = stringResource(id = R.string.bt_permission_allow))
                }
                OutlinedButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(id = R.string.bt_open_settings))
                }
            }
        }
    }
}

@Composable
private fun TrackerActionCard(
    title: String,
    body: String,
    action: String,
    onAction: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(onClick = onAction) {
                Text(text = action)
            }
        }
    }
}

@Composable
private fun TrackerInfoCard(
    title: String,
    body: String,
    containerColor: androidx.compose.ui.graphics.Color? = null,
) {
    val colors = if (containerColor != null) {
        CardDefaults.cardColors(containerColor = containerColor)
    } else {
        CardDefaults.cardColors()
    }
    Card(modifier = Modifier.fillMaxWidth(), colors = colors) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun movementText(evidence: TrackerEvidence): String {
    val correlation = evidence.movementCorrelation
    return when {
        correlation != null -> stringResource(
            id = R.string.bt_tracker_movement_values,
            correlation,
            evidence.movementWindows,
            evidence.movementReversals,
        )
        evidence.movementReversals > 0 -> stringResource(
            id = R.string.bt_tracker_movement_pattern,
            evidence.movementReversals,
        )
        else -> stringResource(id = R.string.bt_tracker_movement_none)
    }
}

private fun formatDuration(seconds: Long): String {
    val safeSeconds = seconds.coerceAtLeast(0L)
    val hours = safeSeconds / 3_600
    val minutes = (safeSeconds % 3_600) / 60
    val remainingSeconds = safeSeconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, remainingSeconds)
    } else {
        "%02d:%02d".format(minutes, remainingSeconds)
    }
}

private fun openSystemSettings(
    context: Context,
    action: String,
    packageUri: Boolean = false,
) {
    val intent = if (packageUri) {
        Intent(
            action,
            Uri.parse("package:${context.packageName}"),
        )
    } else {
        Intent(action)
    }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

private fun isLocationEnabled(context: Context): Boolean {
    val manager = context.getSystemService(LocationManager::class.java) ?: return false
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        manager.isLocationEnabled
    } else {
        @Suppress("DEPRECATION")
        manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }
}

private fun notificationsGranted(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED

private fun WatchPhase.labelRes(): Int = when (this) {
    WatchPhase.IDLE -> R.string.bt_tracker_phase_idle
    WatchPhase.SCANNING -> R.string.bt_tracker_phase_scanning
    WatchPhase.RESTING -> R.string.bt_tracker_phase_resting
    WatchPhase.STOPPED -> R.string.bt_tracker_phase_stopped
}

private fun WatchStopReason.messageRes(): Int = when (this) {
    WatchStopReason.USER -> R.string.bt_tracker_stop_user
    WatchStopReason.BACKGROUND -> R.string.bt_tracker_stop_background
    WatchStopReason.MAX_DURATION -> R.string.bt_tracker_stop_max
    WatchStopReason.LEFT_SCREEN -> R.string.bt_tracker_stop_left
    WatchStopReason.BLUETOOTH_OFF -> R.string.bt_tracker_stop_bluetooth
    WatchStopReason.SCAN_FAILED -> R.string.bt_tracker_stop_scan_failed
}

private fun TrackerError.messageRes(): Int = when (this) {
    TrackerError.NO_BLUETOOTH -> R.string.bt_no_hardware_body
    TrackerError.BLUETOOTH_OFF -> R.string.bt_off_body
    TrackerError.PERMISSION -> R.string.bt_error_permission
    TrackerError.SCAN_FAILED -> R.string.bt_error_scan_failed
}

private fun TrackerVerdict.labelRes(): Int = when (this) {
    TrackerVerdict.OBSERVING -> R.string.bt_tracker_verdict_observing
    TrackerVerdict.SUSPICIOUS -> R.string.bt_tracker_verdict_suspicious
    TrackerVerdict.PROBABLE -> R.string.bt_tracker_verdict_probable
}

private fun TrackerHint.labelRes(): Int = when (this) {
    TrackerHint.IBEACON -> R.string.bt_tracker_hint_ibeacon
    TrackerHint.EDDYSTONE -> R.string.bt_tracker_hint_eddystone
    TrackerHint.APPLE_FIND_MY -> R.string.bt_tracker_hint_apple_find_my
    TrackerHint.TILE -> R.string.bt_tracker_hint_tile
    TrackerHint.CHIPOLO -> R.string.bt_tracker_hint_chipolo
    TrackerHint.SAMSUNG_SMARTTAG -> R.string.bt_tracker_hint_smarttag
    TrackerHint.UNNAMED -> R.string.bt_tracker_hint_unnamed
    TrackerHint.NON_CONNECTABLE -> R.string.bt_tracker_hint_non_connectable
    TrackerHint.TRACKER_VENDOR -> R.string.bt_tracker_hint_vendor
}
