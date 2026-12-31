package com.alexandersv010.asvtools.feature.calc.rf

import androidx.annotation.StringRes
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.core.ui.components.AsvModeChips
import com.alexandersv010.asvtools.core.ui.components.AsvPanelScaffold
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.hubToolKey
import com.alexandersv010.asvtools.core.ui.components.panelAccent

/**
 * RF y electrónica: longitud de onda, espacio libre, dBm y mW, divisor de
 * tensión y resistencia de LED. Los campos son texto libre; las fórmulas y
 * los pasos salen de [RfCalcMath].
 */
@Composable
fun RfCalcScreen(
    uiState: RfCalcUiState,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onModeSelected: (RfCalcMode) -> Unit,
    onFieldChanged: (RfField, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = panelAccent(ToolId.CALC_MEASURE)
    AsvPanelScaffold(
        toolId = ToolId.CALC_MEASURE,
        title = stringResource(id = R.string.rf_calc_title),
        onBack = onBack,
        onOpenSettings = onOpenSettings,
        favoriteKey = hubToolKey(ToolId.CALC_MEASURE, R.string.tool_rf_calc_title),
        modifier = modifier,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            AsvModeChips(
                labels = RfCalcMode.entries.map { mode -> stringResource(id = mode.labelRes()) },
                selectedIndex = uiState.mode.ordinal,
                accent = accent,
                onSelected = { index -> onModeSelected(RfCalcMode.entries[index]) },
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.rf_calc_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        when (uiState.mode) {
                            RfCalcMode.WAVELENGTH -> {
                                RfInputField(
                                    value = uiState.frequencyMhz,
                                    onValueChange = { value ->
                                        onFieldChanged(RfField.FREQUENCY_MHZ, value)
                                    },
                                    label = stringResource(id = R.string.rf_field_frequency_mhz),
                                    placeholder = stringResource(
                                        id = R.string.rf_field_frequency_placeholder,
                                    ),
                                )
                            }

                            RfCalcMode.FSPL -> {
                                RfInputField(
                                    value = uiState.frequencyMhz,
                                    onValueChange = { value ->
                                        onFieldChanged(RfField.FREQUENCY_MHZ, value)
                                    },
                                    label = stringResource(id = R.string.rf_field_frequency_mhz),
                                    placeholder = stringResource(
                                        id = R.string.rf_field_frequency_placeholder,
                                    ),
                                )
                                RfInputField(
                                    value = uiState.distanceKm,
                                    onValueChange = { value ->
                                        onFieldChanged(RfField.DISTANCE_KM, value)
                                    },
                                    label = stringResource(id = R.string.rf_field_distance_km),
                                    placeholder = stringResource(
                                        id = R.string.rf_field_distance_placeholder,
                                    ),
                                )
                            }

                            RfCalcMode.DBM_MW -> {
                                RfInputField(
                                    value = uiState.powerMw,
                                    onValueChange = { value ->
                                        onFieldChanged(RfField.POWER_MW, value)
                                    },
                                    label = stringResource(id = R.string.rf_field_power_mw),
                                    placeholder = stringResource(
                                        id = R.string.rf_field_power_mw_placeholder,
                                    ),
                                )
                                RfInputField(
                                    value = uiState.powerDbm,
                                    onValueChange = { value ->
                                        onFieldChanged(RfField.POWER_DBM, value)
                                    },
                                    label = stringResource(id = R.string.rf_field_power_dbm),
                                    placeholder = stringResource(
                                        id = R.string.rf_field_power_dbm_placeholder,
                                    ),
                                )
                                Text(
                                    text = stringResource(id = R.string.rf_dbm_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            RfCalcMode.DIVIDER -> {
                                RfInputField(
                                    value = uiState.voltageIn,
                                    onValueChange = { value ->
                                        onFieldChanged(RfField.VOLTAGE_IN, value)
                                    },
                                    label = stringResource(id = R.string.rf_field_voltage_in),
                                    placeholder = stringResource(
                                        id = R.string.rf_field_voltage_placeholder,
                                    ),
                                )
                                RfInputField(
                                    value = uiState.resistor1,
                                    onValueChange = { value ->
                                        onFieldChanged(RfField.RESISTOR_1, value)
                                    },
                                    label = stringResource(id = R.string.rf_field_r1),
                                    placeholder = stringResource(
                                        id = R.string.rf_field_resistor_placeholder,
                                    ),
                                )
                                RfInputField(
                                    value = uiState.resistor2,
                                    onValueChange = { value ->
                                        onFieldChanged(RfField.RESISTOR_2, value)
                                    },
                                    label = stringResource(id = R.string.rf_field_r2),
                                    placeholder = stringResource(
                                        id = R.string.rf_field_resistor_placeholder,
                                    ),
                                )
                            }

                            RfCalcMode.LED -> {
                                RfInputField(
                                    value = uiState.ledSupply,
                                    onValueChange = { value ->
                                        onFieldChanged(RfField.LED_SUPPLY, value)
                                    },
                                    label = stringResource(id = R.string.rf_field_led_supply),
                                    placeholder = stringResource(
                                        id = R.string.rf_field_led_supply_placeholder,
                                    ),
                                )
                                RfInputField(
                                    value = uiState.ledForward,
                                    onValueChange = { value ->
                                        onFieldChanged(RfField.LED_FORWARD, value)
                                    },
                                    label = stringResource(id = R.string.rf_field_led_forward),
                                    placeholder = stringResource(
                                        id = R.string.rf_field_led_forward_placeholder,
                                    ),
                                )
                                RfInputField(
                                    value = uiState.ledCurrentMa,
                                    onValueChange = { value ->
                                        onFieldChanged(RfField.LED_CURRENT_MA, value)
                                    },
                                    label = stringResource(id = R.string.rf_field_led_current),
                                    placeholder = stringResource(
                                        id = R.string.rf_field_led_current_placeholder,
                                    ),
                                )
                            }
                        }

                        if (uiState.invalid) {
                            Text(
                                text = stringResource(id = R.string.rf_invalid),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }

                val result = uiState.result
                if (result != null) {
                    Text(
                        text = stringResource(id = R.string.rf_result_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Card(modifier = Modifier.fillMaxWidth()) {
                        SelectionContainer {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = stringResource(id = R.string.rf_formula_title),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = result.formula,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = FontFamily.Monospace,
                                    ),
                                )

                                Spacer(modifier = Modifier.height(4.dp))
                                result.rows.forEach { row ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = row.label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = row.value,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(id = R.string.rf_steps_title),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                result.steps.forEachIndexed { index, step ->
                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = "${index + 1}.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.width(20.dp),
                                        )
                                        Text(
                                            text = step,
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RfInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        label = { Text(text = label) },
        placeholder = { Text(text = placeholder) },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Text,
            imeAction = ImeAction.Next,
        ),
    )
}

@StringRes
private fun RfCalcMode.labelRes(): Int = when (this) {
    RfCalcMode.WAVELENGTH -> R.string.rf_mode_wavelength
    RfCalcMode.FSPL -> R.string.rf_mode_fspl
    RfCalcMode.DBM_MW -> R.string.rf_mode_dbm_mw
    RfCalcMode.DIVIDER -> R.string.rf_mode_divider
    RfCalcMode.LED -> R.string.rf_mode_led
}
