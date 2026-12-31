package com.alexandersv010.asvtools.feature.networktools.portscan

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Search
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.FreeValueField
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R

/**
 * Pantalla del escáner de puertos TCP.
 *
 * El host puede ser un dispositivo del último escaneo o escribirse a mano. Los
 * puertos se eligen con chips; el escaneo corre fuera del hilo principal y se
 * puede cancelar. Solo se listan los puertos que completaron el TCP.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PortScanScreen(
    uiState: PortScanUiState,
    onBack: () -> Unit,
    onHostChanged: (String) -> Unit,
    onDeviceSelected: (String) -> Unit,
    onAllCommonPortsToggled: () -> Unit,
    onPortToggled: (Int) -> Unit,
    onCustomPortsChanged: (String) -> Unit,
    onScan: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.port_scan_title)) },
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                HostCard(
                    uiState = uiState,
                    onHostChanged = onHostChanged,
                    onDeviceSelected = onDeviceSelected,
                )
            }

            if (uiState.isPublicHost) {
                item {
                    PortScanBanner(text = stringResource(id = R.string.port_scan_public_warning))
                }
            }

            item {
                PortsCard(
                    uiState = uiState,
                    onAllCommonPortsToggled = onAllCommonPortsToggled,
                    onPortToggled = onPortToggled,
                    onCustomPortsChanged = onCustomPortsChanged,
                )
            }

            val notice = uiState.notice
            if (notice != null) {
                item {
                    PortScanBanner(
                        text = stringResource(id = notice.messageRes()),
                        isError = true,
                    )
                }
            }

            if (uiState.phase == PortScanPhase.CANCELLED) {
                item {
                    PortScanBanner(text = stringResource(id = R.string.port_scan_cancelled))
                }
            }

            item {
                ScanActionCard(
                    uiState = uiState,
                    onScan = onScan,
                    onCancel = onCancel,
                )
            }

            if (uiState.isScanning) {
                item { ScanProgressCard(uiState = uiState) }
            }

            if (uiState.phase == PortScanPhase.FINISHED) {
                item {
                    Text(
                        text = stringResource(
                            id = R.string.port_scan_results_title,
                            uiState.results.size,
                        ),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }

                if (uiState.results.isEmpty()) {
                    item {
                        EmptyResultsCard()
                    }
                } else {
                    items(
                        items = uiState.results,
                        key = { result -> result.port },
                    ) { result ->
                        OpenPortRow(result = result)
                    }
                }
            }
        }
    }
}

@Composable
private fun HostCard(
    uiState: PortScanUiState,
    onHostChanged: (String) -> Unit,
    onDeviceSelected: (String) -> Unit,
) {
    var menuExpanded by rememberSaveable { mutableStateOf(false) }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            OutlinedTextField(
                value = uiState.host,
                onValueChange = onHostChanged,
                modifier = Modifier.fillMaxWidth(),
                enabled = !uiState.isScanning,
                singleLine = true,
                isError = uiState.showHostError,
                label = { Text(text = stringResource(id = R.string.port_scan_host_label)) },
                supportingText = {
                    Text(
                        text = stringResource(
                            id = if (uiState.showHostError) {
                                R.string.port_scan_host_invalid
                            } else {
                                R.string.port_scan_host_hint
                            },
                        ),
                    )
                },
            )

            if (uiState.hostOptions.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Box {
                    TextButton(
                        onClick = { menuExpanded = true },
                        enabled = !uiState.isScanning,
                    ) {
                        Text(text = stringResource(id = R.string.port_scan_choose_last_scan))
                    }

                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        uiState.hostOptions.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(text = option.label)
                                        if (option.label != option.host) {
                                            Text(
                                                text = option.host,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                },
                                onClick = {
                                    onDeviceSelected(option.host)
                                    menuExpanded = false
                                },
                            )
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(id = R.string.port_scan_no_last_scan),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PortsCard(
    uiState: PortScanUiState,
    onAllCommonPortsToggled: () -> Unit,
    onPortToggled: (Int) -> Unit,
    onCustomPortsChanged: (String) -> Unit,
) {
    val allDescription = stringResource(id = R.string.port_scan_all_common_a11y)

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(vertical = 16.dp)) {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    text = stringResource(id = R.string.port_scan_ports_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(id = R.string.port_scan_ports_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "all-common-ports") {
                    FilterChip(
                        selected = uiState.allCommonSelected,
                        onClick = onAllCommonPortsToggled,
                        enabled = !uiState.isScanning,
                        label = {
                            Text(text = stringResource(id = R.string.port_scan_all_common))
                        },
                        modifier = Modifier.semantics {
                            contentDescription = allDescription
                        },
                    )
                }

                items(
                    items = PortScanPorts.common,
                    key = { definition -> definition.port },
                ) { definition ->
                    val portDescription = stringResource(
                        id = R.string.port_scan_port_a11y,
                        definition.port,
                        definition.service,
                    )

                    FilterChip(
                        selected = definition.port in uiState.selectedPorts,
                        onClick = { onPortToggled(definition.port) },
                        enabled = !uiState.isScanning,
                        label = { Text(text = definition.port.toString()) },
                        modifier = Modifier.semantics {
                            contentDescription = portDescription
                        },
                    )
                }
            }

            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                Text(
                    text = if (uiState.totalSelectedPorts == 0) {
                        stringResource(id = R.string.port_scan_no_ports)
                    } else {
                        stringResource(
                            id = R.string.port_scan_selected_count_free,
                            uiState.totalSelectedPorts,
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (uiState.totalSelectedPorts == 0) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                Spacer(modifier = Modifier.height(8.dp))
                FreeValueField(
                    value = uiState.customPortsText,
                    onValueChange = onCustomPortsChanged,
                    label = stringResource(id = R.string.free_port_scan_label),
                    errorText = if (uiState.showCustomPortsError) {
                        stringResource(id = R.string.free_value_ports)
                    } else {
                        null
                    },
                    enabled = !uiState.isScanning,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun ScanActionCard(
    uiState: PortScanUiState,
    onScan: () -> Unit,
    onCancel: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (uiState.isScanning) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.port_scan_cancel))
                }
            } else {
                Button(
                    onClick = onScan,
                    enabled = uiState.canScan,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(text = stringResource(id = R.string.port_scan_start))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(id = R.string.port_scan_timeout_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ScanProgressCard(uiState: PortScanUiState) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.port_scan_scanning),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(12.dp))

            LinearProgressIndicator(
                progress = { uiState.progress.fraction },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(
                    id = R.string.port_scan_progress,
                    uiState.progress.completed,
                    uiState.progress.total,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EmptyResultsCard() {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.port_scan_results_empty),
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(id = R.string.port_scan_results_empty_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun OpenPortRow(result: OpenPort) {
    val description = stringResource(
        id = R.string.port_scan_result_a11y,
        result.port,
        result.service,
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = description },
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(
                    id = R.string.port_scan_result_port,
                    result.port,
                    result.service,
                ),
                style = MaterialTheme.typography.titleSmall,
                fontFamily = FontFamily.Monospace,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = result.banner?.let { banner ->
                    stringResource(id = R.string.port_scan_banner, banner)
                } ?: stringResource(id = R.string.port_scan_no_banner),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            result.tls?.let { tls ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(
                        id = R.string.port_scan_tls,
                        formatTlsCertificate(tls),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = formatTlsDetails(tls),
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PortScanBanner(
    text: String,
    isError: Boolean = false,
) {
    val containerColor = if (isError) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val contentColor = if (isError) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(12.dp),
            style = MaterialTheme.typography.bodySmall,
            color = contentColor,
        )
    }
}

private fun PortScanNotice.messageRes(): Int = when (this) {
    PortScanNotice.HOST_UNREACHABLE -> R.string.port_scan_host_unreachable
    PortScanNotice.FAILED -> R.string.port_scan_failed
}
