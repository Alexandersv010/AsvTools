package com.alexandersv010.asvtools.feature.printers.gcode

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.ui.components.DataRow
import com.alexandersv010.asvtools.core.ui.components.Notice
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupCard
import com.alexandersv010.asvtools.feature.printers.PrinterFormat
import com.alexandersv010.asvtools.feature.printers.PrinterGcodeFile
import com.alexandersv010.asvtools.feature.printers.PrinterProfile
import com.alexandersv010.asvtools.feature.printers.PrinterType
import com.alexandersv010.asvtools.feature.printers.printerFailureText
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GcodeAnalyzerScreen(
    onBack: () -> Unit,
    onUseInCost: (grams: Double, hours: Double) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GcodeAnalyzerViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pickFile = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.onFilePicked(uri)
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.gcode_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.showSettings(true) }) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(id = R.string.gcode_settings_title),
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
            contentPadding = PaddingValues(
                start = Spacing.lg,
                top = Spacing.sm,
                end = Spacing.lg,
                bottom = Spacing.xl,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            item(key = "gcode-intro") {
                Notice(text = stringResource(id = R.string.gcode_intro))
            }
            item(key = "gcode-pick") {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    Button(
                        onClick = { pickFile.launch(arrayOf("*/*")) },
                        enabled = !uiState.analyzing,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = stringResource(id = R.string.gcode_pick_file))
                    }
                    OutlinedButton(
                        onClick = viewModel::openPrinterPicker,
                        enabled = !uiState.analyzing && uiState.printers.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = stringResource(id = R.string.gcode_pick_printer))
                    }
                    if (uiState.printers.isEmpty()) {
                        Text(
                            text = stringResource(id = R.string.gcode_no_printers),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (uiState.analyzing) {
                item(key = "gcode-analyzing") {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text(
                            text = stringResource(id = R.string.gcode_analyzing),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            uiState.gcodeError?.let { error ->
                item(key = "gcode-error") {
                    Notice(
                        text = stringResource(
                            id = when (error) {
                                GcodeError.UNREADABLE -> R.string.gcode_error_unreadable
                                GcodeError.NOT_GCODE -> R.string.gcode_error_not_gcode
                            },
                        ),
                    )
                }
            }
            uiState.printerError?.let { failure ->
                item(key = "gcode-printer-error") {
                    Notice(text = printerFailureText(failure))
                }
            }
            uiState.analysis?.let { analysis ->
                item(key = "gcode-result") {
                    AnalysisCard(analysis = analysis)
                }
                item(key = "gcode-warnings") {
                    WarningsCard(analysis = analysis)
                }
                item(key = "gcode-use-cost") {
                    Button(
                        onClick = {
                            onUseInCost(
                                analysis.filamentGrams,
                                analysis.timeSeconds / 3600.0,
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = stringResource(id = R.string.gcode_use_in_cost))
                    }
                }
            }
        }

        if (uiState.showSettings) {
            GcodeAnalyzerSettingsSheet(
                material = uiState.material,
                diameterMm = uiState.diameterMm,
                volume = uiState.volume,
                checkVolume = uiState.checkVolume,
                onMaterial = viewModel::setMaterial,
                onDiameter = viewModel::setDiameter,
                onSaveVolume = viewModel::saveVolume,
                onDismiss = { viewModel.showSettings(false) },
            )
        }

        if (uiState.showPrinterPicker) {
            AlertDialog(
                onDismissRequest = viewModel::dismissPrinterPicker,
                title = { Text(text = stringResource(id = R.string.gcode_printers_title)) },
                text = {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                    ) {
                        uiState.printers.forEach { printer ->
                            PrinterChoiceRow(
                                printer = printer,
                                onClick = { viewModel.choosePrinter(printer) },
                            )
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    TextButton(onClick = viewModel::dismissPrinterPicker) {
                        Text(text = stringResource(id = R.string.action_cancel))
                    }
                },
            )
        }

        uiState.filesPrinter?.let { printer ->
            AlertDialog(
                onDismissRequest = viewModel::dismissFiles,
                title = { Text(text = stringResource(id = R.string.gcode_files_title, printer.name)) },
                text = {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 380.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                    ) {
                        when {
                            uiState.loadingFiles -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                    )
                                    Text(text = stringResource(id = R.string.gcode_files_loading))
                                }
                            }

                            uiState.filesError != null -> {
                                uiState.filesError?.let { failure ->
                                    Text(text = printerFailureText(failure))
                                }
                            }

                            uiState.files.isEmpty() -> {
                                Text(text = stringResource(id = R.string.gcode_files_empty))
                            }

                            else -> {
                                uiState.files.forEach { file ->
                                    GcodeFileRow(
                                        file = file,
                                        onClick = { viewModel.analyzePrinterFile(file) },
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = viewModel::dismissFiles) {
                        Text(text = stringResource(id = R.string.printer_discover_close))
                    }
                },
            )
        }
    }
}

@Composable
private fun PrinterChoiceRow(printer: PrinterProfile, onClick: () -> Unit) {
    val typeLabel = stringResource(
        id = when (printer.type) {
            PrinterType.OCTOPRINT -> R.string.printer_form_type_octoprint
            PrinterType.MOONRAKER -> R.string.printer_form_type_moonraker
        },
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = Spacing.xs),
    ) {
        Text(text = printer.name, style = MaterialTheme.typography.bodyLarge)
        Text(
            text = "$typeLabel · ${printer.baseUrl}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun GcodeFileRow(file: PrinterGcodeFile, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = Spacing.xs),
    ) {
        Text(
            text = file.displayName,
            style = MaterialTheme.typography.bodyLarge,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = PrinterFormat.bytes(file.sizeBytes),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AnalysisCard(analysis: GcodeAnalysis) {
    val dash = stringResource(id = R.string.gcode_result_none)
    val timeSource = stringResource(
        id = if (analysis.timeFromSlicer) {
            R.string.gcode_result_time_slicer
        } else {
            R.string.gcode_result_time_estimate
        },
    )
    val timeText = "${PrinterFormat.remaining(analysis.timeSeconds)} ($timeSource)"
    val meters = String.format(Locale.getDefault(), "%.2f", analysis.filamentMeters)
    val grams = String.format(Locale.getDefault(), "%.2f", analysis.filamentGrams)

    SettingsGroupCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg, vertical = Spacing.xs),
        ) {
            Text(
                text = stringResource(id = R.string.gcode_result_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            DataRow(
                label = stringResource(id = R.string.gcode_result_file),
                value = analysis.fileName,
                modifier = Modifier.padding(top = Spacing.xs),
            )
            analysis.fileSizeBytes?.let { size ->
                DataRow(
                    label = stringResource(id = R.string.gcode_result_size_bytes),
                    value = PrinterFormat.bytes(size),
                )
            }
            DataRow(
                label = stringResource(id = R.string.gcode_result_time),
                value = timeText,
            )
            DataRow(
                label = stringResource(id = R.string.gcode_result_filament),
                value = stringResource(
                    id = R.string.gcode_result_filament_value,
                    meters,
                    grams,
                ),
            )
            DataRow(
                label = stringResource(id = R.string.gcode_result_filament_mm),
                value = stringResource(
                    id = R.string.gcode_result_mm_value,
                    String.format(Locale.getDefault(), "%.1f", analysis.filamentMm),
                ),
            )
            DataRow(
                label = stringResource(id = R.string.gcode_result_layer_height),
                value = analysis.layerHeightMm?.let { height ->
                    stringResource(
                        id = R.string.gcode_result_mm_value,
                        GcodeAnalyzer.formatNumber(height),
                    )
                } ?: dash,
            )
            DataRow(
                label = stringResource(id = R.string.gcode_result_layers),
                value = analysis.layerCount?.toString() ?: dash,
            )
            DataRow(
                label = stringResource(id = R.string.gcode_result_material),
                value = analysis.headerMaterial ?: dash,
            )
            DataRow(
                label = stringResource(id = R.string.gcode_result_nozzle),
                value = analysis.headerNozzleMm?.let { nozzle ->
                    stringResource(
                        id = R.string.gcode_result_mm_value,
                        GcodeAnalyzer.formatNumber(nozzle),
                    )
                } ?: dash,
            )
            DataRow(
                label = stringResource(id = R.string.gcode_result_slicer),
                value = analysis.slicer ?: dash,
            )
            if (analysis.sizeXmm != null || analysis.sizeYmm != null || analysis.sizeZmm != null) {
                DataRow(
                    label = stringResource(id = R.string.gcode_result_model_size),
                    value = stringResource(
                        id = R.string.gcode_result_size_value,
                        GcodeAnalyzer.formatNumber(analysis.sizeXmm ?: 0.0),
                        GcodeAnalyzer.formatNumber(analysis.sizeYmm ?: 0.0),
                        GcodeAnalyzer.formatNumber(analysis.sizeZmm ?: 0.0),
                    ),
                )
            }
            if (analysis.linesRead > 0L) {
                DataRow(
                    label = stringResource(id = R.string.gcode_result_lines),
                    value = analysis.linesRead.toString(),
                )
            }
        }
    }
}

@Composable
private fun WarningsCard(analysis: GcodeAnalysis) {
    SettingsGroupCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg, vertical = Spacing.xs),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Text(
                text = stringResource(id = R.string.gcode_warnings_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            if (analysis.warnings.isEmpty()) {
                Text(
                    text = stringResource(id = R.string.gcode_warnings_none),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                analysis.warnings.forEach { warning ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = Spacing.xs),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(Spacing.sm))
                        Text(
                            text = if (warning.count > 1) {
                                stringResource(
                                    id = R.string.gcode_warning_count,
                                    warning.message,
                                    warning.count,
                                )
                            } else {
                                warning.message
                            },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }
}
