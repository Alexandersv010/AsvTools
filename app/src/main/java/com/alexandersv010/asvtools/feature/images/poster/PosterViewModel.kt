package com.alexandersv010.asvtools.feature.images.poster

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.R
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Tipo de origen del póster. */
enum class PosterSourceKind { IMAGE, PDF }

enum class PosterNotice {
    SOURCE_FAILED,
    INVALID,
    GENERATED,
    FAILED,
    SAVED,
    SAVE_FAILED,
}

data class PosterUiState(
    val sourceKind: PosterSourceKind? = null,
    val sourceUri: String? = null,
    val sourceName: String = "",
    val imageWidth: Int = 0,
    val imageHeight: Int = 0,
    val pdfPageCount: Int = 0,
    val pdfPageIndex: Int = 0,
    val settings: PosterSettings = PosterSettings(),
    val rowsText: String = "2",
    val colsText: String = "2",
    val scaleText: String = "200",
    val overlapText: String = "5",
    val marginText: String = "8",
    val invalid: Boolean = false,
    val loadingSource: Boolean = false,
    val generating: Boolean = false,
    val progressDone: Int = 0,
    val progressTotal: Int = 0,
    val output: PosterPdfOutput? = null,
    val saving: Boolean = false,
    val notice: PosterNotice? = null,
) {
    val plan: PosterPlan? get() = PosterMath.build(settings, imageWidth, imageHeight)
    val hasSource: Boolean get() = sourceKind != null && sourceUri != null && imageWidth > 0
}

/**
 * Póster en varias hojas: elige imagen o página PDF, ajusta la rejilla y crea
 * el PDF listo para imprimir. El guardado usa el selector del sistema (SAF).
 */
@HiltViewModel
class PosterViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val writer: PosterPdfWriter,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PosterUiState())
    val uiState: StateFlow<PosterUiState> = _uiState.asStateFlow()

    fun pickImage(uri: Uri) {
        _uiState.update { state ->
            state.copy(
                loadingSource = true,
                output = null,
                notice = null,
                sourceKind = PosterSourceKind.IMAGE,
                sourceUri = uri.toString(),
                sourceName = displayName(uri, "imagen"),
                pdfPageCount = 0,
                pdfPageIndex = 0,
            )
        }
        viewModelScope.launch {
            val size = PosterSourceReader.imageSize(context, uri)
            _uiState.update { state ->
                if (size == null) {
                    state.copy(
                        loadingSource = false,
                        sourceKind = null,
                        sourceUri = null,
                        imageWidth = 0,
                        imageHeight = 0,
                        notice = PosterNotice.SOURCE_FAILED,
                    )
                } else {
                    state.copy(
                        loadingSource = false,
                        imageWidth = size.first,
                        imageHeight = size.second,
                    )
                }
            }
        }
    }

    fun pickPdf(uri: Uri) {
        _uiState.update { state ->
            state.copy(
                loadingSource = true,
                output = null,
                notice = null,
                sourceKind = PosterSourceKind.PDF,
                sourceUri = uri.toString(),
                sourceName = displayName(uri, "documento.pdf"),
                pdfPageCount = 0,
                pdfPageIndex = 0,
            )
        }
        loadPdfPage(uri, pageIndex = 0, initial = true)
    }

    fun previousPdfPage() = movePdfPage(-1)

    fun nextPdfPage() = movePdfPage(1)

    private fun movePdfPage(delta: Int) {
        val state = _uiState.value
        val uri = state.sourceUri?.let(Uri::parse) ?: return
        if (state.sourceKind != PosterSourceKind.PDF || state.loadingSource) return
        val target = (state.pdfPageIndex + delta).coerceIn(0, (state.pdfPageCount - 1).coerceAtLeast(0))
        if (target == state.pdfPageIndex) return
        _uiState.update { current -> current.copy(loadingSource = true, output = null) }
        loadPdfPage(uri, target, initial = false)
    }

    private fun loadPdfPage(uri: Uri, pageIndex: Int, initial: Boolean) {
        viewModelScope.launch {
            val page = PosterSourceReader.pdfPage(context, uri, pageIndex)
            _uiState.update { state ->
                if (page == null) {
                    if (initial) {
                        state.copy(
                            loadingSource = false,
                            sourceKind = null,
                            sourceUri = null,
                            imageWidth = 0,
                            imageHeight = 0,
                            notice = PosterNotice.SOURCE_FAILED,
                        )
                    } else {
                        state.copy(loadingSource = false)
                    }
                } else {
                    state.copy(
                        loadingSource = false,
                        imageWidth = page.widthPt,
                        imageHeight = page.heightPt,
                        pdfPageCount = page.pageCount,
                        pdfPageIndex = page.pageIndex,
                        invalid = false,
                    )
                }
            }
        }
    }

    // --- Ajustes -------------------------------------------------------------

    fun setPageSize(size: PosterPageSize) = updateSettings { settings ->
        settings.copy(pageSize = size)
    }

    fun setMode(mode: PosterGridMode) = updateSettings { settings ->
        settings.copy(mode = mode)
    }

    fun setRows(raw: String) = updateText { state -> state.copy(rowsText = raw) }
    fun setCols(raw: String) = updateText { state -> state.copy(colsText = raw) }
    fun setScale(raw: String) = updateText { state -> state.copy(scaleText = raw) }
    fun setOverlap(raw: String) = updateText { state -> state.copy(overlapText = raw) }
    fun setMargin(raw: String) = updateText { state -> state.copy(marginText = raw) }

    fun setCutMarks(enabled: Boolean) = updateSettings { settings ->
        settings.copy(cutMarks = enabled)
    }

    fun setLabels(enabled: Boolean) = updateSettings { settings ->
        settings.copy(labels = enabled)
    }

    private fun updateSettings(block: (PosterSettings) -> PosterSettings) {
        _uiState.update { state ->
            parseSettings(state.copy(settings = block(state.settings))).copy(output = null)
        }
    }

    private fun updateText(change: (PosterUiState) -> PosterUiState) {
        _uiState.update { state -> parseSettings(change(state)).copy(output = null) }
    }

    /** Pasa los textos a valores válidos y marca si alguno no vale. */
    private fun parseSettings(state: PosterUiState): PosterUiState {
        val rows = state.rowsText.trim().toIntOrNull()?.takeIf { it in 1..PosterMath.MAX_ROWS }
        val cols = state.colsText.trim().toIntOrNull()?.takeIf { it in 1..PosterMath.MAX_COLS }
        val scale = parseDoubleIn(
            state.scaleText,
            PosterMath.MIN_SCALE_PERCENT..PosterMath.MAX_SCALE_PERCENT,
        )
        val overlap = parseDoubleIn(state.overlapText, 0.0..PosterMath.MAX_OVERLAP_MM)
        val margin = parseDoubleIn(state.marginText, 0.0..PosterMath.MAX_MARGIN_MM)
        val settings = state.settings.copy(
            rows = rows ?: state.settings.rows,
            cols = cols ?: state.settings.cols,
            scalePercent = scale ?: state.settings.scalePercent,
            overlapMm = overlap ?: state.settings.overlapMm,
            marginMm = margin ?: state.settings.marginMm,
        )
        val invalid = when (settings.mode) {
            PosterGridMode.GRID -> rows == null || cols == null || overlap == null || margin == null
            PosterGridMode.SCALE -> scale == null || overlap == null || margin == null
        }
        return state.copy(settings = settings, invalid = invalid)
    }

    private fun parseDoubleIn(raw: String, range: ClosedFloatingPointRange<Double>): Double? =
        raw.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it in range }

    // --- Generar y guardar ---------------------------------------------------

    fun generate() {
        val state = _uiState.value
        if (state.generating || state.loadingSource) return
        if (state.invalid) {
            _uiState.update { current -> current.copy(notice = PosterNotice.INVALID) }
            return
        }
        val plan = state.plan
        val uri = state.sourceUri?.let(Uri::parse)
        val kind = state.sourceKind
        if (plan == null || uri == null || kind == null) {
            _uiState.update { current -> current.copy(notice = PosterNotice.INVALID) }
            return
        }
        _uiState.update { current ->
            current.copy(
                generating = true,
                notice = null,
                output = null,
                progressDone = 0,
                progressTotal = plan.sheetCount,
            )
        }
        viewModelScope.launch {
            val output = withContext(Dispatchers.IO) {
                val bitmap = PosterSourceReader.renderSource(
                    context = context,
                    uri = uri,
                    isPdf = kind == PosterSourceKind.PDF,
                    pageIndex = state.pdfPageIndex,
                )
                if (bitmap == null) {
                    null
                } else {
                    try {
                        writer.write(
                            bitmap = bitmap,
                            plan = plan,
                            labelPattern = context.getString(R.string.poster_sheet_label),
                            sourceName = state.sourceName,
                            onProgress = { done, total ->
                                _uiState.update { current ->
                                    current.copy(progressDone = done, progressTotal = total)
                                }
                            },
                        )
                    } finally {
                        bitmap.recycle()
                    }
                }
            }
            _uiState.update { current ->
                current.copy(
                    generating = false,
                    output = output,
                    notice = if (output == null) PosterNotice.FAILED else PosterNotice.GENERATED,
                )
            }
        }
    }

    fun saveToUri(uri: Uri) {
        val output = _uiState.value.output ?: return
        if (_uiState.value.saving) return
        _uiState.update { state -> state.copy(saving = true) }
        viewModelScope.launch {
            val saved = writer.copyToUri(output.filePath, uri)
            _uiState.update { state ->
                state.copy(
                    saving = false,
                    notice = if (saved) PosterNotice.SAVED else PosterNotice.SAVE_FAILED,
                )
            }
        }
    }

    fun clearNotice() {
        _uiState.update { state -> state.copy(notice = null) }
    }

    private fun displayName(uri: Uri, fallback: String): String = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
            }
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: fallback
}
