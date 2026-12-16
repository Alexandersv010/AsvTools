package com.alexandersv010.asvtools.feature.networkscan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.data.local.entity.DeviceEntity
import com.alexandersv010.asvtools.data.local.entity.ScanWithDevices

/**
 * Detalle de un escaneo guardado: resumen, dispositivos y, al tocar uno, todos
 * sus campos con su primera y última vez vistos.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanDetailScreen(
    uiState: ScanDetailUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedDevice by remember { mutableStateOf<DeviceEntity?>(null) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.scan_detail_title)) },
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
        val scan = uiState.scan
        when {
            uiState.isLoading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }

            uiState.isError -> EmptyStateMessage(
                text = stringResource(id = R.string.scan_detail_error),
                hint = null,
                modifier = Modifier.padding(innerPadding),
            )

            uiState.isMissing || scan == null -> EmptyStateMessage(
                text = stringResource(id = R.string.scan_detail_missing),
                hint = null,
                modifier = Modifier.padding(innerPadding),
            )

            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item { ScanDetailSummaryCard(scan = scan) }

                item {
                    Text(
                        text = stringResource(
                            id = R.string.scan_detail_devices_header,
                            scan.devices.size,
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }

                if (scan.devices.isEmpty()) {
                    item {
                        Text(
                            text = stringResource(id = R.string.scan_detail_devices_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    items(
                        items = scan.devices,
                        key = { device -> device.id },
                    ) { device ->
                        StoredDeviceRow(
                            device = device,
                            onClick = { selectedDevice = device },
                        )
                    }
                }
            }
        }
    }

    val device = selectedDevice
    if (device != null) {
        DeviceDetailDialog(
            title = stringResource(id = R.string.device_detail_title),
            rows = storedDeviceDetailRows(device = device),
            note = stringResource(id = R.string.device_detail_estimate_note),
            onDismiss = { selectedDevice = null },
        )
    }
}

@Composable
private fun ScanDetailSummaryCard(scan: ScanWithDevices) {
    val unknownValue = stringResource(id = R.string.device_unknown_value)

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.scan_detail_summary_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))

            SummaryRow(
                label = stringResource(id = R.string.scan_detail_date),
                value = formatTimestamp(scan.scan.timestamp),
            )
            SummaryRow(
                label = stringResource(id = R.string.scan_detail_network),
                value = scan.scan.networkName
                    ?: stringResource(id = R.string.network_scan_network_fallback),
            )
            SummaryRow(
                label = stringResource(id = R.string.scan_detail_gateway),
                value = scan.scan.gatewayIp ?: unknownValue,
            )
            SummaryRow(
                label = stringResource(id = R.string.scan_detail_local_ip),
                value = scan.scan.localIp ?: unknownValue,
            )
            SummaryRow(
                label = stringResource(id = R.string.scan_detail_subnet),
                value = scan.scan.subnetPrefix ?: unknownValue,
            )
            SummaryRow(
                label = stringResource(id = R.string.scan_detail_duration),
                value = stringResource(
                    id = R.string.scan_duration_value,
                    formatDurationSeconds(scan.scan.durationMs),
                ),
            )
            SummaryRow(
                label = stringResource(id = R.string.scan_detail_device_count),
                value = scan.scan.deviceCount.toString(),
            )
        }
    }
}

@Composable
private fun storedDeviceDetailRows(device: DeviceEntity): List<Pair<String, String>> {
    val unknownValue = stringResource(id = R.string.device_unknown_value)
    val deviceType = DeviceType.fromStorageValue(device.deviceType)

    return listOfNotNull(
        stringResource(id = R.string.device_detail_ip) to device.ip,
        stringResource(id = R.string.device_detail_mac) to
            (device.mac ?: stringResource(id = R.string.device_mac_unknown)),
        stringResource(id = R.string.device_detail_hostname) to (device.hostname ?: unknownValue),
        stringResource(id = R.string.device_detail_vendor) to (device.vendor ?: unknownValue),
        stringResource(id = R.string.device_detail_type) to
            stringResource(id = deviceType.labelRes()),
        device.responseTimeMs?.let { millis ->
            stringResource(id = R.string.device_detail_response_time) to
                stringResource(id = R.string.device_response_time, millis)
        },
        stringResource(id = R.string.device_detail_first_seen) to
            formatTimestamp(device.firstSeen),
        stringResource(id = R.string.device_detail_last_seen) to
            formatTimestamp(device.lastSeen),
        stringResource(id = R.string.device_detail_status) to
            if (device.isOnline) {
                stringResource(id = R.string.device_detail_online)
            } else {
                unknownValue
            },
    )
}
