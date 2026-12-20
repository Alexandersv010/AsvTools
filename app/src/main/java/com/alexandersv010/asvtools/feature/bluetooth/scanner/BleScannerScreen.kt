package com.alexandersv010.asvtools.feature.bluetooth.scanner

import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.Intent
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
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.TrendingDown
import androidx.compose.material.icons.outlined.TrendingFlat
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.permissions.AsvToolsPermissions
import com.alexandersv010.asvtools.core.permissions.rememberPermissionsRequest
import com.alexandersv010.asvtools.feature.bluetooth.BleDeviceSnapshot
import com.alexandersv010.asvtools.feature.bluetooth.BleSignalBars
import com.alexandersv010.asvtools.feature.bluetooth.SignalTrend
import kotlin.math.roundToInt

/**
 * Escáner BLE.
 *
 * Antes de escanear explica el permiso, comprueba el adaptador y, en Android 11
 * o anterior, que la ubicación esté activa. La lista acumula por dirección y
 * se actualiza como mucho dos veces por segundo desde el ViewModel. El escaneo
 * se detiene al pasar a segundo plano, al salir y a los 60 s.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BleScannerScreen(
    uiState: BleScannerUiState,
    onBack: () -> Unit,
    onOpenHistory: () -> Unit,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onOpenDevice: (String) -> Unit,
    onNoticeShown: () -> Unit,
    onRefreshBluetooth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val permissions = rememberPermissionsRequest(permissions = AsvToolsPermissions.bluetooth)
    val snackbarHostState = remember { SnackbarHostState() }

    var showPermissionExplanation by rememberSaveable { mutableStateOf(false) }
    var locationEnabled by remember { mutableStateOf(isLocationEnabled(context)) }
    var query by rememberSaveable { mutableStateOf("") }
    var minRssi by rememberSaveable { mutableFloatStateOf(-100f) }

    val autoStopMessage = stringResource(id = R.string.bt_scan_auto_stop)
    val saveErrorMessage = stringResource(id = R.string.bt_scan_save_error)

    val bluetoothEnabler = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        onRefreshBluetooth()
    }

    LifecycleEventEffect(event = Lifecycle.Event.ON_RESUME) {
        locationEnabled = isLocationEnabled(context)
        onRefreshBluetooth()
    }

    LaunchedEffect(permissions.allPermissionsGranted) {
        if (permissions.allPermissionsGranted) {
            locationEnabled = isLocationEnabled(context)
            onRefreshBluetooth()
        }
    }

    LifecycleEventEffect(event = Lifecycle.Event.ON_PAUSE) {
        onStopScan()
    }

    DisposableEffect(Unit) {
        onDispose { onStopScan() }
    }

    LaunchedEffect(uiState.notice) {
        val message = when (uiState.notice) {
            BleScannerNotice.AUTO_STOPPED -> autoStopMessage
            BleScannerNotice.SAVE_FAILED -> saveErrorMessage
            null -> null
        }
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            onNoticeShown()
        }
    }

    // Sin neverForLocation, Android también puede exigir la ubicación activa
    // en 12+ para entregar anuncios de beacons; se comprueba en todas las APIs.
    val readyToScan = permissions.allPermissionsGranted &&
        uiState.hasBluetooth &&
        uiState.bluetoothEnabled &&
        locationEnabled

    val visibleDevices = uiState.devices.filter { device ->
        val matchesQuery = query.isBlank() ||
            device.name.contains(query, ignoreCase = true) ||
            device.address.contains(query, ignoreCase = true)
        matchesQuery && device.displayRssi >= minRssi.roundToInt()
    }

    /** Abre un ajuste del sistema sin depender de la Activity. */
    fun openSystemSettings(action: String) {
        val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.bt_scanner_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenHistory) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = stringResource(id = R.string.bt_open_history),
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
                    text = stringResource(id = R.string.bt_scanner_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (!uiState.hasBluetooth) {
                item(key = "no-bluetooth") {
                    BtMessageCard(
                        title = stringResource(id = R.string.bt_no_hardware_title),
                        body = stringResource(id = R.string.bt_no_hardware_body),
                    )
                }
            } else if (!permissions.allPermissionsGranted) {
                item(key = "permission") {
                    BtPermissionCard(
                        showSettings = true,
                        onRequest = { showPermissionExplanation = true },
                        onOpenSettings = {
                            val intent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.parse("package:${context.packageName}"),
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            runCatching { context.startActivity(intent) }
                        },
                    )
                }
            } else if (!uiState.bluetoothEnabled) {
                item(key = "bluetooth-off") {
                    BtActionCard(
                        title = stringResource(id = R.string.bt_off_title),
                        body = stringResource(id = R.string.bt_off_body),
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
                    BtActionCard(
                        title = stringResource(id = R.string.bt_location_title),
                        body = stringResource(id = R.string.bt_location_body),
                        action = stringResource(id = R.string.bt_location_action),
                        onAction = {
                            openSystemSettings(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                        },
                    )
                }
            }

            item(key = "scan-control") {
                ScanControlCard(
                    uiState = uiState,
                    readyToScan = readyToScan,
                    onStartScan = onStartScan,
                    onStopScan = onStopScan,
                )
            }

            if (readyToScan || uiState.devices.isNotEmpty()) {
                item(key = "filters") {
                    FilterCard(
                        query = query,
                        onQueryChange = { query = it },
                        minRssi = minRssi,
                        onMinRssiChange = { minRssi = it },
                    )
                }

                item(key = "list-header") {
                    Text(
                        text = stringResource(
                            id = R.string.bt_scan_count,
                            visibleDevices.size,
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (visibleDevices.isEmpty()) {
                    item(key = "empty") {
                        BtMessageCard(
                            title = stringResource(
                                id = if (uiState.isScanning) {
                                    R.string.bt_searching_title
                                } else {
                                    R.string.bt_no_results_title
                                },
                            ),
                            body = stringResource(
                                id = if (uiState.isScanning) {
                                    R.string.bt_searching_body
                                } else {
                                    R.string.bt_no_results_body
                                },
                            ),
                        )
                    }
                }

                items(
                    items = visibleDevices,
                    key = { device -> device.address },
                ) { device ->
                    BleDeviceCard(
                        device = device,
                        onClick = { onOpenDevice(device.address) },
                    )
                }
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
}

@Composable
private fun ScanControlCard(
    uiState: BleScannerUiState,
    readyToScan: Boolean,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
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
                        text = stringResource(
                            id = if (uiState.isScanning) {
                                R.string.bt_scan_status_scanning
                            } else {
                                R.string.bt_scan_status_idle
                            },
                        ),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(id = R.string.bt_scan_max_duration),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Button(
                    onClick = if (uiState.isScanning) onStopScan else onStartScan,
                    enabled = uiState.isScanning || readyToScan,
                ) {
                    Icon(
                        imageVector = if (uiState.isScanning) {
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
                            id = if (uiState.isScanning) {
                                R.string.bt_scan_stop
                            } else {
                                R.string.bt_scan_start
                            },
                        ),
                    )
                }
            }

            if (uiState.isScanning) {
                Spacer(modifier = Modifier.height(12.dp))
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            val error = uiState.error
            if (error != null && error != BleScannerError.BLUETOOTH_OFF) {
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
private fun FilterCard(
    query: String,
    onQueryChange: (String) -> Unit,
    minRssi: Float,
    onMinRssiChange: (Float) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(text = stringResource(id = R.string.bt_filter_label)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                    )
                },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(
                                imageVector = Icons.Outlined.Clear,
                                contentDescription = stringResource(id = R.string.bt_filter_clear),
                            )
                        }
                    }
                } else {
                    null
                },
            )

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(
                    id = R.string.bt_min_rssi,
                    minRssi.roundToInt(),
                ),
                style = MaterialTheme.typography.labelLarge,
            )
            Slider(
                value = minRssi,
                onValueChange = onMinRssiChange,
                valueRange = -100f..-40f,
                steps = 59,
            )
        }
    }
}

@Composable
private fun BleDeviceCard(
    device: BleDeviceSnapshot,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BleSignalBars(
                level = device.signalLevel,
                modifier = Modifier.width(28.dp),
            )

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = device.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(id = R.string.bt_rssi_value, device.displayRssi),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    TrendIcon(trend = device.trend)
                }
                Text(
                    text = device.address,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    (device.vendor ?: device.manufacturerName)?.let { vendor ->
                        Text(
                            text = vendor,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                    if (device.bonded) {
                        Text(
                            text = stringResource(id = R.string.bt_bonded),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                    if (device.serviceUuids.isNotEmpty()) {
                        Text(
                            text = stringResource(
                                id = R.string.bt_services_count,
                                device.serviceUuids.size,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (device.connectable) {
                        Text(
                            text = stringResource(id = R.string.bt_connectable),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrendIcon(trend: SignalTrend) {
    val (icon, description) = when (trend) {
        SignalTrend.UP -> Icons.Outlined.TrendingUp to R.string.bt_trend_up
        SignalTrend.DOWN -> Icons.Outlined.TrendingDown to R.string.bt_trend_down
        SignalTrend.STABLE -> Icons.Outlined.TrendingFlat to R.string.bt_trend_stable
    }
    Icon(
        imageVector = icon,
        contentDescription = stringResource(id = description),
        modifier = Modifier
            .padding(start = 4.dp)
            .size(18.dp),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun BtPermissionCard(
    showSettings: Boolean,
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
                if (showSettings) {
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
}

@Composable
private fun BtActionCard(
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
private fun BtMessageCard(
    title: String,
    body: String,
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
        }
    }
}

private fun BleScannerError.messageRes(): Int = when (this) {
    BleScannerError.BLUETOOTH_OFF -> R.string.bt_off_body
    BleScannerError.NO_BLUETOOTH -> R.string.bt_no_hardware_body
    BleScannerError.NO_SCANNER -> R.string.bt_error_no_scanner
    BleScannerError.PERMISSION -> R.string.bt_error_permission
    BleScannerError.SCAN_FAILED -> R.string.bt_error_scan_failed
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
