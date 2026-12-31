package com.alexandersv010.asvtools.feature.networktools.mdnsservices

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
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import com.alexandersv010.asvtools.core.ui.components.TopAppBar

/**
 * Explorador de servicios mDNS.
 *
 * Muestra los servicios de la red local agrupados por tipo, con nombre, host,
 * puerto, IPv4 y resumen del TXT. La búsqueda se lanza a mano y se puede
 * parar en cualquier momento; al parar se conserva lo encontrado.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MdnsServicesScreen(
    uiState: MdnsServicesUiState,
    onBack: () -> Unit,
    onScan: () -> Unit,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.mdns_services_title)) },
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
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "mdns-intro") {
                Text(
                    text = stringResource(id = R.string.mdns_services_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item(key = "mdns-controls") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        if (uiState.isScanning) {
                            Text(
                                text = stringResource(id = R.string.mdns_services_searching_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(id = R.string.mdns_services_searching_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Spacer(modifier = Modifier.height(12.dp))
                            OutlinedButton(
                                onClick = onStop,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(text = stringResource(id = R.string.mdns_services_stop_action))
                            }
                        } else {
                            Button(
                                onClick = onScan,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Sensors,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.size(8.dp))
                                Text(
                                    text = stringResource(
                                        id = if (uiState.phase == MdnsServicesPhase.IDLE) {
                                            R.string.mdns_services_scan_action
                                        } else {
                                            R.string.mdns_services_scan_again_action
                                        },
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            when (uiState.phase) {
                MdnsServicesPhase.IDLE -> {
                    item(key = "mdns-initial") {
                        HintCard(
                            title = stringResource(id = R.string.mdns_services_initial_title),
                            body = stringResource(id = R.string.mdns_services_initial_body),
                        )
                    }
                }

                MdnsServicesPhase.SCANNING -> {
                    if (uiState.totalServices > 0) {
                        item(key = "mdns-summary") {
                            Text(
                                text = stringResource(
                                    id = R.string.mdns_services_results_summary,
                                    uiState.totalServices,
                                    uiState.groups.size,
                                ),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        mdnsGroups(uiState)
                    }
                }

                MdnsServicesPhase.FINISHED -> {
                    if (uiState.totalServices == 0) {
                        item(key = "mdns-empty") {
                            HintCard(
                                title = stringResource(id = R.string.mdns_services_empty_title),
                                body = stringResource(id = R.string.mdns_services_empty_body),
                            )
                        }
                    } else {
                        item(key = "mdns-summary") {
                            Text(
                                text = stringResource(
                                    id = R.string.mdns_services_results_summary,
                                    uiState.totalServices,
                                    uiState.groups.size,
                                ),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        mdnsGroups(uiState)
                    }
                }

                MdnsServicesPhase.CANCELLED -> {
                    item(key = "mdns-cancelled") {
                        Banner(text = stringResource(id = R.string.mdns_services_cancelled))
                    }
                    if (uiState.totalServices > 0) {
                        item(key = "mdns-summary") {
                            Text(
                                text = stringResource(
                                    id = R.string.mdns_services_results_summary,
                                    uiState.totalServices,
                                    uiState.groups.size,
                                ),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        mdnsGroups(uiState)
                    }
                }

                MdnsServicesPhase.FAILED -> {
                    item(key = "mdns-error") {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                            ),
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    text = stringResource(id = R.string.mdns_services_error_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(id = R.string.mdns_services_error_body),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                )
                            }
                        }
                    }
                }
            }

            item(key = "mdns-note") {
                Text(
                    text = stringResource(id = R.string.mdns_services_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.mdnsGroups(uiState: MdnsServicesUiState) {
    uiState.groups.forEach { group ->
        item(key = "mdns-group-${group.type}") {
            Text(
                text = stringResource(
                    id = R.string.mdns_services_group_title,
                    MdnsServicesMath.displayType(group.type),
                    group.services.size,
                ),
                style = MaterialTheme.typography.titleSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        items(
            items = group.services,
            key = { service -> service.key },
        ) { service ->
            MdnsServiceCard(service = service)
        }
    }
}

@Composable
private fun MdnsServiceCard(
    service: MdnsServiceEntry,
    modifier: Modifier = Modifier,
) {
    val txt = MdnsServicesMath.summarizeTxt(service.txt)
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = service.name.ifBlank { stringResource(id = R.string.mdns_services_unknown) },
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            val hostPort = when {
                service.host != null && service.port != null -> {
                    "${service.host}:${service.port}"
                }
                service.host != null -> service.host
                service.port != null -> ":${service.port}"
                else -> stringResource(id = R.string.mdns_services_unknown)
            }
            Text(
                text = hostPort,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            service.ipv4?.let { ipv4 ->
                Text(
                    text = stringResource(id = R.string.mdns_services_ip, ipv4),
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (txt.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                HorizontalDivider(modifier = Modifier.padding(bottom = 4.dp))
                Text(
                    text = stringResource(id = R.string.mdns_services_txt, txt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun HintCard(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
            )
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
private fun Banner(text: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
        ),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}
