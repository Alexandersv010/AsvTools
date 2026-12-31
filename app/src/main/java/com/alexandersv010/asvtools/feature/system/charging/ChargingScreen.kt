package com.alexandersv010.asvtools.feature.system.charging

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.feature.calc.formatNumber
import java.util.Locale

/** Diagnóstico de carga en vivo, con comparación antes y después. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChargingScreen(
    uiState: ChargingUiState,
    onBack: () -> Unit,
    onMarkComparison: () -> Unit,
    onClearComparison: () -> Unit,
    onSaveToHistory: () -> Unit,
    onSavedNoticeShown: () -> Unit,
    onChargerLabelChanged: (String) -> Unit,
    onSaveCharger: () -> Unit,
    onDeleteCharger: (Long) -> Unit,
    onChargerNoticeShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.charging_title)) },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = stringResource(id = R.string.charging_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            val reading = uiState.reading
            if (reading == null) {
                Text(
                    text = stringResource(id = R.string.charging_waiting),
                    style = MaterialTheme.typography.titleMedium,
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricCard(
                        label = stringResource(id = R.string.charging_current),
                        value = "${formatNumber(reading.currentMa, 0)} mA",
                        modifier = Modifier.weight(1f),
                    )
                    MetricCard(
                        label = stringResource(id = R.string.charging_voltage),
                        value = "${formatNumber(reading.voltageV, 2)} V",
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricCard(
                        label = stringResource(id = R.string.charging_power),
                        value = "${formatNumber(reading.powerW, 2)} W",
                        modifier = Modifier.weight(1f),
                    )
                    MetricCard(
                        label = stringResource(id = R.string.charging_temperature),
                        value = "${formatNumber(reading.temperatureC, 1)} °C",
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MetricCard(
                        label = stringResource(id = R.string.charging_level),
                        value = "${reading.level} %",
                        modifier = Modifier.weight(1f),
                    )
                    MetricCard(
                        label = stringResource(id = R.string.charging_status),
                        value = stringResource(id = reading.status.labelRes()),
                        modifier = Modifier.weight(1f),
                    )
                }

                if (!reading.supported) {
                    NoticeCard(
                        text = stringResource(id = R.string.charging_current_unsupported),
                    )
                }
                if (uiState.signCorrected) {
                    NoticeCard(
                        text = stringResource(id = R.string.charging_sign_corrected),
                    )
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.charging_rate_title),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = uiState.ratePerHour?.let { rate ->
                            stringResource(
                                id = R.string.charging_rate_value,
                                formatNumber(rate, 1),
                            )
                        } ?: stringResource(id = R.string.charging_rate_waiting),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = uiState.minutesToFull?.let { minutes ->
                            stringResource(
                                id = R.string.charging_time_to_full,
                                formatMinutesText(minutes),
                            )
                        } ?: stringResource(id = R.string.charging_time_unknown),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(
                            id = R.string.charging_rate_note,
                            uiState.samples.size,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(id = R.string.charging_compare_title),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = stringResource(id = R.string.charging_compare_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (uiState.comparisonIndex == null) {
                        Button(
                            onClick = onMarkComparison,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(text = stringResource(id = R.string.charging_compare_mark))
                        }
                    } else {
                        CompareRow(
                            label = stringResource(id = R.string.charging_compare_before),
                            samples = uiState.beforeChange,
                        )
                        CompareRow(
                            label = stringResource(id = R.string.charging_compare_after),
                            samples = uiState.afterChange,
                        )
                        powerDifferenceWatts(uiState.beforeChange, uiState.afterChange)?.let { diff ->
                            Text(
                                text = stringResource(
                                    id = R.string.charging_compare_diff,
                                    formatNumber(diff, 2),
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(onClick = onMarkComparison) {
                                Text(text = stringResource(id = R.string.charging_compare_mark))
                            }
                            OutlinedButton(onClick = onClearComparison) {
                                Text(text = stringResource(id = R.string.charging_compare_clear))
                            }
                        }
                    }

                    Button(
                        onClick = onSaveToHistory,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Text(text = stringResource(id = R.string.charging_save_history))
                    }

                    if (uiState.savedNotice) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(id = R.string.charging_saved),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = onSavedNoticeShown) {
                                Text(text = stringResource(id = R.string.action_dismiss))
                            }
                        }
                    }
                }
            }

            ChargerCheckerCard(
                uiState = uiState,
                onChargerLabelChanged = onChargerLabelChanged,
                onSaveCharger = onSaveCharger,
                onDeleteCharger = onDeleteCharger,
                onChargerNoticeShown = onChargerNoticeShown,
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                ),
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(id = R.string.charging_warning_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    Text(
                        text = stringResource(id = R.string.charging_warning_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }
        }
    }
}

@Composable
private fun ChargerCheckerCard(
    uiState: ChargingUiState,
    onChargerLabelChanged: (String) -> Unit,
    onSaveCharger: () -> Unit,
    onDeleteCharger: (Long) -> Unit,
    onChargerNoticeShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(id = R.string.charger_checker_title),
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = stringResource(id = R.string.charger_checker_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val averageCurrent = uiState.averageCurrentMa
            val averagePower = uiState.averagePowerW
            val peakPower = uiState.peakPowerW
            Text(
                text = if (averageCurrent != null && averagePower != null) {
                    stringResource(
                        id = R.string.charger_checker_average10,
                        formatNumber(averageCurrent, 0),
                        formatNumber(averagePower, 2),
                    )
                } else {
                    stringResource(id = R.string.charger_checker_waiting)
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = if (peakPower != null) {
                    stringResource(
                        id = R.string.charger_checker_peak,
                        formatNumber(peakPower, 2),
                    )
                } else {
                    stringResource(id = R.string.charger_checker_peak_none)
                },
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedTextField(
                value = uiState.chargerLabel,
                onValueChange = onChargerLabelChanged,
                label = { Text(text = stringResource(id = R.string.charger_checker_label)) },
                singleLine = true,
                isError = uiState.chargerLabelError,
                supportingText = if (uiState.chargerLabelError) {
                    {
                        Text(
                            text = stringResource(id = R.string.charger_checker_label_error),
                        )
                    }
                } else {
                    null
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Button(
                onClick = onSaveCharger,
                enabled = uiState.reading != null && uiState.samples.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(id = R.string.charger_checker_save))
            }
            if (uiState.chargerSavedNotice) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(id = R.string.charger_checker_saved),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = onChargerNoticeShown) {
                        Text(text = stringResource(id = R.string.action_dismiss))
                    }
                }
            }
            if (uiState.savedChargers.isNotEmpty()) {
                Text(
                    text = stringResource(id = R.string.charger_checker_saved_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                uiState.savedChargers.forEach { record ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = record.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = stringResource(
                                    id = R.string.charger_checker_record,
                                    formatNumber(record.averagePowerW, 2),
                                    formatNumber(record.averageCurrentMa, 0),
                                    formatNumber(record.peakPowerW, 2),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            ChargerMath.powerDifference(averagePower, record)?.let { diff ->
                                Text(
                                    text = stringResource(
                                        id = R.string.charger_checker_diff,
                                        ChargerMath.formatSignedWatts(diff),
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        IconButton(onClick = { onDeleteCharger(record.id) }) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = stringResource(
                                    id = R.string.action_delete,
                                ),
                            )
                        }
                    }
                }
            }
            Text(
                text = stringResource(
                    id = R.string.charger_checker_current,
                    String.format(
                        Locale.US,
                        "%.1f",
                        uiState.reading?.powerW ?: 0.0,
                    ).replace('.', ','),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = FontFamily.Monospace,
            )
        }
    }
}

@Composable
private fun CompareRow(label: String, samples: List<ChargeSample>) {
    val watts = averagePowerWatts(samples)
    val current = averageCurrentMa(samples)
    Text(
        text = if (watts == null || current == null) {
            stringResource(id = R.string.charging_compare_empty, label)
        } else {
            stringResource(
                id = R.string.charging_compare_value,
                label,
                formatNumber(watts, 2),
                formatNumber(current, 0),
            )
        },
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
private fun NoticeCard(text: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
        ),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.padding(16.dp),
        )
    }
}

private fun BatteryStatus.labelRes(): Int = when (this) {
    BatteryStatus.CHARGING -> R.string.charging_status_charging
    BatteryStatus.FULL -> R.string.charging_status_full
    BatteryStatus.DISCHARGING -> R.string.charging_status_discharging
    BatteryStatus.NOT_CHARGING -> R.string.charging_status_not_charging
    BatteryStatus.UNKNOWN -> R.string.charging_status_unknown
}

/** Minutos a un texto corto en español: «1 h 35 min». */
private fun formatMinutesText(minutes: Int): String {
    val hours = minutes / 60
    val rest = minutes % 60
    return when {
        hours <= 0 -> "$rest min"
        rest == 0 -> "$hours h"
        else -> "$hours h $rest min"
    }
}
