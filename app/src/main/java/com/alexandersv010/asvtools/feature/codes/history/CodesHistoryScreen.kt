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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.export.CsvExportEffects
import com.alexandersv010.asvtools.core.export.CsvExportUiState
import com.alexandersv010.asvtools.data.local.entity.QrGeneratedEntity
import com.alexandersv010.asvtools.data.local.entity.QrScanEntity
import com.alexandersv010.asvtools.feature.codes.generator.QrDraftType
import com.alexandersv010.asvtools.feature.codes.generator.labelRes
import com.alexandersv010.asvtools.feature.codes.scanner.BarcodeFormats
import com.alexandersv010.asvtools.feature.codes.scanner.QrContentType
import com.alexandersv010.asvtools.feature.codes.scanner.QrIntents
import com.alexandersv010.asvtools.feature.nfc.reader.formatNfcTimestamp

/**
 * Historial de Códigos con dos pestañas: lecturas y QR generados.
 *
 * En Escaneados se mantienen el filtro por tipo, el CSV y el borrado completo.
 * En Generados cada fila se puede reabrir en el generador, volver a compartir
 * como PNG o borrar con confirmación.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodesHistoryScreen(
    uiState: CodesHistoryUiState,
    exportState: CsvExportUiState,
    shareState: QrGeneratedShareState,
    onBack: () -> Unit,
    onFilterSelected: (QrContentType?) -> Unit,
    onOpenGenerated: (Long) -> Unit,
    onShareGenerated: (QrGeneratedEntity) -> Unit,
    onDeleteGenerated: (Long) -> Unit,
    onExportCsv: () -> Unit,
    onExportHandled: () -> Unit,
    onShareHandled: () -> Unit,
    onDeleteAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by rememberSaveable { mutableStateOf(0) }
    var showDeleteAllDialog by rememberSaveable { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<QrGeneratedEntity?>(null) }
    val generatedShareChooser = stringResource(id = R.string.codes_generator_share_chooser)
    val shareErrorMessage = stringResource(id = R.string.codes_generator_share_error)

    CsvExportEffects(
        exportState = exportState,
        snackbarHostState = snackbarHostState,
        onHandled = onExportHandled,
    )

    LaunchedEffect(shareState.uri) {
        val uri = shareState.uri ?: return@LaunchedEffect
        QrIntents.shareImage(context, uri, generatedShareChooser)
        onShareHandled()
    }

    LaunchedEffect(shareState.hasError) {
        if (!shareState.hasError) return@LaunchedEffect
        snackbarHostState.showSnackbar(shareErrorMessage)
        onShareHandled()
    }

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
                    if (selectedTab == 0) {
                        IconButton(
                            onClick = onExportCsv,
                            enabled = !exportState.isExporting && uiState.totalCount > 0,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.FileDownload,
                                contentDescription = stringResource(
                                    id = R.string.codes_history_export,
                                ),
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
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(stringResource(id = R.string.codes_history_tab_scanned)) },
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(stringResource(id = R.string.codes_history_tab_generated)) },
                )
            }

            if (selectedTab == 0) {
                ScannedContent(
                    uiState = uiState,
                    onFilterSelected = onFilterSelected,
                )
            } else {
                GeneratedContent(
                    generated = uiState.generated,
                    onOpen = onOpenGenerated,
                    onShare = onShareGenerated,
                    onDelete = { entity -> pendingDelete = entity },
                )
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

    pendingDelete?.let { entity ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(id = R.string.codes_history_delete_generated_title)) },
            text = { Text(stringResource(id = R.string.codes_history_delete_generated_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDelete = null
                        onDeleteGenerated(entity.id)
                    },
                ) {
                    Text(stringResource(id = R.string.codes_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(stringResource(id = R.string.codes_cancel))
                }
            },
        )
    }
}

@Composable
private fun ScannedContent(
    uiState: CodesHistoryUiState,
    onFilterSelected: (QrContentType?) -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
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

@Composable
private fun GeneratedContent(
    generated: List<QrGeneratedEntity>,
    onOpen: (Long) -> Unit,
    onShare: (QrGeneratedEntity) -> Unit,
    onDelete: (QrGeneratedEntity) -> Unit,
) {
    if (generated.isEmpty()) {
        CodesHistoryEmpty(
            text = stringResource(id = R.string.codes_history_generated_empty),
            hint = stringResource(id = R.string.codes_history_generated_empty_hint),
        )
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(
            items = generated,
            key = { entity -> entity.id },
        ) { entity ->
            GeneratedRow(
                entity = entity,
                onOpen = { onOpen(entity.id) },
                onShare = { onShare(entity) },
                onDelete = { onDelete(entity) },
            )
        }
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
private fun GeneratedRow(
    entity: QrGeneratedEntity,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    val type = runCatching { QrDraftType.valueOf(entity.type) }.getOrDefault(QrDraftType.TEXT)

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = entity.label,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = formatNfcTimestamp(entity.timestamp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = stringResource(id = type.labelRes()),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
                Text(
                    text = stringResource(
                        id = R.string.codes_history_generated_ecc,
                        entity.errorCorrection,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = entity.value,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onOpen) {
                    Text(stringResource(id = R.string.codes_history_generated_open))
                }
                TextButton(onClick = onShare) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = null,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(stringResource(id = R.string.codes_action_share))
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = stringResource(
                            id = R.string.codes_history_generated_delete,
                        ),
                    )
                }
            }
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
