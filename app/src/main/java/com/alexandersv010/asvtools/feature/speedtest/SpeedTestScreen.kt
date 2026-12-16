package com.alexandersv010.asvtools.feature.speedtest

import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import com.alexandersv010.asvtools.core.ui.components.Button
import androidx.compose.material3.ButtonDefaults
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.ui.findActivity

/**
 * Pantalla del test de velocidad: velocímetro, fases, progreso, resultado y
 * acceso al historial. El estado vive en el ViewModel, así que la medición
 * sobrevive a la rotación; si la app pasa a segundo plano se cancela y se avisa.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeedTestScreen(
    uiState: SpeedTestUiState,
    serverSelection: SpeedTestServerSelectionUiState,
    targets: SpeedTestTargets,
    onSaveTargets: (SpeedTestTargets) -> Unit,
    onBack: () -> Unit,
    onStartTest: () -> Unit,
    onCancelTest: () -> Unit,
    onOpenHistory: () -> Unit,
    onServerSelected: (String) -> Unit,
    onRefreshServerPings: () -> Unit,
    onRefreshNearbyServers: () -> Unit,
    onChangeServer: () -> Unit,
    onAppMovedToBackground: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showSettings by remember { mutableStateOf(false) }

    LifecycleEventEffect(event = Lifecycle.Event.ON_STOP) {
        val activity = context.findActivity()
        if (activity?.isChangingConfigurations != true) {
            onAppMovedToBackground()
        }
    }

    val animatedMbps by animateFloatAsState(
        targetValue = uiState.instantMbps.toFloat(),
        animationSpec = tween(durationMillis = 300),
        label = "speedGauge",
    )

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.tool_speed_test_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showSettings = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(id = R.string.speed_test_settings_title),
                        )
                    }
                    IconButton(onClick = onOpenHistory) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = stringResource(id = R.string.speed_test_history_action),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SpeedTestServerSelector(
                selection = serverSelection,
                enabled = !uiState.isRunning,
                onServerSelected = onServerSelected,
                onRefreshPings = onRefreshServerPings,
            )

            serverSelection.effectiveServer?.let { active ->
                Spacer(modifier = Modifier.height(4.dp))
                val activeName = if (serverSelection.selectedServerId == SpeedTestServerCatalog.NEARBY_ID) {
                    stringResource(id = R.string.speed_test_server_nearby)
                } else {
                    active.name
                }
                Text(
                    text = stringResource(
                        id = R.string.speed_test_active_server,
                        activeName,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            if (uiState.usedCloudflareFallback) {
                Spacer(modifier = Modifier.height(8.dp))
                SpeedNoticeBanner(text = stringResource(id = R.string.speed_test_nearby_fallback))
            }

            if (uiState.phase == SpeedTestPhase.SELECTING) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(id = R.string.speed_test_selecting_nearby),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            SpeedGauge(
                mbps = animatedMbps.toDouble(),
                phaseLabel = stringResource(id = uiState.phase.labelRes()),
            )

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(id = R.string.speed_test_latency_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(16.dp))
            PhaseIndicator(uiState = uiState)

            if (uiState.isRunning) {
                Spacer(modifier = Modifier.height(12.dp))
                if (uiState.phase == SpeedTestPhase.SELECTING) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                } else {
                    LinearProgressIndicator(
                        progress = { uiState.phaseProgress },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            val error = uiState.error
            if (uiState.phase == SpeedTestPhase.FAILED && error != null) {
                Spacer(modifier = Modifier.height(12.dp))
                SpeedNoticeBanner(text = stringResource(id = error.messageRes()))
                if (error == SpeedTestError.TIMEOUT || error == SpeedTestError.SERVER_UNREACHABLE) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { showSettings = true }) {
                            Text(text = stringResource(id = R.string.speed_test_error_settings_action))
                        }
                        TextButton(onClick = onChangeServer) {
                            Text(text = stringResource(id = R.string.speed_test_server_change_action))
                        }
                    }
                }
            }

            if (uiState.phase == SpeedTestPhase.CANCELLED) {
                Spacer(modifier = Modifier.height(12.dp))
                SpeedNoticeBanner(
                    text = stringResource(
                        id = if (uiState.cancelledByBackground) {
                            R.string.speed_test_cancelled_background
                        } else {
                            R.string.speed_test_cancelled
                        },
                    ),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            val actionLabel = stringResource(
                id = when {
                    uiState.isRunning -> R.string.speed_test_cancel_action
                    uiState.phase == SpeedTestPhase.FINISHED -> R.string.speed_test_repeat_action
                    else -> R.string.speed_test_start_action
                },
            )

            Button(
                onClick = if (uiState.isRunning) onCancelTest else onStartTest,
                enabled = uiState.isRunning || serverSelection.effectiveServer != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = if (uiState.isRunning) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    )
                } else {
                    ButtonDefaults.buttonColors()
                },
            ) {
                Icon(
                    imageVector = if (uiState.isRunning) {
                        Icons.Outlined.Close
                    } else {
                        Icons.Outlined.PlayArrow
                    },
                    contentDescription = actionLabel,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = actionLabel)
            }

            if (uiState.phase == SpeedTestPhase.IDLE) {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(id = R.string.speed_test_ready_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(id = R.string.speed_test_data_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (uiState.hasResult) {
                Spacer(modifier = Modifier.height(16.dp))
                SpeedResultCard(uiState = uiState)
            }
        }
    }

    if (showSettings) {
        SpeedTestSettingsSheet(
            targets = targets,
            servers = serverSelection.servers,
            selectedServerId = serverSelection.selectedServerId,
            nearbyServers = serverSelection.nearbyServers,
            isRefreshingNearby = serverSelection.isRefreshingNearby,
            nearbyRefreshResult = serverSelection.nearbyRefreshResult,
            nearbyUpdatedAt = serverSelection.nearbyUpdatedAt,
            onSelectServer = onServerSelected,
            onRefreshNearbyServers = onRefreshNearbyServers,
            onSave = onSaveTargets,
            onDismiss = { showSettings = false },
        )
    }
}

/**
 * Desplegable de servidores al estilo Speedtest: «Automático» o uno fijado,
 * con nombre, región y ping ordenados de menor a mayor. Mientras llegan los
 * pings se muestra el estado de carga; un servidor caído no rompe la lista.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SpeedTestServerSelector(
    selection: SpeedTestServerSelectionUiState,
    enabled: Boolean,
    onServerSelected: (String) -> Unit,
    onRefreshPings: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    val selectedItem = selection.servers.firstOrNull { item ->
        item.server.id == selection.selectedServerId
    }
    val isAuto = selection.selectedServerId == SpeedTestServerCatalog.AUTO_ID
    val isNearby = selection.selectedServerId == SpeedTestServerCatalog.NEARBY_ID
    val autoLabel = stringResource(id = R.string.speed_test_server_auto)
    val nearbyLabel = stringResource(id = R.string.speed_test_server_nearby)
    val displayName = when {
        isAuto -> autoLabel
        isNearby -> nearbyLabel
        else -> selectedItem?.server?.name ?: autoLabel
    }
    val displayPing = when {
        isAuto -> selection.bestServer?.let { best ->
            selection.servers.firstOrNull { item -> item.server.id == best.id }?.pingMs
        }
        isNearby -> null
        else -> selectedItem?.pingMs
    }
    val pingText = when {
        isNearby -> stringResource(id = R.string.speed_test_nearby_ping_hint)
        displayPing != null -> stringResource(id = R.string.speed_test_server_ping_value, displayPing)
        selection.isPinging -> stringResource(id = R.string.speed_test_server_ping_loading)
        else -> stringResource(id = R.string.speed_test_server_ping_unknown)
    }
    val selectorDescription = stringResource(id = R.string.speed_test_server_selector_a11y)

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { newExpanded ->
            if (enabled) expanded = newExpanded
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        OutlinedTextField(
            value = displayName,
            onValueChange = {},
            readOnly = true,
            enabled = enabled,
            singleLine = true,
            label = { Text(text = stringResource(id = R.string.speed_test_server_label_short)) },
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            supportingText = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = when {
                            isAuto -> stringResource(id = R.string.speed_test_server_auto_hint)
                            isNearby -> stringResource(id = R.string.speed_test_server_nearby_hint)
                            else -> selectedItem?.server?.region.orEmpty()
                        },
                    )
                    Text(text = pingText)
                }
            },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable, enabled = enabled)
                .fillMaxWidth()
                .semantics { contentDescription = selectorDescription },
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(id = R.string.speed_test_server_list_header),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                if (selection.isPinging) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                    )
                }
                IconButton(
                    onClick = onRefreshPings,
                    enabled = !selection.isPinging,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = stringResource(
                            id = R.string.speed_test_server_refresh_a11y,
                        ),
                    )
                }
            }

            DropdownMenuItem(
                text = {
                    Column {
                        Text(text = stringResource(id = R.string.speed_test_server_auto))
                        Text(
                            text = stringResource(id = R.string.speed_test_server_auto_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                onClick = {
                    onServerSelected(SpeedTestServerCatalog.AUTO_ID)
                    expanded = false
                },
                trailingIcon = if (isAuto) {
                    {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                        )
                    }
                } else {
                    null
                },
            )

            if (selection.nearbyServers.isNotEmpty()) {
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(text = nearbyLabel)
                            Text(
                                text = stringResource(id = R.string.speed_test_server_nearby_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    },
                    onClick = {
                        onServerSelected(SpeedTestServerCatalog.NEARBY_ID)
                        expanded = false
                    },
                    trailingIcon = if (isNearby) {
                        {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                            )
                        }
                    } else {
                        null
                    },
                )
            }

            if (selection.servers.isEmpty()) {
                DropdownMenuItem(
                    text = {
                        Text(text = stringResource(id = R.string.speed_test_server_ping_loading))
                    },
                    onClick = {},
                    enabled = false,
                )
            }

            selection.servers.forEach { item ->
                val selected = item.server.id == selection.selectedServerId
                DropdownMenuItem(
                    text = {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = item.server.name)
                                Text(
                                    text = item.server.region,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = item.pingMs?.let { ping ->
                                    stringResource(
                                        id = R.string.speed_test_server_ping_value,
                                        ping,
                                    )
                                } ?: if (selection.isPinging) {
                                    stringResource(id = R.string.speed_test_server_ping_loading)
                                } else {
                                    stringResource(id = R.string.speed_test_server_ping_unknown)
                                },
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    },
                    onClick = {
                        onServerSelected(item.server.id)
                        expanded = false
                    },
                    trailingIcon = if (selected) {
                        {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                            )
                        }
                    } else {
                        null
                    },
                )
            }
        }
    }

    val effective = selection.effectiveServer
    if (effective != null && !effective.supportsUpload) {
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(id = R.string.speed_test_server_only_download),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )
    }

    if (selection.isPinging) {
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun PhaseIndicator(uiState: SpeedTestUiState) {
    if (uiState.phase == SpeedTestPhase.IDLE ||
        uiState.phase == SpeedTestPhase.FAILED ||
        uiState.phase == SpeedTestPhase.SELECTING
    ) {
        return
    }

    val steps = listOf(
        R.string.speed_test_phase_latency to SpeedTestPhase.LATENCY,
        R.string.speed_test_phase_download to SpeedTestPhase.DOWNLOAD,
        R.string.speed_test_phase_upload to SpeedTestPhase.UPLOAD,
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        steps.forEachIndexed { index, (labelRes, stepPhase) ->
            val active = uiState.phase == stepPhase
            Text(
                text = stringResource(id = labelRes),
                style = MaterialTheme.typography.labelLarge,
                color = if (active) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
            )
            if (index < steps.lastIndex) {
                Text(
                    text = stringResource(id = R.string.speed_test_phase_arrow),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SpeedResultCard(uiState: SpeedTestUiState) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.speed_test_result_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))

            SpeedResultRow(
                label = stringResource(id = R.string.speed_test_ping),
                value = uiState.pingMs?.let { ping ->
                    stringResource(id = R.string.speed_test_ping_value, ping)
                } ?: stringResource(id = R.string.device_unknown_short),
            )
            SpeedResultRow(
                label = stringResource(id = R.string.speed_test_jitter),
                value = uiState.jitterMs?.let { jitter ->
                    stringResource(id = R.string.speed_test_ping_value, jitter)
                } ?: stringResource(id = R.string.device_unknown_short),
            )
            SpeedResultRow(
                label = stringResource(id = R.string.speed_test_download),
                value = uiState.downloadMbps?.let { download ->
                    stringResource(
                        id = R.string.speed_test_transfer_value,
                        formatMbps(download),
                        formatMbps(uiState.downloadPeakMbps ?: 0.0),
                    )
                } ?: stringResource(id = R.string.device_unknown_short),
            )
            SpeedResultRow(
                label = stringResource(id = R.string.speed_test_upload),
                value = if (uiState.uploadSkipped) {
                    stringResource(id = R.string.speed_test_upload_unavailable)
                } else {
                    uiState.uploadMbps?.let { upload ->
                        stringResource(
                            id = R.string.speed_test_transfer_value,
                            formatMbps(upload),
                            formatMbps(uiState.uploadPeakMbps ?: 0.0),
                        )
                    } ?: stringResource(id = R.string.device_unknown_short)
                },
            )
            SpeedResultRow(
                label = stringResource(id = R.string.speed_test_server_label_short),
                value = uiState.serverName
                    ?: stringResource(id = R.string.device_unknown_short),
            )
            SpeedResultRow(
                label = stringResource(id = R.string.speed_test_server_host_label),
                value = uiState.serverHost
                    ?: stringResource(id = R.string.device_unknown_short),
            )
            SpeedResultRow(
                label = stringResource(id = R.string.speed_test_date),
                value = uiState.completedAt?.let { millis -> formatTestTimestamp(millis) }
                    ?: stringResource(id = R.string.device_unknown_short),
            )
        }
    }
}

@Composable
private fun SpeedResultRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
        )
    }
}

@Composable
private fun SpeedNoticeBanner(text: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = text,
            modifier = Modifier.padding(12.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@StringRes
private fun SpeedTestPhase.labelRes(): Int = when (this) {
    SpeedTestPhase.IDLE -> R.string.speed_test_phase_ready
    SpeedTestPhase.SELECTING -> R.string.speed_test_phase_selecting
    SpeedTestPhase.LATENCY -> R.string.speed_test_phase_latency
    SpeedTestPhase.DOWNLOAD -> R.string.speed_test_phase_download
    SpeedTestPhase.UPLOAD -> R.string.speed_test_phase_upload
    SpeedTestPhase.FINISHED -> R.string.speed_test_phase_finished
    SpeedTestPhase.CANCELLED -> R.string.speed_test_phase_cancelled
    SpeedTestPhase.FAILED -> R.string.speed_test_phase_failed
}

@StringRes
private fun SpeedTestError.messageRes(): Int = when (this) {
    SpeedTestError.NO_NETWORK -> R.string.speed_test_error_no_network
    SpeedTestError.TIMEOUT -> R.string.speed_test_error_timeout
    SpeedTestError.SERVER_UNREACHABLE -> R.string.speed_test_error_server_unreachable
    SpeedTestError.UNEXPECTED -> R.string.speed_test_error_unexpected
}
