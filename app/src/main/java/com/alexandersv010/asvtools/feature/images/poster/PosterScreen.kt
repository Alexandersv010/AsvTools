package com.alexandersv010.asvtools.feature.images.poster

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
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
import java.util.Locale

/** Póster en varias hojas: origen, rejilla, vista previa del plano y PDF. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosterScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PosterViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val pickImage = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) viewModel.pickImage(uri) }
    val pickPdf = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) viewModel.pickPdf(uri) }
    val createDocument = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf"),
    ) { uri -> if (uri != null) viewModel.saveToUri(uri) }

    val noticeMessage = when (uiState.notice) {
        PosterNotice.SOURCE_FAILED -> stringResource(id = R.string.poster_notice_source_failed)
        PosterNotice.INVALID -> stringResource(id = R.string.poster_notice_invalid)
        PosterNotice.GENERATED -> stringResource(id = R.string.poster_notice_generated)
        PosterNotice.FAILED -> stringResource(id = R.string.poster_notice_failed)
        PosterNotice.SAVED -> stringResource(id = R.string.poster_notice_saved)
        PosterNotice.SAVE_FAILED -> stringResource(id = R.string.poster_notice_save_failed)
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
                title = { Text(text = stringResource(id = R.string.poster_title)) },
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
        val plan = uiState.plan
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "poster-intro") {
                Text(
                    text = stringResource(id = R.string.poster_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item(key = "poster-source") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.poster_source_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { pickImage.launch(arrayOf("image/*")) },
                                enabled = !uiState.generating,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(text = stringResource(id = R.string.poster_pick_image))
                            }
                            OutlinedButton(
                                onClick = { pickPdf.launch(arrayOf("application/pdf")) },
                                enabled = !uiState.generating,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(text = stringResource(id = R.string.poster_pick_pdf))
                            }
                        }
                        if (uiState.loadingSource) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp))
                                Text(
                                    text = stringResource(id = R.string.poster_loading),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                        if (uiState.hasSource) {
                            Text(
                                text = uiState.sourceName,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (uiState.sourceKind == PosterSourceKind.PDF && uiState.pdfPageCount > 0) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    TextButton(
                                        onClick = viewModel::previousPdfPage,
                                        enabled = uiState.pdfPageIndex > 0 && !uiState.loadingSource,
                                    ) {
                                        Text(text = stringResource(id = R.string.poster_prev_page))
                                    }
                                    Text(
                                        text = stringResource(
                                            id = R.string.poster_pdf_page,
                                            uiState.pdfPageIndex + 1,
                                            uiState.pdfPageCount,
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    TextButton(
                                        onClick = viewModel::nextPdfPage,
                                        enabled = uiState.pdfPageIndex < uiState.pdfPageCount - 1 &&
                                            !uiState.loadingSource,
                                    ) {
                                        Text(text = stringResource(id = R.string.poster_next_page))
                                    }
                                }
                            }
                        } else if (!uiState.loadingSource) {
                            Text(
                                text = stringResource(id = R.string.poster_source_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item(key = "poster-format") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.poster_format_title),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AsvChip(
                                label = stringResource(id = R.string.poster_page_a4),
                                selected = uiState.settings.pageSize == PosterPageSize.A4,
                                onClick = { viewModel.setPageSize(PosterPageSize.A4) },
                            )
                            AsvChip(
                                label = stringResource(id = R.string.poster_page_letter),
                                selected = uiState.settings.pageSize == PosterPageSize.LETTER,
                                onClick = { viewModel.setPageSize(PosterPageSize.LETTER) },
                            )
                            AsvChip(
                                label = stringResource(id = R.string.poster_mode_grid),
                                selected = uiState.settings.mode == PosterGridMode.GRID,
                                onClick = { viewModel.setMode(PosterGridMode.GRID) },
                            )
                            AsvChip(
                                label = stringResource(id = R.string.poster_mode_scale),
                                selected = uiState.settings.mode == PosterGridMode.SCALE,
                                onClick = { viewModel.setMode(PosterGridMode.SCALE) },
                            )
                        }
                        if (uiState.settings.mode == PosterGridMode.GRID) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                PosterNumberField(
                                    label = stringResource(id = R.string.poster_rows),
                                    value = uiState.rowsText,
                                    onValueChange = viewModel::setRows,
                                    keyboardType = KeyboardType.Number,
                                    modifier = Modifier.weight(1f),
                                )
                                PosterNumberField(
                                    label = stringResource(id = R.string.poster_cols),
                                    value = uiState.colsText,
                                    onValueChange = viewModel::setCols,
                                    keyboardType = KeyboardType.Number,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        } else {
                            PosterNumberField(
                                label = stringResource(id = R.string.poster_scale),
                                value = uiState.scaleText,
                                onValueChange = viewModel::setScale,
                                keyboardType = KeyboardType.Decimal,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PosterNumberField(
                                label = stringResource(id = R.string.poster_overlap),
                                value = uiState.overlapText,
                                onValueChange = viewModel::setOverlap,
                                keyboardType = KeyboardType.Decimal,
                                modifier = Modifier.weight(1f),
                            )
                            PosterNumberField(
                                label = stringResource(id = R.string.poster_margin),
                                value = uiState.marginText,
                                onValueChange = viewModel::setMargin,
                                keyboardType = KeyboardType.Decimal,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        PosterSwitch(
                            label = stringResource(id = R.string.poster_cut_marks),
                            checked = uiState.settings.cutMarks,
                            onCheckedChange = viewModel::setCutMarks,
                        )
                        PosterSwitch(
                            label = stringResource(id = R.string.poster_labels),
                            checked = uiState.settings.labels,
                            onCheckedChange = viewModel::setLabels,
                        )
                        if (uiState.invalid) {
                            Text(
                                text = stringResource(id = R.string.poster_invalid),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }

            if (plan != null && uiState.hasSource) {
                item(key = "poster-plan") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(id = R.string.poster_plan_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = stringResource(
                                    id = R.string.poster_plan_summary,
                                    plan.sheetCount,
                                    plan.cols,
                                    plan.rows,
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text(
                                text = stringResource(
                                    id = R.string.poster_plan_size,
                                    formatCm(plan.posterWidthMm),
                                    formatCm(plan.posterHeightMm),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            SheetPlanPreview(plan = plan)
                        }
                    }
                }
            }

            item(key = "poster-actions") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = viewModel::generate,
                        enabled = uiState.hasSource && !uiState.generating && !uiState.invalid &&
                            !uiState.loadingSource,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = stringResource(id = R.string.poster_generate))
                    }
                    if (uiState.generating) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp))
                            Text(
                                text = stringResource(
                                    id = R.string.poster_generating,
                                    uiState.progressDone,
                                    uiState.progressTotal.coerceAtLeast(1),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        LinearProgressIndicator(
                            progress = {
                                if (uiState.progressTotal > 0) {
                                    uiState.progressDone.toFloat() / uiState.progressTotal
                                } else {
                                    0f
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    val output = uiState.output
                    if (output != null) {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = stringResource(id = R.string.poster_ready_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = stringResource(
                                        id = R.string.poster_ready_body,
                                        output.pageCount,
                                        formatSize(output.sizeBytes),
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Button(
                                    onClick = { createDocument.launch(output.fileName) },
                                    enabled = !uiState.saving,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(text = stringResource(id = R.string.poster_save))
                                }
                                Text(
                                    text = stringResource(id = R.string.poster_saved_note),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            item(key = "poster-note") {
                Text(
                    text = stringResource(id = R.string.poster_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SheetPlanPreview(
    plan: PosterPlan,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        repeat(plan.rows) { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                repeat(plan.cols) { col ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio((plan.pageWidthMm / plan.pageHeightMm).toFloat())
                            .background(
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(3.dp),
                            )
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outline,
                                shape = RoundedCornerShape(3.dp),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "${row + 1}·${col + 1}",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PosterNumberField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(text = label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier,
    )
}

@Composable
private fun PosterSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

private fun formatCm(mm: Double): String = String.format(Locale("es", "ES"), "%.1f", mm / 10.0)

private fun formatSize(bytes: Long): String = when {
    bytes >= 1_048_576 -> String.format(Locale("es", "ES"), "%.1f MB", bytes / 1_048_576.0)
    bytes >= 1_024 -> String.format(Locale("es", "ES"), "%.0f kB", bytes / 1_024.0)
    else -> "$bytes B"
}
