package com.alexandersv010.asvtools.feature.codes.barcode

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.onColor
import com.alexandersv010.asvtools.core.ui.components.FreeValueField
import com.alexandersv010.asvtools.core.ui.components.Notice
import com.alexandersv010.asvtools.feature.codes.generator.QrImageSize
import com.alexandersv010.asvtools.feature.codes.generator.QrImageSizeRules
import com.alexandersv010.asvtools.feature.codes.scanner.QrIntents
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

private const val PREVIEW_WIDTH_PX = 900
private const val PREVIEW_DEBOUNCE_MS = 120L

/** Generador de códigos de barras con vista previa, PNG y compartir. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BarcodeGeneratorScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BarcodeGeneratorViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val shareChooserTitle = stringResource(id = R.string.codes_action_share)

    var preview by remember { mutableStateOf<ImageBitmap?>(null) }
    var encodeFailed by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.encoded, uiState.type) {
        val encoded = uiState.encoded
        preview = null
        encodeFailed = false
        if (encoded == null) return@LaunchedEffect
        delay(PREVIEW_DEBOUNCE_MS)
        runCatching {
            withContext(Dispatchers.Default) {
                BarcodeEncoder.bitmap(encoded, uiState.type, PREVIEW_WIDTH_PX)
            }
        }.onSuccess { bitmap -> preview = bitmap.asImageBitmap() }
            .onFailure { encodeFailed = true }
    }

    LaunchedEffect(uiState.notice) {
        val notice = uiState.notice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(context.getString(notice.messageRes()))
        viewModel.onNoticeShown()
    }

    LaunchedEffect(uiState.shareUri) {
        val uri = uiState.shareUri ?: return@LaunchedEffect
        val launched = QrIntents.shareImage(context, uri, shareChooserTitle)
        viewModel.onShareHandled()
        if (!launched) {
            snackbarHostState.showSnackbar(context.getString(R.string.codes_generator_share_error))
        }
    }

    var showStorageDialog by rememberSaveable { mutableStateOf(false) }
    val storageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) viewModel.savePng() else viewModel.onPermissionDenied()
    }
    val requestSave: () -> Unit = {
        val needsPermission = Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
            ) != PackageManager.PERMISSION_GRANTED
        if (needsPermission) showStorageDialog = true else viewModel.savePng()
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.barcode_title)) },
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
            item(key = "formats") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(id = R.string.barcode_format_label),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        BarcodeType.entries.forEach { type ->
                            FilterChip(
                                selected = uiState.type == type,
                                onClick = { viewModel.setType(type) },
                                label = { Text(text = formatLabel(type)) },
                            )
                        }
                    }
                }
            }

            item(key = "content") {
                OutlinedTextField(
                    value = uiState.content,
                    onValueChange = viewModel::setContent,
                    label = { Text(text = stringResource(id = R.string.barcode_content_label)) },
                    isError = uiState.validation != null || encodeFailed,
                    supportingText = {
                        val error = uiState.validation
                        Text(
                            text = if (error != null) {
                                stringResource(id = error.messageRes())
                            } else {
                                "${uiState.type.hint} ${stringResource(id = R.string.barcode_content_hint)}"
                            },
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item(key = "settings") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(id = R.string.barcode_show_text),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Text(
                                    text = stringResource(id = R.string.barcode_show_text_body),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = uiState.showText,
                                onCheckedChange = viewModel::setShowText,
                            )
                        }
                        Text(
                            text = stringResource(id = R.string.codes_generator_size_label),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            QrImageSize.entries.forEach { size ->
                                FilterChip(
                                    selected = uiState.customImageSizePx == null &&
                                        uiState.imageSize == size,
                                    onClick = { viewModel.setImageSize(size) },
                                    label = { Text("${size.pixels} px") },
                                )
                            }
                        }
                        FreeValueField(
                            value = uiState.customImageSizeText,
                            onValueChange = viewModel::onCustomImageSizeChanged,
                            label = stringResource(id = R.string.free_qr_size_label),
                            errorText = if (uiState.customImageSizeInvalid) {
                                stringResource(
                                    id = R.string.free_value_integer_range,
                                    QrImageSizeRules.MIN_PX,
                                    QrImageSizeRules.MAX_PX,
                                )
                            } else {
                                null
                            },
                        )
                    }
                }
            }

            item(key = "preview") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.barcode_preview_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White)
                                .padding(12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                preview != null -> Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Image(
                                        bitmap = preview!!,
                                        contentDescription = stringResource(
                                            id = R.string.barcode_preview_a11y,
                                        ),
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    if (uiState.showText) {
                                        Text(
                                            text = uiState.encoded.orEmpty(),
                                            color = onColor(Color.White),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontFamily = FontFamily.Monospace,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(top = 4.dp),
                                        )
                                    }
                                }

                                encodeFailed || uiState.validation != null -> Text(
                                    text = stringResource(
                                        id = uiState.validation?.messageRes()
                                            ?: R.string.barcode_preview_error,
                                    ),
                                    color = onColor(Color.White),
                                    modifier = Modifier.padding(24.dp),
                                )

                                else -> Text(
                                    text = stringResource(id = R.string.barcode_preview_empty),
                                    color = onColor(Color.White).copy(alpha = 0.78f),
                                    modifier = Modifier.padding(24.dp),
                                )
                            }
                        }
                    }
                }
            }

            item(key = "actions") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = requestSave,
                        enabled = uiState.encoded != null && !uiState.isSaving && !uiState.isSharing,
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
                    OutlinedButton(
                        onClick = viewModel::share,
                        enabled = uiState.encoded != null && !uiState.isSaving && !uiState.isSharing,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = stringResource(id = R.string.codes_action_share))
                    }
                }
            }

            item(key = "notice") {
                Notice(text = stringResource(id = R.string.barcode_note))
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

@Composable
private fun formatLabel(type: BarcodeType): String = when (type) {
    BarcodeType.CODE_128 -> "Code 128"
    BarcodeType.CODE_39 -> "Code 39"
    BarcodeType.EAN_13 -> "EAN-13"
    BarcodeType.EAN_8 -> "EAN-8"
    BarcodeType.ITF -> "ITF"
}

private fun BarcodeError.messageRes(): Int = when (this) {
    BarcodeError.EMPTY -> R.string.barcode_error_empty
    BarcodeError.TOO_LONG -> R.string.barcode_error_too_long
    BarcodeError.INVALID_CHARS -> R.string.barcode_error_chars
    BarcodeError.EAN13_LENGTH -> R.string.barcode_error_ean13_length
    BarcodeError.EAN13_CHECK -> R.string.barcode_error_ean13_check
    BarcodeError.EAN8_LENGTH -> R.string.barcode_error_ean8_length
    BarcodeError.EAN8_CHECK -> R.string.barcode_error_ean8_check
    BarcodeError.ITF_LENGTH -> R.string.barcode_error_itf_length
}

private fun BarcodeNotice.messageRes(): Int = when (this) {
    BarcodeNotice.SAVED -> R.string.codes_generator_saved
    BarcodeNotice.SAVE_FAILED -> R.string.codes_generator_save_error
    BarcodeNotice.SHARE_FAILED -> R.string.codes_generator_share_error
    BarcodeNotice.PERMISSION_DENIED -> R.string.codes_generator_permission_denied
}
