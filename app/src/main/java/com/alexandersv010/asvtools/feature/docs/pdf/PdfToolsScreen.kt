package com.alexandersv010.asvtools.feature.docs.pdf

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.ui.components.AsvChip
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar

/** Utilidades de PDF: unir, separar, comprimir y pasar a JPG. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PdfToolsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PdfToolsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val pickMultiple = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris -> viewModel.addMergeFiles(uris) }
    val pickSingle = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) viewModel.pickSingle(uri) }
    val createDocument = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri -> viewModel.onSaveUri(uri) }
    val openTree = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri -> viewModel.onFolderUri(uri) }

    val pendingSave = uiState.pendingSave
    LaunchedEffect(pendingSave?.id) {
        if (pendingSave != null) createDocument.launch(pendingSave.fileName)
    }
    val pendingFolder = uiState.pendingFolder
    LaunchedEffect(pendingFolder?.id) {
        if (pendingFolder != null) openTree.launch(null)
    }

    val noticeMessage = when (uiState.notice) {
        PdfToolsNotice.PICK_FAILED -> stringResource(id = R.string.pdf_tools_notice_pick_failed)
        PdfToolsNotice.NO_FILE -> stringResource(id = R.string.pdf_tools_notice_no_file)
        PdfToolsNotice.NO_FILES -> stringResource(id = R.string.pdf_tools_notice_no_files)
        PdfToolsNotice.INVALID_RANGE -> stringResource(id = R.string.pdf_tools_notice_invalid_range)
        PdfToolsNotice.MERGE_DONE -> stringResource(id = R.string.pdf_tools_notice_merge_done)
        PdfToolsNotice.COMPRESS_DONE -> stringResource(id = R.string.pdf_tools_notice_compress_done)
        PdfToolsNotice.SPLIT_DONE -> stringResource(id = R.string.pdf_tools_notice_split_done)
        PdfToolsNotice.JPG_DONE -> stringResource(id = R.string.pdf_tools_notice_jpg_done)
        PdfToolsNotice.FAILED -> stringResource(id = R.string.pdf_tools_notice_failed)
        PdfToolsNotice.CANCELLED -> stringResource(id = R.string.pdf_tools_notice_cancelled)
        null -> null
    }
    LaunchedEffect(uiState.notice, noticeMessage) {
        val message = noticeMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearNotice()
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.pdf_tools_title)) },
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "pdf-tools-modes") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(id = R.string.pdf_tools_intro),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PdfToolMode.entries.forEach { mode ->
                            AsvChip(
                                label = stringResource(id = mode.labelRes()),
                                selected = uiState.mode == mode,
                                onClick = { viewModel.setMode(mode) },
                                enabled = !uiState.busy,
                            )
                        }
                    }
                }
            }

            item(key = "pdf-tools-mode-intro") {
                Text(
                    text = stringResource(id = uiState.mode.introRes()),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            when (uiState.mode) {
                PdfToolMode.MERGE -> {
                    item(key = "pdf-merge-pick") {
                        Button(
                            onClick = { pickMultiple.launch(arrayOf("application/pdf")) },
                            enabled = !uiState.busy,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(text = stringResource(id = R.string.pdf_tools_add_files))
                        }
                    }
                    if (uiState.mergeFiles.isEmpty()) {
                        item(key = "pdf-merge-empty") {
                            Text(
                                text = stringResource(id = R.string.pdf_tools_merge_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = uiState.mergeFiles,
                            key = { index, file -> "$index-${file.uriString}" },
                        ) { index, file ->
                            PdfFileRow(
                                file = file,
                                position = index + 1,
                                total = uiState.mergeFiles.size,
                                enabled = !uiState.busy,
                                onUp = { viewModel.moveMergeUp(index) },
                                onDown = { viewModel.moveMergeDown(index) },
                                onRemove = { viewModel.removeMergeFile(index) },
                            )
                        }
                    }
                    item(key = "pdf-merge-action") {
                        Button(
                            onClick = viewModel::requestMerge,
                            enabled = uiState.mergeFiles.isNotEmpty() && !uiState.busy,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(text = stringResource(id = R.string.pdf_tools_merge_action))
                        }
                    }
                }

                PdfToolMode.SPLIT -> {
                    item(key = "pdf-split-pick") {
                        SinglePdfPicker(
                            file = uiState.singleFile,
                            enabled = !uiState.busy,
                            onPick = { pickSingle.launch(arrayOf("application/pdf")) },
                            onClear = viewModel::clearSingle,
                        )
                    }
                    item(key = "pdf-split-ranges") {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            OutlinedTextField(
                                value = uiState.rangeText,
                                onValueChange = viewModel::setRangeText,
                                label = { Text(text = stringResource(id = R.string.pdf_tools_ranges_label)) },
                                placeholder = { Text(text = stringResource(id = R.string.pdf_tools_ranges_placeholder)) },
                                singleLine = true,
                                isError = !uiState.rangeValid,
                                enabled = !uiState.busy,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text(
                                text = stringResource(
                                    id = if (uiState.rangeValid) {
                                        R.string.pdf_tools_ranges_hint
                                    } else {
                                        R.string.pdf_tools_ranges_error
                                    },
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (uiState.rangeValid) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.error
                                },
                            )
                        }
                    }
                    item(key = "pdf-split-action") {
                        Button(
                            onClick = viewModel::requestSplit,
                            enabled = uiState.singleFile != null && uiState.rangeValid &&
                                !uiState.busy,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(text = stringResource(id = R.string.pdf_tools_split_action))
                        }
                    }
                }

                PdfToolMode.COMPRESS -> {
                    item(key = "pdf-compress-pick") {
                        SinglePdfPicker(
                            file = uiState.singleFile,
                            enabled = !uiState.busy,
                            onPick = { pickSingle.launch(arrayOf("application/pdf")) },
                            onClear = viewModel::clearSingle,
                        )
                    }
                    item(key = "pdf-compress-quality") {
                        PdfQualityPicker(
                            quality = uiState.quality,
                            enabled = !uiState.busy,
                            onQuality = viewModel::setQuality,
                        )
                    }
                    item(key = "pdf-compress-action") {
                        Button(
                            onClick = viewModel::requestCompress,
                            enabled = uiState.singleFile != null && !uiState.busy,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(text = stringResource(id = R.string.pdf_tools_compress_action))
                        }
                    }
                    item(key = "pdf-compress-note") {
                        Text(
                            text = stringResource(id = R.string.pdf_tools_compress_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                PdfToolMode.TO_JPG -> {
                    item(key = "pdf-jpg-pick") {
                        SinglePdfPicker(
                            file = uiState.singleFile,
                            enabled = !uiState.busy,
                            onPick = { pickSingle.launch(arrayOf("application/pdf")) },
                            onClear = viewModel::clearSingle,
                        )
                    }
                    item(key = "pdf-jpg-quality") {
                        PdfQualityPicker(
                            quality = uiState.quality,
                            enabled = !uiState.busy,
                            onQuality = viewModel::setQuality,
                        )
                    }
                    item(key = "pdf-jpg-action") {
                        Button(
                            onClick = viewModel::requestJpg,
                            enabled = uiState.singleFile != null && !uiState.busy,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(text = stringResource(id = R.string.pdf_tools_jpg_action))
                        }
                    }
                    item(key = "pdf-jpg-note") {
                        Text(
                            text = stringResource(id = R.string.pdf_tools_jpg_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (uiState.busy) {
                item(key = "pdf-tools-busy") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp))
                            Text(
                                text = if (uiState.progressTotal > 0) {
                                    stringResource(
                                        id = R.string.pdf_tools_progress,
                                        uiState.progressDone,
                                        uiState.progressTotal,
                                    )
                                } else {
                                    stringResource(id = R.string.pdf_tools_working)
                                },
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        if (uiState.progressTotal > 0) {
                            LinearProgressIndicator(
                                progress = {
                                    uiState.progressDone.toFloat() / uiState.progressTotal
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            item(key = "pdf-tools-note") {
                Text(
                    text = stringResource(id = R.string.pdf_tools_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SinglePdfPicker(
    file: PdfToolFile?,
    enabled: Boolean,
    onPick: () -> Unit,
    onClear: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            onClick = onPick,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = stringResource(
                    id = if (file == null) R.string.pdf_tools_pick_file else R.string.pdf_tools_change_file,
                ),
            )
        }
        if (file != null) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = file.name,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = stringResource(
                                id = R.string.pdf_tools_file_details,
                                file.pageCount,
                                formatPdfSize(file.sizeBytes),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = onClear, enabled = enabled) {
                        Text(text = stringResource(id = R.string.pdf_tools_clear))
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfFileRow(
    file: PdfToolFile,
    position: Int,
    total: Int,
    enabled: Boolean,
    onUp: () -> Unit,
    onDown: () -> Unit,
    onRemove: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "$position",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.width(24.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(
                        id = R.string.pdf_tools_file_details,
                        file.pageCount,
                        formatPdfSize(file.sizeBytes),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onUp, enabled = enabled && position > 1) {
                Icon(
                    imageVector = Icons.Outlined.ArrowUpward,
                    contentDescription = stringResource(id = R.string.pdf_tools_move_up),
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(onClick = onDown, enabled = enabled && position < total) {
                Icon(
                    imageVector = Icons.Outlined.ArrowDownward,
                    contentDescription = stringResource(id = R.string.pdf_tools_move_down),
                    modifier = Modifier.size(20.dp),
                )
            }
            IconButton(onClick = onRemove, enabled = enabled) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(id = R.string.pdf_tools_remove_file),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun PdfQualityPicker(
    quality: PdfOutputQuality,
    enabled: Boolean,
    onQuality: (PdfOutputQuality) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = stringResource(id = R.string.pdf_tools_quality_label),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PdfOutputQuality.entries.forEach { option ->
                AsvChip(
                    label = stringResource(id = option.labelRes()),
                    selected = quality == option,
                    onClick = { onQuality(option) },
                    enabled = enabled,
                )
            }
        }
    }
}

private fun PdfToolMode.labelRes(): Int = when (this) {
    PdfToolMode.MERGE -> R.string.pdf_tools_mode_merge
    PdfToolMode.SPLIT -> R.string.pdf_tools_mode_split
    PdfToolMode.COMPRESS -> R.string.pdf_tools_mode_compress
    PdfToolMode.TO_JPG -> R.string.pdf_tools_mode_jpg
}

private fun PdfToolMode.introRes(): Int = when (this) {
    PdfToolMode.MERGE -> R.string.pdf_tools_intro_merge
    PdfToolMode.SPLIT -> R.string.pdf_tools_intro_split
    PdfToolMode.COMPRESS -> R.string.pdf_tools_intro_compress
    PdfToolMode.TO_JPG -> R.string.pdf_tools_intro_jpg
}

private fun PdfOutputQuality.labelRes(): Int = when (this) {
    PdfOutputQuality.LOW -> R.string.pdf_tools_quality_low
    PdfOutputQuality.MEDIUM -> R.string.pdf_tools_quality_medium
    PdfOutputQuality.HIGH -> R.string.pdf_tools_quality_high
}
