package com.alexandersv010.asvtools.feature.codes.generator

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Button
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.feature.codes.scanner.QrIntents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val PREVIEW_SIZE_PX = 512
private const val PREVIEW_DEBOUNCE_MS = 120L

/**
 * Generador de QR.
 *
 * El formulario se valida en cada cambio y la previsualización se regenera con
 * un pequeño debounce en un hilo de fondo. Guardar escribe en Pictures/AsvTools
 * (MediaStore), compartir usa la caché del FileProvider y ambas acciones
 * registran el código en el historial.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QrGeneratorScreen(
    uiState: QrGeneratorUiState,
    onBack: () -> Unit,
    onOpenHistory: () -> Unit,
    onDraftChanged: (QrDraft) -> Unit,
    onErrorCorrectionChanged: (QrErrorCorrection) -> Unit,
    onImageSizeChanged: (QrImageSize) -> Unit,
    onCustomImageSizeChanged: (String) -> Unit,
    onSave: () -> Unit,
    onShare: () -> Unit,
    onShareHandled: () -> Unit,
    onNoticeShown: () -> Unit,
    onPermissionDenied: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val shareChooserTitle = stringResource(id = R.string.codes_generator_share_chooser)
    val shareErrorMessage = stringResource(id = R.string.codes_generator_share_error)
    val copiedMessage = stringResource(id = R.string.codes_copy_done)

    var preview by remember { mutableStateOf<ImageBitmap?>(null) }
    var tooLarge by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.payload, uiState.errorCorrection, uiState.imageSizePx) {
        val payload = uiState.payload
        preview = null
        tooLarge = false
        if (payload == null) return@LaunchedEffect

        delay(PREVIEW_DEBOUNCE_MS)
        runCatching {
            withContext(Dispatchers.Default) {
                QrEncoder.bitmap(payload, uiState.errorCorrection, PREVIEW_SIZE_PX)
            }
        }.onSuccess { bitmap ->
            preview = bitmap.asImageBitmap()
        }.onFailure { error ->
            tooLarge = error is QrTooLargeException
        }
    }

    LaunchedEffect(uiState.notice) {
        val notice = uiState.notice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(context.getString(notice.messageRes()))
        onNoticeShown()
    }

    LaunchedEffect(uiState.shareUri) {
        val uri = uiState.shareUri ?: return@LaunchedEffect
        val launched = QrIntents.shareImage(context, uri, shareChooserTitle)
        onShareHandled()
        if (!launched) snackbarHostState.showSnackbar(shareErrorMessage)
    }

    var showStorageDialog by rememberSaveable { mutableStateOf(false) }
    val storageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) onSave() else onPermissionDenied()
    }

    val requestSave: () -> Unit = {
        val needsPermission = Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
            ) != PackageManager.PERMISSION_GRANTED

        if (needsPermission) {
            showStorageDialog = true
        } else {
            onSave()
        }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.codes_generator_title)) },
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
                            contentDescription = stringResource(id = R.string.codes_open_history),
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
            item(key = "types") {
                QrTypeSelector(
                    selected = uiState.draft.type,
                    onSelected = { type -> onDraftChanged(uiState.draft.copy(type = type)) },
                )
            }

            item(key = "form") {
                QrDraftForm(
                    draft = uiState.draft,
                    validation = uiState.validation,
                    onDraftChanged = onDraftChanged,
                )
            }

            item(key = "settings") {
                QrSettingsSection(
                    errorCorrection = uiState.errorCorrection,
                    imageSize = uiState.imageSize,
                    customImageSizeText = uiState.customImageSizeText,
                    customImageSizePx = uiState.customImageSizePx,
                    customImageSizeInvalid = uiState.customImageSizeInvalid,
                    onErrorCorrectionChanged = onErrorCorrectionChanged,
                    onImageSizeChanged = onImageSizeChanged,
                    onCustomImageSizeChanged = onCustomImageSizeChanged,
                )
            }

            item(key = "preview") {
                QrPreviewCard(
                    preview = preview,
                    tooLarge = tooLarge,
                    validation = uiState.validation,
                    payload = uiState.payload,
                    label = uiState.label,
                    errorCorrection = uiState.errorCorrection,
                    imageSizePx = uiState.imageSizePx,
                )
            }

            item(key = "actions") {
                Button(
                    onClick = requestSave,
                    enabled = uiState.payload != null && !uiState.isSaving && !uiState.isSharing,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(
                            id = if (uiState.isSaving) {
                                R.string.codes_generator_saving
                            } else {
                                R.string.codes_generator_save
                            },
                        ),
                    )
                }
            }

            item(key = "secondary-actions") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onShare,
                        enabled = uiState.payload != null &&
                            !uiState.isSaving &&
                            !uiState.isSharing,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = stringResource(id = R.string.codes_action_share))
                    }
                    OutlinedButton(
                        onClick = {
                            val payload = uiState.payload ?: return@OutlinedButton
                            clipboard.setText(AnnotatedString(payload))
                            scope.launch { snackbarHostState.showSnackbar(copiedMessage) }
                        },
                        enabled = uiState.payload != null,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = stringResource(id = R.string.codes_action_copy))
                    }
                }
            }

            item(key = "hint") {
                Text(
                    text = stringResource(id = R.string.codes_generator_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (showStorageDialog) {
        AlertDialog(
            onDismissRequest = { showStorageDialog = false },
            title = { Text(stringResource(id = R.string.codes_generator_storage_title)) },
            text = { Text(stringResource(id = R.string.codes_generator_storage_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showStorageDialog = false
                        storageLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    },
                ) {
                    Text(stringResource(id = R.string.codes_permission_grant))
                }
            },
            dismissButton = {
                TextButton(onClick = { showStorageDialog = false }) {
                    Text(stringResource(id = R.string.codes_cancel))
                }
            },
        )
    }
}

private fun QrGeneratorNotice.messageRes(): Int = when (this) {
    QrGeneratorNotice.SAVED -> R.string.codes_generator_saved
    QrGeneratorNotice.SAVE_FAILED -> R.string.codes_generator_save_error
    QrGeneratorNotice.TOO_LARGE -> R.string.codes_generator_error_too_large
    QrGeneratorNotice.SHARED -> R.string.codes_generator_share_ready
    QrGeneratorNotice.SHARE_FAILED -> R.string.codes_generator_share_error
    QrGeneratorNotice.PERMISSION_DENIED -> R.string.codes_generator_permission_denied
}
