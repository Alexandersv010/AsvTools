package com.alexandersv010.asvtools.feature.printers.cost

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import com.alexandersv010.asvtools.core.ui.components.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.ui.components.asvSheetContainerColor
import com.alexandersv010.asvtools.core.ui.components.asvSheetShape
import com.alexandersv010.asvtools.feature.printers.PrintCostDefaults

/** Hoja de ajustes de la calculadora: valores por defecto guardados. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrintCostSettingsSheet(
    defaults: PrintCostDefaults,
    onSave: (PrintCostDefaults) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var priceKg by rememberSaveable(defaults.pricePerKg) {
        mutableStateOf(PrintCostMath.formatInput(defaults.pricePerKg))
    }
    var watts by rememberSaveable(defaults.averageWatts) {
        mutableStateOf(PrintCostMath.formatInput(defaults.averageWatts))
    }
    var priceKwh by rememberSaveable(defaults.pricePerKwh) {
        mutableStateOf(PrintCostMath.formatInput(defaults.pricePerKwh))
    }
    var machine by rememberSaveable(defaults.machineCostPerHour) {
        mutableStateOf(PrintCostMath.formatInput(defaults.machineCostPerHour))
    }
    var margin by rememberSaveable(defaults.marginPercent) {
        mutableStateOf(PrintCostMath.formatInput(defaults.marginPercent))
    }
    var units by rememberSaveable(defaults.units) {
        mutableStateOf(defaults.units.toString())
    }
    var error by rememberSaveable { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = asvSheetShape(),
        containerColor = asvSheetContainerColor(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = Spacing.lg, end = Spacing.lg, bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Text(
                text = stringResource(id = R.string.cost_settings_title),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = stringResource(id = R.string.cost_settings_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SettingsField(
                value = priceKg,
                onValueChange = { priceKg = it; error = false },
                labelRes = R.string.cost_settings_material,
                isError = error,
                keyboardType = KeyboardType.Decimal,
            )
            SettingsField(
                value = watts,
                onValueChange = { watts = it; error = false },
                labelRes = R.string.cost_settings_watts,
                isError = error,
                keyboardType = KeyboardType.Decimal,
            )
            SettingsField(
                value = priceKwh,
                onValueChange = { priceKwh = it; error = false },
                labelRes = R.string.cost_settings_kwh,
                isError = error,
                keyboardType = KeyboardType.Decimal,
            )
            SettingsField(
                value = machine,
                onValueChange = { machine = it; error = false },
                labelRes = R.string.cost_settings_machine,
                isError = error,
                keyboardType = KeyboardType.Decimal,
            )
            SettingsField(
                value = margin,
                onValueChange = { margin = it; error = false },
                labelRes = R.string.cost_settings_margin,
                isError = error,
                keyboardType = KeyboardType.Decimal,
            )
            SettingsField(
                value = units,
                onValueChange = { units = it; error = false },
                labelRes = R.string.cost_settings_units,
                isError = error,
                keyboardType = KeyboardType.Number,
            )
            if (error) {
                Text(
                    text = stringResource(id = R.string.cost_settings_error),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Button(
                onClick = {
                    val parsed = parseDefaults(priceKg, watts, priceKwh, machine, margin, units)
                    if (parsed == null) {
                        error = true
                    } else {
                        error = false
                        onSave(parsed)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(id = R.string.cost_settings_save))
            }
        }
    }
}

@Composable
private fun SettingsField(
    value: String,
    onValueChange: (String) -> Unit,
    labelRes: Int,
    isError: Boolean,
    keyboardType: KeyboardType,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(text = stringResource(id = labelRes)) },
        singleLine = true,
        isError = isError,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = Modifier.fillMaxWidth(),
    )
}

private fun parseNonNegative(text: String): Double? {
    val clean = text.trim().replace(',', '.')
    if (clean.isEmpty()) return null
    return clean.toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0.0 }
}

private fun parseDefaults(
    priceKg: String,
    watts: String,
    priceKwh: String,
    machine: String,
    margin: String,
    units: String,
): PrintCostDefaults? {
    val price = parseNonNegative(priceKg) ?: return null
    val power = parseNonNegative(watts) ?: return null
    val kwh = parseNonNegative(priceKwh) ?: return null
    val hour = parseNonNegative(machine) ?: return null
    val marginValue = parseNonNegative(margin) ?: return null
    val unitValue = units.trim().toIntOrNull()?.takeIf { it >= 1 } ?: return null
    return PrintCostDefaults(
        pricePerKg = price,
        averageWatts = power,
        pricePerKwh = kwh,
        machineCostPerHour = hour,
        marginPercent = marginValue,
        units = unitValue,
    )
}
