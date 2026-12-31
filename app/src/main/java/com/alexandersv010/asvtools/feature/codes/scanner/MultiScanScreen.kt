package com.alexandersv010.asvtools.feature.codes.scanner

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.onColor
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import com.alexandersv010.asvtools.feature.nfc.reader.NfcMessageCard
import com.alexandersv010.asvtools.feature.nfc.reader.NfcValue
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.PermissionStatus
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import kotlinx.coroutines.launch

/**
 * Escaneo de varios códigos a la vez.
 *
 * Detecta todos los códigos de un fotograma de cámara o de una imagen, los
 * acumula en una cola sin duplicados y permite copiar, compartir o vaciar
 * todo. Al tocar un código se abre su detalle; si es un IMEI de 15 dígitos se
 * valida el dígito de control Luhn.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun MultiScanScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val cameraPermission = rememberPermissionState(Manifest.permission.CAMERA)
    val hasCamera = remember(context) {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    }
    val permissionGranted = cameraPermission.status.isGranted

    val entries = remember { mutableStateListOf<MultiScanEntry>() }
    var nextId by remember { mutableStateOf(1L) }
    var selected by remember { mutableStateOf<MultiScanEntry?>(null) }
    var torchOn by rememberSaveable { mutableStateOf(false) }
    var cameraError by rememberSaveable { mutableStateOf(false) }
    var isDecoding by remember { mutableStateOf(false) }
    var imageError by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val noCodeMessage = stringResource(id = R.string.codes_image_no_code)
    val noAppMessage = stringResource(id = R.string.codes_no_app)
    val copyMessage = stringResource(id = R.string.codes_multi_copy_done)
    val shareChooser = stringResource(id = R.string.codes_share_chooser)

    fun addScans(scans: List<ZxingScan>, announce: Boolean = false) {
        val result = MultiScanQueue.add(entries.toList(), scans, nextId)
        if (result.added > 0) {
            entries.clear()
            entries.addAll(result.entries)
            nextId = result.nextId
            if (announce) {
                scope.launch {
                    snackbarHostState.showSnackbar(
                        context.getString(R.string.codes_multi_added, result.added),
                    )
                }
            }
        }
    }

    val pickImage = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isDecoding = true
            imageError = false
            val scans = runCatching {
                BarcodeImageReader.readAll(context, uri, BarcodeFormats.all)
            }.getOrDefault(emptyList())
            isDecoding = false
            if (scans.isEmpty()) {
                imageError = true
                snackbarHostState.showSnackbar(noCodeMessage)
            } else {
                addScans(scans, announce = true)
            }
        }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.codes_multi_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    if (hasCamera && permissionGranted) {
                        IconButton(onClick = { torchOn = !torchOn }) {
                            Icon(
                                imageVector = if (torchOn) {
                                    Icons.Outlined.FlashOff
                                } else {
                                    Icons.Outlined.FlashOn
                                },
                                contentDescription = stringResource(
                                    id = if (torchOn) {
                                        R.string.codes_torch_off
                                    } else {
                                        R.string.codes_torch_on
                                    },
                                ),
                            )
                        }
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
                    text = stringResource(id = R.string.codes_multi_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            when {
                !hasCamera -> item(key = "no-camera") {
                    NfcMessageCard(
                        title = stringResource(id = R.string.codes_no_camera_title),
                        body = stringResource(id = R.string.codes_no_camera_body),
                    )
                }

                !permissionGranted -> item(key = "permission") {
                    CameraPermissionCard(
                        shouldShowRationale = (
                            cameraPermission.status as? PermissionStatus.Denied
                            )?.shouldShowRationale == true,
                        onRequest = { cameraPermission.launchPermissionRequest() },
                        onOpenSettings = { QrIntents.openAppSettings(context) },
                    )
                }

                cameraError -> item(key = "camera-error") {
                    NfcMessageCard(
                        title = stringResource(id = R.string.codes_camera_error_title),
                        body = stringResource(id = R.string.codes_camera_error_body),
                    )
                }

                else -> item(key = "camera") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        contentAlignment = Alignment.Center,
                    ) {
                        MultiBarcodeCameraPreview(
                            torchOn = torchOn,
                            formats = BarcodeFormats.all,
                            onBarcodes = { scans -> addScans(scans) },
                            onError = { cameraError = true },
                            modifier = Modifier.fillMaxSize(),
                        )
                        Text(
                            text = stringResource(id = R.string.codes_multi_camera_hint),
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
            }

            item(key = "gallery") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            imageError = false
                            pickImage.launch(
                                PickVisualMediaRequest(
                                    ActivityResultContracts.PickVisualMedia.ImageOnly,
                                ),
                            )
                        },
                        enabled = !isDecoding,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(imageVector = Icons.Outlined.PhotoLibrary, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(
                                id = if (isDecoding) {
                                    R.string.codes_decoding_image
                                } else {
                                    R.string.codes_multi_pick_image
                                },
                            ),
                        )
                    }
                    if (isDecoding) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                    if (imageError) {
                        Text(
                            text = noCodeMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            item(key = "queue-actions") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = stringResource(
                                id = R.string.codes_multi_queue_title,
                                entries.size,
                            ),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(MultiScanQueue.joinedValues(entries)))
                                    scope.launch { snackbarHostState.showSnackbar(copyMessage) }
                                },
                                enabled = entries.isNotEmpty(),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(text = stringResource(id = R.string.codes_multi_copy_all))
                            }
                            OutlinedButton(
                                onClick = {
                                    val shared = QrIntents.share(
                                        context,
                                        MultiScanQueue.joinedValues(entries),
                                        shareChooser,
                                    )
                                    if (!shared) {
                                        scope.launch { snackbarHostState.showSnackbar(noAppMessage) }
                                    }
                                },
                                enabled = entries.isNotEmpty(),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(text = stringResource(id = R.string.codes_multi_share_all))
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        TextButton(
                            onClick = {
                                entries.clear()
                                nextId = 1L
                                selected = null
                            },
                            enabled = entries.isNotEmpty(),
                        ) {
                            Text(text = stringResource(id = R.string.codes_multi_clear))
                        }
                    }
                }
            }

            if (entries.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = stringResource(id = R.string.codes_multi_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                item(key = "tap-hint") {
                    Text(
                        text = stringResource(id = R.string.codes_multi_tap_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(items = entries, key = { entry -> entry.id }) { entry ->
                    MultiScanRow(entry = entry, onClick = { selected = entry })
                }
            }
        }
    }

    selected?.let { entry ->
        AlertDialog(
            onDismissRequest = { selected = null },
            title = {
                Text(text = stringResource(id = R.string.codes_multi_detail_title))
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = stringResource(id = entry.content.type.labelRes),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                text = BarcodeFormats.labelOf(entry.format),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            )
                        }
                    }
                    entry.imei?.let { status ->
                        Text(
                            text = stringResource(
                                id = if (status == ImeiStatus.VALID) {
                                    R.string.codes_multi_imei_valid
                                } else {
                                    R.string.codes_multi_imei_invalid
                                },
                            ),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (status == ImeiStatus.VALID) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.error
                            },
                        )
                    }
                    NfcValue(text = entry.value)
                }
            },
            confirmButton = {
                Row {
                    TextButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(entry.value))
                            scope.launch { snackbarHostState.showSnackbar(copyMessage) }
                        },
                    ) {
                        Text(text = stringResource(id = R.string.codes_action_copy))
                    }
                    TextButton(
                        onClick = {
                            val shared = QrIntents.share(context, entry.value, shareChooser)
                            if (!shared) {
                                scope.launch { snackbarHostState.showSnackbar(noAppMessage) }
                            }
                        },
                    ) {
                        Text(text = stringResource(id = R.string.codes_action_share))
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { selected = null }) {
                    Text(text = stringResource(id = R.string.action_close))
                }
            },
        )
    }
}

@Composable
private fun MultiScanRow(
    entry: MultiScanEntry,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = BarcodeFormats.labelOf(entry.format),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                entry.imei?.let { status ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (status == ImeiStatus.VALID) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.errorContainer
                        },
                    ) {
                        Text(
                            text = stringResource(
                                id = if (status == ImeiStatus.VALID) {
                                    R.string.codes_multi_imei_valid
                                } else {
                                    R.string.codes_multi_imei_invalid
                                },
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (status == ImeiStatus.VALID) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onErrorContainer
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = entry.value,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
