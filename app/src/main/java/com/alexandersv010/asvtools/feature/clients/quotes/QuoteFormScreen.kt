package com.alexandersv010.asvtools.feature.clients.quotes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.FreeValueField
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Radius
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.ui.components.EmptyState

/** Alta y edición de presupuestos y recibos. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuoteFormScreen(
    onBack: () -> Unit,
    onSaved: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: QuoteFormViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showDatePicker by rememberSaveable { mutableStateOf(false) }
    var showClients by rememberSaveable { mutableStateOf(false) }
    var vatText by rememberSaveable(uiState.vatPercent) {
        mutableStateOf(uiState.vatPercent.toString())
    }

    LaunchedEffect(uiState.notice) {
        val notice = uiState.notice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(context.getString(notice.messageRes()))
        viewModel.onNoticeShown()
    }

    LaunchedEffect(uiState.savedId) {
        val savedId = uiState.savedId ?: return@LaunchedEffect
        onSaved(savedId)
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(
                            id = formTitleRes(uiState.isEditing, uiState.type),
                        ),
                    )
                },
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
        if (uiState.notFound) {
            EmptyState(
                text = stringResource(id = R.string.quote_detail_not_found),
                modifier = Modifier.padding(innerPadding),
                actionLabel = stringResource(id = R.string.action_back),
                onAction = onBack,
            )
            return@Scaffold
        }
        if (uiState.isLoading) {
            Text(
                text = stringResource(id = R.string.quote_form_loading),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(innerPadding).padding(24.dp),
            )
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "header") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.quote_form_type),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            QuoteType.entries.forEach { type ->
                                FilterChip(
                                    selected = uiState.type == type,
                                    onClick = { viewModel.setType(type) },
                                    enabled = !uiState.isEditing,
                                    label = { Text(text = QuoteMath.typeLabel(type)) },
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedTextField(
                                value = uiState.series,
                                onValueChange = viewModel::setSeries,
                                label = { Text(text = stringResource(id = R.string.quote_form_series)) },
                                singleLine = true,
                                shape = RoundedCornerShape(Radius.medium),
                                modifier = Modifier.weight(1f),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(id = R.string.quote_form_number),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = uiState.code,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { showDatePicker = true },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = stringResource(
                                    id = R.string.quote_form_date,
                                    QuoteMath.formatDate(uiState.dateMillis),
                                ),
                            )
                        }
                        Text(
                            text = stringResource(id = R.string.quote_form_status),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            QuoteStatus.entries.forEach { status ->
                                FilterChip(
                                    selected = uiState.status == status,
                                    onClick = { viewModel.setStatus(status) },
                                    label = { Text(text = QuoteMath.statusLabel(status)) },
                                )
                            }
                        }
                    }
                }
            }

            item(key = "client") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.quote_form_client_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        if (uiState.savedClients.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { showClients = true },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(text = stringResource(id = R.string.quote_form_saved_clients))
                            }
                        }
                        OutlinedTextField(
                            value = uiState.clientName,
                            onValueChange = viewModel::setClientName,
                            label = { Text(text = stringResource(id = R.string.quote_form_client_name)) },
                            isError = uiState.clientError,
                            supportingText = if (uiState.clientError) {
                                { Text(text = stringResource(id = R.string.quote_form_error_client)) }
                            } else {
                                null
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(Radius.medium),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = uiState.clientNif,
                            onValueChange = viewModel::setClientNif,
                            label = { Text(text = stringResource(id = R.string.quote_form_client_nif)) },
                            singleLine = true,
                            shape = RoundedCornerShape(Radius.medium),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = uiState.clientAddress,
                            onValueChange = viewModel::setClientAddress,
                            label = { Text(text = stringResource(id = R.string.quote_form_client_address)) },
                            minLines = 2,
                            shape = RoundedCornerShape(Radius.medium),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedButton(
                            onClick = viewModel::saveClient,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(text = stringResource(id = R.string.quote_form_save_client))
                        }
                    }
                }
            }

            item(key = "lines") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.quote_form_lines_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        uiState.lines.forEachIndexed { index, line ->
                            val errors = uiState.lineErrors[index].orEmpty()
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = stringResource(id = R.string.quote_form_line_number, index + 1),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(onClick = { viewModel.removeLine(index) }) {
                                        Icon(
                                            imageVector = Icons.Outlined.Close,
                                            contentDescription = stringResource(id = R.string.quote_form_remove_line),
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = line.concept,
                                    onValueChange = { value ->
                                        viewModel.updateLine(index, line.copy(concept = value))
                                    },
                                    label = { Text(text = stringResource(id = R.string.quote_form_concept)) },
                                    isError = QuoteLineError.CONCEPT in errors,
                                    supportingText = if (QuoteLineError.CONCEPT in errors) {
                                        { Text(text = stringResource(id = R.string.quote_form_error_concept)) }
                                    } else {
                                        null
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(Radius.medium),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedTextField(
                                        value = line.quantityText,
                                        onValueChange = { value ->
                                            viewModel.updateLine(index, line.copy(quantityText = value))
                                        },
                                        label = { Text(text = stringResource(id = R.string.quote_form_quantity)) },
                                        isError = QuoteLineError.QUANTITY in errors,
                                        supportingText = if (QuoteLineError.QUANTITY in errors) {
                                            {
                                                Text(
                                                    text = stringResource(
                                                        id = R.string.quote_form_error_quantity,
                                                    ),
                                                )
                                            }
                                        } else {
                                            null
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        shape = RoundedCornerShape(Radius.medium),
                                        modifier = Modifier.weight(0.4f),
                                    )
                                    OutlinedTextField(
                                        value = line.unitPriceText,
                                        onValueChange = { value ->
                                            viewModel.updateLine(index, line.copy(unitPriceText = value))
                                        },
                                        label = { Text(text = stringResource(id = R.string.quote_form_unit_price)) },
                                        isError = QuoteLineError.PRICE in errors,
                                        supportingText = if (QuoteLineError.PRICE in errors) {
                                            {
                                                Text(
                                                    text = stringResource(
                                                        id = R.string.quote_form_error_price,
                                                    ),
                                                )
                                            }
                                        } else {
                                            null
                                        },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        shape = RoundedCornerShape(Radius.medium),
                                        modifier = Modifier.weight(0.6f),
                                    )
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = viewModel::addLine,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(text = stringResource(id = R.string.quote_form_add_line))
                        }
                    }
                }
            }

            item(key = "taxes") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = uiState.discountText,
                            onValueChange = viewModel::setDiscountText,
                            label = { Text(text = stringResource(id = R.string.quote_form_discount)) },
                            isError = uiState.discountError,
                            supportingText = {
                                Text(
                                    text = if (uiState.discountError) {
                                        stringResource(id = R.string.quote_form_error_discount)
                                    } else {
                                        stringResource(id = R.string.quote_form_discount_hint)
                                    },
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(Radius.medium),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = stringResource(id = R.string.quote_form_vat),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            QuoteMath.vatOptions.forEach { vat ->
                                FilterChip(
                                    selected = uiState.vatPercent == vat,
                                    onClick = {
                                        vatText = vat.toString()
                                        viewModel.setVatPercent(vat)
                                    },
                                    label = {
                                        Text(
                                            text = if (vat == 0) {
                                                stringResource(id = R.string.quote_form_vat_exempt)
                                            } else {
                                                stringResource(id = R.string.quote_form_vat_percent, vat)
                                            },
                                        )
                                    },
                                )
                            }
                        }
                        FreeValueField(
                            value = vatText,
                            onValueChange = { text ->
                                vatText = text
                                QuoteMath.parseVatPercent(text)?.let(viewModel::setVatPercent)
                            },
                            label = stringResource(id = R.string.free_quote_vat_label),
                            errorText = if (
                                vatText.isNotBlank() && QuoteMath.parseVatPercent(vatText) == null
                            ) {
                                stringResource(
                                    id = R.string.free_value_integer_range,
                                    QuoteMath.MIN_VAT_PERCENT,
                                    QuoteMath.MAX_VAT_PERCENT,
                                )
                            } else {
                                null
                            },
                        )
                        OutlinedTextField(
                            value = uiState.notes,
                            onValueChange = viewModel::setNotes,
                            label = { Text(text = stringResource(id = R.string.quote_form_notes)) },
                            minLines = 2,
                            shape = RoundedCornerShape(Radius.medium),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            item(key = "totals") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.quote_form_summary),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        PreviewLine(
                            label = stringResource(id = R.string.quote_detail_subtotal),
                            value = QuoteMath.formatCents(uiState.preview.subtotalCents),
                        )
                        if (uiState.preview.discountCents > 0L) {
                            val discount = uiState.discountText.toIntOrNull() ?: 0
                            PreviewLine(
                                label = stringResource(id = R.string.quote_detail_discount, discount),
                                value = "-${QuoteMath.formatCents(uiState.preview.discountCents)}",
                            )
                        }
                        PreviewLine(
                            label = if (uiState.vatPercent == 0) {
                                stringResource(id = R.string.quote_detail_vat_exempt)
                            } else {
                                stringResource(id = R.string.quote_detail_vat, uiState.vatPercent)
                            },
                            value = QuoteMath.formatCents(uiState.preview.taxCents),
                        )
                        PreviewLine(
                            label = stringResource(id = R.string.quote_detail_total),
                            value = QuoteMath.formatCents(uiState.preview.totalCents),
                            strong = true,
                        )
                    }
                }
            }

            item(key = "save") {
                Button(
                    onClick = viewModel::save,
                    enabled = !uiState.isSaving && uiState.savedId == null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(
                            id = if (uiState.isSaving) {
                                R.string.quote_form_saving
                            } else {
                                R.string.quote_form_save
                            },
                        ),
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = uiState.dateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis -> viewModel.setDate(millis) }
                        showDatePicker = false
                    },
                ) {
                    Text(text = stringResource(id = R.string.quote_form_date_accept))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showClients) {
        AlertDialog(
            onDismissRequest = { showClients = false },
            title = { Text(text = stringResource(id = R.string.quote_form_saved_clients_title)) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                ) {
                    if (uiState.savedClients.isEmpty()) {
                        Text(
                            text = stringResource(id = R.string.quote_form_saved_clients_empty),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    uiState.savedClients.forEach { client ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(
                                onClick = {
                                    viewModel.applyClient(client)
                                    showClients = false
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = client.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                    if (client.nif.isNotBlank()) {
                                        Text(
                                            text = client.nif,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                            IconButton(onClick = { viewModel.deleteSavedClient(client) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = stringResource(id = R.string.action_delete),
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showClients = false }) {
                    Text(text = stringResource(id = R.string.action_close))
                }
            },
        )
    }
}

@Composable
private fun PreviewLine(label: String, value: String, strong: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = if (strong) {
                MaterialTheme.typography.titleMedium
            } else {
                MaterialTheme.typography.bodyMedium
            },
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = if (strong) {
                MaterialTheme.typography.titleMedium
            } else {
                MaterialTheme.typography.bodyMedium
            },
            fontFamily = FontFamily.Monospace,
        )
    }
}

private fun formTitleRes(editing: Boolean, type: QuoteType): Int = when {
    editing && type == QuoteType.QUOTE -> R.string.quote_form_edit_quote
    editing -> R.string.quote_form_edit_receipt
    type == QuoteType.QUOTE -> R.string.quote_form_new_quote
    else -> R.string.quote_form_new_receipt
}

private fun QuoteFormNotice.messageRes(): Int = when (this) {
    QuoteFormNotice.CLIENT_SAVED -> R.string.quote_form_notice_client_saved
    QuoteFormNotice.CLIENT_NAME_MISSING -> R.string.quote_form_notice_client_missing
    QuoteFormNotice.DISCOUNT_INVALID -> R.string.quote_form_error_discount
    QuoteFormNotice.LINES_INVALID -> R.string.quote_form_error_lines
    QuoteFormNotice.SAVE_FAILED -> R.string.quote_form_notice_save_failed
}
