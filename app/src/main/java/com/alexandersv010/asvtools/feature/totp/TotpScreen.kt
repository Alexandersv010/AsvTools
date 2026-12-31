package com.alexandersv010.asvtools.feature.totp

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.onColor
import com.alexandersv010.asvtools.feature.codes.scanner.BarcodeCameraPreview
import com.alexandersv010.asvtools.feature.images.SectionCard
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.google.zxing.BarcodeFormat
import kotlinx.coroutines.launch

/**
 * «Códigos 2FA (TOTP)».
 *
 * Añade cuentas con un enlace `otpauth://` o reutilizando el lector de QR de la
 * sección Códigos (CameraX + ZXing), muestra el código del periodo con su
 * cuenta atrás y permite copiarlo, buscarlo, reordenarlo y borrarlo.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun TotpScreen(
    uiState: TotpUiState,
    onBack: () -> Unit,
    onLinkChanged: (String) -> Unit,
    onAdd: () -> Unit,
    onScanningChanged: (Boolean) -> Unit,
    onScanned: (String) -> Unit,
    onQueryChanged: (String) -> Unit,
    onDelete: (Long) -> Unit,
    onMove: (Long, Int) -> Unit,
    onNoticeShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val cameraPermission = rememberPermissionState(Manifest.permission.CAMERA)
    val hasCamera = remember(context) {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    }
    var scanError by rememberSaveable { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<TotpAccountUi?>(null) }

    val copiedMessage = stringResource(id = R.string.totp_copied)

    LaunchedEffect(uiState.notice) {
        val notice = uiState.notice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(context.getString(notice.messageRes()))
        onNoticeShown()
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.totp_title)) },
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
                    text = stringResource(id = R.string.totp_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (uiState.hasKeyError) {
                item(key = "key-error") {
                    KeyErrorCard()
                }
            }

            item(key = "add") {
                AddAccountCard(
                    uiState = uiState,
                    onLinkChanged = onLinkChanged,
                    onAdd = onAdd,
                    onScanningChanged = { scanning ->
                        scanError = false
                        onScanningChanged(scanning)
                    },
                )
            }

            if (uiState.isScanning) {
                item(key = "scanner") {
                    ScannerCard(
                        hasCamera = hasCamera,
                        permissionGranted = cameraPermission.status.isGranted,
                        scanError = scanError,
                        onRequestPermission = { cameraPermission.launchPermissionRequest() },
                        onClose = { onScanningChanged(false) },
                        onScanned = { raw -> onScanned(raw) },
                        onError = {
                            scanError = true
                            onScanningChanged(false)
                        },
                    )
                }
            }

            if (uiState.accounts.isNotEmpty() || uiState.query.isNotBlank()) {
                item(key = "search") {
                    OutlinedTextField(
                        value = uiState.query,
                        onValueChange = onQueryChanged,
                        label = { Text(text = stringResource(id = R.string.totp_search_label)) },
                        leadingIcon = {
                            Icon(imageVector = Icons.Outlined.Search, contentDescription = null)
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (uiState.accounts.isEmpty()) {
                item(key = "empty") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = stringResource(id = R.string.totp_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(id = R.string.totp_empty_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(
                    items = uiState.accounts,
                    key = { account -> account.id },
                ) { account ->
                    val index = uiState.accounts.indexOf(account)
                    AccountCard(
                        account = account,
                        canMoveUp = index > 0,
                        canMoveDown = index in 0 until uiState.accounts.lastIndex,
                        onCopy = {
                            val code = account.code
                            if (code != null) {
                                clipboard.setText(AnnotatedString(code))
                                scope.launch { snackbarHostState.showSnackbar(copiedMessage) }
                            }
                        },
                        onMoveUp = { onMove(account.id, -1) },
                        onMoveDown = { onMove(account.id, 1) },
                        onDelete = { pendingDelete = account },
                    )
                }
            }
        }
    }

    val toDelete = pendingDelete
    if (toDelete != null) {
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(text = stringResource(id = R.string.totp_delete_title)) },
            text = {
                Text(
                    text = stringResource(
                        id = R.string.totp_delete_body,
                        toDelete.label,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(toDelete.id)
                        pendingDelete = null
                    },
                ) {
                    Text(text = stringResource(id = R.string.totp_delete_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(text = stringResource(id = R.string.totp_cancel))
                }
            },
        )
    }
}

@Composable
private fun KeyErrorCard(modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
            )
            Column {
                Text(
                    text = stringResource(id = R.string.totp_key_error_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.error,
                )
                Text(
                    text = stringResource(id = R.string.totp_key_error_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun AddAccountCard(
    uiState: TotpUiState,
    onLinkChanged: (String) -> Unit,
    onAdd: () -> Unit,
    onScanningChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(
        title = stringResource(id = R.string.totp_add_title),
        modifier = modifier,
    ) {
        OutlinedTextField(
            value = uiState.linkText,
            onValueChange = onLinkChanged,
            label = { Text(text = stringResource(id = R.string.totp_add_label)) },
            minLines = 2,
            maxLines = 4,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = onAdd,
                enabled = uiState.linkText.isNotBlank() && !uiState.isSaving,
                modifier = Modifier.weight(1f),
            ) {
                if (uiState.isSaving) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text(text = stringResource(id = R.string.totp_add_button))
                }
            }
            OutlinedButton(
                onClick = { onScanningChanged(!uiState.isScanning) },
                enabled = !uiState.isSaving,
                modifier = Modifier.weight(1f),
            ) {
                Icon(imageVector = Icons.Outlined.QrCodeScanner, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(id = R.string.totp_scan_button))
            }
        }

        Text(
            text = stringResource(id = R.string.totp_privacy_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
}

@Composable
private fun ScannerCard(
    hasCamera: Boolean,
    permissionGranted: Boolean,
    scanError: Boolean,
    onRequestPermission: () -> Unit,
    onClose: () -> Unit,
    onScanned: (String) -> Unit,
    onError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SectionCard(
        title = stringResource(id = R.string.totp_scan_title),
        modifier = modifier,
    ) {
        val guideDescription = stringResource(id = R.string.totp_scan_hint)

        if (!hasCamera) {
            Text(
                text = stringResource(id = R.string.totp_scan_no_camera),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        } else if (!permissionGranted) {
            Text(
                text = stringResource(id = R.string.totp_scan_permission_body),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
            Button(
                onClick = onRequestPermission,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
            ) {
                Text(text = stringResource(id = R.string.totp_scan_permission_allow))
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                BarcodeCameraPreview(
                    torchOn = false,
                    formats = listOf(BarcodeFormat.QR_CODE),
                    onBarcode = { scan -> onScanned(scan.text) },
                    onError = onError,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.7f)
                        .aspectRatio(1f)
                        .border(
                            width = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                            shape = RoundedCornerShape(16.dp),
                        ),
                )
                Text(
                    text = guideDescription,
                    style = MaterialTheme.typography.labelMedium,
                    color = onColor(Color.Black),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(12.dp)
                        .background(
                            color = Color.Black.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(50),
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }

        if (scanError) {
            Text(
                text = stringResource(id = R.string.totp_scan_error),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        TextButton(
            onClick = onClose,
            modifier = Modifier.padding(top = 4.dp),
        ) {
            Icon(imageVector = Icons.Outlined.Close, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = stringResource(id = R.string.totp_scan_close))
        }
    }
}

@Composable
private fun AccountCard(
    account: TotpAccountUi,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onCopy: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = account.label,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(
                            id = R.string.totp_algorithm_meta,
                            account.algorithm,
                            account.digits,
                            account.period,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onMoveUp, enabled = canMoveUp) {
                    Icon(
                        imageVector = Icons.Outlined.KeyboardArrowUp,
                        contentDescription = stringResource(id = R.string.totp_move_up),
                    )
                }
                IconButton(onClick = onMoveDown, enabled = canMoveDown) {
                    Icon(
                        imageVector = Icons.Outlined.KeyboardArrowDown,
                        contentDescription = stringResource(id = R.string.totp_move_down),
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = stringResource(id = R.string.totp_delete),
                    )
                }
            }

            val code = account.code
            if (account.failed || code == null) {
                Text(
                    text = stringResource(id = R.string.totp_account_error),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 8.dp),
                )
            } else {
                Text(
                    text = formatCode(code),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 2.sp,
                    ),
                    modifier = Modifier.padding(top = 8.dp),
                )
                LinearProgressIndicator(
                    progress = { account.progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(
                            id = R.string.totp_remaining,
                            account.secondsRemaining,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(onClick = onCopy) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(id = R.string.totp_copy))
                    }
                }
            }
        }
    }
}

/** Agrupa el código para leerlo: 123 456 o 1234 5678. */
private fun formatCode(code: String): String = when (code.length) {
    6 -> "${code.take(3)} ${code.takeLast(3)}"
    8 -> "${code.take(4)} ${code.takeLast(4)}"
    else -> code
}

private fun TotpNotice.messageRes(): Int = when (this) {
    TotpNotice.ADDED -> R.string.totp_added
    TotpNotice.DELETED -> R.string.totp_deleted
    TotpNotice.INVALID_LINK -> R.string.totp_invalid_link
    TotpNotice.NOT_TOTP -> R.string.totp_not_totp
    TotpNotice.INVALID_SECRET -> R.string.totp_invalid_secret
    TotpNotice.INVALID_DIGITS -> R.string.totp_invalid_digits
    TotpNotice.INVALID_PERIOD -> R.string.totp_invalid_period
    TotpNotice.INVALID_ALGORITHM -> R.string.totp_invalid_algorithm
    TotpNotice.KEYSTORE_ERROR -> R.string.totp_keystore_error
    TotpNotice.SAVE_FAILED -> R.string.totp_save_failed
}
