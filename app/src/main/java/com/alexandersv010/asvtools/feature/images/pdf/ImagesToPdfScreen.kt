package com.alexandersv010.asvtools.feature.images.pdf

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Close
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.feature.images.DetailRow
import com.alexandersv010.asvtools.feature.images.SectionCard
import com.alexandersv010.asvtools.feature.images.formatFileSize
import com.alexandersv010.asvtools.feature.images.rememberStorageSaveGate

/** Varias imágenes a un PDF con orden, tamaño, ajuste y calidad. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ImagesToPdfScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ImagesToPdfViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val shareChooserTitle = stringResource(id = R.string.images_pdf_share_chooser)

    val pickImages = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(ImagesToPdfMath.MAX_PAGES),
    ) { uris -> viewModel.addImages(uris) }

    val saveWithPermission = rememberStorageSaveGate(
        onProceed = viewModel::saveCopy,
        onDenied = viewModel::onPermissionDenied,
    )

    LaunchedEffect(uiState.notice) {
        val notice = uiState.notice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(context.getString(notice.messageRes()))
        viewModel.onNoticeShown()
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.images_pdf_title)) },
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
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "intro") {
                Text(
                    text = stringResource(id = R.string.images_pdf_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item(key = "pick") {
                Button(
                    onClick = {
                        pickImages.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    enabled = !uiState.isAdding && !uiState.isGenerating &&
                        uiState.pages.size < ImagesToPdfMath.MAX_PAGES,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(
                            id = if (uiState.pages.isEmpty()) {
                                R.string.images_pdf_pick
                            } else {
                                R.string.images_pdf_add
                            },
                        ),
                    )
                }
            }

            if (uiState.isAdding) {
                item(key = "adding") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp))
                        Text(
                            text = stringResource(id = R.string.images_pdf_adding),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }

            if (uiState.pages.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = stringResource(id = R.string.images_pdf_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                item(key = "pages-title") {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(id = R.string.images_pdf_pages_title, uiState.pages.size),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = stringResource(id = R.string.images_pdf_pages_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                itemsIndexed(
                    items = uiState.pages,
                    key = { index, page -> "$index-${page.uriString}" },
                ) { index, page ->
                    PageRow(
                        index = index,
                        total = uiState.pages.size,
                        page = page,
                        enabled = !uiState.isGenerating,
                        onMoveUp = { viewModel.moveUp(index) },
                        onMoveDown = { viewModel.moveDown(index) },
                        onRemove = { viewModel.remove(index) },
                    )
                }

                item(key = "settings") {
                    PdfSettingsCard(
                        uiState = uiState,
                        enabled = !uiState.isGenerating,
                        onPageFormat = viewModel::setPageFormat,
                        onCustomWidth = viewModel::setCustomPageWidth,
                        onCustomHeight = viewModel::setCustomPageHeight,
                        onFit = viewModel::setFit,
                        onQuality = viewModel::setQuality,
                    )
                }

                item(key = "generate") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (uiState.isGenerating) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text(
                                text = stringResource(
                                    id = R.string.images_pdf_progress,
                                    uiState.progressDone,
                                    uiState.progressTotal,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Button(
                            onClick = viewModel::generate,
                            enabled = !uiState.isGenerating && !uiState.isSaving,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(text = stringResource(id = R.string.images_pdf_generate))
                        }
                    }
                }

                uiState.generated?.let { generated ->
                    item(key = "result") {
                        SectionCard(title = stringResource(id = R.string.images_pdf_ready)) {
                            DetailRow(
                                label = stringResource(id = R.string.images_pdf_file),
                                value = generated.fileName,
                            )
                            DetailRow(
                                label = stringResource(id = R.string.images_size_label),
                                value = formatFileSize(generated.sizeBytes),
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = saveWithPermission,
                                    enabled = !uiState.isSaving,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(text = stringResource(id = R.string.images_pdf_save))
                                }
                                OutlinedButton(
                                    onClick = {
                                        val launched = sharePdf(context, generated.uri, shareChooserTitle)
                                        if (!launched) viewModel.onShareFailed()
                                    },
                                    enabled = !uiState.isSaving,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(text = stringResource(id = R.string.action_share))
                                }
                            }
                            Text(
                                text = stringResource(id = R.string.images_pdf_saved_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                    }
                }
            }

            item(key = "limit") {
                Text(
                    text = stringResource(id = R.string.images_pdf_limit, ImagesToPdfMath.MAX_PAGES),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PageRow(
    index: Int,
    total: Int,
    page: PdfPageItem,
    enabled: Boolean,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val thumbnail = page.thumbnail
            if (thumbnail != null) {
                Image(
                    bitmap = thumbnail,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(8.dp)),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(id = R.string.images_pdf_page_number, index + 1),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = page.name,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (page.width > 0 && page.height > 0) {
                    Text(
                        text = "${page.width} × ${page.height}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            IconButton(onClick = onMoveUp, enabled = enabled && index > 0) {
                Icon(
                    imageVector = Icons.Outlined.ArrowUpward,
                    contentDescription = stringResource(id = R.string.images_pdf_move_up),
                )
            }
            IconButton(onClick = onMoveDown, enabled = enabled && index < total - 1) {
                Icon(
                    imageVector = Icons.Outlined.ArrowDownward,
                    contentDescription = stringResource(id = R.string.images_pdf_move_down),
                )
            }
            IconButton(onClick = onRemove, enabled = enabled) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(id = R.string.images_pdf_remove),
                )
            }
        }
    }
}

@Composable
private fun PdfSettingsCard(
    uiState: ImagesToPdfUiState,
    enabled: Boolean,
    onPageFormat: (PdfPageFormat) -> Unit,
    onCustomWidth: (String) -> Unit,
    onCustomHeight: (String) -> Unit,
    onFit: (PdfImageFit) -> Unit,
    onQuality: (PdfImageQuality) -> Unit,
) {
    SectionCard(title = stringResource(id = R.string.images_pdf_settings_title)) {
        Text(
            text = stringResource(id = R.string.images_pdf_page_size),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(top = 8.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PdfPageFormat.entries.forEach { format ->
                FilterChip(
                    selected = uiState.customPageSize == null && uiState.pageFormat == format,
                    onClick = { onPageFormat(format) },
                    enabled = enabled,
                    label = {
                        Text(
                            text = when (format) {
                                PdfPageFormat.A4 -> stringResource(id = R.string.images_pdf_size_a4)
                                PdfPageFormat.LETTER -> stringResource(id = R.string.images_pdf_size_letter)
                            },
                        )
                    },
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = uiState.customWidthText,
                onValueChange = onCustomWidth,
                label = { Text(text = stringResource(id = R.string.images_pdf_custom_width)) },
                singleLine = true,
                enabled = enabled,
                isError = uiState.customSizeInvalid,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
            )
            OutlinedTextField(
                value = uiState.customHeightText,
                onValueChange = onCustomHeight,
                label = { Text(text = stringResource(id = R.string.images_pdf_custom_height)) },
                singleLine = true,
                enabled = enabled,
                isError = uiState.customSizeInvalid,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
            )
        }
        Text(
            text = if (uiState.customSizeInvalid) {
                stringResource(id = R.string.free_value_pdf_size)
            } else {
                stringResource(id = R.string.images_pdf_custom_hint)
            },
            style = MaterialTheme.typography.bodySmall,
            color = if (uiState.customSizeInvalid) {
                MaterialTheme.colorScheme.error
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )

        Text(
            text = stringResource(id = R.string.images_pdf_fit_label),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(top = 8.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PdfImageFit.entries.forEach { fit ->
                FilterChip(
                    selected = uiState.fit == fit,
                    onClick = { onFit(fit) },
                    enabled = enabled,
                    label = {
                        Text(
                            text = when (fit) {
                                PdfImageFit.FIT -> stringResource(id = R.string.images_pdf_fit)
                                PdfImageFit.FILL -> stringResource(id = R.string.images_pdf_fill)
                            },
                        )
                    },
                )
            }
        }
        Text(
            text = stringResource(
                id = if (uiState.fit == PdfImageFit.FIT) {
                    R.string.images_pdf_fit_hint
                } else {
                    R.string.images_pdf_fill_hint
                },
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Text(
            text = stringResource(id = R.string.images_pdf_quality_label),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(top = 8.dp),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PdfImageQuality.entries.forEach { quality ->
                FilterChip(
                    selected = uiState.quality == quality,
                    onClick = { onQuality(quality) },
                    enabled = enabled,
                    label = {
                        Text(
                            text = when (quality) {
                                PdfImageQuality.LOW -> stringResource(id = R.string.images_pdf_quality_low)
                                PdfImageQuality.MEDIUM -> stringResource(id = R.string.images_pdf_quality_medium)
                                PdfImageQuality.HIGH -> stringResource(id = R.string.images_pdf_quality_high)
                            },
                        )
                    },
                )
            }
        }
    }
}

private fun sharePdf(context: Context, uri: Uri, chooserTitle: String): Boolean {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    return runCatching { context.startActivity(Intent.createChooser(send, chooserTitle)) }.isSuccess
}

private fun PdfNotice.messageRes(): Int = when (this) {
    PdfNotice.LIMIT_REACHED -> R.string.images_pdf_limit_reached
    PdfNotice.LOAD_FAILED -> R.string.images_pdf_load_failed
    PdfNotice.NO_PAGES -> R.string.images_pdf_no_pages
    PdfNotice.FAILED -> R.string.images_pdf_failed
    PdfNotice.SAVED -> R.string.images_pdf_saved
    PdfNotice.SAVE_FAILED -> R.string.images_pdf_save_failed
    PdfNotice.PERMISSION_DENIED -> R.string.images_permission_denied
}
