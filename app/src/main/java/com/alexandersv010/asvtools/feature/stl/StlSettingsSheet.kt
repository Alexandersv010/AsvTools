package com.alexandersv010.asvtools.feature.stl

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.ui.components.SettingsChoiceRow
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupCard
import com.alexandersv010.asvtools.core.ui.components.asvSheetContainerColor
import com.alexandersv010.asvtools.core.ui.components.asvSheetShape
import com.alexandersv010.asvtools.feature.printers.PrinterPreferences
import com.alexandersv010.asvtools.feature.printers.gcode.FilamentMaterial
import com.alexandersv010.asvtools.feature.printers.gcode.PrinterVolume
import java.util.Locale

/** Hoja de ajustes de STL: material, diámetro y volumen del perfil. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StlSettingsSheet(
    material: FilamentMaterial,
    diameterMm: Double,
    volume: PrinterVolume,
    onMaterial: (FilamentMaterial) -> Unit,
    onDiameter: (Double) -> Unit,
    onSaveVolume: (Double, Double, Double) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var xText by rememberSaveable(volume.xMm) {
        mutableStateOf(GcodeNumber.format(volume.xMm))
    }
    var yText by rememberSaveable(volume.yMm) {
        mutableStateOf(GcodeNumber.format(volume.yMm))
    }
    var zText by rememberSaveable(volume.zMm) {
        mutableStateOf(GcodeNumber.format(volume.zMm))
    }
    var error by rememberSaveable { mutableStateOf(false) }
    var diameterText by rememberSaveable { mutableStateOf(GcodeNumber.format(diameterMm)) }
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
                text = stringResource(id = R.string.stl_settings_title),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = stringResource(id = R.string.stl_settings_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(id = R.string.stl_settings_material),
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
                        modifier = Modifier.padding(start = Spacing.sm),
                        enabled = true,
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .background(materialColor(material), CircleShape),
                )
                Text(
                    text = stringResource(id = R.string.stl_view_color, material.label),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(id = R.string.stl_settings_diameter),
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
                        GcodeNumber.format(
                            PrinterPreferences.nearestAllowedDiameter(parsedDiameter),
                        ),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(id = R.string.stl_settings_volume),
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
                    onValueChange = { value -> xText = value; error = false },
                    label = { Text(text = stringResource(id = R.string.stl_settings_volume_x)) },
                    singleLine = true,
                    isError = error,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = yText,
                    onValueChange = { value -> yText = value; error = false },
                    label = { Text(text = stringResource(id = R.string.stl_settings_volume_y)) },
                    singleLine = true,
                    isError = error,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = zText,
                    onValueChange = { value -> zText = value; error = false },
                    label = { Text(text = stringResource(id = R.string.stl_settings_volume_z)) },
                    singleLine = true,
                    isError = error,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                )
            }
            if (error) {
                Text(
                    text = stringResource(id = R.string.stl_settings_invalid),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Button(
                onClick = {
                    val x = parseMeasure(xText)
                    val y = parseMeasure(yText)
                    val z = parseMeasure(zText)
                    if (x == null || y == null || z == null) {
                        error = true
                    } else {
                        error = false
                        onSaveVolume(x, y, z)
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(id = R.string.stl_settings_save))
            }
        }
    }
}

private fun parseMeasure(text: String): Double? =
    text.trim().replace(',', '.').toDoubleOrNull()?.takeIf { value -> value.isFinite() && value > 0.0 }

/** Formato de medidas sin ceros sobrantes. */
object GcodeNumber {
    fun format(value: Double): String =
        java.math.BigDecimal.valueOf(value).stripTrailingZeros().toPlainString()
}
