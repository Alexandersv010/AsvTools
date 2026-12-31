package com.alexandersv010.asvtools.feature.docs.pdf

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.feature.docs.sanitizeDocumentName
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

/** Un PDF elegido, con su nombre, tamaño y número de páginas. */
data class PdfToolFile(
    val uriString: String,
    val name: String,
    val pageCount: Int,
    val sizeBytes: Long,
) {
    fun uri(): Uri = Uri.parse(uriString)
}

/** Acción que espera a que el usuario elija el archivo de salida (SAF). */
sealed interface PdfPendingSaveAction {
    data object Merge : PdfPendingSaveAction
    data object Compress : PdfPendingSaveAction
}

/** Acción que espera a que el usuario elija la carpeta de salida (SAF). */
sealed interface PdfPendingFolderAction {
    data object Split : PdfPendingFolderAction
    data object ToJpg : PdfPendingFolderAction
}

data class PdfPendingSave(
    val id: Long,
    val fileName: String,
    val action: PdfPendingSaveAction,
)

data class PdfPendingFolder(
    val id: Long,
    val action: PdfPendingFolderAction,
)

enum class PdfToolsNotice {
    PICK_FAILED,
    NO_FILE,
    NO_FILES,
    INVALID_RANGE,
    MERGE_DONE,
    COMPRESS_DONE,
    SPLIT_DONE,
    JPG_DONE,
    FAILED,
    CANCELLED,
}

data class PdfToolsUiState(
    val mode: PdfToolMode = PdfToolMode.MERGE,
    val mergeFiles: List<PdfToolFile> = emptyList(),
    val singleFile: PdfToolFile? = null,
    val rangeText: String = "",
    val rangeValid: Boolean = true,
    val quality: PdfOutputQuality = PdfOutputQuality.MEDIUM,
    val busy: Boolean = false,
    val progressDone: Int = 0,
    val progressTotal: Int = 0,
    val pendingSave: PdfPendingSave? = null,
    val pendingFolder: PdfPendingFolder? = null,
    val notice: PdfToolsNotice? = null,
) {
    val flatPageCount: Int get() = singleFile?.pageCount ?: 0
}

/**
 * Utilidades de PDF: unir con orden, separar por páginas o rangos, comprimir
 * bajando la resolución y pasar a JPG. Todo con el selector del sistema (SAF)
 * y sin dependencias nuevas.
 */
@HiltViewModel
class PdfToolsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val engine: PdfToolsEngine,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PdfToolsUiState())
    val uiState: StateFlow<PdfToolsUiState> = _uiState.asStateFlow()

    private var nextRequestId = 1L
    private var pendingRanges: List<PageRange> = emptyList()
    private var pendingSplitBase: String = "documento"

    // --- Modo y archivos -----------------------------------------------------

    fun setMode(mode: PdfToolMode) {
        if (mode == _uiState.value.mode) return
        _uiState.update { state ->
            state.copy(
                mode = mode,
                mergeFiles = emptyList(),
                singleFile = null,
                rangeText = "",
                rangeValid = true,
                pendingSave = null,
                pendingFolder = null,
                notice = null,
                progressDone = 0,
                progressTotal = 0,
            )
        }
    }

    fun addMergeFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { state -> state.copy(notice = null) }
            val loaded = withContext(Dispatchers.IO) {
                uris.take(MAX_MERGE_FILES).mapNotNull { uri -> inspectUri(uri) }
            }
            _uiState.update { state ->
                state.copy(
                    mergeFiles = (state.mergeFiles + loaded).take(MAX_MERGE_FILES),
                    notice = if (loaded.isEmpty()) PdfToolsNotice.PICK_FAILED else null,
                )
            }
        }
    }

    fun moveMergeUp(index: Int) {
        _uiState.update { state ->
            if (index <= 0) state else state.copy(
                mergeFiles = PdfToolsMath.move(state.mergeFiles, index, index - 1),
                notice = null,
            )
        }
    }

    fun moveMergeDown(index: Int) {
        _uiState.update { state ->
            val files = state.mergeFiles
            if (index < 0 || index >= files.lastIndex) {
                state
            } else {
                state.copy(
                    mergeFiles = PdfToolsMath.move(files, index, index + 1),
                    notice = null,
                )
            }
        }
    }

    fun removeMergeFile(index: Int) {
        _uiState.update { state ->
            state.copy(
                mergeFiles = PdfToolsMath.removeAt(state.mergeFiles, index),
                notice = null,
            )
        }
    }

    fun pickSingle(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { state -> state.copy(notice = null) }
            val file = withContext(Dispatchers.IO) { inspectUri(uri) }
            _uiState.update { state ->
                if (file == null) {
                    state.copy(notice = PdfToolsNotice.PICK_FAILED)
                } else {
                    state.copy(
                        singleFile = file,
                        rangeValid = validateRanges(state.rangeText, file.pageCount),
                        notice = null,
                    )
                }
            }
        }
    }

    fun clearSingle() {
        _uiState.update { state ->
            state.copy(singleFile = null, rangeValid = true, notice = null)
        }
    }

    fun setRangeText(raw: String) {
        _uiState.update { state ->
            state.copy(
                rangeText = raw,
                rangeValid = validateRanges(raw, state.flatPageCount),
                notice = null,
            )
        }
    }

    fun setQuality(quality: PdfOutputQuality) {
        _uiState.update { state -> state.copy(quality = quality, notice = null) }
    }

    // --- Acciones ------------------------------------------------------------

    /** Prepara la unión: la pantalla pide el archivo de salida con SAF. */
    fun requestMerge() {
        val state = _uiState.value
        if (state.busy) return
        if (state.mergeFiles.isEmpty()) {
            _uiState.update { current -> current.copy(notice = PdfToolsNotice.NO_FILES) }
            return
        }
        val base = PdfToolsMath.sanitizeBaseName(state.mergeFiles.first().name)
        _uiState.update { current ->
            current.copy(
                notice = null,
                pendingSave = PdfPendingSave(
                    id = nextRequestId++,
                    fileName = "${base}_unido.pdf",
                    action = PdfPendingSaveAction.Merge,
                ),
            )
        }
    }

    fun requestCompress() {
        val state = _uiState.value
        if (state.busy) return
        val file = state.singleFile ?: run {
            _uiState.update { current -> current.copy(notice = PdfToolsNotice.NO_FILE) }
            return
        }
        val base = PdfToolsMath.sanitizeBaseName(file.name)
        _uiState.update { current ->
            current.copy(
                notice = null,
                pendingSave = PdfPendingSave(
                    id = nextRequestId++,
                    fileName = "${base}_comprimido.pdf",
                    action = PdfPendingSaveAction.Compress,
                ),
            )
        }
    }

    fun requestSplit() {
        val state = _uiState.value
        if (state.busy) return
        val file = state.singleFile ?: run {
            _uiState.update { current -> current.copy(notice = PdfToolsNotice.NO_FILE) }
            return
        }
        val ranges: List<PageRange>
        if (state.rangeText.isBlank()) {
            ranges = PdfToolsMath.splitByPages(file.pageCount)
        } else {
            when (val parsed = PdfToolsMath.parseRanges(state.rangeText, file.pageCount)) {
                is RangeParseResult.Valid -> ranges = parsed.ranges
                is RangeParseResult.Invalid -> {
                    _uiState.update { current ->
                        current.copy(rangeValid = false, notice = PdfToolsNotice.INVALID_RANGE)
                    }
                    return
                }
            }
        }
        if (ranges.isEmpty()) {
            _uiState.update { current -> current.copy(notice = PdfToolsNotice.INVALID_RANGE) }
            return
        }
        pendingRanges = ranges
        pendingSplitBase = PdfToolsMath.sanitizeBaseName(file.name)
        _uiState.update { current ->
            current.copy(
                notice = null,
                pendingFolder = PdfPendingFolder(
                    id = nextRequestId++,
                    action = PdfPendingFolderAction.Split,
                ),
            )
        }
    }

    fun requestJpg() {
        val state = _uiState.value
        if (state.busy) return
        if (state.singleFile == null) {
            _uiState.update { current -> current.copy(notice = PdfToolsNotice.NO_FILE) }
            return
        }
        _uiState.update { current ->
            current.copy(
                notice = null,
                pendingFolder = PdfPendingFolder(
                    id = nextRequestId++,
                    action = PdfPendingFolderAction.ToJpg,
                ),
            )
        }
    }

    /** Resultado del selector de archivo de salida para unir o comprimir. */
    fun onSaveUri(uri: Uri?) {
        val pending = _uiState.value.pendingSave ?: return
        _uiState.update { state -> state.copy(pendingSave = null) }
        if (uri == null) {
            _uiState.update { state -> state.copy(notice = PdfToolsNotice.CANCELLED) }
            return
        }
        val state = _uiState.value
        if (state.busy) return
        _uiState.update { current ->
            current.copy(busy = true, notice = null, progressDone = 0, progressTotal = 0)
        }
        viewModelScope.launch {
            val ok = when (pending.action) {
                PdfPendingSaveAction.Merge -> engine.mergeTo(
                    uris = state.mergeFiles.map { file -> file.uri() },
                    outputUri = uri,
                    dpi = MERGE_DPI,
                    onProgress = { done, total -> updateProgress(done, total) },
                )

                PdfPendingSaveAction.Compress -> {
                    val file = state.singleFile
                    if (file == null) {
                        false
                    } else {
                        engine.compressTo(
                            uri = file.uri(),
                            outputUri = uri,
                            dpi = state.quality.dpi,
                            onProgress = { done, total -> updateProgress(done, total) },
                        )
                    }
                }
            }
            _uiState.update { current ->
                current.copy(
                    busy = false,
                    notice = when {
                        !ok -> PdfToolsNotice.FAILED
                        pending.action == PdfPendingSaveAction.Merge -> PdfToolsNotice.MERGE_DONE
                        else -> PdfToolsNotice.COMPRESS_DONE
                    },
                )
            }
        }
    }

    /** Resultado del selector de carpeta para separar o pasar a JPG. */
    fun onFolderUri(uri: Uri?) {
        val pending = _uiState.value.pendingFolder ?: return
        _uiState.update { state -> state.copy(pendingFolder = null) }
        if (uri == null) {
            _uiState.update { state -> state.copy(notice = PdfToolsNotice.CANCELLED) }
            return
        }
        val state = _uiState.value
        val file = state.singleFile ?: return
        if (state.busy) return
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }
        _uiState.update { current ->
            current.copy(busy = true, notice = null, progressDone = 0, progressTotal = 0)
        }
        viewModelScope.launch {
            val result = when (pending.action) {
                PdfPendingFolderAction.Split -> {
                    val ranges = pendingRanges
                    engine.splitTo(
                        uri = file.uri(),
                        ranges = ranges,
                        baseName = pendingSplitBase,
                        treeUri = uri,
                        dpi = state.quality.dpi,
                        onProgress = { done, total -> updateProgress(done, total) },
                    )
                }

                PdfPendingFolderAction.ToJpg -> engine.toJpgsTo(
                    uri = file.uri(),
                    baseName = PdfToolsMath.sanitizeBaseName(file.name),
                    treeUri = uri,
                    dpi = state.quality.dpi,
                    jpegQuality = PDF_JPG_QUALITY,
                    onProgress = { done, total -> updateProgress(done, total) },
                )
            }
            _uiState.update { current ->
                current.copy(
                    busy = false,
                    notice = when {
                        result <= 0 -> PdfToolsNotice.FAILED
                        pending.action == PdfPendingFolderAction.Split -> PdfToolsNotice.SPLIT_DONE
                        else -> PdfToolsNotice.JPG_DONE
                    },
                )
            }
        }
    }

    fun clearNotice() {
        _uiState.update { state -> state.copy(notice = null) }
    }

    // --- Apoyo ---------------------------------------------------------------

    private fun updateProgress(done: Int, total: Int) {
        _uiState.update { state ->
            state.copy(progressDone = done, progressTotal = total)
        }
    }

    private fun validateRanges(raw: String, pageCount: Int): Boolean {
        if (raw.isBlank()) return true
        if (pageCount <= 0) return false
        return PdfToolsMath.parseRanges(raw, pageCount) is RangeParseResult.Valid
    }

    private suspend fun inspectUri(uri: Uri): PdfToolFile? {
        val info = engine.inspect(uri) ?: return null
        val name = displayName(uri)
        val size = fileSize(uri)
        return PdfToolFile(
            uriString = uri.toString(),
            name = name,
            pageCount = info.pageCount,
            sizeBytes = size,
        )
    }

    private fun displayName(uri: Uri): String = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
            }
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: "documento.pdf"

    private fun fileSize(uri: Uri): Long = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                val index = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (index >= 0 && cursor.moveToFirst() && !cursor.isNull(index)) {
                    cursor.getLong(index)
                } else {
                    null
                }
            }
    }.getOrNull() ?: 0L

    private companion object {
        const val MAX_MERGE_FILES = 30
        const val MERGE_DPI = 150
    }
}
