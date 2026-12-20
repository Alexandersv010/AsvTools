package com.alexandersv010.asvtools.feature.docs.scanner

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Save
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.FreeValueField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.feature.docs.ScanResolution
import com.alexandersv010.asvtools.feature.docs.ScanResolutionRules
import kotlin.math.min

/**
 * Escáner de documentos: cámara o galería, esquinas, mejora y páginas.
 *
 * La pantalla es un flujo de tres pasos sobre el mismo ViewModel. Las esquinas
 * se arrastran sobre la vista ajustada; los números son normalizados (0..1),
 * así el recorte final a otra resolución es exacto.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentScannerScreen(
    uiState: DocumentScannerUiState,
    onBack: () -> Unit,
    onOpenLibrary: () -> Unit,
    onPhoto: (Bitmap) -> Unit,
    onPicked: (android.net.Uri) -> Unit,
    onCameraError: () -> Unit,
    onMoveCorner: (Int, DocCorner) -> Unit,
    onAutoDetect: () -> Unit,
    onResetCorners: () -> Unit,
    onGrayscale: (Boolean) -> Unit,
    onContrast: (Float) -> Unit,
    onTogglePreview: () -> Unit,
    onAddPage: () -> Unit,
    onCaptureAnother: () -> Unit,
    onRemovePage: (Long) -> Unit,
    onMovePage: (Long, Int) -> Unit,
    onName: (String) -> Unit,
    onResolution: (ScanResolution) -> Unit,
    onCustomResolutionChanged: (String) -> Unit,
    onSave: () -> Unit,
    onNoticeShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var hasCamera by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> hasCamera = granted }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri -> uri?.let(onPicked) }

    val savedMessage = stringResource(id = R.string.docs_scanner_saved)
    val saveFailedMessage = stringResource(id = R.string.docs_scanner_save_failed)
    val noPagesMessage = stringResource(id = R.string.docs_scanner_no_pages)
    val pageLimitMessage = stringResource(id = R.string.docs_scanner_page_limit)
    val decodeFailedMessage = stringResource(id = R.string.docs_scanner_decode_failed)
    val cameraErrorMessage = stringResource(id = R.string.docs_scanner_camera_error)
    val openLibraryLabel = stringResource(id = R.string.docs_open_library)

    LaunchedEffect(uiState.notice) {
        val message = when (uiState.notice) {
            ScannerNotice.SAVED -> savedMessage
            ScannerNotice.SAVE_FAILED -> saveFailedMessage
            ScannerNotice.NO_PAGES -> noPagesMessage
            ScannerNotice.PAGE_LIMIT -> pageLimitMessage
            ScannerNotice.DECODE_FAILED -> decodeFailedMessage
            ScannerNotice.CAMERA_ERROR -> cameraErrorMessage
            null -> return@LaunchedEffect
        }
        val result = snackbarHostState.showSnackbar(
            message = message,
            actionLabel = if (uiState.notice == ScannerNotice.SAVED) openLibraryLabel else null,
        )
        if (result == SnackbarResult.ActionPerformed) onOpenLibrary()
        onNoticeShown()
    }

    val title = when (uiState.step) {
        ScannerStep.CAPTURE -> stringResource(id = R.string.docs_scan_title)
        ScannerStep.CROP -> stringResource(id = R.string.docs_scanner_crop_title)
        ScannerStep.PAGES -> stringResource(id = R.string.docs_scanner_pages_title)
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (uiState.step) {
                ScannerStep.CAPTURE -> CaptureStep(
                    hasCamera = hasCamera,
                    pages = uiState.pages.size,
                    onRequestCamera = {
                        permissionLauncher.launch(Manifest.permission.CAMERA)
                    },
                    onPhoto = onPhoto,
                    onCameraError = onCameraError,
                    onPick = {
                        picker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                        )
                    },
                    onContinue = onCaptureAnother,
                )

                ScannerStep.CROP -> CropStep(
                    uiState = uiState,
                    onMoveCorner = onMoveCorner,
                    onAutoDetect = onAutoDetect,
                    onResetCorners = onResetCorners,
                    onGrayscale = onGrayscale,
                    onContrast = onContrast,
                    onTogglePreview = onTogglePreview,
                    onAddPage = onAddPage,
                )

                ScannerStep.PAGES -> PagesStep(
                    uiState = uiState,
                    onCaptureAnother = onCaptureAnother,
                    onRemovePage = onRemovePage,
                    onMovePage = onMovePage,
                    onName = onName,
                    onResolution = onResolution,
                    onCustomResolutionChanged = onCustomResolutionChanged,
                    onSave = onSave,
                )
            }

            if (uiState.isBusy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun CaptureStep(
    hasCamera: Boolean,
    pages: Int,
    onRequestCamera: () -> Unit,
    onPhoto: (Bitmap) -> Unit,
    onCameraError: () -> Unit,
    onPick: () -> Unit,
    onContinue: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.weight(1f)) {
            if (hasCamera) {
                DocumentCameraPreview(
                    onPhoto = onPhoto,
                    onError = onCameraError,
                    modifier = Modifier.padding(12.dp),
                )
            } else {
                Card(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(id = R.string.docs_scanner_permission),
                            style = MaterialTheme.typography.bodyLarge,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = onRequestCamera) {
                            Text(text = stringResource(id = R.string.docs_scanner_grant))
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(onClick = onPick, modifier = Modifier.fillMaxWidth()) {
                Icon(imageVector = Icons.Outlined.PhotoLibrary, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(id = R.string.docs_scanner_gallery))
            }
            if (pages > 0) {
                TextButton(onClick = onContinue, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = stringResource(id = R.string.docs_scanner_continue_pages, pages),
                    )
                }
            }
            Text(
                text = stringResource(id = R.string.docs_scanner_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun CropStep(
    uiState: DocumentScannerUiState,
    onMoveCorner: (Int, DocCorner) -> Unit,
    onAutoDetect: () -> Unit,
    onResetCorners: () -> Unit,
    onGrayscale: (Boolean) -> Unit,
    onContrast: (Float) -> Unit,
    onTogglePreview: () -> Unit,
    onAddPage: () -> Unit,
) {
    val source = uiState.sourceBitmap ?: return
    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant),
        ) {
            val preview = uiState.previewBitmap
            if (uiState.previewEnabled && preview != null) {
                Image(
                    bitmap = preview.asImageBitmap(),
                    contentDescription = stringResource(id = R.string.docs_scanner_preview),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(8.dp),
                )
            } else {
                CropEditor(
                    bitmap = source,
                    corners = uiState.corners,
                    onMoveCorner = onMoveCorner,
                    modifier = Modifier.fillMaxSize().padding(8.dp),
                )
            }

            if (uiState.isBusy) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }
        }

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = if (uiState.autoDetected) {
                        stringResource(id = R.string.docs_scanner_detected)
                    } else {
                        stringResource(id = R.string.docs_scanner_move_corners)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onAutoDetect) {
                        Icon(
                            imageVector = Icons.Outlined.AutoFixHigh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(id = R.string.docs_scanner_auto))
                    }
                    OutlinedButton(onClick = onResetCorners) {
                        Icon(
                            imageVector = Icons.Outlined.RestartAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(id = R.string.docs_scanner_reset))
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(id = R.string.docs_scanner_grayscale),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Switch(checked = uiState.grayscale, onCheckedChange = onGrayscale)
                }

                Text(
                    text = stringResource(
                        id = R.string.docs_scanner_contrast,
                        (uiState.contrast * 100).toInt(),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                )
                Slider(
                    value = uiState.contrast,
                    onValueChange = onContrast,
                    valueRange = 0.5f..2.5f,
                    steps = 19,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onTogglePreview) {
                        Text(
                            text = if (uiState.previewEnabled) {
                                stringResource(id = R.string.docs_scanner_show_original)
                            } else {
                                stringResource(id = R.string.docs_scanner_show_preview)
                            },
                        )
                    }
                    Button(onClick = onAddPage, modifier = Modifier.weight(1f)) {
                        Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(id = R.string.docs_scanner_add_page))
                    }
                }
            }
        }
    }
}

/** Imagen con las cuatro esquinas movibles y la cuadrícula del recorte. */
@Composable
private fun CropEditor(
    bitmap: Bitmap,
    corners: List<DocCorner>,
    onMoveCorner: (Int, DocCorner) -> Unit,
    modifier: Modifier = Modifier,
) {
    var boxSize by remember { mutableStateOf(IntSize.Zero) }

    Box(modifier = modifier.onSizeChanged { boxSize = it }) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = stringResource(id = R.string.docs_scanner_crop_title),
            contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxSize(),
        )

        if (boxSize.width > 0 && boxSize.height > 0) {
            val rect = displayRect(
                sourceWidth = bitmap.width,
                sourceHeight = bitmap.height,
                viewWidth = boxSize.width.toFloat(),
                viewHeight = boxSize.height.toFloat(),
            )
            val primary = MaterialTheme.colorScheme.primary
            var active by remember { mutableStateOf<Int?>(null) }

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(corners, rect) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                val normalized = toNormalized(offset, rect)
                                active = detectCropHandle(normalized, corners, 0.1f)
                            },
                            onDragEnd = { active = null },
                            onDragCancel = { active = null },
                            onDrag = { change, delta ->
                                change.consume()
                                val index = active ?: return@detectDragGestures
                                if (rect.width <= 0f || rect.height <= 0f) return@detectDragGestures
                                val corner = corners[index]
                                onMoveCorner(
                                    index,
                                    DocCorner(
                                        x = corner.x + delta.x / rect.width,
                                        y = corner.y + delta.y / rect.height,
                                    ),
                                )
                            },
                        )
                    },
            ) {
                fun pixel(corner: DocCorner): Offset = Offset(
                    x = rect.left + corner.x * rect.width,
                    y = rect.top + corner.y * rect.height,
                )

                val points = corners.map(::pixel)
                for (index in points.indices) {
                    drawLine(
                        color = primary,
                        start = points[index],
                        end = points[(index + 1) % points.size],
                        strokeWidth = 4f,
                    )
                }
                points.forEach { point ->
                    drawCircle(color = Color.White, radius = 18f, center = point)
                    drawCircle(color = primary, radius = 18f, center = point, style = androidx.compose.ui.graphics.drawscope.Stroke(5f))
                    drawCircle(color = primary, radius = 9f, center = point)
                }
            }

        }
    }
}

/** Rectángulo donde ContentScale.Fit pinta la imagen dentro de la vista. */
private fun displayRect(
    sourceWidth: Int,
    sourceHeight: Int,
    viewWidth: Float,
    viewHeight: Float,
): Rect {
    if (sourceWidth <= 0 || sourceHeight <= 0 || viewWidth <= 0f || viewHeight <= 0f) {
        return Rect(0f, 0f, viewWidth, viewHeight)
    }
    val scale = min(viewWidth / sourceWidth, viewHeight / sourceHeight)
    val width = sourceWidth * scale
    val height = sourceHeight * scale
    val left = (viewWidth - width) / 2f
    val top = (viewHeight - height) / 2f
    return Rect(left, top, left + width, top + height)
}

/** Pasa un toque en píxeles de la vista a coordenadas normalizadas de la imagen. */
private fun toNormalized(offset: Offset, rect: Rect): DocCorner {
    if (rect.width <= 0f || rect.height <= 0f) return DocCorner(0f, 0f)
    return DocCorner(
        x = ((offset.x - rect.left) / rect.width).coerceIn(0f, 1f),
        y = ((offset.y - rect.top) / rect.height).coerceIn(0f, 1f),
    )
}

@Composable
private fun PagesStep(
    uiState: DocumentScannerUiState,
    onCaptureAnother: () -> Unit,
    onRemovePage: (Long) -> Unit,
    onMovePage: (Long, Int) -> Unit,
    onName: (String) -> Unit,
    onResolution: (ScanResolution) -> Unit,
    onCustomResolutionChanged: (String) -> Unit,
    onSave: () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(items = uiState.pages, key = { page -> page.id }) { page ->
                val index = uiState.pages.indexOf(page)
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Image(
                            bitmap = page.thumbnail.asImageBitmap(),
                            contentDescription = stringResource(id = R.string.docs_scanner_page, index + 1),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .size(width = 52.dp, height = 70.dp)
                                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(4.dp)),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(id = R.string.docs_scanner_page, index + 1),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = "${page.width} × ${page.height} px",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = { onMovePage(page.id, -1) },
                            enabled = index > 0,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ArrowUpward,
                                contentDescription = stringResource(id = R.string.docs_scanner_move_up),
                            )
                        }
                        IconButton(
                            onClick = { onMovePage(page.id, 1) },
                            enabled = index < uiState.pages.lastIndex,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ArrowDownward,
                                contentDescription = stringResource(id = R.string.docs_scanner_move_down),
                            )
                        }
                        IconButton(onClick = { onRemovePage(page.id) }) {
                            Icon(
                                imageVector = Icons.Filled.Delete,
                                contentDescription = stringResource(id = R.string.docs_scanner_remove_page),
                            )
                        }
                    }
                }
            }

            item(key = "add-more") {
                OutlinedButton(onClick = onCaptureAnother, modifier = Modifier.fillMaxWidth()) {
                    Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(id = R.string.docs_scanner_add_another))
                }
            }
        }

        OutlinedTextField(
            value = uiState.name,
            onValueChange = onName,
            label = { Text(text = stringResource(id = R.string.docs_scanner_name)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(id = R.string.docs_scanner_resolution),
            style = MaterialTheme.typography.labelLarge,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ScanResolution.entries.forEach { resolution ->
                FilterChip(
                    selected = uiState.customResolutionPx == null &&
                        uiState.resolution == resolution,
                    onClick = { onResolution(resolution) },
                    label = { Text(text = "${resolution.widthPx} px") },
                )
            }
        }
        FreeValueField(
            value = uiState.customResolutionText,
            onValueChange = onCustomResolutionChanged,
            label = stringResource(id = R.string.free_scan_resolution_label),
            errorText = if (uiState.customResolutionInvalid) {
                stringResource(
                    id = R.string.free_value_integer_range,
                    ScanResolutionRules.MIN_WIDTH_PX,
                    ScanResolutionRules.MAX_WIDTH_PX,
                )
            } else {
                null
            },
        )

        Text(
            text = stringResource(id = R.string.docs_scanner_size_warning),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(vertical = 4.dp),
        )

        Button(
            onClick = onSave,
            enabled = uiState.pages.isNotEmpty() && !uiState.isBusy,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(imageVector = Icons.Outlined.Save, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(
                    id = R.string.docs_scanner_save,
                    uiState.pages.size,
                ),
            )
        }
    }
}
