package com.alexandersv010.asvtools.feature.bluetooth.finder

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.TrendingDown
import androidx.compose.material.icons.automirrored.outlined.TrendingFlat
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.permissions.AsvToolsPermissions
import com.alexandersv010.asvtools.core.permissions.rememberPermissionsRequest
import com.alexandersv010.asvtools.feature.bluetooth.BleSignalBars
import com.alexandersv010.asvtools.feature.bluetooth.labelRes
import com.alexandersv010.asvtools.feature.bluetooth.signalBars
import kotlin.math.roundToInt

/**
 * Buscar dispositivo por señal.
 *
 * La lista inicial sale de un escaneo de descubrimiento; también se puede
 * elegir un dispositivo guardado en el histórico. La vista de búsqueda usa un
 * círculo/barra con el RSSI suavizado, una tendencia con histéresis y un pitido
 * cuya cadencia aumenta al acercarse.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BtFinderScreen(
    uiState: FinderUiState,
    onBack: () -> Unit,
    onStartDiscovery: () -> Unit,
    onStopDiscovery: () -> Unit,
    onSelectDevice: (FinderDeviceOption) -> Unit,
    onStartSearch: () -> Unit,
    onStopSearch: () -> Unit,
    onChooseAnother: () -> Unit,
    onSoundChanged: (Boolean) -> Unit,
    onVibrationChanged: (Boolean) -> Unit,
    onMovedToBackground: () -> Unit,
    onLeftScreen: () -> Unit,
    onRefreshBluetooth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val permissions = rememberPermissionsRequest(permissions = AsvToolsPermissions.bluetooth)

    var showPermissionExplanation by rememberSaveable { mutableStateOf(false) }
    var locationEnabled by remember { mutableStateOf(isLocationEnabled(context)) }
    var autoDiscoveryAttempted by rememberSaveable { mutableStateOf(false) }

    val bluetoothEnabler = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        onRefreshBluetooth()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        locationEnabled = isLocationEnabled(context)
        onRefreshBluetooth()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        onMovedToBackground()
    }

    LaunchedEffect(permissions.allPermissionsGranted) {
        if (permissions.allPermissionsGranted) {
            locationEnabled = isLocationEnabled(context)
            onRefreshBluetooth()
        }
    }

    DisposableEffect(Unit) {
        onDispose { onLeftScreen() }
    }

    DisposableEffect(uiState.isSearching) {
        view.keepScreenOn = uiState.isSearching
        onDispose { view.keepScreenOn = false }
    }

    val ready = permissions.allPermissionsGranted &&
        uiState.hasBluetooth &&
        uiState.bluetoothEnabled &&
        locationEnabled

    val handleBack: () -> Unit = {
        if (uiState.isSearching) {
            onStopSearch()
            Toast.makeText(
                context,
                context.getString(R.string.bt_finder_stop_left),
                Toast.LENGTH_SHORT,
            ).show()
        }
        onBack()
    }
    BackHandler(enabled = uiState.isSearching, onBack = handleBack)

    LaunchedEffect(ready, uiState.phase, uiState.isDiscovering) {
        if (ready && uiState.phase == FinderPhase.SELECTING &&
            !uiState.isDiscovering && !autoDiscoveryAttempted
        ) {
            autoDiscoveryAttempted = true
            onStartDiscovery()
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.bt_finder_title)) },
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
            FinderPhase.SELECTING -> FinderSelectionContent(
                uiState = uiState,
                ready = ready,
                permissionsGranted = permissions.allPermissionsGranted,
                locationEnabled = locationEnabled,
                onStartDiscovery = onStartDiscovery,
                onStopDiscovery = onStopDiscovery,
                onSelectDevice = onSelectDevice,
                onStartSearch = onStartSearch,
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

            FinderPhase.SEARCHING -> FinderSearchContent(
                uiState = uiState,
                onStopSearch = onStopSearch,
                onSoundChanged = onSoundChanged,
                onVibrationChanged = onVibrationChanged,
                modifier = Modifier.padding(innerPadding),
            )

            FinderPhase.STOPPED -> FinderStoppedContent(
                uiState = uiState,
                onStartSearch = onStartSearch,
                onChooseAnother = onChooseAnother,
                modifier = Modifier.padding(innerPadding),
            )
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
private fun FinderSelectionContent(
    uiState: FinderUiState,
    ready: Boolean,
    permissionsGranted: Boolean,
    locationEnabled: Boolean,
    onStartDiscovery: () -> Unit,
    onStopDiscovery: () -> Unit,
    onSelectDevice: (FinderDeviceOption) -> Unit,
    onStartSearch: () -> Unit,
    onEnableBluetooth: () -> Unit,
    onRequestPermissions: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLocation: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var showHistory by rememberSaveable { mutableStateOf(false) }
    val selected = uiState.selected

    val detected = uiState.discovered.filter { option -> option.matches(query) }
    val history = uiState.history.filter { option -> option.matches(query) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "intro") {
            Text(
                text = stringResource(id = R.string.bt_finder_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (!uiState.hasBluetooth) {
            item(key = "no-bluetooth") {
                FinderInfoCard(
                    title = stringResource(id = R.string.bt_no_hardware_title),
                    body = stringResource(id = R.string.bt_no_hardware_body),
                )
            }
        } else if (!permissionsGranted) {
            item(key = "permission") {
                FinderPermissionCard(
                    onRequest = onRequestPermissions,
                    onOpenSettings = onOpenSettings,
                )
            }
        } else if (!uiState.bluetoothEnabled) {
            item(key = "bluetooth-off") {
                FinderActionCard(
                    title = stringResource(id = R.string.bt_off_title),
                    body = stringResource(id = R.string.bt_finder_bluetooth_off_body),
                    action = stringResource(id = R.string.bt_off_action),
                    onAction = onEnableBluetooth,
                )
            }
        } else if (!locationEnabled) {
            item(key = "location-off") {
                FinderActionCard(
                    title = stringResource(id = R.string.bt_location_title),
                    body = stringResource(id = R.string.bt_location_body),
                    action = stringResource(id = R.string.bt_location_action),
                    onAction = onOpenLocation,
                )
            }
        }

        if (uiState.error != null) {
            item(key = "error") {
                FinderBanner(
                    text = stringResource(id = uiState.error.messageRes()),
                    isError = true,
                )
            }
        }

        item(key = "scan-control") {
            FinderScanCard(
                uiState = uiState,
                ready = ready,
                onStartDiscovery = onStartDiscovery,
                onStopDiscovery = onStopDiscovery,
            )
        }

        item(key = "filter") {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(text = stringResource(id = R.string.bt_finder_filter_label)) },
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
                text = stringResource(
                    id = R.string.bt_finder_detected_header,
                    detected.size,
                ),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (detected.isEmpty()) {
            item(key = "detected-empty") {
                FinderInfoCard(
                    title = stringResource(
                        id = if (uiState.isDiscovering) {
                            R.string.bt_finder_scanning_title
                        } else {
                            R.string.bt_finder_no_devices_title
                        },
                    ),
                    body = stringResource(
                        id = if (uiState.isDiscovering) {
                            R.string.bt_finder_scanning_body
                        } else {
                            R.string.bt_finder_no_devices_body
                        },
                    ),
                )
            }
        } else {
            items(
                items = detected,
                key = { option -> "detected-${option.address}" },
            ) { option ->
                FinderDeviceCard(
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
                            R.string.bt_finder_history_hide
                        } else {
                            R.string.bt_finder_history_action
                        },
                    ),
                )
            }
        }

        if (showHistory) {
            item(key = "history-header") {
                Text(
                    text = stringResource(id = R.string.bt_finder_history_header),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (history.isEmpty()) {
                item(key = "history-empty") {
                    Text(
                        text = stringResource(id = R.string.bt_finder_history_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(
                    items = history,
                    key = { option -> "history-${option.address}" },
                ) { option ->
                    FinderDeviceCard(
                        option = option,
                        selected = selected?.address == option.address,
                        onClick = { onSelectDevice(option) },
                    )
                }
            }
        }

        item(key = "start") {
            FinderStartCard(
                selected = selected,
                ready = ready,
                onStartSearch = onStartSearch,
            )
        }

        item(key = "orientation-note") {
            Text(
                text = stringResource(id = R.string.bt_finder_orientation_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FinderScanCard(
    uiState: FinderUiState,
    ready: Boolean,
    onStartDiscovery: () -> Unit,
    onStopDiscovery: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(
                    id = if (uiState.isDiscovering) {
                        R.string.bt_finder_scanning_title
                    } else {
                        R.string.bt_finder_scan_ready
                    },
                ),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(id = R.string.bt_finder_scan_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (uiState.isDiscovering) {
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onStopDiscovery,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.bt_finder_stop_scan))
                }
            } else {
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = onStartDiscovery,
                    enabled = ready,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(id = R.string.bt_finder_scan_action))
                }
            }
        }
    }
}

@Composable
private fun FinderStartCard(
    selected: FinderDeviceOption?,
    ready: Boolean,
    onStartSearch: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = selected?.name ?: stringResource(id = R.string.bt_finder_none_selected),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (selected != null) {
                Text(
                    text = selected.address,
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Button(
                onClick = onStartSearch,
                enabled = selected != null && ready,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Outlined.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = stringResource(id = R.string.bt_finder_start))
            }
            Text(
                text = stringResource(id = R.string.bt_finder_select_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FinderDeviceCard(
    option: FinderDeviceOption,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    }
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            BleSignalBars(
                level = signalBars(option.rssiEma ?: -100.0),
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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(id = option.kind.labelRes()),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = option.rssi?.let { rssi ->
                            stringResource(id = R.string.bt_rssi_value, rssi)
                        } ?: stringResource(id = R.string.bt_value_unknown),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (option.fromHistory) {
                        Text(
                            text = stringResource(id = R.string.bt_finder_source_history),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = stringResource(id = R.string.bt_finder_selected),
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        }
    }
}

@Composable
private fun FinderSearchContent(
    uiState: FinderUiState,
    onStopSearch: () -> Unit,
    onSoundChanged: (Boolean) -> Unit,
    onVibrationChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val selected = uiState.selected
    val rssi = uiState.smoothedRssi
    val fraction = signalFraction(rssi)
    val maxMinText = if (uiState.maxRssi != null && uiState.minRssi != null) {
        stringResource(id = R.string.bt_finder_max_min, uiState.maxRssi, uiState.minRssi)
    } else {
        stringResource(id = R.string.bt_finder_max_min_empty)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "radar") {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = selected?.name ?: stringResource(id = R.string.bt_finder_title),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    selected?.let { device ->
                        Text(
                            text = device.address,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    FinderSignalCircle(
                        fraction = fraction,
                        rssi = rssi,
                        modifier = Modifier.size(240.dp),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    FinderSignalBar(fraction = fraction)
                    Spacer(modifier = Modifier.height(12.dp))
                    FinderTrendLabel(trend = uiState.trend)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(id = R.string.bt_finder_trend_note),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item(key = "metrics") {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(
                                id = R.string.bt_finder_elapsed,
                                formatDuration(uiState.elapsedSeconds),
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = FontFamily.Monospace,
                        )
                        Text(
                            text = maxMinText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    BleSignalBars(
                        level = signalBars(rssi ?: -100.0),
                        modifier = Modifier.width(28.dp),
                    )
                    if (rssi == null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(id = R.string.bt_finder_no_signal),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        if (uiState.stale) {
            item(key = "stale") {
                FinderBanner(
                    text = stringResource(
                        id = R.string.bt_finder_stale,
                        uiState.staleSeconds,
                    ),
                )
            }
        }

        item(key = "settings") {
            FinderFeedbackCard(
                soundEnabled = uiState.soundEnabled,
                vibrationEnabled = uiState.vibrationEnabled,
                onSoundChanged = onSoundChanged,
                onVibrationChanged = onVibrationChanged,
            )
        }

        item(key = "stop") {
            OutlinedButton(
                onClick = onStopSearch,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Stop,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = stringResource(id = R.string.bt_finder_stop))
            }
        }

        item(key = "orientation-note") {
            Text(
                text = stringResource(id = R.string.bt_finder_orientation_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FinderStoppedContent(
    uiState: FinderUiState,
    onStartSearch: () -> Unit,
    onChooseAnother: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val maxMinText = if (uiState.maxRssi != null && uiState.minRssi != null) {
        stringResource(id = R.string.bt_finder_max_min, uiState.maxRssi, uiState.minRssi)
    } else {
        stringResource(id = R.string.bt_finder_max_min_empty)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "summary") {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(id = R.string.bt_finder_stopped_title),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = uiState.stopReason?.let { reason ->
                            stringResource(id = reason.messageRes())
                        } ?: stringResource(id = R.string.bt_finder_stop_user),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = uiState.selected?.name ?: stringResource(
                            id = R.string.bt_finder_none_selected,
                        ),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = stringResource(
                            id = R.string.bt_finder_elapsed,
                            formatDuration(uiState.elapsedSeconds),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                    )
                    Text(
                        text = maxMinText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item(key = "actions") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onStartSearch,
                    enabled = uiState.selected != null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.bt_finder_again))
                }
                OutlinedButton(
                    onClick = onChooseAnother,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.bt_finder_choose_another))
                }
            }
        }

        item(key = "orientation-note") {
            Text(
                text = stringResource(id = R.string.bt_finder_orientation_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FinderSignalCircle(
    fraction: Float,
    rssi: Double?,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val outline = MaterialTheme.colorScheme.outlineVariant
    val onSurface = MaterialTheme.colorScheme.onSurface
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxRadius = size.minDimension * 0.44f
            drawCircle(
                color = outline,
                radius = maxRadius,
                center = center,
                style = Stroke(width = 2.dp.toPx()),
            )
            drawCircle(
                color = outline,
                radius = maxRadius * 0.66f,
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )
            drawCircle(
                color = outline,
                radius = maxRadius * 0.33f,
                center = center,
                style = Stroke(width = 1.dp.toPx()),
            )
            drawCircle(
                color = primary.copy(alpha = 0.20f),
                radius = maxRadius * (0.25f + fraction * 0.75f),
                center = center,
            )
            drawCircle(
                color = primary,
                radius = maxRadius * (0.25f + fraction * 0.75f),
                center = center,
                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = rssi?.let { value ->
                    stringResource(id = R.string.bt_rssi_value, value.roundToInt())
                } ?: stringResource(id = R.string.bt_value_unknown),
                style = MaterialTheme.typography.headlineMedium,
                fontFamily = FontFamily.Monospace,
                color = onSurface,
            )
            BleSignalBars(
                level = signalBars(rssi ?: -100.0),
                modifier = Modifier.width(36.dp),
            )
        }
    }
}

@Composable
private fun FinderSignalBar(fraction: Float) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(14.dp)
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(7.dp),
            ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .fillMaxHeight()
                .background(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(7.dp),
                ),
        )
    }
}

@Composable
private fun FinderTrendLabel(trend: FinderTrend) {
    val (icon, labelRes, color) = when (trend) {
        FinderTrend.CLOSER -> Triple(
            Icons.AutoMirrored.Outlined.TrendingUp,
            R.string.bt_finder_trend_closer,
            MaterialTheme.colorScheme.primary,
        )
        FinderTrend.FARTHER -> Triple(
            Icons.AutoMirrored.Outlined.TrendingDown,
            R.string.bt_finder_trend_farther,
            MaterialTheme.colorScheme.error,
        )
        FinderTrend.STABLE -> Triple(
            Icons.AutoMirrored.Outlined.TrendingFlat,
            R.string.bt_finder_trend_stable,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FinderTrend.UNKNOWN -> Triple(
            Icons.AutoMirrored.Outlined.TrendingFlat,
            R.string.bt_finder_trend_calculating,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
        )
        Text(
            text = stringResource(id = labelRes),
            style = MaterialTheme.typography.titleMedium,
            color = color,
            fontWeight = FontWeight.Bold,
        )
    }
}

@Composable
private fun FinderFeedbackCard(
    soundEnabled: Boolean,
    vibrationEnabled: Boolean,
    onSoundChanged: (Boolean) -> Unit,
    onVibrationChanged: (Boolean) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.bt_finder_feedback_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(id = R.string.bt_finder_sound),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Switch(checked = soundEnabled, onCheckedChange = onSoundChanged)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(id = R.string.bt_finder_vibration),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Switch(checked = vibrationEnabled, onCheckedChange = onVibrationChanged)
            }
            Text(
                text = stringResource(id = R.string.bt_finder_feedback_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FinderPermissionCard(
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
private fun FinderActionCard(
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
private fun FinderInfoCard(title: String, body: String) {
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
private fun FinderBanner(text: String, isError: Boolean = false) {
    val container = if (isError) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val content = if (isError) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = container),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(12.dp),
            style = MaterialTheme.typography.bodySmall,
            color = content,
        )
    }
}

private fun FinderDeviceOption.matches(query: String): Boolean =
    query.isBlank() ||
        name.contains(query, ignoreCase = true) ||
        address.contains(query, ignoreCase = true)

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

private fun FinderStopReason.messageRes(): Int = when (this) {
    FinderStopReason.USER -> R.string.bt_finder_stop_user
    FinderStopReason.BACKGROUND -> R.string.bt_finder_stop_background
    FinderStopReason.LEFT_SCREEN -> R.string.bt_finder_stop_left
    FinderStopReason.SCAN_FAILED -> R.string.bt_finder_stop_scan_failed
    FinderStopReason.BLUETOOTH_OFF -> R.string.bt_finder_stop_bluetooth
}

private fun FinderError.messageRes(): Int = when (this) {
    FinderError.NO_BLUETOOTH -> R.string.bt_no_hardware_body
    FinderError.BLUETOOTH_OFF -> R.string.bt_off_body
    FinderError.PERMISSION -> R.string.bt_error_permission
    FinderError.NO_SCANNER -> R.string.bt_error_no_scanner
    FinderError.SCAN_FAILED -> R.string.bt_error_scan_failed
}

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
