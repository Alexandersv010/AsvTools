package com.alexandersv010.asvtools.feature.images.resize

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Image
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.FreeValueField
import com.alexandersv010.asvtools.core.ui.components.FreeValueRules
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.feature.images.DetailRow
import com.alexandersv010.asvtools.feature.images.SectionCard
import com.alexandersv010.asvtools.feature.images.formatDimensions
import com.alexandersv010.asvtools.feature.images.formatFileSize
import com.alexandersv010.asvtools.feature.images.rememberStorageSaveGate
import com.alexandersv010.asvtools.feature.images.shareImage
import kotlin.math.roundToInt

/**
 * «Redimensionar y comprimir».
 *
 * Elige tamaño, formato y calidad, enseña el resultado calculado en memoria
 * (miniatura, dimensiones y peso) y guarda una copia nueva. Por defecto la
 * copia va sin metadatos y con la orientación ya corregida.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompressScreen(
    uiState: CompressUiState,
    onBack: () -> Unit,
    onImagePicked: (Uri) -> Unit,
    onModeChanged: (SizeMode) -> Unit,
    onPercentChanged: (Int) -> Unit,
    onMaxWidthChanged: (String) -> Unit,
    onWidthChanged: (String) -> Unit,
    onHeightChanged: (String) -> Unit,
    onKeepAspectChanged: (Boolean) -> Unit,
    onFormatChanged: (OutputFormat) -> Unit,
    onQualityChanged: (Int) -> Unit,
    onStripMetadataChanged: (Boolean) -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onShareHandled: () -> Unit,
    onNoticeShown: () -> Unit,
    onPermissionDenied: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val pickImage = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri -> if (uri != null) onImagePicked(uri) }

    val saveWithPermission = rememberStorageSaveGate(
        onProceed = onSave,
        onDenied = onPermissionDenied,
    )

    val shareChooserTitle = stringResource(id = R.string.compress_share_chooser)
    val shareErrorText = stringResource(id = R.string.compress_share_error)
    val mimeType = uiState.settings.format.mimeType

    LaunchedEffect(uiState.notice) {
        val notice = uiState.notice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(context.getString(notice.messageRes()))
        onNoticeShown()
    }

    LaunchedEffect(uiState.shareUri) {
        val uri = uiState.shareUri ?: return@LaunchedEffect
        val launched = shareImage(context, uri, mimeType, shareChooserTitle)
        onShareHandled()
        if (!launched) snackbarHostState.showSnackbar(shareErrorText)
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.compress_title)) },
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
                    text = stringResource(id = R.string.compress_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item(key = "source") {
                SourceCard(
                    uiState = uiState,
                    onPick = {
                        pickImage.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                )
            }

            if (uiState.hasImage) {
                item(key = "size") {
                    SizeCard(
                        uiState = uiState,
                        onModeChanged = onModeChanged,
                        onPercentChanged = onPercentChanged,
                        onMaxWidthChanged = onMaxWidthChanged,
                        onWidthChanged = onWidthChanged,
                        onHeightChanged = onHeightChanged,
                        onKeepAspectChanged = onKeepAspectChanged,
                    )
                }

                item(key = "format") {
                    FormatCard(
                        uiState = uiState,
                        onFormatChanged = onFormatChanged,
                        onQualityChanged = onQualityChanged,
                        onStripMetadataChanged = onStripMetadataChanged,
                    )
                }

                item(key = "preview") {
                    PreviewCard(uiState = uiState)
                }

                item(key = "actions") {
                    ActionButtons(
                        enabled = !uiState.isWorking,
                        isWorking = uiState.isWorking,
                        saved = uiState.saved,
                        onSave = saveWithPermission,
                        onShare = onShare,
                    )
                }
            }
        }
    }
}

@Composable
private fun SourceCard(
    uiState: CompressUiState,
    onPick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            val preview = uiState.preview
            val snapshot = uiState.snapshot
            when {
                preview != null -> Image(
                    bitmap = preview,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .clip(RoundedCornerShape(12.dp)),
                )

                uiState.isLoading -> Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    Text(
                        text = stringResource(id = R.string.images_loading),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                else -> Column(modifier = Modifier.fillMaxWidth()) {
                    Icon(
                        imageVector = Icons.Outlined.Image,
                        contentDescription = null,
                        modifier = Modifier.size(40.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(id = R.string.images_empty_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(id = R.string.compress_empty_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (snapshot != null) {
                Spacer(modifier = Modifier.height(8.dp))
                DetailRow(
                    label = stringResource(id = R.string.images_dimensions_label),
                    value = formatDimensions(snapshot.width, snapshot.height),
                )
                DetailRow(
                    label = stringResource(id = R.string.images_size_label),
                    value = formatFileSize(snapshot.fileSizeBytes),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Button(onClick = onPick, modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(
                        id = if (uiState.hasImage) R.string.images_change else R.string.images_pick,
                    ),
                )
            }
        }
    }
}

@Composable
private fun SizeCard(
    uiState: CompressUiState,
    onModeChanged: (SizeMode) -> Unit,
    onPercentChanged: (Int) -> Unit,
    onMaxWidthChanged: (String) -> Unit,
    onWidthChanged: (String) -> Unit,
    onHeightChanged: (String) -> Unit,
    onKeepAspectChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings = uiState.settings
    var percentText by rememberSaveable(settings.percent) {
        mutableStateOf(settings.percent.toString())
    }

    SectionCard(
        title = stringResource(id = R.string.compress_section_size),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SizeMode.entries.forEach { mode ->
                FilterChip(
                    selected = settings.mode == mode,
                    onClick = { onModeChanged(mode) },
                    label = { Text(text = modeLabel(mode)) },
                )
            }
        }

        when (settings.mode) {
            SizeMode.PERCENT -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(25, 50, 75).forEach { percent ->
                        FilterChip(
                            selected = settings.percent == percent,
                            onClick = {
                                percentText = percent.toString()
                                onPercentChanged(percent)
                            },
                            label = { Text(text = "$percent %") },
                        )
                    }
                }
                FreeValueField(
                    value = percentText,
                    onValueChange = { text ->
                        percentText = text
                        FreeValueRules.parseInteger(text, 1, 100)?.let(onPercentChanged)
                    },
                    label = stringResource(id = R.string.free_compress_percent_label),
                    errorText = if (
                        percentText.isNotBlank() &&
                        FreeValueRules.parseInteger(percentText, 1, 100) == null
                    ) {
                        stringResource(id = R.string.free_value_integer_range, 1, 100)
                    } else {
                        null
                    },
                    modifier = Modifier.padding(top = 8.dp),
                )
            }

            SizeMode.MAX_WIDTH -> {
                OutlinedTextField(
                    value = uiState.maxWidthText,
                    onValueChange = onMaxWidthChanged,
                    label = { Text(text = stringResource(id = R.string.compress_max_width_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                )
                Text(
                    text = stringResource(id = R.string.compress_max_width_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            SizeMode.FREE -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = uiState.widthText,
                        onValueChange = onWidthChanged,
                        label = { Text(text = stringResource(id = R.string.compress_width_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .padding(top = 8.dp),
                    )
                    OutlinedTextField(
                        value = uiState.heightText,
                        onValueChange = onHeightChanged,
                        label = { Text(text = stringResource(id = R.string.compress_height_label)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        enabled = !settings.keepAspect,
                        modifier = Modifier
                            .weight(1f)
                            .padding(top = 8.dp),
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Switch(
                        checked = settings.keepAspect,
                        onCheckedChange = onKeepAspectChanged,
                    )
                    Text(
                        text = stringResource(id = R.string.compress_keep_aspect),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun FormatCard(
    uiState: CompressUiState,
    onFormatChanged: (OutputFormat) -> Unit,
    onQualityChanged: (Int) -> Unit,
    onStripMetadataChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val settings = uiState.settings

    SectionCard(
        title = stringResource(id = R.string.compress_section_format),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            uiState.formats.forEach { format ->
                FilterChip(
                    selected = settings.format == format,
                    onClick = { onFormatChanged(format) },
                    label = { Text(text = formatLabel(format)) },
                )
            }
        }

        if (settings.format.isLossless) {
            Text(
                text = stringResource(id = R.string.compress_lossless_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        } else {
            Text(
                text = stringResource(
                    id = R.string.compress_quality,
                    settings.quality,
                ),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 12.dp),
            )
            Slider(
                value = settings.quality.toFloat(),
                onValueChange = { value -> onQualityChanged(value.roundToInt()) },
                valueRange = 40f..100f,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Switch(
                checked = settings.stripMetadata,
                onCheckedChange = onStripMetadataChanged,
            )
            Column(modifier = Modifier.padding(start = 8.dp)) {
                Text(
                    text = stringResource(id = R.string.compress_strip_metadata),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Text(
                    text = stringResource(id = R.string.compress_strip_metadata_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (!settings.stripMetadata) {
            Text(
                text = stringResource(id = R.string.compress_keep_metadata_warning),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun PreviewCard(
    uiState: CompressUiState,
    modifier: Modifier = Modifier,
) {
    SectionCard(
        title = stringResource(id = R.string.compress_section_preview),
        modifier = modifier,
    ) {
        val thumbnail = uiState.resultThumbnail
        if (thumbnail != null) {
            Image(
                bitmap = thumbnail,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 220.dp)
                    .padding(top = 8.dp)
                    .clip(RoundedCornerShape(12.dp)),
            )
            DetailRow(
                label = stringResource(id = R.string.images_dimensions_label),
                value = formatDimensions(uiState.resultWidth, uiState.resultHeight),
            )
            uiState.resultSizeBytes?.let { size ->
                DetailRow(
                    label = stringResource(id = R.string.compress_preview_size),
                    value = formatFileSize(size),
                )
            }
        } else {
            Text(
                text = stringResource(id = R.string.compress_preview_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        if (uiState.isPreviewing) {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
            )
        }

        Text(
            text = stringResource(id = R.string.compress_preview_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun ActionButtons(
    enabled: Boolean,
    isWorking: Boolean,
    saved: SavedCopy?,
    onSave: () -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (isWorking) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp))
                Text(
                    text = stringResource(id = R.string.compress_working),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        if (saved != null) {
            DetailRow(
                label = stringResource(id = R.string.compress_saved_file),
                value = saved.fileName,
            )
            DetailRow(
                label = stringResource(id = R.string.compress_saved_size),
                value = formatFileSize(saved.sizeBytes),
            )
        }

        Button(
            onClick = onSave,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(id = R.string.compress_save))
        }
        OutlinedButton(
            onClick = onShare,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(id = R.string.compress_share))
        }
        Text(
            text = stringResource(id = R.string.images_original_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun modeLabel(mode: SizeMode): String = when (mode) {
    SizeMode.PERCENT -> stringResource(id = R.string.compress_mode_percent)
    SizeMode.MAX_WIDTH -> stringResource(id = R.string.compress_mode_width)
    SizeMode.FREE -> stringResource(id = R.string.compress_mode_free)
}

@Composable
private fun formatLabel(format: OutputFormat): String = when (format) {
    OutputFormat.JPEG -> stringResource(id = R.string.compress_format_jpeg)
    OutputFormat.WEBP_LOSSY -> stringResource(id = R.string.compress_format_webp)
    OutputFormat.WEBP_LOSSLESS -> stringResource(id = R.string.compress_format_webp_lossless)
}

private fun CompressNotice.messageRes(): Int = when (this) {
    CompressNotice.SAVED -> R.string.compress_saved
    CompressNotice.SHARE_READY -> R.string.compress_share_ready
    CompressNotice.SHARE_FAILED -> R.string.compress_share_failed
    CompressNotice.FAILED -> R.string.compress_failed
    CompressNotice.NO_IMAGE -> R.string.compress_no_image
    CompressNotice.LOAD_FAILED -> R.string.compress_load_failed
    CompressNotice.PREVIEW_FAILED -> R.string.compress_preview_failed
    CompressNotice.PERMISSION_DENIED -> R.string.images_permission_denied
}
