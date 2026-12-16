package com.alexandersv010.asvtools.feature.networktools.alerts

import android.Manifest
import android.os.Build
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.WifiFind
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
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.feature.networkscan.DeviceType
import com.alexandersv010.asvtools.feature.networkscan.NoticeBanner
import com.alexandersv010.asvtools.feature.networkscan.icon
import com.alexandersv010.asvtools.feature.networkscan.labelRes
import kotlinx.coroutines.delay

/**
 * Pantalla de alertas de red.
 *
 * Lista los dispositivos recordados con su nombre, IP, MAC y cuándo se vieron.
 * Los que aún no están marcados como conocidos llevan una marca visible y, si
 * el dueño activó los avisos, también generan una notificación local cuando la
 * pantalla no está abierta.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetworkAlertsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NetworkAlertsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleEventEffect(event = Lifecycle.Event.ON_START) {
        viewModel.onScreenVisible()
    }
    LifecycleEventEffect(event = Lifecycle.Event.ON_STOP) {
        viewModel.onScreenHidden()
    }

    // El aviso de guardado es informativo: se retira solo a los pocos segundos.
    LaunchedEffect(uiState.notice) {
        if (uiState.notice == AlertsNotice.SAVED) {
            delay(2_500L)
            viewModel.dismissNotice()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { /* El aviso en pantalla funciona aunque se niegue. */ }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.network_alerts_title)) },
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
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "network-alerts-intro") {
                Text(
                    text = stringResource(id = R.string.network_alerts_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item(key = "network-alerts-toggle") {
                AlertsToggle(
                    enabled = uiState.alertsEnabled,
                    onToggle = { enabled ->
                        if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        viewModel.setAlertsEnabled(enabled)
                    },
                )
            }

            item(key = "network-alerts-actions") {
                ScanActions(
                    isScanning = uiState.isScanning,
                    hasDevices = uiState.devices.isNotEmpty(),
                    onScan = viewModel::scanNow,
                    onMarkAll = viewModel::markAllKnown,
                    onForgetAll = viewModel::requestForgetAll,
                )
            }

            if (uiState.isScanning) {
                item(key = "network-alerts-progress") {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(
                                id = R.string.network_alerts_scanning,
                                uiState.scannedHosts,
                                uiState.totalHosts,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            val notice = uiState.notice
            if (notice != null) {
                item(key = "network-alerts-notice") {
                    NoticeBanner(
                        text = noticeText(notice),
                        isError = notice == AlertsNotice.SCAN_FAILED ||
                            notice == AlertsNotice.NO_NETWORK ||
                            notice == AlertsNotice.NOT_LOCAL_NETWORK,
                    )
                }
            }

            if (uiState.devices.isEmpty() && !uiState.isScanning) {
                item(key = "network-alerts-empty") {
                    EmptyAlerts(
                        text = stringResource(id = R.string.network_alerts_empty_title),
                        hint = stringResource(id = R.string.network_alerts_empty_hint),
                    )
                }
            }

            val fresh = uiState.newDevices
            if (fresh.isNotEmpty()) {
                item(key = "network-alerts-new-header") {
                    SectionHeader(
                        text = stringResource(id = R.string.network_alerts_new_section, fresh.size),
                    )
                }
                items(items = fresh, key = { device -> "new-${device.key}" }) { device ->
                    DeviceCard(
                        device = device,
                        isNew = true,
                        onMarkKnown = { viewModel.markKnown(device.key) },
                        onForget = { viewModel.forget(device.key) },
                    )
                }
            }

            val known = uiState.knownDevices
            if (known.isNotEmpty()) {
                item(key = "network-alerts-known-header") {
                    SectionHeader(text = stringResource(id = R.string.network_alerts_known_section))
                }
                items(items = known, key = { device -> "known-${device.key}" }) { device ->
                    DeviceCard(
                        device = device,
                        isNew = false,
                        onMarkKnown = { viewModel.markKnown(device.key) },
                        onForget = { viewModel.forget(device.key) },
                    )
                }
            }

            item(key = "network-alerts-footer") {
                Text(
                    text = stringResource(
                        id = R.string.network_alerts_footer,
                        uiState.devices.size,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                )
            }
        }
    }

    if (uiState.showForgetAllDialog) {
        AlertDialog(
            onDismissRequest = viewModel::cancelForgetAll,
            title = { Text(text = stringResource(id = R.string.network_alerts_forget_all_title)) },
            text = { Text(text = stringResource(id = R.string.network_alerts_forget_all_text)) },
            confirmButton = {
                TextButton(onClick = viewModel::confirmForgetAll) {
                    Text(text = stringResource(id = R.string.network_alerts_forget_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelForgetAll) {
                    Text(text = stringResource(id = R.string.network_alerts_cancel))
                }
            },
        )
    }
}

/** Texto del aviso según el tipo. */
@Composable
private fun noticeText(notice: AlertsNotice): String = when (notice) {
    AlertsNotice.SAVED -> stringResource(id = R.string.network_alerts_saved)
    AlertsNotice.SCAN_FAILED -> stringResource(id = R.string.network_alerts_scan_failed)
    AlertsNotice.NO_NETWORK -> stringResource(id = R.string.network_alerts_no_network)
    AlertsNotice.NOT_LOCAL_NETWORK -> stringResource(id = R.string.network_alerts_not_local_network)
    AlertsNotice.FORGOTTEN -> stringResource(id = R.string.network_alerts_forgotten)
    AlertsNotice.FORGOTTEN_ALL -> stringResource(id = R.string.network_alerts_forgotten_all)
    AlertsNotice.MARKED_ALL -> stringResource(id = R.string.network_alerts_marked_all)
}

@Composable
private fun AlertsToggle(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(id = R.string.network_alerts_enable_label),
                    style = MaterialTheme.typography.titleSmall,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(id = R.string.network_alerts_enable_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Switch(checked = enabled, onCheckedChange = onToggle)
        }
    }
}

@Composable
private fun ScanActions(
    isScanning: Boolean,
    hasDevices: Boolean,
    onScan: () -> Unit,
    onMarkAll: () -> Unit,
    onForgetAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Button(
            onClick = onScan,
            enabled = !isScanning,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(id = R.string.network_alerts_scan_action))
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onMarkAll,
                enabled = hasDevices,
                modifier = Modifier.weight(1f),
            ) {
                Text(text = stringResource(id = R.string.network_alerts_mark_all_action))
            }
            OutlinedButton(
                onClick = onForgetAll,
                enabled = hasDevices,
                modifier = Modifier.weight(1f),
            ) {
                Text(text = stringResource(id = R.string.network_alerts_forget_all_action))
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
    )
}

@Composable
private fun DeviceCard(
    device: KnownDevice,
    isNew: Boolean,
    onMarkKnown: () -> Unit,
    onForget: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val now = remember(device.key, device.lastSeen) { System.currentTimeMillis() }
    val deviceType = device.deviceType

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = if (isNew) {
            CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
        } else {
            CardDefaults.cardColors()
        },
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = deviceType.icon(),
                    contentDescription = deviceType.name,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = device.name, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = listOfNotNull(device.ip, device.mac).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (isNew) {
                    Icon(
                        imageVector = Icons.Outlined.WifiFind,
                        contentDescription = stringResource(id = R.string.network_alerts_new_badge),
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(24.dp),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.CheckCircle,
                        contentDescription = stringResource(
                            id = R.string.network_alerts_known_badge,
                        ),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(id = deviceType.labelRes()),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(
                    id = R.string.network_alerts_first_seen,
                    NetworkAlertsMath.relativeAgeText(now, device.firstSeen),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(
                    id = R.string.network_alerts_last_seen,
                    NetworkAlertsMath.relativeAgeText(now, device.lastSeen),
                    device.seenCount,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                if (isNew) {
                    TextButton(onClick = onMarkKnown) {
                        Text(text = stringResource(id = R.string.network_alerts_mark_known_action))
                    }
                }
                TextButton(onClick = onForget) {
                    Text(text = stringResource(id = R.string.network_alerts_forget_action))
                }
            }
        }
    }
}

@Composable
private fun EmptyAlerts(
    text: String,
    hint: String,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = text, style = MaterialTheme.typography.titleSmall)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
