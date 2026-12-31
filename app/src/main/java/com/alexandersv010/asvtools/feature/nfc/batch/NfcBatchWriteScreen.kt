package com.alexandersv010.asvtools.feature.nfc.batch

import android.nfc.NfcAdapter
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Nfc
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import com.alexandersv010.asvtools.feature.nfc.findComponentActivity
import com.alexandersv010.asvtools.feature.nfc.openNfcSettings
import com.alexandersv010.asvtools.feature.nfc.reader.NfcMessageCard
import com.alexandersv010.asvtools.feature.nfc.reader.NfcWaitingCard
import com.alexandersv010.asvtools.feature.nfc.writer.NfcWriteConfirmation
import com.alexandersv010.asvtools.feature.nfc.writer.NfcWriteDraft
import com.alexandersv010.asvtools.feature.nfc.writer.NfcWriteForegroundDispatch
import com.alexandersv010.asvtools.feature.nfc.writer.NfcWriteForm
import com.alexandersv010.asvtools.feature.nfc.writer.NfcWritePreviewCard
import com.alexandersv010.asvtools.feature.nfc.writer.NfcWriteProgressCard
import com.alexandersv010.asvtools.feature.nfc.writer.NfcWriteTypeSelector
import com.alexandersv010.asvtools.feature.nfc.writer.nfcWriteFailureMessage

/**
 * Escritura NFC por lotes.
 *
 * Reutiliza el formulario, la previsualización, el lector de etiquetas en
 * primer plano y el escritor NDEF del escritor de una sola etiqueta. Solo
 * añade la cuenta de etiquetas, el botón de detener y el resumen por etiqueta.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NfcBatchWriteScreen(
    uiState: NfcBatchUiState,
    onBack: () -> Unit,
    onOpenHistory: () -> Unit,
    onDraftChanged: (NfcWriteDraft) -> Unit,
    onTotalChanged: (String) -> Unit,
    onStartBatch: () -> Unit,
    onStopBatch: () -> Unit,
    onRestartBatch: () -> Unit,
    onBackToForm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findComponentActivity() }
    val adapter = remember(context) { NfcAdapter.getDefaultAdapter(context) }
    val hasNfc = adapter != null
    var nfcEnabled by remember { mutableStateOf(adapter?.isEnabled == true) }
    val lifecycleOwner = LocalLifecycleOwner.current

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        nfcEnabled = adapter?.isEnabled == true
    }

    NfcWriteForegroundDispatch(
        adapter = adapter,
        activity = activity,
        listening = uiState.phase == NfcBatchPhase.WAITING,
        lifecycleOwner = lifecycleOwner,
    )

    var showConfirmation by rememberSaveable { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(uiState.phase) {
        if (uiState.phase != NfcBatchPhase.FORM) showConfirmation = false
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.nfc_batch_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenHistory) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = stringResource(
                                id = R.string.nfc_writer_history_action,
                            ),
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
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!hasNfc) {
                item(key = "nfc-batch-no-hardware") {
                    NfcMessageCard(
                        title = stringResource(id = R.string.nfc_writer_no_hardware_title),
                        body = stringResource(id = R.string.nfc_writer_no_hardware_body),
                    )
                }
            } else if (!nfcEnabled) {
                item(key = "nfc-batch-disabled") {
                    NfcMessageCard(
                        title = stringResource(id = R.string.nfc_writer_disabled_title),
                        body = stringResource(id = R.string.nfc_writer_disabled_body),
                    )
                }
                item(key = "nfc-batch-open-settings") {
                    Button(
                        onClick = { context.openNfcSettings() },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Nfc,
                            contentDescription = null,
                        )
                        Text(
                            text = stringResource(id = R.string.nfc_reader_open_settings),
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
                if (uiState.phase == NfcBatchPhase.WAITING) {
                    item(key = "nfc-batch-disabled-stop") {
                        TextButton(onClick = onStopBatch, modifier = Modifier.fillMaxWidth()) {
                            Text(text = stringResource(id = R.string.nfc_batch_stop))
                        }
                    }
                }
            } else {
                when (uiState.phase) {
                    NfcBatchPhase.FORM -> {
                        item(key = "nfc-batch-intro") {
                            Text(
                                text = stringResource(id = R.string.nfc_batch_intro),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        item(key = "nfc-batch-types") {
                            NfcWriteTypeSelector(
                                selected = uiState.draft.type,
                                enabled = true,
                                onSelected = { type ->
                                    onDraftChanged(uiState.draft.copy(type = type))
                                },
                            )
                        }
                        item(key = "nfc-batch-form") {
                            NfcWriteForm(
                                draft = uiState.draft,
                                validation = uiState.validation,
                                enabled = true,
                                onDraftChanged = onDraftChanged,
                            )
                        }
                        item(key = "nfc-batch-total") {
                            val totalError = uiState.totalError
                            OutlinedTextField(
                                value = uiState.totalText,
                                onValueChange = onTotalChanged,
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                isError = totalError != null,
                                label = { Text(text = stringResource(id = R.string.nfc_batch_total_label)) },
                                supportingText = {
                                    Text(
                                        text = stringResource(
                                            id = totalError?.messageRes() ?: R.string.nfc_batch_total_hint,
                                        ),
                                    )
                                },
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Number,
                                    imeAction = ImeAction.Done,
                                ),
                            )
                        }
                        item(key = "nfc-batch-preview") {
                            NfcWritePreviewCard(preview = uiState.preview)
                        }
                        item(key = "nfc-batch-start") {
                            Button(
                                onClick = { showConfirmation = true },
                                enabled = uiState.preview != null,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(text = stringResource(id = R.string.nfc_batch_start))
                            }
                        }
                    }

                    NfcBatchPhase.WAITING -> {
                        item(key = "nfc-batch-waiting") {
                            NfcWaitingCard(
                                isReading = false,
                                title = stringResource(id = R.string.nfc_batch_waiting_title),
                                body = stringResource(
                                    id = R.string.nfc_batch_waiting_body,
                                    uiState.completed,
                                    uiState.total,
                                ),
                                action = {
                                    OutlinedButton(onClick = onStopBatch) {
                                        Text(text = stringResource(id = R.string.nfc_batch_stop))
                                    }
                                },
                            )
                        }
                        if (uiState.items.isNotEmpty()) {
                            item(key = "nfc-batch-partial") {
                                NfcBatchSummaryCard(
                                    items = uiState.items,
                                    summary = uiState.summary,
                                    title = stringResource(id = R.string.nfc_batch_progress_title),
                                    showActions = false,
                                    onRestart = onRestartBatch,
                                    onBackToForm = onBackToForm,
                                )
                            }
                        }
                    }

                    NfcBatchPhase.WRITING -> item(key = "nfc-batch-writing") {
                        NfcWriteProgressCard()
                    }

                    NfcBatchPhase.SUMMARY -> item(key = "nfc-batch-summary") {
                        NfcBatchSummaryCard(
                            items = uiState.items,
                            summary = uiState.summary,
                            title = stringResource(
                                id = if (uiState.stopped) {
                                    R.string.nfc_batch_summary_stopped
                                } else {
                                    R.string.nfc_batch_summary_title
                                },
                            ),
                            showActions = true,
                            onRestart = onRestartBatch,
                            onBackToForm = onBackToForm,
                        )
                    }
                }
            }
        }
    }

    val preview = uiState.preview
    if (showConfirmation && preview != null) {
        ModalBottomSheet(
            onDismissRequest = { showConfirmation = false },
            sheetState = sheetState,
        ) {
            NfcWriteConfirmation(
                draft = uiState.draft,
                preview = preview,
                lockAfterWrite = false,
                onConfirm = {
                    showConfirmation = false
                    onStartBatch()
                },
                onDismiss = { showConfirmation = false },
            )
        }
    }
}

@Composable
private fun NfcBatchSummaryCard(
    items: List<NfcBatchItem>,
    summary: NfcBatchSummary,
    title: String,
    showActions: Boolean,
    onRestart: () -> Unit,
    onBackToForm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(
                    id = R.string.nfc_batch_summary_counts,
                    summary.written,
                    summary.readOnly,
                    summary.failed,
                ),
                style = MaterialTheme.typography.bodyMedium,
            )

            if (items.isEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(id = R.string.nfc_batch_summary_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Spacer(modifier = Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items.forEach { item ->
                        NfcBatchItemRow(item = item)
                    }
                }
            }

            if (showActions) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(onClick = onRestart, modifier = Modifier.fillMaxWidth()) {
                    Text(text = stringResource(id = R.string.nfc_batch_again))
                }
                TextButton(onClick = onBackToForm, modifier = Modifier.fillMaxWidth()) {
                    Text(text = stringResource(id = R.string.nfc_batch_back_to_form))
                }
            }
        }
    }
}

@Composable
private fun NfcBatchItemRow(item: NfcBatchItem) {
    val statusColor = when (item.status) {
        NfcBatchStatus.WRITTEN -> MaterialTheme.colorScheme.primary
        NfcBatchStatus.READ_ONLY -> MaterialTheme.colorScheme.tertiary
        NfcBatchStatus.FAILED -> MaterialTheme.colorScheme.error
    }
    val empty = stringResource(id = R.string.nfc_value_empty)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(id = R.string.nfc_batch_item_label, item.index),
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(
                    text = item.uid.ifBlank { empty },
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(
                text = stringResource(id = item.status.labelRes()),
                style = MaterialTheme.typography.labelLarge,
                color = statusColor,
            )
        }
        if (item.status == NfcBatchStatus.FAILED) {
            Text(
                text = nfcWriteFailureMessage(item.outcome),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        if (!item.historySaved) {
            Text(
                text = stringResource(id = R.string.nfc_write_history_error),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    }
}

@StringRes
private fun NfcBatchStatus.labelRes(): Int = when (this) {
    NfcBatchStatus.WRITTEN -> R.string.nfc_batch_status_written
    NfcBatchStatus.READ_ONLY -> R.string.nfc_batch_status_read_only
    NfcBatchStatus.FAILED -> R.string.nfc_batch_status_failed
}

@StringRes
private fun NfcBatchTotalError.messageRes(): Int = when (this) {
    NfcBatchTotalError.EMPTY -> R.string.nfc_batch_total_empty
    NfcBatchTotalError.RANGE -> R.string.nfc_batch_total_range
}
