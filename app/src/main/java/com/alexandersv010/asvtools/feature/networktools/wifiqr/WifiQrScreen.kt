package com.alexandersv010.asvtools.feature.networktools.wifiqr

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Radius
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.ui.components.AsvSwitchRow
import com.alexandersv010.asvtools.core.ui.components.Notice
import com.alexandersv010.asvtools.core.ui.components.SettingsActionRow
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupCard
import com.alexandersv010.asvtools.feature.codes.generator.QrEncoder
import com.alexandersv010.asvtools.feature.codes.generator.QrErrorCorrection
import com.alexandersv010.asvtools.feature.codes.scanner.BarcodeImageReader
import com.alexandersv010.asvtools.feature.codes.scanner.QrIntents
import com.google.zxing.BarcodeFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val PREVIEW_SIZE_PX = 512
private const val PREVIEW_DEBOUNCE_MS = 120L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WifiQrScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WifiQrViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val shareChooserTitle = stringResource(id = R.string.wifiqr_share_chooser)
    val shareErrorMessage = stringResource(id = R.string.wifiqr_share_error)
    val copiedMessage = stringResource(id = R.string.wifiqr_copied)
    val readOkMessage = stringResource(id = R.string.wifiqr_read_ok)
    val readErrorMessage = stringResource(id = R.string.wifiqr_read_error)

    var preview by remember { mutableStateOf<ImageBitmap?>(null) }
    var isReading by rememberSaveable { mutableStateOf(false) }

    val pickQrImage = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isReading = true
            val scan = runCatching {
                BarcodeImageReader.read(context, uri, listOf(BarcodeFormat.QR_CODE))
            }.getOrNull()
            isReading = false
            val raw = scan?.text
            if (raw != null && viewModel.loadFromQr(raw)) {
                snackbarHostState.showSnackbar(readOkMessage)
            } else {
                snackbarHostState.showSnackbar(readErrorMessage)
            }
        }
    }

    LaunchedEffect(uiState.content) {
        val content = uiState.content
        preview = null
        if (content == null) return@LaunchedEffect
        delay(PREVIEW_DEBOUNCE_MS)
        runCatching {
            withContext(Dispatchers.Default) {
                QrEncoder.bitmap(content, QrErrorCorrection.M, PREVIEW_SIZE_PX)
            }
        }.onSuccess { bitmap ->
            preview = bitmap.asImageBitmap()
        }
    }

    LaunchedEffect(uiState.notice) {
        val notice = uiState.notice ?: return@LaunchedEffect
        val message = when (notice) {
            WifiQrNotice.SAVED -> R.string.wifiqr_saved
            WifiQrNotice.SAVE_FAILED -> R.string.wifiqr_save_failed
            WifiQrNotice.PERMISSION_DENIED -> R.string.wifiqr_permission_denied
        }
        snackbarHostState.showSnackbar(context.getString(message))
        viewModel.onNoticeShown()
    }

    LaunchedEffect(uiState.shareUri) {
        val uri = uiState.shareUri ?: return@LaunchedEffect
        val launched = QrIntents.shareImage(context, uri, shareChooserTitle)
        viewModel.onShareHandled()
        if (!launched) snackbarHostState.showSnackbar(shareErrorMessage)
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
        if (needsPermission) {
            showStorageDialog = true
        } else {
            viewModel.savePng()
        }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.wifiqr_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.showSettings(true) }) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(id = R.string.wifiqr_settings_title),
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
            contentPadding = PaddingValues(
                start = Spacing.lg,
                top = Spacing.sm,
                end = Spacing.lg,
                bottom = Spacing.xl,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            item(key = "wifiqr-intro") {
                Notice(text = stringResource(id = R.string.wifiqr_intro))
            }
            item(key = "wifiqr-warning") {
                Notice(text = stringResource(id = R.string.wifiqr_warning))
            }
            item(key = "wifiqr-read-image") {
                OutlinedButton(
                    onClick = {
                        pickQrImage.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    enabled = !isReading,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(
                            id = if (isReading) R.string.wifiqr_read_loading else R.string.wifiqr_read_image,
                        ),
                    )
                }
            }
            item(key = "wifiqr-ssid") {
                OutlinedTextField(
                    value = uiState.ssid,
                    onValueChange = viewModel::setSsid,
                    label = { Text(text = stringResource(id = R.string.wifiqr_ssid)) },
                    singleLine = true,
                    isError = uiState.error == WifiQrError.SSID_EMPTY,
                    supportingText = if (uiState.error == WifiQrError.SSID_EMPTY) {
                        { Text(text = stringResource(id = R.string.wifiqr_error_ssid)) }
                    } else {
                        null
                    },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (uiState.security != WifiQrSecurity.OPEN) {
                item(key = "wifiqr-password") {
                    val passwordError = when (uiState.error) {
                        WifiQrError.PASSWORD_EMPTY, WifiQrError.PASSWORD_SHORT -> uiState.error
                        else -> null
                    }
                    OutlinedTextField(
                        value = uiState.password,
                        onValueChange = viewModel::setPassword,
                        label = { Text(text = stringResource(id = R.string.wifiqr_password)) },
                        singleLine = true,
                        isError = passwordError != null,
                        supportingText = if (passwordError != null) {
                            {
                                Text(
                                    text = stringResource(
                                        id = if (passwordError == WifiQrError.PASSWORD_SHORT) {
                                            R.string.wifiqr_error_short
                                        } else {
                                            R.string.wifiqr_error_password
                                        },
                                    ),
                                )
                            }
                        } else {
                            null
                        },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            item(key = "wifiqr-security") {
                SettingsGroupCard {
                    SettingsActionRow(
                        title = stringResource(
                            id = R.string.wifiqr_security,
                            uiState.security.label,
                        ),
                        subtitle = stringResource(id = R.string.wifiqr_field_security),
                        onClick = { viewModel.showSettings(true) },
                    )
                }
            }
            item(key = "wifiqr-hidden") {
                SettingsGroupCard {
                    AsvSwitchRow(
                        label = stringResource(id = R.string.wifiqr_hidden),
                        checked = uiState.hidden,
                        onCheckedChange = viewModel::setHidden,
                        accent = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(id = R.string.wifiqr_hidden_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs),
                    )
                }
            }
            item(key = "wifiqr-preview") {
                SettingsGroupCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(Spacing.lg),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        val image = preview
                        if (image != null) {
                            Box(
                                modifier = Modifier
                                    .size(240.dp)
                                    .padding(Spacing.xs),
                                contentAlignment = Alignment.Center,
                            ) {
                                Image(
                                    bitmap = image,
                                    contentDescription = stringResource(id = R.string.wifiqr_title),
                                )
                            }
                        } else {
                            Text(
                                text = stringResource(id = R.string.wifiqr_preview_empty),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = Spacing.xl),
                            )
                        }
                        uiState.content?.let { content ->
                            Text(
                                text = stringResource(id = R.string.wifiqr_content_label),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text(
                                text = content,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = Spacing.xs),
                            )
                        }
                    }
                }
            }
            item(key = "wifiqr-save") {
                Button(
                    onClick = requestSave,
                    enabled = uiState.content != null && !uiState.isSaving && !uiState.isSharing,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.wifiqr_save))
                }
            }
            item(key = "wifiqr-actions") {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    OutlinedButton(
                        onClick = viewModel::share,
                        enabled = uiState.content != null && !uiState.isSaving && !uiState.isSharing,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = stringResource(id = R.string.wifiqr_share))
                    }
                    OutlinedButton(
                        onClick = {
                            val content = uiState.content ?: return@OutlinedButton
                            clipboard.setText(AnnotatedString(content))
                            scope.launch { snackbarHostState.showSnackbar(copiedMessage) }
                        },
                        enabled = uiState.content != null,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = stringResource(id = R.string.wifiqr_copy))
                    }
                }
            }
        }

        if (uiState.showSettings) {
            WifiQrSettingsSheet(
                security = uiState.security,
                onSelectSecurity = viewModel::setSecurity,
                onDismiss = { viewModel.showSettings(false) },
            )
        }

        if (showStorageDialog) {
            AlertDialog(
                onDismissRequest = { showStorageDialog = false },
                title = { Text(text = stringResource(id = R.string.wifiqr_storage_title)) },
                text = { Text(text = stringResource(id = R.string.wifiqr_storage_message)) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showStorageDialog = false
                            storageLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                        },
                    ) {
                        Text(text = stringResource(id = R.string.wifiqr_permission_grant))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showStorageDialog = false }) {
                        Text(text = stringResource(id = R.string.action_cancel))
                    }
                },
            )
        }
    }
}
