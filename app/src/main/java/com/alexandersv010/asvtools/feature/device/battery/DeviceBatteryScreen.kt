package com.alexandersv010.asvtools.feature.device.battery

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.feature.device.CHART_HEIGHT
import com.alexandersv010.asvtools.feature.device.DeviceBar
import com.alexandersv010.asvtools.feature.device.DeviceInfoRow
import com.alexandersv010.asvtools.feature.device.DeviceNotice
import com.alexandersv010.asvtools.feature.device.DeviceSection
import com.alexandersv010.asvtools.feature.device.SingleLineChart
import com.alexandersv010.asvtools.feature.device.chartRange

/**
 * Batería real con gráficas de nivel y temperatura.
 *
 * Los datos salen del intent de batería y de `BatteryManager`. Cuando un dato
 * no existe en esa versión de Android, la fila lo dice y no se rellena.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeviceBatteryScreen(
    uiState: BatteryUiState,
    onBack: () -> Unit,
    onVisible: () -> Unit,
    onHidden: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { onVisible() }
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) { onHidden() }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.device_battery_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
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
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "level") {
                DeviceSection(title = stringResource(id = R.string.device_battery_level)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = uiState.levelPercent?.let { level -> "$level %" } ?: "—",
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "  ${uiState.status} · ${uiState.plugged}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    DeviceBar(fraction = (uiState.levelPercent ?: 0) / 100f)
                }
            }

            item(key = "details") {
                DeviceSection(title = stringResource(id = R.string.device_battery_details)) {
                    DeviceInfoRow(stringResource(id = R.string.device_battery_health), uiState.health)
                    DeviceInfoRow(
                        stringResource(id = R.string.device_battery_capacity),
                        uiState.estimatedCapacityMah?.let { value ->
                            "$value mAh (${stringResource(id = R.string.device_battery_estimated)})"
                        } ?: "No disponible",
                    )
                    DeviceInfoRow(
                        stringResource(id = R.string.device_battery_temperature),
                        uiState.temperature?.let { value -> formatTemperature(value) }
                            ?: "No disponible",
                    )
                    DeviceInfoRow(stringResource(id = R.string.device_battery_voltage), uiState.voltage)
                    DeviceInfoRow(
                        stringResource(id = R.string.device_battery_technology),
                        uiState.technology ?: "No disponible",
                    )
                    DeviceInfoRow(
                        stringResource(id = R.string.device_battery_current),
                        uiState.currentMa?.let { value ->
                            String.format(java.util.Locale("es", "ES"), "%.0f mA", value)
                        } ?: "No disponible",
                    )
                    DeviceInfoRow(
                        stringResource(id = R.string.device_battery_cycles),
                        uiState.cycles?.toString()
                            ?: if (uiState.cyclesAvailable) "No disponible" else "Requiere Android 14",
                    )
                    DeviceInfoRow(
                        stringResource(id = R.string.device_battery_counter),
                        uiState.chargeCounterUah?.let { value -> "$value µAh" }
                            ?: "No disponible",
                    )
                }
            }

            item(key = "level-chart") {
                DeviceSection(title = stringResource(id = R.string.device_battery_level_chart)) {
                    val values = uiState.history.map { sample -> sample.level.toFloat() }
                    if (values.size < 2) {
                        Text(
                            text = stringResource(id = R.string.device_battery_wait),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        SingleLineChart(
                            values = values,
                            min = 0f,
                            max = 100f,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(CHART_HEIGHT),
                        )
                        Text(
                            text = stringResource(id = R.string.device_battery_last_minutes),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item(key = "temp-chart") {
                DeviceSection(title = stringResource(id = R.string.device_battery_temp_chart)) {
                    val values = uiState.history.map { sample -> sample.temperatureCelsius }
                    if (values.size < 2) {
                        Text(
                            text = stringResource(id = R.string.device_battery_wait),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        val range = chartRange(values)
                        SingleLineChart(
                            values = values,
                            min = range.first,
                            max = range.second,
                            color = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(CHART_HEIGHT),
                        )
                    }
                }
            }

            item(key = "notice") {
                DeviceNotice(text = uiState.notice)
            }
        }
    }
}
