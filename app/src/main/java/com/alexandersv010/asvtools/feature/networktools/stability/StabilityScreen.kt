package com.alexandersv010.asvtools.feature.networktools.stability

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.FreeValueField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.alexandersv010.asvtools.R

/**
 * Monitor de estabilidad.
 *
 * El host por defecto es el gateway de la red actual; también se puede elegir un
 * dispositivo del último escaneo o escribir uno a mano. Con permiso de
 * notificaciones se mide en un servicio en primer plano; sin él, solo con la
 * app abierta y avisando claramente.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StabilityScreen(
    uiState: StabilityUiState,
    onBack: () -> Unit,
    onHostChanged: (String) -> Unit,
    onUseGateway: () -> Unit,
    onUseLastScan: () -> Unit,
    onIntervalSelected: (Long) -> Unit,
    onStartService: () -> Unit,
    onStartLocal: () -> Unit,
    onStop: () -> Unit,
    onOpenHistory: () -> Unit,
    onAppMovedToBackground: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var showPermissionDialog by rememberSaveable { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) onStartService() else onStartLocal()
    }

    val notificationsGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED

    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        onAppMovedToBackground()
    }

    val startDescription = stringResource(
        id = if (uiState.isRunning) {
            R.string.stability_stop_a11y
        } else {
            R.string.stability_start_a11y
        },
    )

    val startAction = {
        if (uiState.isRunning) {
            onStop()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !notificationsGranted
        ) {
            showPermissionDialog = true
        } else {
            onStartService()
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.stability_title)) },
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
                            contentDescription = stringResource(
                                id = R.string.stability_history_action,
                            ),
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
            item(key = "stability-target") {
                StabilityTargetCard(
                    uiState = uiState,
                    onHostChanged = onHostChanged,
                    onUseGateway = onUseGateway,
                    onUseLastScan = onUseLastScan,
                    onIntervalSelected = onIntervalSelected,
                    onStartClick = startAction,
                    startDescription = startDescription,
                )
            }

            if (!uiState.localNetworkAvailable && !uiState.isCheckingNetwork) {
                item(key = "stability-no-network") {
                    StabilityBanner(
                        text = stringResource(id = R.string.stability_no_local_network),
                    )
                }
            }

            if (uiState.serviceStartFailed) {
                item(key = "stability-service-error") {
                    StabilityBanner(
                        text = stringResource(id = R.string.stability_service_failed),
                    )
                }
            }

            if (uiState.isRunning && uiState.live.mode == StabilityRunMode.LOCAL) {
                item(key = "stability-local-mode") {
                    StabilityBanner(
                        text = stringResource(id = R.string.stability_local_mode_notice),
                    )
                }
            }

            if (uiState.live.saveError) {
                item(key = "stability-save-error") {
                    StabilityBanner(
                        text = stringResource(id = R.string.stability_save_error),
                    )
                }
            }

            item(key = "stability-live") {
                StabilityLiveCard(uiState = uiState)
            }

            if (uiState.live.phase == StabilityPhase.STOPPED &&
                uiState.live.sessionId != null
            ) {
                item(key = "stability-saved") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(id = R.string.stability_saved),
                            modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }

    if (showPermissionDialog) {
        AlertDialog(
            onDismissRequest = { showPermissionDialog = false },
            title = {
                Text(
                    text = stringResource(
                        id = R.string.stability_notification_permission_title,
                    ),
                )
            },
            text = {
                Text(
                    text = stringResource(
                        id = R.string.stability_notification_permission_message,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPermissionDialog = false
                        notificationPermissionLauncher.launch(
                            Manifest.permission.POST_NOTIFICATIONS,
                        )
                    },
                ) {
                    Text(
                        text = stringResource(
                            id = R.string.stability_notification_permission_allow,
                        ),
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showPermissionDialog = false
                        onStartLocal()
                    },
                ) {
                    Text(
                        text = stringResource(
                            id = R.string.stability_notification_permission_local,
                        ),
                    )
                }
            },
        )
    }
}

@Composable
private fun StabilityTargetCard(
    uiState: StabilityUiState,
    onHostChanged: (String) -> Unit,
    onUseGateway: () -> Unit,
    onUseLastScan: () -> Unit,
    onIntervalSelected: (Long) -> Unit,
    onStartClick: () -> Unit,
    startDescription: String,
) {
    var customIntervalText by rememberSaveable(uiState.intervalMs) {
        mutableStateOf((uiState.intervalMs / 1_000L).toString())
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            OutlinedTextField(
                value = uiState.host,
                onValueChange = onHostChanged,
                modifier = Modifier.fillMaxWidth(),
                enabled = !uiState.isRunning,
                singleLine = true,
                label = { Text(text = stringResource(id = R.string.stability_host_label)) },
                supportingText = {
                    Text(text = stringResource(id = R.string.stability_host_hint))
                },
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(
                    onClick = onUseGateway,
                    enabled = !uiState.isRunning && uiState.gatewayIp != null,
                ) {
                    Text(text = stringResource(id = R.string.stability_use_gateway))
                }
                TextButton(
                    onClick = onUseLastScan,
                    enabled = !uiState.isRunning && uiState.lastScanHost != null,
                ) {
                    Text(text = stringResource(id = R.string.stability_use_last_scan))
                }
            }

            if (uiState.isCheckingNetwork) {
                Text(
                    text = stringResource(id = R.string.stability_checking_network),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else if (uiState.gatewayIp != null) {
                Text(
                    text = stringResource(
                        id = R.string.stability_gateway_value,
                        uiState.gatewayIp,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = stringResource(id = R.string.stability_interval_title),
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(modifier = Modifier.height(4.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(
                    items = INTERVAL_OPTIONS,
                    key = { interval -> interval },
                ) { interval ->
                    FilterChip(
                        selected = uiState.intervalMs == interval,
                        onClick = {
                            customIntervalText = (interval / 1_000L).toString()
                            onIntervalSelected(interval)
                        },
                        enabled = !uiState.isRunning,
                        label = {
                            Text(
                                text = stringResource(
                                    id = when (interval) {
                                        2_000L -> R.string.stability_interval_2s
                                        5_000L -> R.string.stability_interval_5s
                                        else -> R.string.stability_interval_1s
                                    },
                                ),
                            )
                        },
                    )
                }
            }

            FreeValueField(
                value = customIntervalText,
                onValueChange = { text ->
                    customIntervalText = text
                    StabilityRules.parseIntervalSeconds(text)?.let { seconds ->
                        onIntervalSelected(StabilityRules.intervalMsFor(seconds))
                    }
                },
                label = stringResource(id = R.string.free_stability_interval_label),
                errorText = if (
                    customIntervalText.isNotBlank() &&
                    StabilityRules.parseIntervalSeconds(customIntervalText) == null
                ) {
                    stringResource(
                        id = R.string.free_value_integer_range,
                        StabilityRules.MIN_INTERVAL_SECONDS,
                        StabilityRules.MAX_INTERVAL_SECONDS,
                    )
                } else {
                    null
                },
                enabled = !uiState.isRunning,
                modifier = Modifier.padding(top = 8.dp),
            )

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onStartClick,
                enabled = if (uiState.isRunning) true else uiState.canStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics {
                        contentDescription = startDescription
                    },
            ) {
                Text(
                    text = stringResource(
                        id = if (uiState.isRunning) {
                            R.string.stability_stop
                        } else {
                            R.string.stability_start
                        },
                    ),
                )
            }
        }
    }
}

@Composable
private fun StabilityLiveCard(uiState: StabilityUiState) {
    val live = uiState.live

    if (live.phase == StabilityPhase.IDLE && live.samples.isEmpty()) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(id = R.string.stability_idle_hint),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = stringResource(id = R.string.stability_quality_thresholds),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        return
    }

    val method = if (live.phase == StabilityPhase.MONITORING) {
        live.currentMethod ?: StabilityProbeMethod.NONE
    } else {
        live.sessionMethod ?: StabilityProbeMethod.NONE
    }
    val latencyText = if (live.phase == StabilityPhase.MONITORING) {
        formatStabilityMs(live.currentLatencyMs)
    } else {
        formatStabilityAverageMs(live.metrics.averageMs)
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(
                        id = if (live.phase == StabilityPhase.MONITORING) {
                            R.string.stability_live_title
                        } else {
                            R.string.stability_stopped_title
                        },
                    ),
                    style = MaterialTheme.typography.titleMedium,
                )
                StabilityQualityBadge(quality = live.metrics.quality)
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(
                    id = if (live.phase == StabilityPhase.MONITORING) {
                        R.string.stability_current_latency
                    } else {
                        R.string.stability_metric_average
                    },
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = latencyText,
                style = MaterialTheme.typography.displaySmall,
                fontFamily = FontFamily.Monospace,
            )
            Text(
                text = stringResource(id = R.string.stability_method_label, stringResource(id = method.labelRes())),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (method == StabilityProbeMethod.ICMP || method == StabilityProbeMethod.MIXED) {
                Text(
                    text = stringResource(id = R.string.stability_method_icmp_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            StabilityChart(samples = live.samples.takeLast(60))
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StabilityMetric(
                    label = stringResource(id = R.string.stability_metric_average),
                    value = formatStabilityAverageMs(live.metrics.averageMs),
                    modifier = Modifier.weight(1f),
                )
                StabilityMetric(
                    label = stringResource(id = R.string.stability_metric_min),
                    value = formatStabilityMs(live.metrics.minMs),
                    modifier = Modifier.weight(1f),
                )
                StabilityMetric(
                    label = stringResource(id = R.string.stability_metric_max),
                    value = formatStabilityMs(live.metrics.maxMs),
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StabilityMetric(
                    label = stringResource(id = R.string.stability_metric_jitter),
                    value = formatStabilityJitterMs(live.metrics.jitterMs),
                    modifier = Modifier.weight(1f),
                )
                StabilityMetric(
                    label = stringResource(id = R.string.stability_metric_loss),
                    value = formatStabilityLossPercent(live.metrics.lossPercent),
                    modifier = Modifier.weight(1f),
                )
                StabilityMetric(
                    label = stringResource(id = R.string.stability_metric_samples),
                    value = live.metrics.sampleCount.toString(),
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(id = R.string.stability_quality_thresholds),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private val INTERVAL_OPTIONS = listOf(1_000L, 2_000L, 5_000L)
