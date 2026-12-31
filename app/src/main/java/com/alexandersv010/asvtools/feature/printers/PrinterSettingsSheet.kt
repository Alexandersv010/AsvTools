package com.alexandersv010.asvtools.feature.printers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import com.alexandersv010.asvtools.core.ui.components.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.ui.components.SettingsChoiceRow
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupCard
import com.alexandersv010.asvtools.core.ui.components.SettingsHint
import com.alexandersv010.asvtools.core.ui.components.asvSheetContainerColor
import com.alexandersv010.asvtools.core.ui.components.asvSheetShape

/** Hoja de ajustes de la sección Impresoras 3D. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrinterSettingsSheet(
    pollIntervalSeconds: Int,
    onSelectInterval: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = asvSheetShape(),
        containerColor = asvSheetContainerColor(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.lg, end = Spacing.lg, bottom = Spacing.xl),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            Text(
                text = stringResource(id = R.string.printer_settings_title),
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                text = stringResource(id = R.string.printer_settings_update),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = Spacing.xs),
            )
            SettingsGroupCard {
                PrinterPreferences.ALLOWED_INTERVALS.forEach { seconds ->
                    SettingsChoiceRow(
                        title = stringResource(id = R.string.printer_settings_interval, seconds),
                        selected = seconds == pollIntervalSeconds,
                        onClick = { onSelectInterval(seconds) },
                    )
                }
            }
            SettingsHint(text = stringResource(id = R.string.printer_settings_update_hint))
            SettingsHint(text = stringResource(id = R.string.printer_settings_privacy))
            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(id = R.string.printer_settings_done))
            }
        }
    }
}
