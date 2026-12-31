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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.FlashOff
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.onColor
import com.alexandersv010.asvtools.feature.nfc.reader.NfcMessageCard
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.PermissionStatus
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import kotlinx.coroutines.launch

/**
 * Lector de códigos QR y de barras.
 *
 * Flujo: permiso explicado antes de pedirlo → vista previa con recuadro guía y
 * linterna → al detectar, la cámara se congela y aparece la ficha con las
 * acciones del tipo de contenido. Desde aquí también se lee una foto de la
 * galería y se abre el historial.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalPermissionsApi::class)
@Composable
fun CodesScannerScreen(
    uiState: CodesScannerUiState,
    onBack: () -> Unit,
    onOpenHistory: () -> Unit,
    onTorchChanged: (Boolean) -> Unit,
    onBarcodeDetected: (format: String, raw: String) -> Unit,
    onFormatModeChanged: (CodesFormatMode) -> Unit,
    onClearScan: () -> Unit,
    onSaveNoticeShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val cameraPermission = rememberPermissionState(Manifest.permission.CAMERA)
    val hasCamera = remember(context) {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    }
    val permissionGranted = cameraPermission.status.isGranted

    var cameraError by rememberSaveable { mutableStateOf(false) }
    var isDecoding by remember { mutableStateOf(false) }
    var imageError by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val saveErrorMessage = stringResource(id = R.string.codes_save_error)
    val noCodeMessage = stringResource(id = R.string.codes_image_no_code)

    LaunchedEffect(uiState.saveFailed) {
        if (!uiState.saveFailed) return@LaunchedEffect
        snackbarHostState.showSnackbar(saveErrorMessage)
        onSaveNoticeShown()
    }

    LaunchedEffect(uiState.scan?.timestamp) {
        if (uiState.scan != null) vibrateShort(context)
    }

    val pickImage = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult

        scope.launch {
            isDecoding = true
            imageError = false

            val scan = runCatching {
                BarcodeImageReader.read(context, uri, uiState.formatMode.formats)
            }.getOrNull()
            isDecoding = false

            if (scan == null || scan.text.isBlank()) {
                imageError = true
                snackbarHostState.showSnackbar(noCodeMessage)
            } else {
                onBarcodeDetected(scan.format, scan.text)
            }
        }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.codes_scanner_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    if (hasCamera && permissionGranted && uiState.scan == null) {
                        IconButton(onClick = { onTorchChanged(!uiState.isTorchOn) }) {
                            Icon(
                                imageVector = if (uiState.isTorchOn) {
                                    Icons.Outlined.FlashOff
                                } else {
                                    Icons.Outlined.FlashOn
                                },
                                contentDescription = stringResource(
                                    id = if (uiState.isTorchOn) {
                                        R.string.codes_torch_off
                                    } else {
                                        R.string.codes_torch_on
                                    },
                                ),
                            )
                        }
                    }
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
            item(key = "intro") {
                Text(
                    text = stringResource(id = R.string.codes_scanner_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (uiState.scan == null) {
                item(key = "formats") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(id = R.string.codes_formats_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FilterChip(
                            selected = uiState.formatMode == CodesFormatMode.ALL,
                            onClick = { onFormatModeChanged(CodesFormatMode.ALL) },
                            label = { Text(stringResource(id = R.string.codes_formats_all)) },
                        )
                        FilterChip(
                            selected = uiState.formatMode == CodesFormatMode.QR_ONLY,
                            onClick = { onFormatModeChanged(CodesFormatMode.QR_ONLY) },
                            label = { Text(stringResource(id = R.string.codes_formats_qr_only)) },
                        )
                    }
                }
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

                uiState.scan != null -> item(key = "result") {
                    QrResultCard(
                        scan = uiState.scan,
                        onScanAgain = {
                            cameraError = false
                            onClearScan()
                        },
                        onOpenHistory = onOpenHistory,
                        onMessage = { message ->
                            scope.launch { snackbarHostState.showSnackbar(message) }
                        },
                    )
                }

                cameraError -> item(key = "camera-error") {
                    NfcMessageCard(
                        title = stringResource(id = R.string.codes_camera_error_title),
                        body = stringResource(id = R.string.codes_camera_error_body),
                    )
                }

                else -> item(key = "camera") {
                    CameraWithGuide(
                        torchOn = uiState.isTorchOn,
                        formats = uiState.formatMode.formats,
                        onBarcode = { scan -> onBarcodeDetected(scan.format, scan.text) },
                        onError = { cameraError = true },
                    )
                }
            }

            if (uiState.scan == null) {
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
                            Icon(
                                imageVector = Icons.Outlined.PhotoLibrary,
                                contentDescription = null,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    id = if (isDecoding) {
                                        R.string.codes_decoding_image
                                    } else {
                                        R.string.codes_pick_image
                                    },
                                ),
                            )
                        }

                        if (isDecoding) {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }

                        if (imageError) {
                            Text(
                                text = stringResource(id = R.string.codes_image_no_code),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Vista previa con recuadro de guía y pista, ambos accesibles. */
@Composable
private fun CameraWithGuide(
    torchOn: Boolean,
    formats: List<com.google.zxing.BarcodeFormat>,
    onBarcode: (ZxingScan) -> Unit,
    onError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val guideDescription = stringResource(id = R.string.codes_guide_a11y)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .semantics { contentDescription = guideDescription },
        contentAlignment = Alignment.Center,
    ) {
        BarcodeCameraPreview(
            torchOn = torchOn,
            formats = formats,
            onBarcode = onBarcode,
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
            text = stringResource(id = R.string.codes_guide_hint),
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

/** Vibración corta al detectar; sin permiso o sin motor, no hace nada. */
@Suppress("DEPRECATION")
private fun vibrateShort(context: Context) {
    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        context.getSystemService(Vibrator::class.java)
    }
    if (vibrator?.hasVibrator() != true) return

    runCatching {
        vibrator.vibrate(
            VibrationEffect.createOneShot(60L, VibrationEffect.DEFAULT_AMPLITUDE),
        )
    }
}
