package com.alexandersv010.asvtools.feature.networktools.discovery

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Sensors
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R

/**
 * Pantalla de descubrimiento mDNS/Bonjour y SSDP/UPnP.
 *
 * La búsqueda se lanza manualmente y dura unos segundos. El resultado se
 * agrupa por dispositivo/host con sus servicios; si el último escaneo de red
 * guardó MAC o fabricante para esa IP, se muestran como contexto.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiscoveryScreen(
    uiState: DiscoveryUiState,
    onBack: () -> Unit,
    onSearch: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.discovery_title)) },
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
                SearchCard(
                    uiState = uiState,
                    onSearch = onSearch,
                )
            }

            if (uiState.isSearching) {
                item {
                    SearchProgressCard(
                        uiState = uiState,
                        onCancel = onCancel,
                    )
                }
            }

            when (uiState.phase) {
                DiscoveryPhase.IDLE -> item { InitialHintCard() }

                DiscoveryPhase.FINISHED -> {
                    if (uiState.isEmpty) {
                        item { EmptyResultsCard() }
                    } else {
                        item { ResultsSummary(uiState = uiState) }
                        items(
                            items = uiState.devices,
                            key = { device -> device.key },
                        ) { device ->
                            DiscoveryDeviceCard(device = device)
                        }
                    }
                }

                DiscoveryPhase.FAILED -> item { ErrorCard() }

                DiscoveryPhase.CANCELLED -> item {
                    DiscoveryBanner(text = stringResource(id = R.string.discovery_cancelled))
                }

                DiscoveryPhase.SEARCHING -> Unit
            }
        }
    }
}

@Composable
private fun SearchCard(
    uiState: DiscoveryUiState,
    onSearch: () -> Unit,
) {
    val isRepeat = uiState.phase != DiscoveryPhase.IDLE
    val labelRes = if (isRepeat) {
        R.string.discovery_search_again_action
    } else {
        R.string.discovery_search_action
    }
    val label = stringResource(id = labelRes)
    val description = stringResource(id = R.string.discovery_search_a11y)

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.discovery_intro_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(id = R.string.discovery_intro_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (!uiState.isSearching) {
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onSearch,
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = description },
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Search,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(text = label)
                }
            }
        }
    }
}

@Composable
private fun SearchProgressCard(
    uiState: DiscoveryUiState,
    onCancel: () -> Unit,
) {
    val cancelDescription = stringResource(id = R.string.discovery_cancel_a11y)

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.discovery_searching_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(id = R.string.discovery_searching_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))

            LinearProgressIndicator(
                progress = { uiState.progress.coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = cancelDescription },
            ) {
                Text(text = stringResource(id = R.string.discovery_cancel_action))
            }
        }
    }
}

@Composable
private fun InitialHintCard() {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.discovery_initial_title),
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(id = R.string.discovery_initial_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ResultsSummary(uiState: DiscoveryUiState) {
    Text(
        text = stringResource(
            id = R.string.discovery_results_summary,
            uiState.totalDevices,
            uiState.totalServices,
        ),
        style = MaterialTheme.typography.titleMedium,
    )
}

@Composable
private fun DiscoveryDeviceCard(device: DiscoveredDevice) {
    val displayName = device.friendlyName
        ?.takeIf { it.isNotBlank() }
        ?: device.name?.takeIf { it.isNotBlank() }
        ?: device.ipv4
        ?: device.host
        ?: device.key

    val contextLines = buildList {
        device.mac?.takeIf { it.isNotBlank() }?.let { mac ->
            add(stringResource(id = R.string.discovery_device_mac, mac))
        }
        device.vendor?.takeIf { it.isNotBlank() }?.let { vendor ->
            add(stringResource(id = R.string.discovery_device_vendor, vendor))
        }
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Sensors,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(modifier = Modifier.size(10.dp))
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleMedium,
                )
            }

            device.ipv4?.let { ipv4 ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(id = R.string.discovery_device_ip, ipv4),
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            device.host
                ?.takeIf { host -> host != device.ipv4 }
                ?.let { host ->
                    Text(
                        text = stringResource(id = R.string.discovery_device_host, host),
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

            if (contextLines.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = contextLines.joinToString(separator = " · "),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }

            device.ssdpServer?.let { server ->
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(id = R.string.discovery_device_ssdp_server, server),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(
                    id = R.string.discovery_device_services,
                    device.services.size,
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            device.services.forEachIndexed { index, service ->
                if (index > 0) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                } else {
                    Spacer(modifier = Modifier.height(8.dp))
                }
                ServiceBlock(service = service)
            }
        }
    }
}

@Composable
private fun ServiceBlock(service: DiscoveredService) {
    val type = service.type.takeIf { it.isNotBlank() }
        ?: stringResource(id = R.string.discovery_service_unknown)

    Column {
        Text(
            text = stringResource(id = R.string.discovery_service_type, type),
            style = MaterialTheme.typography.titleSmall,
            fontFamily = FontFamily.Monospace,
        )
        Text(
            text = service.port?.let { port ->
                stringResource(id = R.string.discovery_service_port, port)
            } ?: stringResource(id = R.string.discovery_service_port_unknown),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        service.modelLabel?.let { model ->
            Text(
                text = stringResource(id = R.string.discovery_service_model, model),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        service.versionLabel?.let { version ->
            Text(
                text = stringResource(id = R.string.discovery_service_version, version),
                style = MaterialTheme.typography.bodySmall,
            )
        }

        if (service.txt.isNotEmpty()) {
            val txt = service.txt.entries.joinToString(separator = "; ") { (key, value) ->
                if (value.isBlank()) key else "$key=$value"
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = stringResource(id = R.string.discovery_service_txt, txt),
                style = MaterialTheme.typography.labelSmall,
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
                text = stringResource(id = R.string.discovery_empty_title),
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(id = R.string.discovery_empty_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ErrorCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.discovery_error_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(id = R.string.discovery_error_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}

@Composable
private fun DiscoveryBanner(text: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
        ),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(12.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
        )
    }
}
