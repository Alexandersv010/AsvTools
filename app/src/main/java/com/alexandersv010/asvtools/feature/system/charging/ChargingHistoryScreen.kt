package com.alexandersv010.asvtools.feature.system.charging

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.export.CsvExportEffects
import com.alexandersv010.asvtools.core.export.CsvExportUiState
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import com.alexandersv010.asvtools.data.local.entity.ChargingSessionEntity
import com.alexandersv010.asvtools.feature.device.CHART_HEIGHT
import com.alexandersv010.asvtools.feature.device.DeviceInfoRow
import com.alexandersv010.asvtools.feature.device.DeviceSection
import com.alexandersv010.asvtools.feature.device.SingleLineChart
import com.alexandersv010.asvtools.feature.device.chartRange

/**
 * Historial de sesiones de carga.
 *
 * Mientras la pantalla está abierta registra la sesión en curso (nivel,
 * temperatura, enchufe) y la guarda al desenchufar. La lista se filtra por
 * semana, mes o todo, cada sesión se despliega con sus gráficas y se exporta a
 * CSV para compartir.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChargingHistoryScreen(
    uiState: ChargingHistoryUiState,
    exportState: CsvExportUiState,
    onBack: () -> Unit,
    onScreenVisible: () -> Unit,
    onScreenHidden: () -> Unit,
    onFinishActive: () -> Unit,
    onRangeSelected: (ChargingRange) -> Unit,
    onExportCsv: () -> Unit,
    onExportHandled: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var expandedId by rememberSaveable { mutableStateOf(-1L) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { onScreenVisible() }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { onScreenHidden() }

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
                title = { Text(text = stringResource(id = R.string.charging_history_title)) },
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
            item(key = "charging-history-intro") {
                Text(
                    text = stringResource(id = R.string.charging_history_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item(key = "charging-history-live") {
                LiveSessionCard(
                    uiState = uiState,
                    onFinishActive = onFinishActive,
                )
            }

            item(key = "charging-history-filters") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = uiState.range == ChargingRange.WEEK,
                        onClick = { onRangeSelected(ChargingRange.WEEK) },
                        label = { Text(text = stringResource(id = R.string.charging_history_range_week)) },
                    )
                    FilterChip(
                        selected = uiState.range == ChargingRange.MONTH,
                        onClick = { onRangeSelected(ChargingRange.MONTH) },
                        label = { Text(text = stringResource(id = R.string.charging_history_range_month)) },
                    )
                    FilterChip(
                        selected = uiState.range == ChargingRange.ALL,
                        onClick = { onRangeSelected(ChargingRange.ALL) },
                        label = { Text(text = stringResource(id = R.string.charging_history_range_all)) },
                    )
                }
            }

            item(key = "charging-history-export") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(
                            id = R.string.charging_history_count,
                            uiState.sessions.size,
                            uiState.totalCount,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(
                        onClick = onExportCsv,
                        enabled = uiState.sessions.isNotEmpty() && !exportState.isExporting,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(text = stringResource(id = R.string.charging_history_export))
                    }
                }
            }

            if (uiState.sessions.isEmpty() && !uiState.isLoading) {
                item(key = "charging-history-empty") {
                    Text(
                        text = stringResource(id = R.string.charging_history_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                    )
                }
            }

            items(
                items = uiState.sessions,
                key = { session -> "charging-session-${session.id}" },
            ) { session ->
                SessionCard(
                    session = session,
                    expanded = expandedId == session.id,
                    onToggle = {
                        expandedId = if (expandedId == session.id) -1L else session.id
                    },
                )
            }
        }
    }
}

@Composable
private fun LiveSessionCard(
    uiState: ChargingHistoryUiState,
    onFinishActive: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(id = R.string.charging_history_live_title),
                style = MaterialTheme.typography.titleSmall,
            )
            val reading = uiState.reading
            if (reading == null) {
                Text(
                    text = stringResource(id = R.string.charging_waiting),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                val plugged = reading.plugType != PlugType.NONE || reading.plugged
                Text(
                    text = if (plugged) {
                        stringResource(
                            id = R.string.charging_history_live_plugged,
                            ChargingHistoryMath.plugTypeLabel(reading.plugType),
                        )
                    } else {
                        stringResource(id = R.string.charging_history_live_unplugged)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (plugged) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                DeviceInfoRow(
                    stringResource(id = R.string.charging_level),
                    "${reading.level} %",
                )
                DeviceInfoRow(
                    stringResource(id = R.string.charging_temperature),
                    ChargingHistoryMath.formatTemperature(reading.temperatureC),
                )
                val active = uiState.active
                if (active != null) {
                    DeviceInfoRow(
                        stringResource(id = R.string.charging_history_live_started),
                        ChargingHistoryMath.formatDate(active.startedAt),
                    )
                    DeviceInfoRow(
                        stringResource(id = R.string.charging_history_live_samples),
                        active.sampleCount.toString(),
                    )
                    DeviceInfoRow(
                        stringResource(id = R.string.charging_history_max_temp),
                        ChargingHistoryMath.formatTemperature(active.maxTempC),
                    )
                    Button(
                        onClick = onFinishActive,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                    ) {
                        Text(text = stringResource(id = R.string.charging_history_finish_active))
                    }
                } else {
                    Text(
                        text = stringResource(id = R.string.charging_history_live_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun SessionCard(
    session: ChargingSessionEntity,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ChargingHistoryMath.formatDate(session.startedAt),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = stringResource(
                            id = R.string.charging_history_duration,
                            ChargingHistoryMath.formatDuration(session.endedAt - session.startedAt),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Icon(
                    imageVector = if (expanded) {
                        Icons.Outlined.ExpandLess
                    } else {
                        Icons.Outlined.ExpandMore
                    },
                    contentDescription = stringResource(
                        id = if (expanded) {
                            R.string.charging_history_collapse
                        } else {
                            R.string.charging_history_expand
                        },
                    ),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            DeviceInfoRow(
                stringResource(id = R.string.charging_history_levels),
                ChargingHistoryMath.formatLevelDelta(session.startLevel, session.endLevel),
            )
            DeviceInfoRow(
                stringResource(id = R.string.charging_history_plug),
                ChargingHistoryMath.plugTypeLabel(
                    ChargingHistoryMath.plugTypeOf(session.plugType),
                ),
            )
            DeviceInfoRow(
                stringResource(id = R.string.charging_history_max_temp),
                ChargingHistoryMath.formatTemperature(session.maxTempC),
            )

            if (expanded) {
                val samples = ChargingHistoryMath.decodeSamples(session.samplesText)
                Spacer(modifier = Modifier.height(8.dp))
                DeviceSection(title = stringResource(id = R.string.charging_history_level_chart)) {
                    val levels = samples.map { point -> point.level.toFloat() }
                    if (levels.size < 2) {
                        Text(
                            text = stringResource(id = R.string.charging_history_short_session),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        SingleLineChart(
                            values = levels,
                            min = 0f,
                            max = 100f,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(CHART_HEIGHT),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                DeviceSection(title = stringResource(id = R.string.charging_history_temp_chart)) {
                    val temps = samples.map { point -> point.temperatureC.toFloat() }
                    if (temps.size < 2) {
                        Text(
                            text = stringResource(id = R.string.charging_history_short_session),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        val range = chartRange(temps)
                        SingleLineChart(
                            values = temps,
                            min = range.first,
                            max = range.second,
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(CHART_HEIGHT),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(
                        id = R.string.charging_history_samples_note,
                        samples.size,
                        ChargingHistoryMath.averageTemperature(samples)?.let { value ->
                            ChargingHistoryMath.formatTemperature(value)
                        } ?: "—",
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
