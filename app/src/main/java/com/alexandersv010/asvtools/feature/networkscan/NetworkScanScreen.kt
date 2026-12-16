package com.alexandersv010.asvtools.feature.networkscan

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.DeviceUnknown
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.permissions.AsvToolsPermissions
import com.alexandersv010.asvtools.core.permissions.PermissionsExplanationDialog
import com.alexandersv010.asvtools.core.permissions.rememberPermissionsRequest
import com.alexandersv010.asvtools.core.ui.findActivity
import com.alexandersv010.asvtools.feature.networkscan.identify.DeviceKind

/** Máximo de IPs que se listan en vivo mientras dura el escaneo. */
private const val LIVE_IP_LIMIT = 25

/**
 * Pantalla del analizador de red.
 *
 * Muestra la red actual, lanza el escaneo por fases, sigue el progreso en vivo,
 * deja cancelarlo y al terminar enseña los dispositivos con su tipo probable.
 * La lista se guarda por red, se puede buscar, filtrar y renombrar. Todo el
 * estado vive en el ViewModel, así que la pantalla puede girar sin perder el
 * escaneo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetworkScanScreen(
    uiState: NetworkScanUiState,
    onBack: () -> Unit,
    onScanClick: () -> Unit,
    onCancelScan: () -> Unit,
    onRefreshNetwork: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenComparison: () -> Unit,
    onResumed: () -> Unit,
    onAppMovedToBackground: () -> Unit,
    onSavedNoticeShown: () -> Unit,
    onQueryChange: (String) -> Unit,
    onKindFilterChange: (DeviceKind?) -> Unit,
    onRenameDevice: (Long?, String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val permissions = rememberPermissionsRequest(permissions = AsvToolsPermissions.wifi)

    var showPermissionExplanation by rememberSaveable { mutableStateOf(false) }
    var selectedDevice by remember { mutableStateOf<DeviceCardModel?>(null) }

    val savedMessage = stringResource(id = R.string.network_scan_saved_message)
    val savedAction = stringResource(id = R.string.network_scan_saved_action)

    LifecycleEventEffect(event = Lifecycle.Event.ON_RESUME) {
        onResumed()
    }

    // Al pasar a segundo plano se cancela el escaneo. En una rotación no:
    // la Activity se recrea y el escaneo debe sobrevivir.
    LifecycleEventEffect(event = Lifecycle.Event.ON_STOP) {
        val activity = context.findActivity()
        if (activity?.isChangingConfigurations != true) {
            onAppMovedToBackground()
        }
    }

    LaunchedEffect(uiState.notice, uiState.savedScanId) {
        if (uiState.notice == ScanNotice.SAVED) {
            val result = snackbarHostState.showSnackbar(
                message = savedMessage,
                actionLabel = savedAction,
            )
            onSavedNoticeShown()
            if (result == SnackbarResult.ActionPerformed) {
                onOpenHistory()
            }
        }
    }

    // El escaneo no necesita permisos en ejecución: solo el SSID los usa.
    // Por eso primero se explica, y elegir "Ahora no" escanea igualmente.
    fun requestScan() {
        if (permissions.allPermissionsGranted) {
            onScanClick()
        } else {
            showPermissionExplanation = true
        }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.tool_network_scan_title)) },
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
                            contentDescription = stringResource(id = R.string.network_scan_history_action),
                        )
                    }
                    IconButton(onClick = onOpenComparison) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.CompareArrows,
                            contentDescription = stringResource(id = R.string.network_scan_compare_action),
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
            if (uiState.isLoadingNetwork && uiState.network == null) {
                item { LoadingNetworkCard() }
            }

            val network = uiState.network
            if (network == null) {
                item {
                    NetworkUnavailableCard(
                        notice = uiState.notice,
                        onRetry = onRefreshNetwork,
                    )
                }
            } else {
                item {
                    NetworkSummaryCard(
                        network = network,
                        deviceCount = uiState.devices.size.takeIf { count -> count > 0 }
                            ?: uiState.foundIps.size,
                    )
                }

                val notice = uiState.notice
                if (notice != null && notice != ScanNotice.SAVED) {
                    item {
                        NoticeBanner(
                            text = stringResource(id = notice.messageRes()),
                            isError = notice.isError(),
                        )
                    }
                }

                if (uiState.isScanning) {
                    item { ScanProgressCard(uiState = uiState, onCancel = onCancelScan) }

                    if (uiState.stage == ScanStage.SWEEP && uiState.foundIps.isNotEmpty()) {
                        item { ResultsHeader(count = uiState.foundIps.size) }
                        items(
                            items = uiState.foundIps.take(LIVE_IP_LIMIT),
                            key = { ip -> ip },
                        ) { ip ->
                            LiveIpRow(ip = ip)
                        }
                        if (uiState.foundIps.size > LIVE_IP_LIMIT) {
                            item {
                                Text(
                                    text = stringResource(
                                        id = R.string.network_scan_found_label,
                                        uiState.foundIps.size,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                } else {
                    item {
                        ScanActionCard(
                            enabled = uiState.canScan,
                            isRescan = uiState.phase == ScanPhase.FINISHED ||
                                uiState.phase == ScanPhase.CANCELLED,
                            onScanClick = { requestScan() },
                        )
                    }

                    if (uiState.phase == ScanPhase.IDLE && uiState.devices.isEmpty()) {
                        item { ScanHintCard() }
                    } else {
                        if (uiState.phase == ScanPhase.FINISHED) {
                            item { ResultsHeader(count = uiState.devices.size) }
                        } else if (uiState.devices.isNotEmpty()) {
                            item {
                                Text(
                                    text = stringResource(id = R.string.network_scan_saved_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        if (uiState.newDeviceCount > 0) {
                            item {
                                Text(
                                    text = stringResource(
                                        id = R.string.network_scan_new_count,
                                        uiState.newDeviceCount,
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }

                        if (uiState.devices.isNotEmpty()) {
                            item {
                                SearchAndFilterBar(
                                    query = uiState.query,
                                    onQueryChange = onQueryChange,
                                    kinds = uiState.availableKinds,
                                    selectedKind = uiState.kindFilter,
                                    onKindChange = onKindFilterChange,
                                )
                            }
                        }

                        val visible = uiState.visibleDevices
                        if (uiState.devices.isEmpty()) {
                            item {
                                Text(
                                    text = stringResource(id = R.string.network_scan_results_empty),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else if (visible.isEmpty()) {
                            item {
                                Text(
                                    text = stringResource(id = R.string.network_scan_no_results),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        } else {
                            items(items = visible, key = { device -> device.ip }) { device ->
                                DeviceCard(
                                    device = device,
                                    onClick = { selectedDevice = device },
                                )
                            }
                        }

                        if (uiState.phase != ScanPhase.IDLE) {
                            item {
                                Text(
                                    text = stringResource(id = R.string.network_scan_mac_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val device = selectedDevice
    if (device != null) {
        DeviceDetailSheet(
            device = device,
            onDismiss = { selectedDevice = null },
            onRename = { name ->
                onRenameDevice(device.storedId, name)
                selectedDevice = null
            },
        )
    }

    if (showPermissionExplanation) {
        PermissionsExplanationDialog(
            titleRes = R.string.network_scan_permission_title,
            messageRes = R.string.network_scan_permission_message,
            onConfirm = {
                showPermissionExplanation = false
                permissions.onRequestPermissions()
                onScanClick()
            },
            onDismiss = {
                showPermissionExplanation = false
                onScanClick()
            },
        )
    }
}

/** Icono de cada tipo probable. */
internal fun DeviceKind.icon(): ImageVector = when (this) {
    DeviceKind.ROUTER -> Icons.Outlined.Router
    DeviceKind.CHROMECAST -> Icons.Outlined.Cast
    DeviceKind.APPLE_TV, DeviceKind.TV -> Icons.Outlined.Tv
    DeviceKind.PRINTER -> Icons.Outlined.Print
    DeviceKind.NAS -> Icons.Outlined.Storage
    DeviceKind.CAMERA -> Icons.Outlined.Videocam
    DeviceKind.MOBILE -> Icons.Outlined.Smartphone
    DeviceKind.COMPUTER -> Icons.Outlined.Computer
    DeviceKind.IOT -> Icons.Outlined.Sensors
    DeviceKind.UNKNOWN -> Icons.Outlined.DeviceUnknown
}

/** Nombre visible de cada tipo probable. */
@StringRes
internal fun DeviceKind.labelRes(): Int = when (this) {
    DeviceKind.ROUTER -> R.string.device_kind_router
    DeviceKind.CHROMECAST -> R.string.device_kind_chromecast
    DeviceKind.APPLE_TV -> R.string.device_kind_apple_tv
    DeviceKind.TV -> R.string.device_kind_tv
    DeviceKind.PRINTER -> R.string.device_kind_printer
    DeviceKind.NAS -> R.string.device_kind_nas
    DeviceKind.CAMERA -> R.string.device_kind_camera
    DeviceKind.MOBILE -> R.string.device_kind_mobile
    DeviceKind.COMPUTER -> R.string.device_kind_computer
    DeviceKind.IOT -> R.string.device_kind_iot
    DeviceKind.UNKNOWN -> R.string.device_kind_unknown
}

@Composable
private fun DeviceCard(device: DeviceCardModel, onClick: () -> Unit) {
    val unknownMac = stringResource(id = R.string.device_mac_unavailable)
    val nameless = stringResource(id = R.string.network_scan_nameless)
    val typeLabel = stringResource(id = device.kind.labelRes())

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = device.kind.icon(),
                contentDescription = typeLabel,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = device.displayName ?: nameless,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (device.isNew) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(id = R.string.network_scan_new_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = listOfNotNull(
                        device.ip,
                        device.mac ?: unknownMac,
                        device.vendor,
                    ).joinToString(separator = " · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = typeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SearchAndFilterBar(
    query: String,
    onQueryChange: (String) -> Unit,
    kinds: List<DeviceKind>,
    selectedKind: DeviceKind?,
    onKindChange: (DeviceKind?) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text(text = stringResource(id = R.string.network_scan_search_hint)) },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                )
            },
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = selectedKind == null,
                onClick = { onKindChange(null) },
                label = { Text(text = stringResource(id = R.string.network_scan_filter_all)) },
            )
            kinds.forEach { kind ->
                FilterChip(
                    selected = selectedKind == kind,
                    onClick = { onKindChange(if (selectedKind == kind) null else kind) },
                    label = { Text(text = stringResource(id = kind.labelRes())) },
                )
            }
        }
    }
}

@Composable
private fun DeviceDetailSheet(
    device: DeviceCardModel,
    onDismiss: () -> Unit,
    onRename: (String?) -> Unit,
) {
    val unknownValue = stringResource(id = R.string.device_unknown_value)
    var name by remember(device.ip) { mutableStateOf(device.customName.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = device.displayName ?: stringResource(id = R.string.device_detail_title)) },
        text = {
            Column {
                DetailLine(
                    label = stringResource(id = R.string.device_detail_ip),
                    value = device.ip,
                )
                DetailLine(
                    label = stringResource(id = R.string.device_detail_mac),
                    value = device.mac ?: stringResource(id = R.string.device_mac_unavailable),
                )
                DetailLine(
                    label = stringResource(id = R.string.device_detail_type),
                    value = stringResource(id = device.kind.labelRes()),
                )
                if (device.vendor != null) {
                    DetailLine(
                        label = stringResource(id = R.string.device_detail_vendor),
                        value = device.vendor,
                    )
                }
                if (device.reason != null) {
                    DetailLine(
                        label = stringResource(id = R.string.device_detail_reason),
                        value = device.reason,
                    )
                }
                if (device.mdnsServices.isNotEmpty()) {
                    DetailLine(
                        label = stringResource(id = R.string.device_detail_services),
                        value = device.mdnsServices.joinToString(separator = ", "),
                    )
                }
                if (device.openPorts.isNotEmpty()) {
                    DetailLine(
                        label = stringResource(id = R.string.device_detail_ports),
                        value = device.openPorts.joinToString(separator = ", "),
                    )
                }
                if (device.serverHeader != null) {
                    DetailLine(
                        label = stringResource(id = R.string.device_detail_server),
                        value = device.serverHeader,
                    )
                }
                if (device.responseTimeMs != null) {
                    DetailLine(
                        label = stringResource(id = R.string.device_detail_response_time),
                        value = stringResource(
                            id = R.string.device_response_time,
                            device.responseTimeMs,
                        ),
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = { value -> name = value },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(text = stringResource(id = R.string.network_scan_rename_label)) },
                )
                Spacer(modifier = Modifier.height(4.dp))
                TextButton(onClick = { onRename(null) }) {
                    Text(text = stringResource(id = R.string.network_scan_rename_clear))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onRename(name) }) {
                Text(text = stringResource(id = R.string.network_scan_rename_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.action_close))
            }
        },
    )
}

@Composable
private fun DetailLine(label: String, value: String) {
    Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
        text = value,
        style = MaterialTheme.typography.bodyMedium,
    )
    Spacer(modifier = Modifier.height(8.dp))
}

@Composable
private fun LoadingNetworkCard() {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            Spacer(modifier = Modifier.size(12.dp))
            Text(
                text = stringResource(id = R.string.network_scan_loading_network),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
private fun NetworkUnavailableCard(
    notice: ScanNotice?,
    onRetry: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(
                    id = if (notice == ScanNotice.NOT_LOCAL_NETWORK) {
                        R.string.network_scan_notice_not_local
                    } else {
                        R.string.network_scan_notice_no_network
                    },
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(onClick = onRetry) {
                Text(text = stringResource(id = R.string.network_scan_retry))
            }
        }
    }
}

@Composable
private fun NetworkSummaryCard(
    network: NetworkSnapshot,
    deviceCount: Int,
) {
    val unknownValue = stringResource(id = R.string.device_unknown_value)

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.network_scan_network_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))

            SummaryRow(
                label = stringResource(id = R.string.network_scan_network_name_label),
                value = networkDisplayName(network = network),
            )
            SummaryRow(
                label = stringResource(id = R.string.network_scan_local_ip_label),
                value = network.localIp,
            )
            SummaryRow(
                label = stringResource(id = R.string.network_scan_gateway_label),
                value = network.gatewayIp ?: unknownValue,
            )
            SummaryRow(
                label = stringResource(id = R.string.network_scan_prefix_label),
                value = "/${network.prefixLength}",
            )
            SummaryRow(
                label = stringResource(id = R.string.network_scan_devices_label),
                value = deviceCount.toString(),
            )
        }
    }
}

@Composable
private fun ScanActionCard(
    enabled: Boolean,
    isRescan: Boolean,
    onScanClick: () -> Unit,
) {
    val actionLabel = stringResource(
        id = if (isRescan) {
            R.string.network_scan_rescan_action
        } else {
            R.string.network_scan_scan_action
        },
    )

    Card(modifier = Modifier.fillMaxWidth()) {
        Button(
            onClick = onScanClick,
            enabled = enabled,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .height(52.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = actionLabel,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.size(8.dp))
            Text(text = actionLabel)
        }
    }
}

@Composable
private fun ScanProgressCard(
    uiState: NetworkScanUiState,
    onCancel: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.network_scan_scanning_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(id = uiState.stage.labelRes()),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(12.dp))

            LinearProgressIndicator(
                progress = { uiState.progress },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(
                        id = R.string.network_scan_progress_label,
                        uiState.scannedHosts,
                        uiState.totalHosts,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = stringResource(
                        id = R.string.network_scan_found_label,
                        uiState.foundIps.size,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            TextButton(
                onClick = onCancel,
                modifier = Modifier.align(Alignment.End),
            ) {
                Text(text = stringResource(id = R.string.network_scan_cancel_action))
            }
        }
    }
}

@StringRes
private fun ScanStage.labelRes(): Int = when (this) {
    ScanStage.SWEEP -> R.string.network_scan_stage_sweep
    ScanStage.NAMES -> R.string.network_scan_stage_names
    ScanStage.SERVICES -> R.string.network_scan_stage_services
    ScanStage.PORTS -> R.string.network_scan_stage_ports
}

@Composable
private fun ResultsHeader(count: Int) {
    Text(
        text = stringResource(id = R.string.network_scan_results_header, count),
        style = MaterialTheme.typography.titleMedium,
    )
}

@Composable
private fun LiveIpRow(ip: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = ip,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
        )
    }
}

@Composable
private fun ScanHintCard() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(id = R.string.network_scan_empty_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun networkDisplayName(network: NetworkSnapshot): String =
    network.networkName ?: stringResource(
        id = if (network.transport == NetworkTransport.ETHERNET) {
            R.string.network_scan_transport_ethernet
        } else {
            R.string.network_scan_transport_wifi
        },
    )

@StringRes
private fun ScanNotice.messageRes(): Int = when (this) {
    ScanNotice.NO_NETWORK -> R.string.network_scan_notice_no_network
    ScanNotice.NOT_LOCAL_NETWORK -> R.string.network_scan_notice_not_local
    ScanNotice.SUBNET_LIMITED -> R.string.network_scan_notice_subnet_limited
    ScanNotice.HOSTS_CAPPED -> R.string.network_scan_notice_hosts_capped
    ScanNotice.CANCELLED -> R.string.network_scan_notice_cancelled
    ScanNotice.CANCELLED_BY_BACKGROUND -> R.string.network_scan_notice_cancelled_background
    ScanNotice.FAILED -> R.string.network_scan_notice_failed
    ScanNotice.SAVE_FAILED -> R.string.network_scan_notice_save_failed
    ScanNotice.SAVED -> R.string.network_scan_saved_message
}

private fun ScanNotice.isError(): Boolean =
    this == ScanNotice.FAILED || this == ScanNotice.SAVE_FAILED
