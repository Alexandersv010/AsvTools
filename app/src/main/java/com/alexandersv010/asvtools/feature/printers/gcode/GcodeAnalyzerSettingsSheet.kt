package com.alexandersv010.asvtools.feature.printers.gcode

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import com.alexandersv010.asvtools.core.ui.components.SettingsChoiceRow
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupCard
import com.alexandersv010.asvtools.core.ui.components.SettingsSwitchRow
import com.alexandersv010.asvtools.core.ui.components.asvSheetContainerColor
import com.alexandersv010.asvtools.core.ui.components.asvSheetShape
import com.alexandersv010.asvtools.feature.printers.PrinterPreferences
import java.util.Locale

/** Hoja de ajustes del analizador: material, diámetro y volumen del perfil. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GcodeAnalyzerSettingsSheet(
    material: FilamentMaterial,
    diameterMm: Double,
    volume: PrinterVolume,
    checkVolume: Boolean,
    onMaterial: (FilamentMaterial) -> Unit,
    onDiameter: (Double) -> Unit,
    onSaveVolume: (Double, Double, Double, Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var xText by rememberSaveable(volume.xMm) {
        mutableStateOf(GcodeAnalyzer.formatNumber(volume.xMm))
    }
    var yText by rememberSaveable(volume.yMm) {
        mutableStateOf(GcodeAnalyzer.formatNumber(volume.yMm))
    }
    var zText by rememberSaveable(volume.zMm) {
        mutableStateOf(GcodeAnalyzer.formatNumber(volume.zMm))
    }
    var checked by rememberSaveable(checkVolume) { mutableStateOf(checkVolume) }
    var error by rememberSaveable { mutableStateOf(false) }
    var diameterText by rememberSaveable {
        mutableStateOf(GcodeAnalyzer.formatNumber(diameterMm))
    }
    val parsedDiameter = parseMeasure(diameterText)?.takeIf { value ->
        PrinterPreferences.isValidDiameter(value)
    }
    val diameterInvalid = diameterText.isNotBlank() && parsedDiameter == null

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
                text = stringResource(id = R.string.gcode_settings_title),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = stringResource(id = R.string.gcode_settings_material),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = Spacing.xs),
            )
            SettingsGroupCard {
                FilamentMaterial.entries.forEach { option ->
                    SettingsChoiceRow(
                        title = option.label,
                        subtitle = String.format(
                            Locale.getDefault(),
                            "%.2f g/cm³",
                            option.densityGCm3,
                        ),
                        selected = option == material,
                        onClick = { onMaterial(option) },
                    )
                }
            }
            Text(
                text = stringResource(id = R.string.gcode_settings_diameter),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = Spacing.xs),
            )
            OutlinedTextField(
                value = diameterText,
                onValueChange = { value ->
                    diameterText = value
                    parseMeasure(value)
                        ?.takeIf { parsed -> PrinterPreferences.isValidDiameter(parsed) }
                        ?.let(onDiameter)
                },
                label = { Text(text = stringResource(id = R.string.filament_diameter_label)) },
                singleLine = true,
                isError = diameterInvalid,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
            )
            if (diameterInvalid) {
                Text(
                    text = stringResource(id = R.string.filament_diameter_invalid),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            } else if (parsedDiameter != null && parsedDiameter !in PrinterPreferences.ALLOWED_DIAMETERS) {
                Text(
                    text = stringResource(
                        id = R.string.filament_diameter_nearest,
                        GcodeAnalyzer.formatNumber(
                            PrinterPreferences.nearestAllowedDiameter(parsedDiameter),
                        ),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(id = R.string.gcode_settings_volume),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = Spacing.xs),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                OutlinedTextField(
                    value = xText,
                    onValueChange = { value ->
                        xText = value
                        error = false
                    },
                    label = { Text(text = stringResource(id = R.string.gcode_settings_volume_x)) },
                    singleLine = true,
                    isError = error,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = yText,
                    onValueChange = { value ->
                        yText = value
                        error = false
                    },
                    label = { Text(text = stringResource(id = R.string.gcode_settings_volume_y)) },
                    singleLine = true,
                    isError = error,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = zText,
                    onValueChange = { value ->
                        zText = value
                        error = false
                    },
                    label = { Text(text = stringResource(id = R.string.gcode_settings_volume_z)) },
                    singleLine = true,
                    isError = error,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
            }
            if (error) {
                Text(
                    text = stringResource(id = R.string.gcode_settings_volume_invalid),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            SettingsGroupCard {
                SettingsSwitchRow(
                    title = stringResource(id = R.string.gcode_settings_volume_check),
                    checked = checked,
                    onCheckedChange = { checked = it },
                )
            }
            Text(
                text = stringResource(id = R.string.gcode_settings_volume_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Button(
                onClick = {
                    val x = parseMeasure(xText)
                    val y = parseMeasure(yText)
                    val z = parseMeasure(zText)
                    if (x == null || y == null || z == null) {
                        error = true
                    } else {
                        error = false
                        onSaveVolume(x, y, z, checked)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(id = R.string.gcode_settings_save))
            }
        }
    }
}

private fun parseMeasure(text: String): Double? =
    text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { value -> value.isFinite() && value > 0.0 }
