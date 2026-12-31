package com.alexandersv010.asvtools.feature.images.pdf

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.tasks.TaskManager
import com.alexandersv010.asvtools.core.tasks.TaskReporter
import com.alexandersv010.asvtools.core.tasks.TaskTool
import com.alexandersv010.asvtools.feature.images.ImageIo
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Una página del PDF en construcción. */
data class PdfPageItem(
    val uriString: String,
    val name: String,
    val width: Int,
    val height: Int,
    val thumbnail: ImageBitmap?,
)

/** Aviso efímero de la pantalla. */
enum class PdfNotice {
    LIMIT_REACHED,
    LOAD_FAILED,
    NO_PAGES,
    FAILED,
    SAVED,
    SAVE_FAILED,
    PERMISSION_DENIED,
}

/** Estado de «Imágenes a PDF». */
data class ImagesToPdfUiState(
    val pages: List<PdfPageItem> = emptyList(),
    val pageFormat: PdfPageFormat = PdfPageFormat.A4,
    val customWidthText: String = "",
    val customHeightText: String = "",
    val customPageSize: PdfPageSize? = null,
    val customSizeInvalid: Boolean = false,
    val fit: PdfImageFit = PdfImageFit.FIT,
    val quality: PdfImageQuality = PdfImageQuality.MEDIUM,
    val isAdding: Boolean = false,
    val isGenerating: Boolean = false,
    val progressDone: Int = 0,
    val progressTotal: Int = 0,
    val isSaving: Boolean = false,
    val generated: GeneratedPdf? = null,
    val notice: PdfNotice? = null,
)

/** Elige imágenes, las ordena y genera, guarda o comparte el PDF. */
@HiltViewModel
class ImagesToPdfViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val store: PdfImageStore,
    private val taskManager: TaskManager,
) : ViewModel() {

    private val mutableUiState: MutableStateFlow<ImagesToPdfUiState> get() = sharedState
    val uiState: StateFlow<ImagesToPdfUiState> = sharedState.asStateFlow()

    fun addImages(uris: List<Uri>) {
        if (uris.isEmpty() || mutableUiState.value.isAdding) return
        val current = mutableUiState.value
        val accepted = ImagesToPdfMath.acceptedCount(current.pages.size, uris.size)
        if (accepted <= 0) {
            mutableUiState.update { state -> state.copy(notice = PdfNotice.LIMIT_REACHED) }
            return
        }

        mutableUiState.update { state ->
            state.copy(isAdding = true, notice = null, generated = null)
        }
        viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                uris.take(accepted).mapNotNull { uri -> loadPage(uri) }
            }
            val limitHit = accepted < uris.size
            mutableUiState.update { state ->
                state.copy(
                    pages = state.pages + loaded,
                    isAdding = false,
                    generated = null,
                    notice = when {
                        loaded.isEmpty() && limitHit -> PdfNotice.LIMIT_REACHED
                        loaded.isEmpty() -> PdfNotice.LOAD_FAILED
                        limitHit -> PdfNotice.LIMIT_REACHED
                        else -> null
                    },
                )
            }
        }
    }

    fun moveUp(index: Int) {
        if (index <= 0) return
        updatePages { pages -> ImagesToPdfMath.move(pages, index, index - 1) }
    }

    fun moveDown(index: Int) {
        val pages = mutableUiState.value.pages
        if (index < 0 || index >= pages.lastIndex) return
        updatePages { current -> ImagesToPdfMath.move(current, index, index + 1) }
    }

    fun remove(index: Int) {
        val pages = mutableUiState.value.pages
        if (index !in pages.indices) return
        updatePages { current -> current.toMutableList().apply { removeAt(index) } }
    }

    fun setPageFormat(format: PdfPageFormat) = updateSettings {
        it.copy(
            pageFormat = format,
            customPageSize = null,
            customSizeInvalid = false,
        )
    }

    fun setCustomPageWidth(raw: String) = updateCustomSize(customWidth = raw)

    fun setCustomPageHeight(raw: String) = updateCustomSize(customHeight = raw)

    private fun updateCustomSize(customWidth: String? = null, customHeight: String? = null) {
        updateSettings { state ->
            val widthText = customWidth ?: state.customWidthText
            val heightText = customHeight ?: state.customHeightText
            val hasInput = widthText.isNotBlank() || heightText.isNotBlank()
            val size = ImagesToPdfMath.customPageSize(widthText, heightText)
            state.copy(
                customWidthText = widthText,
                customHeightText = heightText,
                customPageSize = size,
                customSizeInvalid = hasInput && size == null,
            )
        }
    }

    fun setFit(fit: PdfImageFit) = updateSettings { it.copy(fit = fit) }

    fun setQuality(quality: PdfImageQuality) = updateSettings { it.copy(quality = quality) }

    /** Genera el PDF en la caché con los ajustes actuales. */
    fun generate() {
        val state = mutableUiState.value
        if (state.isGenerating || taskManager.isActive(GENERATE_TASK_ID)) return
        if (state.pages.isEmpty()) {
            mutableUiState.update { current -> current.copy(notice = PdfNotice.NO_PAGES) }
            return
        }
        val generating = context.getString(R.string.task_phase_generating)
        mutableUiState.update { current ->
            current.copy(
                isGenerating = true,
                notice = null,
                progressDone = 0,
                progressTotal = state.pages.size,
                generated = null,
            )
        }
        val pageWidthPt = state.customPageSize?.widthPt ?: state.pageFormat.widthPt
        val pageHeightPt = state.customPageSize?.heightPt ?: state.pageFormat.heightPt
        taskManager.launch(
            id = GENERATE_TASK_ID,
            toolId = TaskTool.IMAGES_TO_PDF.key,
            title = context.getString(R.string.task_tool_images_to_pdf),
            phase = generating,
        ) {
            runGenerate(
                pageUris = state.pages.map { page -> page.uriString },
                pageWidthPt = pageWidthPt,
                pageHeightPt = pageHeightPt,
                fit = state.fit,
                quality = state.quality,
                phase = generating,
            )
        }
    }

    private suspend fun TaskReporter.runGenerate(
        pageUris: List<String>,
        pageWidthPt: Int,
        pageHeightPt: Int,
        fit: PdfImageFit,
        quality: PdfImageQuality,
        phase: String,
    ) {
        try {
            val pdf = store.generate(
                pageUris = pageUris,
                pageWidthPt = pageWidthPt,
                pageHeightPt = pageHeightPt,
                fit = fit,
                quality = quality,
                onProgress = { done, total ->
                    mutableUiState.update { current ->
                        current.copy(progressDone = done, progressTotal = total)
                    }
                    val fraction = if (total > 0) done.toFloat() / total.toFloat() else null
                    update(fraction, phase)
                },
            )
            mutableUiState.update { current ->
                current.copy(
                    isGenerating = false,
                    generated = pdf,
                    notice = if (pdf == null) PdfNotice.FAILED else null,
                )
            }
            if (pdf == null) throw IllegalStateException("pdf failed")
            update(1f, phase)
        } catch (cancelled: CancellationException) {
            mutableUiState.update { current -> current.copy(isGenerating = false) }
            throw cancelled
        } catch (error: Exception) {
            mutableUiState.update { current ->
                current.copy(isGenerating = false, notice = PdfNotice.FAILED)
            }
            throw error
        }
    }

    /** Guarda una copia en Descargas/AsvTools. */
    fun saveCopy() {
        val state = mutableUiState.value
        val generated = state.generated ?: return
        if (state.isSaving) return
        mutableUiState.update { current -> current.copy(isSaving = true, notice = null) }
        viewModelScope.launch {
            val saved = store.saveToDownloads(generated.filePath, generated.fileName)
            mutableUiState.update { current ->
                current.copy(
                    isSaving = false,
                    notice = if (saved) PdfNotice.SAVED else PdfNotice.SAVE_FAILED,
                )
            }
        }
    }

    fun onShareFailed() {
        mutableUiState.update { state -> state.copy(notice = PdfNotice.FAILED) }
    }

    fun onPermissionDenied() {
        mutableUiState.update { state -> state.copy(notice = PdfNotice.PERMISSION_DENIED) }
    }

    fun onNoticeShown() {
        mutableUiState.update { state -> state.copy(notice = null) }
    }

    private fun updatePages(transform: (List<PdfPageItem>) -> List<PdfPageItem>) {
        if (mutableUiState.value.isGenerating) return
        mutableUiState.update { state ->
            state.copy(pages = transform(state.pages), generated = null, notice = null)
        }
    }

    private fun updateSettings(transform: (ImagesToPdfUiState) -> ImagesToPdfUiState) {
        if (mutableUiState.value.isGenerating) return
        mutableUiState.update { state -> transform(state).copy(generated = null, notice = null) }
    }

    private fun loadPage(uri: Uri): PdfPageItem? {
        val name = queryName(uri)
        val bounds = ImageIo.readBounds(context, uri) ?: return null
        val orientation = ImageIo.readOrientation(context, uri)
        val rotated = orientation in 5..8
        val width = if (rotated) bounds.height else bounds.width
        val height = if (rotated) bounds.width else bounds.height
        val thumbnail = runCatching {
            ImageIo.decodePreview(context, uri, THUMBNAIL_PX, orientation)
                ?.asImageBitmap()
        }.getOrNull()
        return PdfPageItem(
            uriString = uri.toString(),
            name = name,
            width = width,
            height = height,
            thumbnail = thumbnail,
        )
    }

    private fun queryName(uri: Uri): String = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
            }
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Imagen"

    private companion object {
        const val THUMBNAIL_PX = 220
        const val GENERATE_TASK_ID = "images_to_pdf"
        val sharedState = MutableStateFlow(ImagesToPdfUiState())
    }
}
