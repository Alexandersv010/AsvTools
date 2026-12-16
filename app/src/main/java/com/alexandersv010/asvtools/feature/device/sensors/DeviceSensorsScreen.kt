package com.alexandersv010.asvtools.feature.device.sensors

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.feature.device.CHART_HEIGHT
import com.alexandersv010.asvtools.feature.device.DeviceInfoRow
import com.alexandersv010.asvtools.feature.device.DeviceSection
import com.alexandersv010.asvtools.feature.device.EmptyState
import com.alexandersv010.asvtools.feature.device.MultiLineChart

/**
 * Sensores en vivo y lista completa del móvil.
 *
 * Las gráficas muestran los últimos 200 puntos; la escala se ajusta sola al
 * pico. Al pausar se sueltan los sensores para no gastar batería.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceSensorsScreen(
    uiState: SensorsUiState,
    onBack: () -> Unit,
    onVisible: () -> Unit,
    onHidden: () -> Unit,
    onTogglePause: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { onVisible() }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { onHidden() }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.device_sensors_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onTogglePause) {
                        Icon(
                            imageVector = if (uiState.paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                            contentDescription = stringResource(
                                id = if (uiState.paused) {
                                    R.string.device_sensors_resume
                                } else {
                                    R.string.device_sensors_pause
                                },
                            ),
                        )
                    }
                    IconButton(onClick = onReset) {
                        Icon(
                            imageVector = Icons.Outlined.RestartAlt,
                            contentDescription = stringResource(id = R.string.device_sensors_reset),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        if (!uiState.hasSensors) {
            EmptyState(
                text = stringResource(id = R.string.device_sensors_none),
                modifier = Modifier.padding(innerPadding),
            )
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (uiState.paused) {
                item(key = "paused") {
                    Text(
                        text = stringResource(id = R.string.device_sensors_paused),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            SensorChartKind.entries.forEach { kind ->
                val chart = uiState.charts[kind] ?: return@forEach
                item(key = "chart-${kind.name}") {
                    DeviceSection(title = kind.title) {
                        if (!chart.available) {
                            Text(
                                text = stringResource(id = R.string.device_sensors_missing),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        } else {
                            val latest = chart.latest
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                AxisValue("X", latest?.getOrNull(0), chart.unit, Modifier.weight(1f))
                                if (kind.axes == 3) {
                                    AxisValue("Y", latest?.getOrNull(1), chart.unit, Modifier.weight(1f))
                                    AxisValue("Z", latest?.getOrNull(2), chart.unit, Modifier.weight(1f))
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            MultiLineChart(
                                series = if (kind.axes == 1) {
                                    listOf(chart.series)
                                } else {
                                    listOf(chart.series, chart.series, chart.series)
                                },
                                scale = chart.scale,
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.tertiary,
                                    MaterialTheme.colorScheme.secondary,
                                ),
                                centerLine = kind.axes == 3,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(CHART_HEIGHT),
                            )
                            if (kind.axes == 3) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("X", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelSmall)
                                    Text("Y", color = MaterialTheme.colorScheme.tertiary, style = MaterialTheme.typography.labelSmall)
                                    Text("Z", color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }

            item(key = "sensor-list-title") {
                Text(
                    text = stringResource(id = R.string.device_sensors_all, uiState.rows.size),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }

            items(items = uiState.rows, key = { row -> "${row.type}-${row.name}" }) { row ->
                DeviceSection(title = row.name) {
                    DeviceInfoRow(stringResource(id = R.string.device_sensors_type), row.typeName)
                    DeviceInfoRow(stringResource(id = R.string.device_sensors_vendor), row.vendor)
                    DeviceInfoRow(stringResource(id = R.string.device_sensors_range), row.range)
                    DeviceInfoRow(stringResource(id = R.string.device_sensors_resolution), row.resolution)
                    DeviceInfoRow(stringResource(id = R.string.device_sensors_power), row.power)
                    DeviceInfoRow(stringResource(id = R.string.device_sensors_version), row.version.toString())
                }
            }
        }
    }
}

@Composable
private fun AxisValue(
    axis: String,
    value: Float?,
    unit: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = axis,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = sensorValueLabel(value, unit),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** Botón de pausa compartido por si otra pantalla lo necesita. */
@Composable
fun PauseButton(paused: Boolean, onToggle: () -> Unit) {
    OutlinedButton(onClick = onToggle) {
        Icon(
            imageVector = if (paused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
            contentDescription = null,
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(
                id = if (paused) R.string.device_sensors_resume else R.string.device_sensors_pause,
            ),
        )
    }
}
