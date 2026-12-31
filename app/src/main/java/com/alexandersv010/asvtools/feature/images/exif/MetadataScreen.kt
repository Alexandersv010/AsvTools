package com.alexandersv010.asvtools.feature.images.exif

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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.HideImage
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.feature.images.DetailRow
import com.alexandersv010.asvtools.feature.images.SectionCard
import com.alexandersv010.asvtools.feature.images.formatDimensions
import com.alexandersv010.asvtools.feature.images.formatFileSize
import com.alexandersv010.asvtools.feature.images.rememberStorageSaveGate
import com.alexandersv010.asvtools.feature.images.shareImage

/**
 * «Limpiar metadatos».
 *
 * Enseña lo que lleva la foto, deja elegir qué quitar y guarda una copia nueva
 * en `Pictures/AsvTools`; el original no se toca. La selección de fotos usa el
 * selector del sistema, sin permisos de almacenamiento.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MetadataScreen(
    uiState: MetadataUiState,
    onBack: () -> Unit,
    onImagePicked: (Uri) -> Unit,
    onToggleField: (ExifField) -> Unit,
    onRemoveAllChanged: (Boolean) -> Unit,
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

    val shareChooserTitle = stringResource(id = R.string.metadata_share_chooser)
    val shareErrorText = stringResource(id = R.string.metadata_share_error)

    LaunchedEffect(uiState.notice) {
        val notice = uiState.notice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(context.getString(notice.messageRes()))
        onNoticeShown()
    }

    LaunchedEffect(uiState.shareUri) {
        val uri = uiState.shareUri ?: return@LaunchedEffect
        val launched = shareImage(context, uri, "image/jpeg", shareChooserTitle)
        onShareHandled()
        if (!launched) snackbarHostState.showSnackbar(shareErrorText)
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.metadata_title)) },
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
                    text = stringResource(id = R.string.metadata_intro),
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

            val snapshot = uiState.snapshot
            if (snapshot != null) {
                item(key = "file") {
                    SectionCard(title = stringResource(id = R.string.images_source_label)) {
                        DetailRow(
                            label = stringResource(id = R.string.images_dimensions_label),
                            value = formatDimensions(snapshot.width, snapshot.height),
                        )
                        DetailRow(
                            label = stringResource(id = R.string.images_size_label),
                            value = formatFileSize(snapshot.fileSizeBytes),
                        )
                        snapshot.displayName?.let { name ->
                            DetailRow(
                                label = stringResource(id = R.string.metadata_label_file_name),
                                value = name,
                            )
                        }
                    }
                }

                item(key = "metadata") {
                    MetadataCard(snapshot = snapshot)
                }

                item(key = "remove") {
                    RemoveCard(
                        uiState = uiState,
                        onToggleField = onToggleField,
                        onRemoveAllChanged = onRemoveAllChanged,
                    )
                }

                item(key = "result") {
                    ResultCard(
                        snapshot = snapshot,
                        cleaned = uiState.cleaned,
                    )
                }

                item(key = "actions") {
                    ActionButtons(
                        enabled = !uiState.isWorking,
                        isWorking = uiState.isWorking,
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
    uiState: MetadataUiState,
    onPick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            val preview = uiState.preview
            when {
                preview != null -> Image(
                    bitmap = preview,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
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
                        imageVector = Icons.Outlined.HideImage,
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
                        text = stringResource(id = R.string.images_empty_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Start,
                    )
                }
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
private fun MetadataCard(
    snapshot: ExifSnapshot,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val date = formatExifDate(snapshot.dateTimeOriginal)
    val exposure = snapshot.exposureTime?.let { value -> "$value s" }
    val focal = snapshot.focalLength?.let { value -> "$value mm" }
    val aperture = formatAperture(snapshot.aperture)
    val mapUrl = snapshot.openStreetMapUrl()

    SectionCard(
        title = stringResource(id = R.string.metadata_section_metadata),
        modifier = modifier,
    ) {
        val hasAny = listOfNotNull(
            date,
            snapshot.cameraLabel,
            snapshot.software,
            snapshot.iso,
            exposure,
            focal,
            aperture,
        ).isNotEmpty()

        if (!hasAny) {
            Text(
                text = stringResource(id = R.string.metadata_none),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        date?.let { DetailRow(label = stringResource(id = R.string.metadata_label_date), value = it) }
        snapshot.cameraLabel?.let {
            DetailRow(label = stringResource(id = R.string.metadata_label_camera), value = it)
        }
        snapshot.software?.let {
            DetailRow(label = stringResource(id = R.string.metadata_label_software), value = it)
        }
        DetailRow(
            label = stringResource(id = R.string.metadata_label_orientation),
            value = orientationLabel(snapshot.orientation),
        )
        snapshot.iso?.let {
            DetailRow(label = stringResource(id = R.string.metadata_label_iso), value = it)
        }
        exposure?.let {
            DetailRow(label = stringResource(id = R.string.metadata_label_exposure), value = it)
        }
        focal?.let {
            DetailRow(label = stringResource(id = R.string.metadata_label_focal), value = it)
        }
        aperture?.let {
            DetailRow(label = stringResource(id = R.string.metadata_label_aperture), value = it)
        }
        DetailRow(
            label = stringResource(id = R.string.metadata_label_location),
            value = snapshot.coordinatesLabel()
                ?: stringResource(id = R.string.metadata_no_location),
        )

        if (mapUrl != null) {
            TextButton(
                onClick = {
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, mapUrl.toUri()))
                    }
                },
            ) {
                Text(text = stringResource(id = R.string.metadata_open_map))
            }
        }
    }
}

@Composable
private fun RemoveCard(
    uiState: MetadataUiState,
    onToggleField: (ExifField) -> Unit,
    onRemoveAllChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val removeAll = uiState.removeAll
    val locationSelected = removeAll || ExifField.LOCATION in uiState.selectedFields

    SectionCard(
        title = stringResource(id = R.string.metadata_section_remove),
        modifier = modifier,
    ) {
        RemoveFieldRow(
            checked = locationSelected,
            enabled = !removeAll,
            title = stringResource(id = R.string.metadata_remove_location),
            body = stringResource(id = R.string.metadata_remove_location_body),
            onCheckedChange = { onToggleField(ExifField.LOCATION) },
        )
        RemoveFieldRow(
            checked = removeAll || ExifField.DATE_TIME in uiState.selectedFields,
            enabled = !removeAll,
            title = stringResource(id = R.string.metadata_remove_date),
            body = stringResource(id = R.string.metadata_remove_date_body),
            onCheckedChange = { onToggleField(ExifField.DATE_TIME) },
        )
        RemoveFieldRow(
            checked = removeAll || ExifField.DEVICE in uiState.selectedFields,
            enabled = !removeAll,
            title = stringResource(id = R.string.metadata_remove_device),
            body = stringResource(id = R.string.metadata_remove_device_body),
            onCheckedChange = { onToggleField(ExifField.DEVICE) },
        )
        RemoveFieldRow(
            checked = removeAll || ExifField.SOFTWARE in uiState.selectedFields,
            enabled = !removeAll,
            title = stringResource(id = R.string.metadata_remove_software),
            body = stringResource(id = R.string.metadata_remove_software_body),
            onCheckedChange = { onToggleField(ExifField.SOFTWARE) },
        )

        if (locationSelected) {
            Text(
                text = stringResource(id = R.string.metadata_remove_location_warning),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

        RemoveFieldRow(
            checked = removeAll,
            enabled = true,
            title = stringResource(id = R.string.metadata_remove_all),
            body = stringResource(id = R.string.metadata_remove_all_body),
            onCheckedChange = onRemoveAllChanged,
        )

        Text(
            text = stringResource(id = R.string.metadata_orientation_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun RemoveFieldRow(
    checked: Boolean,
    enabled: Boolean,
    title: String,
    body: String,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
        )
        Column(modifier = Modifier.padding(start = 4.dp, top = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = if (enabled) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ResultCard(
    snapshot: ExifSnapshot,
    cleaned: CleanedCopy?,
    modifier: Modifier = Modifier,
) {
    if (cleaned == null) return

    SectionCard(
        title = stringResource(id = R.string.metadata_section_result),
        modifier = modifier,
    ) {
        DetailRow(
            label = stringResource(id = R.string.metadata_result_file),
            value = cleaned.fileName,
        )
        DetailRow(
            label = stringResource(id = R.string.metadata_result_before),
            value = formatFileSize(snapshot.fileSizeBytes),
        )
        DetailRow(
            label = stringResource(id = R.string.metadata_result_after),
            value = formatFileSize(cleaned.sizeBytes),
        )
        Text(
            text = stringResource(id = R.string.metadata_result_note),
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
                    text = stringResource(id = R.string.metadata_working),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        Button(
            onClick = onSave,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(id = R.string.metadata_save))
        }
        OutlinedButton(
            onClick = onShare,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(id = R.string.metadata_share))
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
private fun orientationLabel(orientation: Int): String = when (orientation) {
    2, 4, 5, 7 -> stringResource(id = R.string.metadata_orientation_mirrored)
    3 -> stringResource(id = R.string.metadata_orientation_rotated_180)
    6 -> stringResource(id = R.string.metadata_orientation_rotated_90)
    8 -> stringResource(id = R.string.metadata_orientation_rotated_270)
    else -> stringResource(id = R.string.metadata_orientation_normal)
}

private fun MetadataNotice.messageRes(): Int = when (this) {
    MetadataNotice.SAVED -> R.string.metadata_saved
    MetadataNotice.SHARE_READY -> R.string.metadata_share_ready
    MetadataNotice.SHARE_FAILED -> R.string.metadata_share_failed
    MetadataNotice.FAILED -> R.string.metadata_failed
    MetadataNotice.NO_IMAGE -> R.string.metadata_no_image
    MetadataNotice.LOAD_FAILED -> R.string.metadata_load_failed
    MetadataNotice.PERMISSION_DENIED -> R.string.images_permission_denied
}
