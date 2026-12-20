package com.alexandersv010.asvtools.feature.docs.scanner

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.data.local.entity.ScannedDocumentEntity
import com.alexandersv010.asvtools.data.repository.DocumentRepository
import com.alexandersv010.asvtools.data.repository.GlobalHistoryRepository
import com.alexandersv010.asvtools.feature.docs.ScanResolution
import com.alexandersv010.asvtools.feature.docs.ScanResolutionRules
import com.alexandersv010.asvtools.feature.docs.formatDocumentSize
import com.alexandersv010.asvtools.feature.docs.sanitizeDocumentName
import com.alexandersv010.asvtools.feature.docs.suggestedDocumentName
import com.alexandersv010.asvtools.feature.system.history.ToolHistoryKind
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Paso actual del escáner. */
enum class ScannerStep { CAPTURE, CROP, PAGES }

/** Avisos puntuales del escáner. */
enum class ScannerNotice {
    SAVED,
    SAVE_FAILED,
    NO_PAGES,
    PAGE_LIMIT,
    DECODE_FAILED,
    CAMERA_ERROR,
}

/**
 * Una hoja ya recortada: la miniatura vive en memoria y el JPEG a tamaño
 * completo en la caché, para no acumular bitmaps grandes.
 */
data class ScannerPage(
    val id: Long,
    val filePath: String,
    val width: Int,
    val height: Int,
    val thumbnail: Bitmap,
)

/** Estado completo del escáner. */
data class DocumentScannerUiState(
    val step: ScannerStep = ScannerStep.CAPTURE,
    val sourceBitmap: Bitmap? = null,
    val sourceUri: Uri? = null,
    val corners: List<DocCorner> = defaultCorners(),
    val autoDetected: Boolean = false,
    val confidence: Float = 0f,
    val grayscale: Boolean = true,
    val contrast: Float = 1.2f,
    val previewEnabled: Boolean = false,
    val previewBitmap: Bitmap? = null,
    val pages: List<ScannerPage> = emptyList(),
    val name: String = suggestedDocumentName(),
    val resolution: ScanResolution = ScanResolution.SMALL,
    val customResolutionText: String = "",
    val customResolutionPx: Int? = null,
    val isBusy: Boolean = false,
    val notice: ScannerNotice? = null,
    val savedDocument: StoredDocument? = null,
) {
    val effectiveResolutionPx: Int get() = customResolutionPx ?: resolution.widthPx

    val customResolutionInvalid: Boolean
        get() = customResolutionText.isNotBlank() && customResolutionPx == null
}

/**
 * Lógica del escáner: captura, esquinas, vista previa, páginas y PDF.
 *
 * La foto se decodifica a 1600 px para editar y otra vez a la resolución
 * elegida al añadir la página, así las esquinas normalizadas sirven para las
 * dos. Los bitmaps de las páginas viven en memoria hasta guardar; el límite es
 * [MAX_PAGES].
 */
@HiltViewModel
class DocumentScannerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val store: DocumentStore,
    private val repository: DocumentRepository,
    private val history: GlobalHistoryRepository,
) : ViewModel() {

    private val mutableUiState = MutableStateFlow(DocumentScannerUiState())
    val uiState: StateFlow<DocumentScannerUiState> = mutableUiState.asStateFlow()

    private var nextPageId = 1L
    private var previewJob: Job? = null

    private val pagesDirectory: java.io.File
        get() = java.io.File(context.cacheDir, "doc_pages").apply { mkdirs() }

    fun onImageCaptured(bitmap: Bitmap) {
        prepareSource(bitmap, null)
    }

    fun onImagePicked(uri: Uri) {
        if (mutableUiState.value.isBusy) return
        mutableUiState.update { state -> state.copy(isBusy = true, notice = null) }
        viewModelScope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                DocImageProcessor.decode(context, uri, EDIT_WIDTH)
            }
            if (bitmap == null) {
                mutableUiState.update { state ->
                    state.copy(isBusy = false, notice = ScannerNotice.DECODE_FAILED)
                }
            } else {
                prepareSource(bitmap, uri)
            }
        }
    }

    fun onCameraError() {
        mutableUiState.update { state -> state.copy(notice = ScannerNotice.CAMERA_ERROR) }
    }

    private fun prepareSource(bitmap: Bitmap, uri: Uri?) {
        val detection = detectOnBitmap(bitmap)
        val corners = if (detection.confidence >= MIN_DETECTION_CONFIDENCE) {
            detection.corners
        } else {
            defaultCorners()
        }
        mutableUiState.update { state ->
            state.copy(
                step = ScannerStep.CROP,
                sourceBitmap = bitmap,
                sourceUri = uri,
                corners = corners,
                autoDetected = detection.confidence >= MIN_DETECTION_CONFIDENCE,
                confidence = detection.confidence,
                previewEnabled = false,
                previewBitmap = null,
                isBusy = false,
                notice = null,
            )
        }
    }

    private fun detectOnBitmap(bitmap: Bitmap): CornerDetection = runCatching {
        val sampleWidth = DETECTION_WIDTH.coerceAtMost(bitmap.width)
        val sampleHeight = (bitmap.height * sampleWidth / bitmap.width).coerceAtLeast(2)
        val sample = Bitmap.createScaledBitmap(bitmap, sampleWidth, sampleHeight, true)
        val pixels = IntArray(sampleWidth * sampleHeight)
        sample.getPixels(pixels, 0, sampleWidth, 0, 0, sampleWidth, sampleHeight)
        if (sample !== bitmap) sample.recycle()

        val luminance = IntArray(pixels.size) { index -> luminanceOf(pixels[index]) }
        detectDocumentCorners(luminance, sampleWidth, sampleHeight)
    }.getOrDefault(CornerDetection(defaultCorners(), 0f))

    fun moveCorner(index: Int, corner: DocCorner) {
        val state = mutableUiState.value
        if (index !in state.corners.indices) return
        val updated = state.corners.toMutableList().apply { this[index] = clampCorner(corner) }
        mutableUiState.update { current ->
            current.copy(
                corners = updated,
                autoDetected = false,
                previewBitmap = null,
            )
        }
        if (state.previewEnabled) schedulePreview()
    }

    fun resetCorners() {
        mutableUiState.update { state ->
            state.copy(corners = defaultCorners(), autoDetected = false, previewBitmap = null)
        }
        if (mutableUiState.value.previewEnabled) schedulePreview()
    }

    fun redetectCorners() {
        val bitmap = mutableUiState.value.sourceBitmap ?: return
        val detection = detectOnBitmap(bitmap)
        val corners = if (detection.confidence >= MIN_DETECTION_CONFIDENCE) {
            detection.corners
        } else {
            defaultCorners()
        }
        mutableUiState.update { state ->
            state.copy(
                corners = corners,
                autoDetected = detection.confidence >= MIN_DETECTION_CONFIDENCE,
                confidence = detection.confidence,
                previewBitmap = null,
            )
        }
        if (mutableUiState.value.previewEnabled) schedulePreview()
    }

    fun setGrayscale(enabled: Boolean) {
        mutableUiState.update { state -> state.copy(grayscale = enabled, previewBitmap = null) }
        if (mutableUiState.value.previewEnabled) schedulePreview()
    }

    fun setContrast(value: Float) {
        mutableUiState.update { state ->
            state.copy(contrast = value.coerceIn(0.5f, 2.5f), previewBitmap = null)
        }
        if (mutableUiState.value.previewEnabled) schedulePreview()
    }

    fun togglePreview() {
        val enabled = !mutableUiState.value.previewEnabled
        mutableUiState.update { state -> state.copy(previewEnabled = enabled, previewBitmap = null) }
        if (enabled) schedulePreview()
    }

    private fun schedulePreview() {
        previewJob?.cancel()
        previewJob = viewModelScope.launch {
            delay(250)
            val state = mutableUiState.value
            val source = state.sourceBitmap ?: return@launch
            mutableUiState.update { current -> current.copy(isBusy = true) }
            val preview = withContext(Dispatchers.Default) {
                DocImageProcessor.warp(
                    source = source,
                    corners = state.corners,
                    targetWidth = PREVIEW_WIDTH,
                    grayscale = state.grayscale,
                    contrast = state.contrast,
                )
            }
            mutableUiState.update { current ->
                if (!current.previewEnabled) {
                    current.copy(isBusy = false)
                } else {
                    current.copy(previewBitmap = preview, isBusy = false)
                }
            }
        }
    }

    fun addPage() {
        val state = mutableUiState.value
        val source = state.sourceBitmap ?: return
        if (state.isBusy) return
        if (state.pages.size >= MAX_PAGES) {
            mutableUiState.update { current -> current.copy(notice = ScannerNotice.PAGE_LIMIT) }
            return
        }

        mutableUiState.update { current -> current.copy(isBusy = true, notice = null) }
        viewModelScope.launch {
            val full = withContext(Dispatchers.IO) {
                val uri = state.sourceUri
                if (uri != null) {
                    DocImageProcessor.decode(context, uri, state.effectiveResolutionPx)
                } else {
                    null
                }
            } ?: source

            val page = withContext(Dispatchers.Default) {
                DocImageProcessor.warp(
                    source = full,
                    corners = state.corners,
                    targetWidth = state.effectiveResolutionPx,
                    grayscale = state.grayscale,
                    contrast = state.contrast,
                )
            }
            val thumbnail = DocImageProcessor.thumbnail(page, 220)
            val pageWidth = page.width
            val pageHeight = page.height
            val id = nextPageId++
            val pageFile = java.io.File(pagesDirectory, "page_$id.jpg")
            withContext(Dispatchers.IO) {
                java.io.FileOutputStream(pageFile).use { output ->
                    page.compress(Bitmap.CompressFormat.JPEG, 92, output)
                }
            }
            page.recycle()
            if (full !== source) full.recycle()

            mutableUiState.update { current ->
                current.copy(
                    pages = current.pages + ScannerPage(
                        id = id,
                        filePath = pageFile.absolutePath,
                        width = pageWidth,
                        height = pageHeight,
                        thumbnail = thumbnail,
                    ),
                    step = ScannerStep.PAGES,
                    sourceBitmap = null,
                    sourceUri = null,
                    corners = defaultCorners(),
                    previewBitmap = null,
                    previewEnabled = false,
                    isBusy = false,
                )
            }
        }
    }

    /** Vuelve a la cámara conservando las páginas. */
    fun captureAnother() {
        mutableUiState.update { state ->
            state.copy(step = ScannerStep.CAPTURE, sourceBitmap = null, sourceUri = null)
        }
    }

    fun removePage(id: Long) {
        mutableUiState.update { state ->
            val page = state.pages.firstOrNull { item -> item.id == id }
            page?.let { item -> java.io.File(item.filePath).delete() }
            state.copy(pages = state.pages.filterNot { item -> item.id == id })
        }
    }

    fun movePage(id: Long, offset: Int) {
        mutableUiState.update { state ->
            val index = state.pages.indexOfFirst { page -> page.id == id }
            val target = index + offset
            if (index < 0 || target !in state.pages.indices) {
                state
            } else {
                val pages = state.pages.toMutableList()
                val page = pages.removeAt(index)
                pages.add(target, page)
                state.copy(pages = pages)
            }
        }
    }

    fun setName(value: String) {
        mutableUiState.update { state -> state.copy(name = value.take(80)) }
    }

    fun setResolution(resolution: ScanResolution) {
        mutableUiState.update { state ->
            state.copy(
                resolution = resolution,
                customResolutionText = "",
                customResolutionPx = null,
            )
        }
    }

    fun onCustomResolutionChanged(raw: String) {
        mutableUiState.update { state ->
            state.copy(
                customResolutionText = raw,
                customResolutionPx = ScanResolutionRules.parseWidthPx(raw),
            )
        }
    }

    fun save() {
        val state = mutableUiState.value
        if (state.pages.isEmpty()) {
            mutableUiState.update { current -> current.copy(notice = ScannerNotice.NO_PAGES) }
            return
        }
        if (state.isBusy) return

        mutableUiState.update { current -> current.copy(isBusy = true, notice = null) }
        viewModelScope.launch {
            val desired = sanitizeDocumentName(state.name.ifBlank { suggestedDocumentName() })
            val stored = store.savePdf(state.pages.map { page -> page.filePath }, desired)
            state.pages.forEach { page -> java.io.File(page.filePath).delete() }
            if (stored == null) {
                mutableUiState.update { current ->
                    current.copy(isBusy = false, notice = ScannerNotice.SAVE_FAILED)
                }
                return@launch
            }

            val createdAt = System.currentTimeMillis()
            runCatching {
                repository.insert(
                    ScannedDocumentEntity(
                        name = stored.name,
                        filePath = stored.filePath,
                        pageCount = stored.pageCount,
                        sizeBytes = stored.sizeBytes,
                        createdAt = createdAt,
                    ),
                )
            }
            recordScan(stored)

            mutableUiState.update { current ->
                current.copy(
                    pages = emptyList(),
                    step = ScannerStep.CAPTURE,
                    name = suggestedDocumentName(),
                    savedDocument = stored,
                    notice = ScannerNotice.SAVED,
                    isBusy = false,
                )
            }
        }
    }

    private suspend fun recordScan(stored: StoredDocument) {
        runCatching {
            history.add(
                kind = ToolHistoryKind.DOCUMENT_SCAN,
                title = stored.name,
                subtitle = "${stored.pageCount} pág. · ${formatDocumentSize(stored.sizeBytes)}",
                toolId = ToolId.DOCUMENTS.name,
            )
        }
    }

    fun onNoticeShown() {
        mutableUiState.update { state -> state.copy(notice = null) }
    }

    override fun onCleared() {
        mutableUiState.value.pages.forEach { page -> java.io.File(page.filePath).delete() }
        super.onCleared()
    }

    private companion object {
        const val EDIT_WIDTH = 1_600
        const val DETECTION_WIDTH = 240
        const val PREVIEW_WIDTH = 700
        const val MAX_PAGES = 10
    }
}
