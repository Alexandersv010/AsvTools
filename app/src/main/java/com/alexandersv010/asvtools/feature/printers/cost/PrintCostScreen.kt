package com.alexandersv010.asvtools.feature.printers.cost

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.export.CsvExportEffects
import com.alexandersv010.asvtools.core.theme.Radius
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.ui.components.DataRow
import com.alexandersv010.asvtools.core.ui.components.Notice
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupCard
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrintCostScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PrintCostViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val savedMessage = stringResource(id = R.string.cost_notice_saved)
    val saveFailedMessage = stringResource(id = R.string.cost_notice_save_failed)

    CsvExportEffects(
        exportState = uiState.exportState,
        snackbarHostState = snackbarHostState,
        onHandled = viewModel::onExportHandled,
    )

    LaunchedEffect(uiState.notice) {
        val notice = uiState.notice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            when (notice) {
                PrintCostNotice.SAVED -> savedMessage
                PrintCostNotice.SAVE_FAILED -> saveFailedMessage
            },
        )
        viewModel.clearNotice()
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.cost_title)) },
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
                            contentDescription = stringResource(id = R.string.cost_settings_title),
                        )
                    }
                    IconButton(
                        onClick = viewModel::exportCsv,
                        enabled = !uiState.exportState.isExporting && uiState.saved.isNotEmpty(),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FileDownload,
                            contentDescription = stringResource(id = R.string.cost_export),
                        )
                    }
                    IconButton(
                        onClick = viewModel::requestDeleteAll,
                        enabled = uiState.saved.isNotEmpty(),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(id = R.string.cost_delete_all),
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
            item(key = "cost-intro") {
                Notice(text = stringResource(id = R.string.cost_intro))
            }
            item(key = "cost-name") {
                OutlinedTextField(
                    value = uiState.name,
                    onValueChange = viewModel::onNameChange,
                    label = { Text(text = stringResource(id = R.string.cost_field_name)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item(key = "cost-grams") {
                CostField(
                    value = uiState.draft.grams,
                    onValueChange = { value ->
                        viewModel.updateDraft { draft -> draft.copy(grams = value) }
                    },
                    labelRes = R.string.cost_field_grams,
                    invalid = PrintCostField.GRAMS in uiState.invalid,
                    attempted = uiState.attempted,
                    errorRes = R.string.cost_error_number,
                    keyboardType = KeyboardType.Decimal,
                )
            }
            item(key = "cost-price-kg") {
                CostField(
                    value = uiState.draft.pricePerKg,
                    onValueChange = { value ->
                        viewModel.updateDraft { draft -> draft.copy(pricePerKg = value) }
                    },
                    labelRes = R.string.cost_field_price_kg,
                    invalid = PrintCostField.PRICE_PER_KG in uiState.invalid,
                    attempted = uiState.attempted,
                    errorRes = R.string.cost_error_number,
                    keyboardType = KeyboardType.Decimal,
                )
            }
            item(key = "cost-hours") {
                CostField(
                    value = uiState.draft.hours,
                    onValueChange = { value ->
                        viewModel.updateDraft { draft -> draft.copy(hours = value) }
                    },
                    labelRes = R.string.cost_field_hours,
                    invalid = PrintCostField.HOURS in uiState.invalid,
                    attempted = uiState.attempted,
                    errorRes = R.string.cost_error_number,
                    keyboardType = KeyboardType.Decimal,
                )
            }
            item(key = "cost-watts") {
                CostField(
                    value = uiState.draft.watts,
                    onValueChange = { value ->
                        viewModel.updateDraft { draft -> draft.copy(watts = value) }
                    },
                    labelRes = R.string.cost_field_watts,
                    invalid = PrintCostField.WATTS in uiState.invalid,
                    attempted = uiState.attempted,
                    errorRes = R.string.cost_error_number,
                    keyboardType = KeyboardType.Decimal,
                )
            }
            item(key = "cost-price-kwh") {
                CostField(
                    value = uiState.draft.pricePerKwh,
                    onValueChange = { value ->
                        viewModel.updateDraft { draft -> draft.copy(pricePerKwh = value) }
                    },
                    labelRes = R.string.cost_field_price_kwh,
                    invalid = PrintCostField.PRICE_PER_KWH in uiState.invalid,
                    attempted = uiState.attempted,
                    errorRes = R.string.cost_error_number,
                    keyboardType = KeyboardType.Decimal,
                )
            }
            item(key = "cost-machine") {
                CostField(
                    value = uiState.draft.machineCostPerHour,
                    onValueChange = { value ->
                        viewModel.updateDraft { draft -> draft.copy(machineCostPerHour = value) }
                    },
                    labelRes = R.string.cost_field_machine_hour,
                    invalid = PrintCostField.MACHINE_COST in uiState.invalid,
                    attempted = uiState.attempted,
                    errorRes = R.string.cost_error_number,
                    keyboardType = KeyboardType.Decimal,
                )
            }
            item(key = "cost-margin") {
                CostField(
                    value = uiState.draft.marginPercent,
                    onValueChange = { value ->
                        viewModel.updateDraft { draft -> draft.copy(marginPercent = value) }
                    },
                    labelRes = R.string.cost_field_margin,
                    invalid = PrintCostField.MARGIN in uiState.invalid,
                    attempted = uiState.attempted,
                    errorRes = R.string.cost_error_number,
                    keyboardType = KeyboardType.Decimal,
                )
            }
            item(key = "cost-units") {
                CostField(
                    value = uiState.draft.units,
                    onValueChange = { value ->
                        viewModel.updateDraft { draft -> draft.copy(units = value) }
                    },
                    labelRes = R.string.cost_field_units,
                    invalid = PrintCostField.UNITS in uiState.invalid,
                    attempted = uiState.attempted,
                    errorRes = R.string.cost_error_units,
                    keyboardType = KeyboardType.Number,
                )
            }
            item(key = "cost-result") {
                ResultCard(result = uiState.result)
            }
            item(key = "cost-save") {
                Button(
                    onClick = viewModel::save,
                    enabled = uiState.result != null && !uiState.saving && !uiState.loading,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.cost_save))
                }
            }
            item(key = "cost-saved-title") {
                Text(
                    text = stringResource(id = R.string.cost_saved_title, uiState.saved.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = Spacing.xs, top = Spacing.sm),
                )
            }
            if (!uiState.loading && uiState.saved.isEmpty()) {
                item(key = "cost-saved-empty") {
                    Text(
                        text = stringResource(id = R.string.cost_saved_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = Spacing.xs),
                    )
                }
            }
            items(items = uiState.saved, key = { estimate -> estimate.id }) { estimate ->
                SavedEstimateCard(
                    estimate = estimate,
                    onDelete = { viewModel.requestDelete(estimate) },
                )
            }
        }

        if (uiState.showSettings) {
            PrintCostSettingsSheet(
                defaults = uiState.defaults,
                onSave = viewModel::saveDefaults,
                onDismiss = { viewModel.showSettings(false) },
            )
        }

        uiState.deleteTarget?.let { target ->
            AlertDialog(
                onDismissRequest = viewModel::dismissDelete,
                title = { Text(text = stringResource(id = R.string.cost_delete_title)) },
                text = { Text(text = stringResource(id = R.string.cost_delete_body, target.name)) },
                confirmButton = {
                    TextButton(onClick = viewModel::confirmDelete) {
                        Text(text = stringResource(id = R.string.printer_list_delete_action))
                    }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::dismissDelete) {
                        Text(text = stringResource(id = R.string.action_cancel))
                    }
                },
            )
        }

        if (uiState.showDeleteAllDialog) {
            AlertDialog(
                onDismissRequest = viewModel::dismissDeleteAll,
                title = { Text(text = stringResource(id = R.string.cost_delete_all_title)) },
                text = { Text(text = stringResource(id = R.string.cost_delete_all_body)) },
                confirmButton = {
                    TextButton(onClick = viewModel::confirmDeleteAll) {
                        Text(text = stringResource(id = R.string.cost_delete_all))
                    }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::dismissDeleteAll) {
                        Text(text = stringResource(id = R.string.action_cancel))
                    }
                },
            )
        }
    }
}

@Composable
private fun CostField(
    value: String,
    onValueChange: (String) -> Unit,
    labelRes: Int,
    invalid: Boolean,
    attempted: Boolean,
    errorRes: Int,
    keyboardType: KeyboardType,
) {
    val showError = invalid && (attempted || value.isNotBlank())
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(text = stringResource(id = labelRes)) },
        singleLine = true,
        isError = showError,
        supportingText = if (showError) {
            { Text(text = stringResource(id = errorRes)) }
        } else {
            null
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = ImeAction.Next,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ResultCard(result: PrintCostResult?) {
    SettingsGroupCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg, vertical = Spacing.xs),
        ) {
            Text(
                text = stringResource(id = R.string.cost_result_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            if (result == null) {
                Text(
                    text = stringResource(id = R.string.cost_result_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = Spacing.sm),
                )
            } else {
                DataRow(
                    label = stringResource(id = R.string.cost_result_material),
                    value = money(result.materialCost),
                    modifier = Modifier.padding(top = Spacing.xs),
                )
                DataRow(
                    label = stringResource(id = R.string.cost_result_energy),
                    value = money(result.energyCost),
                )
                DataRow(
                    label = stringResource(id = R.string.cost_result_machine),
                    value = money(result.machineCost),
                )
                DataRow(
                    label = stringResource(id = R.string.cost_result_total),
                    value = money(result.totalCost),
                )
                DataRow(
                    label = stringResource(id = R.string.cost_result_sale),
                    value = money(result.salePriceWithMargin),
                )
                DataRow(
                    label = stringResource(id = R.string.cost_result_price_unit),
                    value = money(result.pricePerUnit),
                )
                DataRow(
                    label = stringResource(id = R.string.cost_result_cost_unit),
                    value = money(result.costPerUnit),
                )
                DataRow(
                    label = stringResource(id = R.string.cost_result_profit),
                    value = money(result.profitTotal),
                )
            }
        }
    }
}

@Composable
private fun SavedEstimateCard(
    estimate: PrintCostEstimate,
    onDelete: () -> Unit,
) {
    val date = remember(estimate.createdAt) {
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(estimate.createdAt))
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Radius.group),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.md, top = Spacing.xs, bottom = Spacing.xs, end = Spacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = estimate.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "$date · " +
                        String.format(Locale.getDefault(), "%.1f", estimate.input.grams) + " g · " +
                        String.format(Locale.getDefault(), "%.2f", estimate.input.hours) + " h",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(
                        id = R.string.cost_saved_total,
                        money(estimate.result.totalCost),
                        money(estimate.result.pricePerUnit),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = stringResource(id = R.string.cost_delete_title),
                )
            }
        }
    }
}

private fun money(value: Double): String = String.format(Locale.getDefault(), "%.2f €", value)
