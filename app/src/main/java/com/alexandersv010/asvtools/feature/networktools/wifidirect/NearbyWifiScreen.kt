package com.alexandersv010.asvtools.feature.networktools.wifidirect

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Settings
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import com.alexandersv010.asvtools.core.ui.components.SettingsChoiceRow
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupCard
import com.alexandersv010.asvtools.core.ui.components.SettingsHint
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.permissions.AsvToolsPermissions
import com.alexandersv010.asvtools.core.permissions.rememberPermissionsRequest
import com.alexandersv010.asvtools.core.theme.Spacing

/**
 * Wi-Fi Direct y Wi-Fi Aware.
 *
 * Lista los dispositivos cercanos que responden por Wi-Fi Direct y los que
 * publican el servicio Aware de AsvTools. No pide conexión ni contraseña:
 * solo muestra lo que Android anuncia cerca.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NearbyWifiScreen(
    uiState: NearbyWifiUiState,
    onBack: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onPermissionChanged: () -> Unit,
    onModeChanged: (NearbyWifiMode) -> Unit,
    onOpenSettings: () -> Unit,
    onCloseSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val permissions = rememberPermissionsRequest(permissions = AsvToolsPermissions.wifi)

    LaunchedEffect(permissions.allPermissionsGranted) {
        onPermissionChanged()
    }

    LaunchedEffect(permissions.allPermissionsGranted) {
        if (permissions.allPermissionsGranted) {
            onStart()
        }
    }

    DisposableEffect(Unit) {
        onDispose { onStop() }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.nearby_wifi_title)) },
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
                            contentDescription = stringResource(id = R.string.nearby_wifi_settings_title),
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
            contentPadding = PaddingValues(
                start = Spacing.lg,
                top = Spacing.sm,
                end = Spacing.lg,
                bottom = Spacing.xl,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            item(key = "nearby-intro") {
                Text(
                    text = stringResource(id = R.string.nearby_wifi_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item(key = "nearby-support") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(Spacing.lg)) {
                        Text(
                            text = stringResource(id = R.string.nearby_wifi_support_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(modifier = Modifier.height(Spacing.xs))
                        SupportLine(
                            label = stringResource(id = R.string.nearby_wifi_direct_label),
                            available = uiState.directAvailable,
                        )
                        SupportLine(
                            label = stringResource(id = R.string.nearby_wifi_aware_label),
                            available = uiState.awareAvailable,
                        )
                    }
                }
            }

            if (!uiState.hasAnyHardware) {
                item(key = "nearby-no-hardware") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(Spacing.lg)) {
                            Text(
                                text = stringResource(id = R.string.nearby_wifi_no_hardware_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                            Spacer(modifier = Modifier.height(Spacing.xs))
                            Text(
                                text = stringResource(id = R.string.nearby_wifi_no_hardware_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else if (!permissions.allPermissionsGranted) {
                item(key = "nearby-permission") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(Spacing.lg)) {
                            Text(
                                text = stringResource(id = R.string.nearby_wifi_permission_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(modifier = Modifier.height(Spacing.xs))
                            Text(
                                text = stringResource(id = R.string.nearby_wifi_permission_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(Spacing.md))
                            Button(onClick = permissions.onRequestPermissions) {
                                Text(text = stringResource(id = R.string.nearby_wifi_permission_action))
                            }
                        }
                    }
                }
            } else {
                item(key = "nearby-actions") {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        uiState.message?.let { message ->
                            Text(
                                text = stringResource(id = message.labelRes()),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        Button(
                            onClick = onStart,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(text = stringResource(id = R.string.nearby_wifi_search_action))
                        }
                    }
                }

                val awareVisible = uiState.mode != NearbyWifiMode.DIRECT
                val directVisible = uiState.mode != NearbyWifiMode.AWARE

                if (directVisible) {
                    item(key = "nearby-direct-title") {
                        Text(
                            text = stringResource(
                                id = R.string.nearby_wifi_direct_peers_title,
                                uiState.p2pPeers.size,
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = Spacing.sm),
                        )
                    }
                    if (uiState.p2pPeers.isEmpty()) {
                        item(key = "nearby-direct-empty") {
                            Text(
                                text = stringResource(
                                    id = if (uiState.isDiscovering) {
                                        R.string.nearby_wifi_searching
                                    } else {
                                        R.string.nearby_wifi_direct_empty
                                    },
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        items(
                            items = uiState.p2pPeers,
                            key = { peer -> "p2p-${peer.address}-${peer.name}" },
                        ) { peer ->
                            DirectPeerCard(peer = peer)
                        }
                    }
                }

                if (awareVisible) {
                    item(key = "nearby-aware-title") {
                        Text(
                            text = stringResource(
                                id = R.string.nearby_wifi_aware_peers_title,
                                uiState.awarePeers.size,
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = Spacing.sm),
                        )
                    }
                    item(key = "nearby-aware-status") {
                        Text(
                            text = stringResource(id = awareStatusRes(uiState.awareStatus)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (uiState.awarePeers.isEmpty()) {
                        item(key = "nearby-aware-empty") {
                            Text(
                                text = stringResource(id = R.string.nearby_wifi_aware_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        items(
                            items = uiState.awarePeers,
                            key = { peer -> "aware-${peer.id}" },
                        ) { peer ->
                            AwarePeerCard(peer = peer)
                        }
                    }
                }

                item(key = "nearby-note") {
                    Text(
                        text = stringResource(id = R.string.nearby_wifi_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = Spacing.sm),
                    )
                }
            }
        }
    }

    if (uiState.settingsOpen) {
        ModalBottomSheet(
            onDismissRequest = onCloseSettings,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = Spacing.lg, end = Spacing.lg, bottom = Spacing.xl),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text = stringResource(id = R.string.nearby_wifi_settings_title),
                    style = MaterialTheme.typography.titleLarge,
                )
                SettingsGroupCard {
                    NearbyWifiMode.entries.forEach { mode ->
                        SettingsChoiceRow(
                            title = stringResource(id = mode.labelRes()),
                            selected = uiState.mode == mode,
                            onClick = { onModeChanged(mode) },
                        )
                    }
                }
                SettingsHint(text = stringResource(id = R.string.nearby_wifi_settings_hint))
                Button(
                    onClick = onCloseSettings,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.nearby_wifi_settings_done))
                }
            }
        }
    }
}

@Composable
private fun SupportLine(label: String, available: Boolean) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = stringResource(
                id = if (available) R.string.nearby_wifi_supported else R.string.nearby_wifi_unsupported,
            ),
            style = MaterialTheme.typography.labelMedium,
            color = if (available) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.error
            },
        )
    }
}

@Composable
private fun DirectPeerCard(peer: P2pPeer, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(Spacing.lg)) {
            Text(
                text = peer.name,
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = peer.address,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(Spacing.xs))
            Text(
                text = NearbyWifiMath.p2pStatusLabel(peer.status),
                style = MaterialTheme.typography.bodyMedium,
            )
            NearbyWifiMath.wpsSummary(peer.wpsPbc, peer.wpsKeypad, peer.wpsDisplay)?.let { wps ->
                Text(
                    text = stringResource(id = R.string.nearby_wifi_wps_label, wps),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (peer.isGroupOwner) {
                Text(
                    text = stringResource(id = R.string.nearby_wifi_group_owner),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (peer.serviceDiscovery) {
                Text(
                    text = stringResource(id = R.string.nearby_wifi_service_discovery),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AwarePeerCard(peer: AwarePeer, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(Spacing.lg)) {
            Text(
                text = stringResource(id = R.string.nearby_wifi_aware_peer_name, peer.id),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = peer.serviceInfo ?: stringResource(id = R.string.nearby_wifi_aware_no_info),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun NearbyWifiMessage.labelRes(): Int = when (this) {
    NearbyWifiMessage.DIRECT_FAILED -> R.string.nearby_wifi_direct_failed
    NearbyWifiMessage.DIRECT_BUSY -> R.string.nearby_wifi_direct_busy
    NearbyWifiMessage.AWARE_FAILED -> R.string.nearby_wifi_aware_failed
}

private fun NearbyWifiMode.labelRes(): Int = when (this) {
    NearbyWifiMode.BOTH -> R.string.nearby_wifi_mode_both
    NearbyWifiMode.DIRECT -> R.string.nearby_wifi_mode_direct
    NearbyWifiMode.AWARE -> R.string.nearby_wifi_mode_aware
}

private fun awareStatusRes(status: AwareStatus): Int = when (status) {
    AwareStatus.IDLE -> R.string.nearby_wifi_aware_idle
    AwareStatus.ATTACHING -> R.string.nearby_wifi_aware_attaching
    AwareStatus.SEARCHING -> R.string.nearby_wifi_aware_searching
    AwareStatus.PUBLISHED -> R.string.nearby_wifi_aware_published
    AwareStatus.FAILED -> R.string.nearby_wifi_aware_failed_status
    AwareStatus.ENDED -> R.string.nearby_wifi_aware_ended
}
