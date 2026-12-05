package com.alexandersv010.asvtools.feature.speedtest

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.export.CsvExportEffects
import com.alexandersv010.asvtools.core.export.CsvExportUiState
import com.alexandersv010.asvtools.data.local.entity.SpeedTestResultEntity
import kotlin.math.abs

/**
 * Historial de velocidad: cada test con fecha y cifras, la comparación con el
 * anterior y un botón para exportar todo a CSV y compartirlo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeedTestHistoryScreen(
    uiState: SpeedTestHistoryUiState,
    exportState: CsvExportUiState,
    onBack: () -> Unit,
    onExportCsv: () -> Unit,
    onExportHandled: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    CsvExportEffects(
        exportState = exportState,
        snackbarHostState = snackbarHostState,
        onHandled = onExportHandled,
    )

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.speed_history_title)) },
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
                        enabled = !exportState.isExporting && uiState.results.isNotEmpty(),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FileDownload,
                            contentDescription = stringResource(
                                id = R.string.export_csv_action,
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

                uiState.isError -> SpeedHistoryEmptyState(
                    text = stringResource(id = R.string.speed_history_error),
                    hint = null,
                )

                uiState.results.isEmpty() -> SpeedHistoryEmptyState(
                    text = stringResource(id = R.string.speed_history_empty),
                    hint = stringResource(id = R.string.speed_history_empty_hint),
                )

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(
                        items = uiState.results,
                        key = { _, result -> result.id },
                    ) { index, result ->
                        SpeedTestHistoryRow(
                            result = result,
                            // La lista llega del más reciente al más antiguo:
                            // el siguiente elemento es el test anterior.
                            previous = uiState.results.getOrNull(index + 1),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeedTestHistoryRow(
    result: SpeedTestResultEntity,
    previous: SpeedTestResultEntity?,
) {
    val downloadDelta = percentChange(result.downloadMbps, previous?.downloadMbps)
    val uploadDelta = percentChange(result.uploadMbps, previous?.uploadMbps)

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = formatTestTimestamp(result.timestamp),
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(
                        id = R.string.speed_history_download_line,
                        formatMbps(result.downloadMbps),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = FontFamily.Monospace,
                )
                Text(
                    text = if (result.uploadMbps > 0.0) {
                        stringResource(
                            id = R.string.speed_history_upload_line,
                            formatMbps(result.uploadMbps),
                        )
                    } else {
                        stringResource(id = R.string.speed_history_only_download)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = FontFamily.Monospace,
                )
                Text(
                    text = stringResource(
                        id = R.string.speed_history_ping_line,
                        result.pingMs,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = FontFamily.Monospace,
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(
                    id = R.string.speed_history_server_line,
                    result.serverName.ifBlank { result.serverUrl },
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (result.serverHost.isNotBlank()) {
                Text(
                    text = result.serverHost,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (downloadDelta != null || uploadDelta != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (downloadDelta != null) {
                        DeltaLabel(
                            percent = downloadDelta,
                            directionRes = R.string.speed_history_delta_download,
                        )
                    }
                    if (uploadDelta != null) {
                        DeltaLabel(
                            percent = uploadDelta,
                            directionRes = R.string.speed_history_delta_upload,
                        )
                    }
                }
            }
        }
    }
}

/** Cambio porcentual frente al test anterior, o null si no se puede calcular. */
private fun percentChange(current: Double, previous: Double?): Double? {
    if (previous == null || previous <= 0.0) return null
    val change = ((current - previous) / previous) * 100.0
    // Los cambios por debajo de 0,1 % son ruido: no se muestran.
    return change.takeIf { value -> abs(value) >= 0.1 }
}

@Composable
private fun DeltaLabel(percent: Double, directionRes: Int) {
    val improved = percent >= 0.0
    Text(
        text = stringResource(
            id = if (improved) {
                R.string.speed_history_delta_up
            } else {
                R.string.speed_history_delta_down
            },
            formatMbps(abs(percent)),
            stringResource(id = directionRes),
        ),
        style = MaterialTheme.typography.labelSmall,
        color = if (improved) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.error
        },
    )
}

@Composable
private fun SpeedHistoryEmptyState(text: String, hint: String?) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
            )
            if (hint != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
