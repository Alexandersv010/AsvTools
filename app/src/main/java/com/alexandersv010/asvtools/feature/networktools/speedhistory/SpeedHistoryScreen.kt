package com.alexandersv010.asvtools.feature.networktools.speedhistory

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import com.alexandersv010.asvtools.data.local.entity.SpeedTestRecordEntity
import com.alexandersv010.asvtools.feature.speedtest.formatMbps
import com.alexandersv010.asvtools.feature.speedtest.formatTestTimestamp
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Historial de los tests de velocidad.
 *
 * Agrupa por días, enseña la media de la semana y del mes, una gráfica de
 * bajada y subida, el filtro por red y la comparación con el mejor y el peor
 * resultado. Cada fila se puede borrar; la papelera de la barra borra todo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeedHistoryScreen(
    uiState: SpeedHistoryUiState,
    exportState: CsvExportUiState,
    onBack: () -> Unit,
    onNetworkSelected: (String?) -> Unit,
    onDeleteTest: (Long) -> Unit,
    onDeleteAll: () -> Unit,
    onExportCsv: () -> Unit,
    onExportHandled: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showDeleteAll by rememberSaveable { mutableStateOf(false) }

    CsvExportEffects(
        exportState = exportState,
        snackbarHostState = snackbarHostState,
        onHandled = onExportHandled,
    )

    if (showDeleteAll) {
        AlertDialog(
            onDismissRequest = { showDeleteAll = false },
            title = { Text(text = stringResource(id = R.string.speed_history_delete_all_title)) },
            text = {
                Text(
                    text = stringResource(
                        id = R.string.speed_history_delete_all_body,
                        uiState.allTests.size,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteAll = false
                        onDeleteAll()
                    },
                ) {
                    Text(text = stringResource(id = R.string.speed_history_delete_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAll = false }) {
                    Text(text = stringResource(id = R.string.speed_history_cancel))
                }
            },
        )
    }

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
                        enabled = !exportState.isExporting && uiState.hasAnyTest,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FileDownload,
                            contentDescription = stringResource(id = R.string.export_csv_action),
                        )
                    }
                    IconButton(
                        onClick = { showDeleteAll = true },
                        enabled = uiState.hasAnyTest,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteSweep,
                            contentDescription = stringResource(
                                id = R.string.speed_history_delete_all,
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

                uiState.isError -> HistoryEmptyState(
                    text = stringResource(id = R.string.speed_history_error),
                )

                uiState.isEmpty -> HistoryEmptyState(
                    text = stringResource(id = R.string.speed_history_empty),
                    hint = stringResource(id = R.string.speed_history_empty_hint),
                )

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = "averages") {
                        AveragesCard(week = uiState.week, month = uiState.month)
                    }

                    item(key = "networks") {
                        NetworkFilterRow(
                            networks = uiState.networks,
                            selected = uiState.selectedNetwork,
                            onSelected = onNetworkSelected,
                        )
                    }

                    if (uiState.chart.isNotEmpty()) {
                        item(key = "chart") {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = stringResource(
                                            id = R.string.speed_history_chart_title,
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    SpeedHistoryChart(points = uiState.chart)
                                }
                            }
                        }
                    }

                    uiState.comparison?.let { comparison ->
                        item(key = "comparison") {
                            ComparisonCard(comparison = comparison)
                        }
                    }

                    uiState.days.forEach { day ->
                        item(key = "day-${day.date}") {
                            DayHeader(date = day.date, count = day.tests.size)
                        }
                        items(
                            items = day.tests,
                            key = { test -> "test-${test.id}" },
                        ) { test ->
                            TestRow(test = test, onDelete = { onDeleteTest(test.id) })
                        }
                    }

                    item(key = "note") {
                        Text(
                            text = stringResource(id = R.string.speed_history_note),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AveragesCard(week: SpeedAverages, month: SpeedAverages) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.speed_history_averages_title),
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(modifier = Modifier.height(8.dp))
            AverageLine(
                label = stringResource(id = R.string.speed_history_week_title),
                averages = week,
            )
            Spacer(modifier = Modifier.height(4.dp))
            AverageLine(
                label = stringResource(id = R.string.speed_history_month_title),
                averages = month,
            )
        }
    }
}

@Composable
private fun AverageLine(label: String, averages: SpeedAverages) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        if (averages.hasData) {
            Text(
                text = stringResource(
                    id = R.string.speed_history_average_line,
                    formatMbps(averages.downloadMbps ?: 0.0),
                    formatMbps(averages.uploadMbps ?: 0.0),
                    (averages.pingMs ?: 0.0).toInt().toString(),
                ),
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = FontFamily.Monospace,
            )
        } else {
            Text(
                text = stringResource(id = R.string.speed_history_no_data),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun NetworkFilterRow(
    networks: List<String>,
    selected: String?,
    onSelected: (String?) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterChip(
            selected = selected == null,
            onClick = { onSelected(null) },
            label = { Text(text = stringResource(id = R.string.speed_history_filter_all)) },
        )
        networks.forEach { network ->
            FilterChip(
                selected = selected == network,
                onClick = { onSelected(network) },
                label = { Text(text = SpeedHistoryMath.networkLabel(network)) },
            )
        }
    }
}

@Composable
private fun ComparisonCard(comparison: SpeedComparison) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.speed_history_comparison_title),
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(
                    id = R.string.speed_history_comparison_best,
                    formatMbps(comparison.best.downloadMbps),
                    formatTestTimestamp(comparison.best.timestamp),
                ),
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = stringResource(
                    id = R.string.speed_history_comparison_worst,
                    formatMbps(comparison.worst.downloadMbps),
                    formatTestTimestamp(comparison.worst.timestamp),
                ),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun DayHeader(date: LocalDate, count: Int) {
    val label = remember(date) {
        date.format(DateTimeFormatter.ofPattern("EEEE d MMM yyyy", Locale.getDefault()))
    }
    Text(
        text = stringResource(id = R.string.speed_history_day_header, label, count),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp),
    )
}

@Composable
private fun TestRow(test: SpeedTestRecordEntity, onDelete: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = formatTestTimestamp(test.timestamp),
                    style = MaterialTheme.typography.titleSmall,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = SpeedHistoryMath.networkLabel(test.network) +
                        if (test.isMobile) {
                            " · " + stringResource(id = R.string.speed_history_mobile)
                        } else {
                            ""
                        },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = buildString {
                        append("↓ ").append(formatMbps(test.downloadMbps)).append(" Mbps")
                        if (test.uploadMbps > 0.0) {
                            append("  ↑ ").append(formatMbps(test.uploadMbps)).append(" Mbps")
                        }
                        append("  ").append(test.pingMs).append(" ms")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = FontFamily.Monospace,
                )
                if (test.serverName.isNotBlank()) {
                    Text(
                        text = test.serverName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = stringResource(id = R.string.speed_history_delete_one),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun HistoryEmptyState(text: String, hint: String? = null) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = text, style = MaterialTheme.typography.titleMedium)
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
