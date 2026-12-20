package com.alexandersv010.asvtools.feature.bluetooth.gatt

import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.Intent
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.permissions.AsvToolsPermissions
import com.alexandersv010.asvtools.core.permissions.rememberPermissionsRequest
import com.alexandersv010.asvtools.feature.bluetooth.BleSignalBars
import com.alexandersv010.asvtools.feature.bluetooth.signalBars
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

/**
 * Inspector GATT de primer plano.
 *
 * La selección usa el mismo permiso BLE ya existente. La pantalla cierra la
 * conexión al salir, al pasar a segundo plano y al volver atrás; el ViewModel
 * también la cierra en errores y en `onCleared`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GattInspectorScreen(
    uiState: GattUiState,
    onBack: () -> Unit,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onSelectDevice: (GattDeviceOption) -> Unit,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onRetry: () -> Unit,
    onRead: (String) -> Unit,
    onWrite: (String, ByteArray, Boolean) -> Unit,
    onToggleNotifications: (String) -> Unit,
    onClearReadLog: () -> Unit,
    onClearNotificationLog: () -> Unit,
    onMovedToBackground: () -> Unit,
    onLeftScreen: () -> Unit,
    onRefreshBluetooth: () -> Unit,
    onNoticeShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val permissions = rememberPermissionsRequest(permissions = AsvToolsPermissions.bluetooth)
    val connectPermissions = rememberPermissionsRequest(
        permissions = AsvToolsPermissions.bluetoothConnect,
    )
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val copiedMessage = stringResource(id = R.string.bt_gatt_copied)

    var showPermissionExplanation by rememberSaveable { mutableStateOf(false) }
    var locationEnabled by remember { mutableStateOf(isLocationEnabled(context)) }
    var autoScanAttempted by rememberSaveable { mutableStateOf(false) }
    var writeTarget by remember { mutableStateOf<GattCharacteristicItem?>(null) }

    val bluetoothEnabler = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        onRefreshBluetooth()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        locationEnabled = isLocationEnabled(context)
        onRefreshBluetooth()
    }

    LaunchedEffect(permissions.allPermissionsGranted) {
        if (permissions.allPermissionsGranted) {
            locationEnabled = isLocationEnabled(context)
            onRefreshBluetooth()
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        onMovedToBackground()
    }

    DisposableEffect(Unit) {
        onDispose { onLeftScreen() }
    }

    LaunchedEffect(uiState.phase) {
        if (uiState.phase != GattPhase.CONNECTED) writeTarget = null
    }

    val handleBack: () -> Unit = {
        onDisconnect()
        onBack()
    }
    BackHandler(
        enabled = uiState.phase == GattPhase.CONNECTING ||
            uiState.phase == GattPhase.DISCOVERING ||
            uiState.phase == GattPhase.CONNECTED,
        onBack = handleBack,
    )

    val readyToScan = permissions.allPermissionsGranted &&
        uiState.hasBluetooth &&
        uiState.bluetoothEnabled &&
        locationEnabled
    val canConnect = connectPermissions.allPermissionsGranted &&
        uiState.hasBluetooth &&
        uiState.bluetoothEnabled

    LaunchedEffect(readyToScan, uiState.phase, uiState.isScanning) {
        if (readyToScan && uiState.phase == GattPhase.IDLE &&
            !uiState.isScanning && !autoScanAttempted
        ) {
            autoScanAttempted = true
            onStartScan()
        }
    }

    val noticeMessage = uiState.notice?.let { notice ->
        stringResource(id = notice.messageRes())
    }
    LaunchedEffect(uiState.notice) {
        if (noticeMessage != null) {
            snackbarHostState.showSnackbar(noticeMessage)
            onNoticeShown()
        }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.bt_gatt_title)) },
                navigationIcon = {
                    IconButton(onClick = handleBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        when (uiState.phase) {
            GattPhase.IDLE, GattPhase.ERROR -> GattSelectionContent(
                uiState = uiState,
                readyToScan = readyToScan,
                canConnect = canConnect,
                permissionsGranted = permissions.allPermissionsGranted,
                locationEnabled = locationEnabled,
                onStartScan = onStartScan,
                onStopScan = onStopScan,
                onSelectDevice = onSelectDevice,
                onConnect = onConnect,
                onRetry = onRetry,
                onEnableBluetooth = {
                    runCatching {
                        bluetoothEnabler.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
                    }
                },
                onRequestPermissions = { showPermissionExplanation = true },
                onOpenSettings = {
                    openSystemSettings(
                        context,
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        packageUri = true,
                    )
                },
                onOpenLocation = {
                    openSystemSettings(context, Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                },
                modifier = Modifier.padding(innerPadding),
            )

            GattPhase.CONNECTING, GattPhase.DISCOVERING -> GattConnectingContent(
                uiState = uiState,
                onDisconnect = onDisconnect,
                modifier = Modifier.padding(innerPadding),
            )

            GattPhase.CONNECTED -> GattConnectedContent(
                uiState = uiState,
                onDisconnect = onDisconnect,
                onRead = onRead,
                onWriteClick = { writeTarget = it },
                onToggleNotifications = onToggleNotifications,
                onClearReadLog = onClearReadLog,
                onClearNotificationLog = onClearNotificationLog,
                onCopyNotifications = {
                    val text = buildNotificationClipboard(uiState.notificationLog)
                    clipboard.setText(AnnotatedString(text))
                    scope.launch {
                        snackbarHostState.showSnackbar(copiedMessage)
                    }
                },
                modifier = Modifier.padding(innerPadding),
            )
        }
    }

    writeTarget?.let { target ->
        GattWriteDialog(
            characteristic = target,
            onDismiss = { writeTarget = null },
            onConfirm = { payload, withResponse ->
                writeTarget = null
                onWrite(target.key, payload, withResponse)
            },
        )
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
private fun GattSelectionContent(
    uiState: GattUiState,
    readyToScan: Boolean,
    canConnect: Boolean,
    permissionsGranted: Boolean,
    locationEnabled: Boolean,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    onSelectDevice: (GattDeviceOption) -> Unit,
    onConnect: () -> Unit,
    onRetry: () -> Unit,
    onEnableBluetooth: () -> Unit,
    onRequestPermissions: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLocation: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var showHistory by rememberSaveable { mutableStateOf(false) }
    val selected = uiState.selected
    val detected = uiState.discovered.filter { it.matches(query) }
    val history = uiState.history.filter { it.matches(query) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "intro") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = stringResource(id = R.string.bt_gatt_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(id = R.string.bt_gatt_battery_warning),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }

        if (!uiState.hasBluetooth) {
            item(key = "no-bluetooth") {
                GattInfoCard(
                    title = stringResource(id = R.string.bt_no_hardware_title),
                    body = stringResource(id = R.string.bt_no_hardware_body),
                )
            }
        } else if (!permissionsGranted) {
            item(key = "permission") {
                GattPermissionCard(
                    onRequest = onRequestPermissions,
                    onOpenSettings = onOpenSettings,
                )
            }
        } else if (!uiState.bluetoothEnabled) {
            item(key = "bluetooth-off") {
                GattActionCard(
                    title = stringResource(id = R.string.bt_off_title),
                    body = stringResource(id = R.string.bt_gatt_bluetooth_off_body),
                    action = stringResource(id = R.string.bt_off_action),
                    onAction = onEnableBluetooth,
                )
            }
        } else if (!locationEnabled) {
            item(key = "location-off") {
                GattActionCard(
                    title = stringResource(id = R.string.bt_location_title),
                    body = stringResource(id = R.string.bt_location_body),
                    action = stringResource(id = R.string.bt_location_action),
                    onAction = onOpenLocation,
                )
            }
        }

        if (uiState.error != null) {
            item(key = "error") {
                GattErrorCard(
                    error = uiState.error,
                    status = uiState.errorStatus,
                )
            }
        }

        if (selected != null) {
            item(key = "selected") {
                GattSelectedCard(
                    selected = selected,
                    canConnect = canConnect,
                    retry = uiState.phase == GattPhase.ERROR,
                    onConnect = if (uiState.phase == GattPhase.ERROR) onRetry else onConnect,
                )
            }
        } else {
            item(key = "no-selection") {
                GattInfoCard(
                    title = stringResource(id = R.string.bt_gatt_none_selected),
                    body = stringResource(id = R.string.bt_gatt_select_hint),
                )
            }
        }

        item(key = "scan") {
            GattScanCard(
                isScanning = uiState.isScanning,
                readyToScan = readyToScan,
                onStartScan = onStartScan,
                onStopScan = onStopScan,
            )
        }

        item(key = "filter") {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(text = stringResource(id = R.string.bt_gatt_filter_label)) },
                leadingIcon = {
                    Icon(imageVector = Icons.Outlined.Search, contentDescription = null)
                },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { query = "" }) {
                            Icon(
                                imageVector = Icons.Outlined.Clear,
                                contentDescription = stringResource(
                                    id = R.string.bt_filter_clear,
                                ),
                            )
                        }
                    }
                } else {
                    null
                },
            )
        }

        item(key = "detected-header") {
            Text(
                text = stringResource(id = R.string.bt_gatt_detected_header, detected.size),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (detected.isEmpty()) {
            item(key = "detected-empty") {
                GattInfoCard(
                    title = stringResource(
                        id = if (uiState.isScanning) {
                            R.string.bt_gatt_scanning_title
                        } else {
                            R.string.bt_gatt_no_devices_title
                        },
                    ),
                    body = stringResource(
                        id = if (uiState.isScanning) {
                            R.string.bt_gatt_scanning_body
                        } else {
                            R.string.bt_gatt_no_devices_body
                        },
                    ),
                )
            }
        } else {
            items(
                items = detected,
                key = { option -> "gatt-detected-${option.address}" },
            ) { option ->
                GattDeviceCard(
                    option = option,
                    selected = selected?.address == option.address,
                    onClick = { onSelectDevice(option) },
                )
            }
        }

        item(key = "history-toggle") {
            TextButton(
                onClick = { showHistory = !showHistory },
                enabled = uiState.history.isNotEmpty(),
            ) {
                Text(
                    text = stringResource(
                        id = if (showHistory) {
                            R.string.bt_gatt_history_hide
                        } else {
                            R.string.bt_gatt_history_action
                        },
                    ),
                )
            }
        }

        if (showHistory) {
            item(key = "history-header") {
                Text(
                    text = stringResource(id = R.string.bt_gatt_history_header),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (history.isEmpty()) {
                item(key = "history-empty") {
                    Text(
                        text = stringResource(id = R.string.bt_gatt_history_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(
                    items = history,
                    key = { option -> "gatt-history-${option.address}" },
                ) { option ->
                    GattDeviceCard(
                        option = option,
                        selected = selected?.address == option.address,
                        onClick = { onSelectDevice(option) },
                    )
                }
            }
        }

        item(key = "note") {
            Text(
                text = stringResource(id = R.string.bt_gatt_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun GattConnectingContent(
    uiState: GattUiState,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "selected") {
            GattConnectionHeader(uiState = uiState, onDisconnect = onDisconnect)
        }
        item(key = "progress") {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(
                            id = if (uiState.phase == GattPhase.DISCOVERING) {
                                R.string.bt_gatt_discovering
                            } else {
                                R.string.bt_gatt_connecting
                            },
                        ),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (uiState.phase == GattPhase.DISCOVERING) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(id = R.string.bt_gatt_connect_timeout_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(id = R.string.bt_gatt_connect_timeout_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (uiState.notice == GattNotice.RETRYING_133) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(id = R.string.bt_gatt_retrying),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
        item(key = "cancel") {
            OutlinedButton(
                onClick = onDisconnect,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(id = R.string.bt_gatt_cancel))
            }
        }
        item(key = "battery") {
            Text(
                text = stringResource(id = R.string.bt_gatt_battery_warning),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun GattConnectedContent(
    uiState: GattUiState,
    onDisconnect: () -> Unit,
    onRead: (String) -> Unit,
    onWriteClick: (GattCharacteristicItem) -> Unit,
    onToggleNotifications: (String) -> Unit,
    onClearReadLog: () -> Unit,
    onClearNotificationLog: () -> Unit,
    onCopyNotifications: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "connection") {
            GattConnectionHeader(uiState = uiState, onDisconnect = onDisconnect)
        }

        item(key = "battery") {
            Text(
                text = stringResource(id = R.string.bt_gatt_battery_warning),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        item(key = "services-header") {
            Text(
                text = stringResource(id = R.string.bt_gatt_services_title),
                style = MaterialTheme.typography.titleMedium,
            )
        }

        if (uiState.services.isEmpty()) {
            item(key = "services-empty") {
                GattInfoCard(
                    title = stringResource(id = R.string.bt_gatt_services_title),
                    body = stringResource(id = R.string.bt_gatt_no_services),
                )
            }
        } else {
            items(
                items = uiState.services,
                key = { service -> "gatt-service-${service.key}" },
            ) { service ->
                GattServiceCard(
                    service = service,
                    notifyingKeys = uiState.notifyingKeys,
                    pendingKeys = uiState.pendingNotificationKeys,
                    onRead = onRead,
                    onWriteClick = onWriteClick,
                    onToggleNotifications = onToggleNotifications,
                )
            }
        }

        item(key = "read-log-header") {
            GattLogHeader(
                title = stringResource(id = R.string.bt_gatt_read_log_title),
                count = uiState.readLog.size,
                onClear = onClearReadLog,
                clearEnabled = uiState.readLog.isNotEmpty(),
                onCopy = null,
                copyEnabled = false,
            )
        }
        if (uiState.readLog.isEmpty()) {
            item(key = "read-log-empty") {
                Text(
                    text = stringResource(id = R.string.bt_gatt_read_log_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(
                items = uiState.readLog.asReversed(),
                key = { entry -> "gatt-read-${entry.id}" },
            ) { entry ->
                GattLogRow(entry = entry)
            }
        }

        item(key = "notify-log-header") {
            GattLogHeader(
                title = stringResource(id = R.string.bt_gatt_notify_log_title),
                count = uiState.notificationLog.size,
                onClear = onClearNotificationLog,
                clearEnabled = uiState.notificationLog.isNotEmpty(),
                onCopy = onCopyNotifications,
                copyEnabled = uiState.notificationLog.isNotEmpty(),
            )
        }
        if (uiState.notificationLog.isEmpty()) {
            item(key = "notify-log-empty") {
                Text(
                    text = stringResource(id = R.string.bt_gatt_notify_log_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(
                items = uiState.notificationLog.asReversed(),
                key = { entry -> "gatt-notify-${entry.id}" },
            ) { entry ->
                GattLogRow(entry = entry)
            }
        }

        item(key = "note") {
            Text(
                text = stringResource(id = R.string.bt_gatt_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun GattConnectionHeader(
    uiState: GattUiState,
    onDisconnect: () -> Unit,
) {
    val selected = uiState.selected
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = selected?.name ?: stringResource(id = R.string.bt_gatt_title),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = selected?.address ?: stringResource(id = R.string.bt_value_unknown),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    text = stringResource(
                        id = if (uiState.phase == GattPhase.CONNECTED) {
                            R.string.bt_gatt_connected
                        } else if (uiState.phase == GattPhase.DISCOVERING) {
                            R.string.bt_gatt_discovering
                        } else {
                            R.string.bt_gatt_connecting
                        },
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (uiState.phase == GattPhase.CONNECTED) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = uiState.mtu?.let { mtu ->
                        stringResource(id = R.string.bt_gatt_mtu, mtu)
                    } ?: stringResource(id = R.string.bt_value_unknown),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = onDisconnect) {
                    Text(text = stringResource(id = R.string.bt_gatt_disconnect))
                }
            }
        }
    }
}

@Composable
private fun GattServiceCard(
    service: GattServiceItem,
    notifyingKeys: Set<String>,
    pendingKeys: Set<String>,
    onRead: (String) -> Unit,
    onWriteClick: (GattCharacteristicItem) -> Unit,
    onToggleNotifications: (String) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = service.name
                    ?: stringResource(id = R.string.bt_gatt_service_unknown),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = service.uuid,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            service.characteristics.forEach { characteristic ->
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
                GattCharacteristicBlock(
                    characteristic = characteristic,
                    notifying = characteristic.key in notifyingKeys,
                    pending = characteristic.key in pendingKeys,
                    onRead = { onRead(characteristic.key) },
                    onWriteClick = { onWriteClick(characteristic) },
                    onToggleNotifications = {
                        onToggleNotifications(characteristic.key)
                    },
                )
            }
        }
    }
}

@Composable
private fun GattCharacteristicBlock(
    characteristic: GattCharacteristicItem,
    notifying: Boolean,
    pending: Boolean,
    onRead: () -> Unit,
    onWriteClick: () -> Unit,
    onToggleNotifications: () -> Unit,
) {
    val properties = listOfNotNull(
        if (characteristic.readable) stringResource(id = R.string.bt_gatt_property_read) else null,
        if (characteristic.writable) stringResource(id = R.string.bt_gatt_property_write) else null,
        if (characteristic.writeNoResponse) {
            stringResource(id = R.string.bt_gatt_property_write_no_response)
        } else {
            null
        },
        if (characteristic.notifiable) stringResource(id = R.string.bt_gatt_property_notify) else null,
        if (characteristic.indicatable) stringResource(id = R.string.bt_gatt_property_indicate) else null,
    )

    Text(
        text = characteristic.name
            ?: stringResource(id = R.string.bt_gatt_characteristic_unknown),
        style = MaterialTheme.typography.titleSmall,
    )
    Text(
        text = characteristic.uuid,
        style = MaterialTheme.typography.labelSmall,
        fontFamily = FontFamily.Monospace,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    if (properties.isNotEmpty()) {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(id = R.string.bt_gatt_properties) +
                ": " + properties.joinToString(", "),
            style = MaterialTheme.typography.bodySmall,
        )
    }

    if (characteristic.readable || characteristic.writable || characteristic.writeNoResponse) {
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (characteristic.readable) {
                OutlinedButton(onClick = onRead) {
                    Text(text = stringResource(id = R.string.bt_gatt_read))
                }
            }
            if (characteristic.writable || characteristic.writeNoResponse) {
                OutlinedButton(onClick = onWriteClick) {
                    Text(text = stringResource(id = R.string.bt_gatt_write))
                }
            }
        }
    }

    if (characteristic.hasNotifications) {
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(
                        id = if (characteristic.notifiable) {
                            R.string.bt_gatt_notifications
                        } else {
                            R.string.bt_gatt_indications
                        },
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (pending) {
                    Text(
                        text = stringResource(id = R.string.bt_gatt_notify_pending),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Switch(
                checked = notifying,
                onCheckedChange = { onToggleNotifications() },
                enabled = !pending,
            )
        }
    }

    if (characteristic.descriptors.isNotEmpty()) {
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(id = R.string.bt_gatt_descriptors),
            style = MaterialTheme.typography.labelLarge,
        )
        characteristic.descriptors.forEach { descriptor ->
            Text(
                text = descriptor.name ?: descriptor.uuid,
                style = MaterialTheme.typography.bodySmall,
            )
            if (descriptor.name != null) {
                Text(
                    text = descriptor.uuid,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun GattLogHeader(
    title: String,
    count: Int,
    onClear: () -> Unit,
    clearEnabled: Boolean,
    onCopy: (() -> Unit)?,
    copyEnabled: Boolean,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "$title ($count)",
            style = MaterialTheme.typography.titleSmall,
        )
        Row {
            if (onCopy != null) {
                IconButton(onClick = onCopy, enabled = copyEnabled) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = stringResource(id = R.string.bt_gatt_copy),
                    )
                }
            }
            IconButton(onClick = onClear, enabled = clearEnabled) {
                Icon(
                    imageVector = Icons.Outlined.DeleteSweep,
                    contentDescription = stringResource(id = R.string.bt_gatt_clear),
                )
            }
        }
    }
}

@Composable
private fun GattLogRow(entry: GattLogEntry) {
    val container = if (entry.changed) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = container),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = formatGattTime(entry.at),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(id = entry.kind.labelRes()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = entry.characteristicName
                    ?: entry.characteristicUuid,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = entry.characteristicUuid,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(id = R.string.bt_gatt_hex_label) + ": " + entry.hex,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
            )
            Text(
                text = stringResource(id = R.string.bt_gatt_ascii_label) + ": " + entry.ascii,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
            )
            entry.interpretation?.let { interpretation ->
                Text(
                    text = interpretation.text(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (entry.changed) {
                Text(
                    text = stringResource(id = R.string.bt_gatt_changed),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
            entry.status?.let { status ->
                Text(
                    text = stringResource(id = R.string.bt_gatt_error_status, status),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun GattWriteDialog(
    characteristic: GattCharacteristicItem,
    onDismiss: () -> Unit,
    onConfirm: (ByteArray, Boolean) -> Unit,
) {
    var hex by remember(characteristic.key) { mutableStateOf("") }
    var text by remember(characteristic.key) { mutableStateOf("") }
    var noResponse by remember(characteristic.key) {
        mutableStateOf(!characteristic.writable)
    }
    val allowNoResponse = characteristic.writable && characteristic.writeNoResponse
    val payload = GattValueCodec.payload(hex, text)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(
                    id = R.string.bt_gatt_write_title,
                    characteristic.name ?: characteristic.uuid,
                ),
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.bt_gatt_write_warning),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
                Text(
                    text = characteristic.uuid,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = hex,
                    onValueChange = { hex = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(text = stringResource(id = R.string.bt_gatt_write_hex)) },
                    placeholder = {
                        Text(text = stringResource(id = R.string.bt_gatt_write_hex_hint))
                    },
                    singleLine = false,
                    minLines = 1,
                    maxLines = 3,
                )
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(text = stringResource(id = R.string.bt_gatt_write_text)) },
                    placeholder = {
                        Text(text = stringResource(id = R.string.bt_gatt_write_text_hint))
                    },
                    singleLine = true,
                )
                Text(
                    text = stringResource(id = R.string.bt_gatt_write_payload_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (allowNoResponse) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(id = R.string.bt_gatt_write_no_response),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Switch(
                            checked = noResponse,
                            onCheckedChange = { noResponse = it },
                        )
                    }
                }
                if (payload == null) {
                    Text(
                        text = stringResource(id = R.string.bt_gatt_write_invalid),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    payload?.let { bytes ->
                        onConfirm(bytes, !noResponse && characteristic.writable)
                    }
                },
                enabled = payload != null,
            ) {
                Text(text = stringResource(id = R.string.bt_gatt_write_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.bt_gatt_write_cancel))
            }
        },
    )
}

@Composable
private fun GattSelectedCard(
    selected: GattDeviceOption,
    canConnect: Boolean,
    retry: Boolean,
    onConnect: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = selected.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = selected.address,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onConnect,
                enabled = canConnect,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(
                        id = if (retry) R.string.bt_gatt_retry else R.string.bt_gatt_connect,
                    ),
                )
            }
            Text(
                text = stringResource(id = R.string.bt_gatt_connect_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun GattScanCard(
    isScanning: Boolean,
    readyToScan: Boolean,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(
                    id = if (isScanning) {
                        R.string.bt_gatt_scanning_title
                    } else {
                        R.string.bt_gatt_scan_ready
                    },
                ),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(id = R.string.bt_gatt_scanning_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (isScanning) {
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onStopScan,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Stop,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(id = R.string.bt_gatt_stop_scan))
                }
            } else {
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onStartScan,
                    enabled = readyToScan,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(id = R.string.bt_gatt_scan_action))
                }
            }
        }
    }
}

@Composable
private fun GattDeviceCard(
    option: GattDeviceOption,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val container = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    }
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = container),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BleSignalBars(
                level = signalBars(option.rssi?.toDouble() ?: -100.0),
                modifier = Modifier.width(28.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = option.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = option.address,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    option.rssi?.let { rssi ->
                        Text(
                            text = stringResource(id = R.string.bt_rssi_value, rssi),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (option.fromHistory) {
                        Text(
                            text = stringResource(id = R.string.bt_gatt_source_history),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = stringResource(id = R.string.bt_gatt_selected),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun GattPermissionCard(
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
private fun GattActionCard(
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
private fun GattInfoCard(title: String, body: String) {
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

@Composable
private fun GattErrorCard(error: GattError, status: Int?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = stringResource(id = error.messageRes()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            status?.let { code ->
                Text(
                    text = stringResource(id = R.string.bt_gatt_error_status, code),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
        }
    }
}

private fun GattDeviceOption.matches(query: String): Boolean =
    query.isBlank() ||
        name.contains(query, ignoreCase = true) ||
        address.contains(query, ignoreCase = true)

@Composable
private fun GattInterpretation.text(): String = when (kind) {
    GattInterpretationKind.DEVICE_NAME -> stringResource(
        id = R.string.bt_gatt_interpretation_name,
        value,
    )
    GattInterpretationKind.BATTERY_LEVEL -> stringResource(
        id = R.string.bt_gatt_interpretation_battery,
        value,
    )
    GattInterpretationKind.MODEL_NUMBER -> stringResource(
        id = R.string.bt_gatt_interpretation_model,
        value,
    )
    GattInterpretationKind.SERIAL_NUMBER -> stringResource(
        id = R.string.bt_gatt_interpretation_serial,
        value,
    )
    GattInterpretationKind.FIRMWARE_REVISION -> stringResource(
        id = R.string.bt_gatt_interpretation_firmware,
        value,
    )
    GattInterpretationKind.HARDWARE_REVISION -> stringResource(
        id = R.string.bt_gatt_interpretation_hardware,
        value,
    )
    GattInterpretationKind.MANUFACTURER_NAME -> stringResource(
        id = R.string.bt_gatt_interpretation_manufacturer,
        value,
    )
    GattInterpretationKind.HEART_RATE -> stringResource(
        id = R.string.bt_gatt_interpretation_heart_rate,
        value,
    )
    GattInterpretationKind.TEMPERATURE -> stringResource(
        id = R.string.bt_gatt_interpretation_temperature,
        value,
    )
    GattInterpretationKind.HUMIDITY -> stringResource(
        id = R.string.bt_gatt_interpretation_humidity,
        value,
    )
    GattInterpretationKind.PRESSURE -> stringResource(
        id = R.string.bt_gatt_interpretation_pressure,
        value,
    )
}

private fun GattLogKind.labelRes(): Int = when (this) {
    GattLogKind.READ -> R.string.bt_gatt_log_read
    GattLogKind.WRITE -> R.string.bt_gatt_log_write
    GattLogKind.NOTIFY -> R.string.bt_gatt_log_notify
    GattLogKind.ERROR -> R.string.bt_gatt_log_error
}

private fun GattError.messageRes(): Int = when (this) {
    GattError.NO_BLUETOOTH -> R.string.bt_no_hardware_body
    GattError.BLUETOOTH_OFF -> R.string.bt_off_body
    GattError.PERMISSION -> R.string.bt_gatt_error_permission
    GattError.SCAN_FAILED -> R.string.bt_gatt_error_scan
    GattError.CONNECT_FAILED -> R.string.bt_gatt_error_connect
    GattError.CONNECT_TIMEOUT -> R.string.bt_gatt_error_timeout
    GattError.GATT_133_FAILED -> R.string.bt_gatt_error_133
    GattError.DISCOVERY_FAILED -> R.string.bt_gatt_error_discovery
    GattError.DISCOVERY_TIMEOUT -> R.string.bt_gatt_error_discovery_timeout
    GattError.READ_FAILED -> R.string.bt_gatt_error_read
    GattError.WRITE_FAILED -> R.string.bt_gatt_error_write
    GattError.NOTIFY_FAILED -> R.string.bt_gatt_error_notify
    GattError.NO_CCCD -> R.string.bt_gatt_error_no_cccd
    GattError.DISCONNECTED -> R.string.bt_gatt_error_disconnected
}

private fun GattNotice.messageRes(): Int = when (this) {
    GattNotice.RETRYING_133 -> R.string.bt_gatt_retrying
    GattNotice.DISCONNECTED -> R.string.bt_gatt_disconnected
    GattNotice.BACKGROUND_CLOSED -> R.string.bt_gatt_closed_background
}

private fun buildNotificationClipboard(entries: List<GattLogEntry>): String =
    entries.joinToString(separator = "\n") { entry ->
        buildString {
            append(formatGattTime(entry.at))
            append(' ')
            append(entry.characteristicName ?: entry.characteristicUuid)
            append(" | ")
            append(entry.hex)
            if (entry.ascii.isNotBlank()) {
                append(" | ")
                append(entry.ascii)
            }
        }
    }

private fun formatGattTime(timestamp: Long): String =
    SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(timestamp))

private fun openSystemSettings(
    context: Context,
    action: String,
    packageUri: Boolean = false,
) {
    val intent = if (packageUri) {
        Intent(action, Uri.parse("package:${context.packageName}"))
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
