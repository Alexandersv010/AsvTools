package com.alexandersv010.asvtools.feature.codes.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.export.CsvExportEffects
import com.alexandersv010.asvtools.core.export.CsvExportUiState
import com.alexandersv010.asvtools.data.local.entity.QrScanEntity
import com.alexandersv010.asvtools.feature.codes.scanner.BarcodeFormats
import com.alexandersv010.asvtools.feature.codes.scanner.QrContentType
import com.alexandersv010.asvtools.feature.nfc.reader.formatNfcTimestamp

/** Historial de códigos leídos, con filtro por tipo, borrado y CSV. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodesHistoryScreen(
    uiState: CodesHistoryUiState,
    exportState: CsvExportUiState,
    onBack: () -> Unit,
    onFilterSelected: (QrContentType?) -> Unit,
    onExportCsv: () -> Unit,
    onExportHandled: () -> Unit,
    onDeleteAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showDeleteAllDialog by rememberSaveable { mutableStateOf(false) }

    CsvExportEffects(
        exportState = exportState,
        snackbarHostState = snackbarHostState,
        onHandled = onExportHandled,
    )

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.codes_history_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onExportCsv,
                        enabled = !exportState.isExporting && uiState.totalCount > 0,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FileDownload,
                            contentDescription = stringResource(id = R.string.codes_history_export),
                        )
                    }
                    IconButton(
                        onClick = { showDeleteAllDialog = true },
                        enabled = uiState.totalCount > 0,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(
                                id = R.string.codes_history_delete_all,
                            ),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when {
                uiState.isLoading -> CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                )

                uiState.isError -> CodesHistoryEmpty(
                    text = stringResource(id = R.string.codes_history_error),
                    hint = null,
                )

                uiState.totalCount == 0 -> CodesHistoryEmpty(
                    text = stringResource(id = R.string.codes_history_empty),
                    hint = stringResource(id = R.string.codes_history_empty_hint),
                )

                else -> Column(modifier = Modifier.fillMaxSize()) {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        item(key = "all") {
                            FilterChip(
                                selected = uiState.filter == null,
                                onClick = { onFilterSelected(null) },
                                label = { Text(stringResource(id = R.string.codes_filter_all)) },
                            )
                        }
                        items(
                            items = uiState.availableTypes,
                            key = { type -> type.name },
                        ) { type ->
                            FilterChip(
                                selected = uiState.filter == type,
                                onClick = { onFilterSelected(type) },
                                label = { Text(stringResource(id = type.labelRes)) },
                            )
                        }
                    }

                    if (uiState.scans.isEmpty()) {
                        CodesHistoryEmpty(
                            text = stringResource(id = R.string.codes_history_empty_filtered),
                            hint = null,
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                top = 4.dp,
                                end = 16.dp,
                                bottom = 16.dp,
                            ),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(
                                items = uiState.scans,
                                key = { scan -> scan.id },
                            ) { scan ->
                                CodesHistoryRow(scan = scan)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteAllDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAllDialog = false },
            title = { Text(stringResource(id = R.string.codes_history_delete_all_title)) },
            text = { Text(stringResource(id = R.string.codes_history_delete_all_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteAllDialog = false
                        onDeleteAll()
                    },
                ) {
                    Text(stringResource(id = R.string.codes_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllDialog = false }) {
                    Text(stringResource(id = R.string.codes_cancel))
                }
            },
        )
    }
}

@Composable
private fun CodesHistoryRow(scan: QrScanEntity) {
    val type = QrContentType.fromName(scan.detectedType)

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = type?.let { stringResource(id = it.labelRes) }
                            ?: stringResource(id = R.string.codes_type_text),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                Text(
                    text = formatNfcTimestamp(scan.timestamp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = BarcodeFormats.labelOf(scan.format),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = scan.value,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CodesHistoryEmpty(text: String, hint: String?) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
            )
            if (hint != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
