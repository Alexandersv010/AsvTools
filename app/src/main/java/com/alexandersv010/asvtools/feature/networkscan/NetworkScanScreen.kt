package com.alexandersv010.asvtools.feature.networkscan

import androidx.annotation.StringRes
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.permissions.AsvToolsPermissions
import com.alexandersv010.asvtools.core.permissions.PermissionsExplanationDialog
import com.alexandersv010.asvtools.core.permissions.rememberPermissionsRequest
import com.alexandersv010.asvtools.core.ui.findActivity

/** Máximo de IPs que se listan en vivo mientras dura el escaneo. */
private const val LIVE_IP_LIMIT = 25

/**
 * Pantalla del analizador de red.
 *
 * Muestra la red actual, lanza el escaneo, sigue el progreso en vivo, deja
 * cancelarlo y al terminar enseña los dispositivos y avisa de que se guardó en
 * el historial. Todo el estado vive en el ViewModel, así que la pantalla puede
 * girar sin perder el escaneo.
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
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val permissions = rememberPermissionsRequest(permissions = AsvToolsPermissions.wifi)

    var showPermissionExplanation by rememberSaveable { mutableStateOf(false) }
    var selectedDevice by remember { mutableStateOf<ScannedDevice?>(null) }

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
                        deviceCount = if (uiState.devices.isNotEmpty()) {
                            uiState.devices.size
                        } else {
                            uiState.foundIps.size
                        },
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

                    if (uiState.foundIps.isNotEmpty()) {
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

                    when (uiState.phase) {
                        ScanPhase.FINISHED -> {
                            item { ResultsHeader(count = uiState.devices.size) }
                            if (uiState.devices.isEmpty()) {
                                item {
                                    Text(
                                        text = stringResource(id = R.string.network_scan_results_empty),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            } else {
                                items(
                                    items = uiState.devices,
                                    key = { device -> device.ip },
                                ) { device ->
                                    ScannedDeviceRow(
                                        device = device,
                                        onClick = { selectedDevice = device },
                                    )
                                }
                            }
                        }

                        ScanPhase.IDLE -> item { ScanHintCard() }

                        else -> Unit
                    }
                }
            }
        }
    }

    val device = selectedDevice
    if (device != null) {
        DeviceDetailDialog(
            title = stringResource(id = R.string.device_detail_title),
            rows = scannedDeviceDetailRows(device = device),
            note = stringResource(id = R.string.device_detail_estimate_note),
            onDismiss = { selectedDevice = null },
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

@Composable
private fun scannedDeviceDetailRows(device: ScannedDevice): List<Pair<String, String>> {
    val unknownValue = stringResource(id = R.string.device_unknown_value)

    return listOf(
        stringResource(id = R.string.device_detail_ip) to device.ip,
        stringResource(id = R.string.device_detail_mac) to
            (device.mac ?: stringResource(id = R.string.device_mac_unknown)),
        stringResource(id = R.string.device_detail_hostname) to (device.hostname ?: unknownValue),
        stringResource(id = R.string.device_detail_vendor) to (device.vendor ?: unknownValue),
        stringResource(id = R.string.device_detail_type) to
            stringResource(id = device.deviceType.labelRes()),
        stringResource(id = R.string.device_detail_response_time) to
            stringResource(id = R.string.device_response_time, device.responseTimeMs),
        stringResource(id = R.string.device_detail_status) to
            stringResource(id = R.string.device_detail_online),
    )
}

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
