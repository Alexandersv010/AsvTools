package com.alexandersv010.asvtools.feature.clients.quotes

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.ui.components.EmptyState
import kotlinx.coroutines.launch

/** Detalle de un presupuesto o recibo: estado, PDF, resumen, duplicar y borrar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuoteDetailScreen(
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onDuplicated: (Long) -> Unit,
    onDeleted: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: QuoteDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val shareChooserTitle = stringResource(id = R.string.quotes_share_chooser)
    val copiedText = stringResource(id = R.string.quote_detail_copied)
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState.notice) {
        val notice = uiState.notice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(context.getString(notice.messageRes()))
        viewModel.onNoticeShown()
    }

    LaunchedEffect(uiState.sharePdf?.uri) {
        val pdf = uiState.sharePdf ?: return@LaunchedEffect
        val launched = shareQuotePdf(context, pdf.uri, shareChooserTitle)
        if (launched) viewModel.onShareHandled() else viewModel.onShareFailed()
    }

    LaunchedEffect(uiState.duplicatedId) {
        val newId = uiState.duplicatedId ?: return@LaunchedEffect
        viewModel.onDuplicatedHandled()
        onDuplicated(newId)
    }

    LaunchedEffect(uiState.deleted) {
        if (uiState.deleted) onDeleted()
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.quote_detail_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    if (uiState.document != null) {
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = stringResource(id = R.string.quote_detail_delete),
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        if (uiState.isLoading) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(innerPadding),
            )
            return@Scaffold
        }
        if (uiState.notFound || uiState.document == null) {
            EmptyState(
                text = stringResource(id = R.string.quote_detail_not_found),
                modifier = Modifier.padding(innerPadding),
                actionLabel = stringResource(id = R.string.action_back),
                onAction = onBack,
            )
            return@Scaffold
        }

        val document = uiState.document!!
        val totals = uiState.totals ?: QuoteTotals(0, 0, 0, 0, 0)
        val summary = QuoteMath.summaryText(document, totals, uiState.business)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (uiState.isWorking) {
                item(key = "working") {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }

            item(key = "header") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "${QuoteMath.typeLabel(document.type)} · ${document.code}",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = stringResource(
                                id = R.string.quote_detail_date,
                                QuoteMath.formatDate(document.dateMillis),
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (uiState.business.name.isNotBlank()) {
                            Text(
                                text = stringResource(id = R.string.quote_detail_business) +
                                    ": " + uiState.business.name +
                                    if (uiState.business.nif.isNotBlank()) {
                                        " · NIF ${uiState.business.nif}"
                                    } else {
                                        ""
                                    },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            text = stringResource(id = R.string.quote_detail_status),
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            QuoteStatus.entries.forEach { status ->
                                FilterChip(
                                    selected = document.status == status,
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
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.quote_detail_client),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = document.clientName.ifBlank {
                                stringResource(id = R.string.quotes_no_client)
                            },
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        if (document.clientNif.isNotBlank()) {
                            Text(
                                text = "NIF: ${document.clientNif}",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        if (document.clientAddress.isNotBlank()) {
                            Text(
                                text = document.clientAddress,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item(key = "lines") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.quote_detail_lines),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        document.lines.forEach { line ->
                            val quantity = QuoteMath.parseQuantityOrNull(line.quantity)
                            Column {
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    Text(
                                        text = line.concept,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = QuoteMath.formatCents(QuoteMath.lineTotalCents(line)),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontFamily = FontFamily.Monospace,
                                    )
                                }
                                Text(
                                    text = "${quantity?.let { QuoteMath.formatQuantity(it) } ?: line.quantity} × " +
                                        QuoteMath.formatCents(line.unitPriceCents),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        HorizontalDivider()
                        TotalLine(
                            label = stringResource(id = R.string.quote_detail_subtotal),
                            value = QuoteMath.formatCents(totals.subtotalCents),
                        )
                        if (totals.discountCents > 0L) {
                            TotalLine(
                                label = stringResource(
                                    id = R.string.quote_detail_discount,
                                    document.discountPercent,
                                ),
                                value = "-${QuoteMath.formatCents(totals.discountCents)}",
                            )
                        }
                        TotalLine(
                            label = if (document.vatPercent == 0) {
                                stringResource(id = R.string.quote_detail_vat_exempt)
                            } else {
                                stringResource(id = R.string.quote_detail_vat, document.vatPercent)
                            },
                            value = QuoteMath.formatCents(totals.taxCents),
                        )
                        TotalLine(
                            label = stringResource(id = R.string.quote_detail_total),
                            value = QuoteMath.formatCents(totals.totalCents),
                            strong = true,
                        )
                    }
                }
            }

            if (document.notes.isNotBlank()) {
                item(key = "notes") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = stringResource(id = R.string.quote_detail_notes),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(text = document.notes, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            item(key = "actions") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = { onEdit(document.id) },
                        enabled = !uiState.isWorking,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = stringResource(id = R.string.quote_detail_edit))
                    }
                    OutlinedButton(
                        onClick = viewModel::exportPdf,
                        enabled = !uiState.isWorking,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = stringResource(id = R.string.quote_detail_share_pdf))
                    }
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(summary))
                            scope.launch { snackbarHostState.showSnackbar(copiedText) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = stringResource(id = R.string.quote_detail_copy))
                    }
                    OutlinedButton(
                        onClick = viewModel::duplicate,
                        enabled = !uiState.isWorking,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = stringResource(id = R.string.quote_detail_duplicate))
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(text = stringResource(id = R.string.quote_detail_delete_title)) },
            text = {
                val code = uiState.document?.code.orEmpty()
                Text(text = stringResource(id = R.string.quote_detail_delete_body, code))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.delete()
                    },
                ) {
                    Text(text = stringResource(id = R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun TotalLine(label: String, value: String, strong: Boolean = false) {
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

private fun shareQuotePdf(context: Context, uri: Uri, chooserTitle: String): Boolean {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    return runCatching { context.startActivity(Intent.createChooser(send, chooserTitle)) }.isSuccess
}

private fun QuoteDetailNotice.messageRes(): Int = when (this) {
    QuoteDetailNotice.PDF_FAILED -> R.string.quote_notice_pdf_failed
    QuoteDetailNotice.DUPLICATE_FAILED -> R.string.quote_notice_duplicate_failed
    QuoteDetailNotice.DELETE_FAILED -> R.string.quote_notice_delete_failed
    QuoteDetailNotice.STATUS_SAVED -> R.string.quote_notice_status_saved
    QuoteDetailNotice.STATUS_FAILED -> R.string.quote_notice_status_failed
}
