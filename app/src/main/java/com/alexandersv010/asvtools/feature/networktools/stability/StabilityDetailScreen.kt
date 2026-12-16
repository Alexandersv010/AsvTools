package com.alexandersv010.asvtools.feature.networktools.stability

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.export.CsvExportEffects
import com.alexandersv010.asvtools.core.export.CsvExportUiState
import com.alexandersv010.asvtools.data.local.entity.StabilitySessionEntity
import com.alexandersv010.asvtools.data.local.entity.StabilitySessionWithSamples

/** Detalle de una sesión de estabilidad guardada. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StabilityDetailScreen(
    uiState: StabilityDetailUiState,
    exportState: CsvExportUiState,
    onBack: () -> Unit,
    onDeleted: () -> Unit,
    onExportCsv: () -> Unit,
    onExportHandled: () -> Unit,
    onDeleteSession: () -> Unit,
    onDeleteErrorDismissed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    CsvExportEffects(
        exportState = exportState,
        snackbarHostState = snackbarHostState,
        onHandled = onExportHandled,
    )

    LaunchedEffect(uiState.isDeleted) {
        if (uiState.isDeleted) onDeleted()
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.stability_detail_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onExportCsv,
                        enabled = !exportState.isExporting && uiState.session != null,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FileDownload,
                            contentDescription = stringResource(
                                id = R.string.stability_detail_export,
                            ),
                        )
                    }
                    IconButton(
                        onClick = { showDeleteDialog = true },
                        enabled = uiState.session != null && !uiState.isDeleting,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(
                                id = R.string.stability_detail_delete,
                            ),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when {
                uiState.isLoading -> CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                )

                uiState.isMissing || uiState.session == null -> Text(
                    text = stringResource(id = R.string.stability_detail_missing),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )

                else -> StabilityDetailContent(
                    session = uiState.session,
                    previous = uiState.previous,
                    deleteError = uiState.deleteError,
                    onDeleteErrorDismissed = onDeleteErrorDismissed,
                )
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = {
                Text(text = stringResource(id = R.string.stability_detail_delete_title))
            },
            text = {
                Text(text = stringResource(id = R.string.stability_detail_delete_message))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteSession()
                    },
                ) {
                    Text(text = stringResource(id = R.string.stability_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(text = stringResource(id = R.string.stability_cancel))
                }
            },
        )
    }
}

@Composable
private fun StabilityDetailContent(
    session: StabilitySessionWithSamples,
    previous: StabilitySessionEntity?,
    deleteError: Boolean,
    onDeleteErrorDismissed: () -> Unit,
) {
    val metrics = StabilityMetrics.from(
        samples = session.samples.map { sample ->
            StabilitySample(
                timestamp = sample.timestamp,
                latencyMs = sample.latencyMs,
                method = stabilityMethodOf(sample.method),
            )
        },
    )
    val method = stabilityMethodOf(session.session.method)
    val quality = stabilityQualityOf(session.session.quality)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (deleteError) {
            item(key = "detail-delete-error") {
                Column {
                    StabilityBanner(
                        text = stringResource(id = R.string.stability_detail_delete_error),
                    )
                    TextButton(onClick = onDeleteErrorDismissed) {
                        Text(text = stringResource(id = R.string.stability_cancel))
                    }
                }
            }
        }

        item(key = "detail-session") {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = session.session.host,
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = FontFamily.Monospace,
                        )
                        StabilityQualityBadge(quality = quality)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(8.dp))

                    InfoRow(
                        label = stringResource(id = R.string.stability_detail_started),
                        value = formatStabilityTimestamp(session.session.startedAt),
                    )
                    InfoRow(
                        label = stringResource(id = R.string.stability_detail_ended),
                        value = formatStabilityTimestamp(session.session.endedAt),
                    )
                    InfoRow(
                        label = stringResource(id = R.string.stability_detail_method),
                        value = stringResource(id = method.labelRes()),
                    )
                    InfoRow(
                        label = stringResource(id = R.string.stability_interval_title),
                        value = stringResource(
                            id = R.string.stability_detail_interval,
                            formatStabilityIntervalSeconds(session.session.intervalMs),
                        ),
                    )
                    InfoRow(
                        label = stringResource(id = R.string.stability_metric_samples),
                        value = stringResource(
                            id = R.string.stability_detail_samples_count,
                            session.session.sampleCount,
                            session.session.lostCount,
                        ),
                    )
                }
            }
        }

        item(key = "detail-chart") {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(id = R.string.stability_live_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    StabilityChart(
                        samples = session.samples.map { sample ->
                            StabilitySample(
                                timestamp = sample.timestamp,
                                latencyMs = sample.latencyMs,
                                method = stabilityMethodOf(sample.method),
                            )
                        },
                        height = 200.dp,
                    )
                }
            }
        }

        item(key = "detail-stats") {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(id = R.string.stability_quality_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        StabilityMetric(
                            label = stringResource(id = R.string.stability_metric_average),
                            value = formatStabilityAverageMs(metrics.averageMs),
                            modifier = Modifier.weight(1f),
                        )
                        StabilityMetric(
                            label = stringResource(id = R.string.stability_metric_min),
                            value = formatStabilityMs(metrics.minMs),
                            modifier = Modifier.weight(1f),
                        )
                        StabilityMetric(
                            label = stringResource(id = R.string.stability_metric_max),
                            value = formatStabilityMs(metrics.maxMs),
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
                            value = formatStabilityJitterMs(metrics.jitterMs),
                            modifier = Modifier.weight(1f),
                        )
                        StabilityMetric(
                            label = stringResource(id = R.string.stability_metric_loss),
                            value = formatStabilityLossPercent(metrics.lossPercent),
                            modifier = Modifier.weight(1f),
                        )
                        StabilityMetric(
                            label = stringResource(id = R.string.stability_metric_samples),
                            value = metrics.sampleCount.toString(),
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

        item(key = "detail-compare") {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(id = R.string.stability_detail_compare_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    if (previous == null) {
                        Text(
                            text = stringResource(id = R.string.stability_detail_no_compare),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            text = stringResource(
                                id = R.string.stability_detail_compare_average,
                                formatStabilityAverageMs(previous.averageMs),
                                formatStabilityAverageDelta(
                                    previous.averageMs,
                                    session.session.averageMs,
                                ),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = stringResource(
                                id = R.string.stability_detail_compare_loss,
                                formatStabilityLossPercent(previous.lossPercent),
                                formatStabilityLossDelta(
                                    previous.lossPercent,
                                    session.session.lossPercent,
                                ),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = formatStabilityTimestamp(previous.startedAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
        )
    }
}
