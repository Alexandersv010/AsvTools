package com.alexandersv010.asvtools.feature.docs.library

import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.data.local.entity.ScannedDocumentEntity
import com.alexandersv010.asvtools.data.repository.DocumentRepository
import com.alexandersv010.asvtools.data.repository.GlobalHistoryRepository
import com.alexandersv010.asvtools.feature.docs.formatDocumentSize
import com.alexandersv010.asvtools.feature.docs.normalizeDocumentSearch
import com.alexandersv010.asvtools.feature.docs.sanitizeDocumentName
import com.alexandersv010.asvtools.feature.docs.scanner.DocumentStore
import com.alexandersv010.asvtools.feature.system.history.ToolHistoryKind
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Un PDF de la biblioteca, con su miniatura ya cargada. */
data class LibraryDocument(
    val id: Long,
    val name: String,
    val filePath: String,
    val pageCount: Int,
    val sizeBytes: Long,
    val createdAt: Long,
    val thumbnail: Bitmap? = null,
) {
    val sizeLabel: String get() = formatDocumentSize(sizeBytes)
}

/** Avisos de la biblioteca. */
enum class LibraryNotice {
    DELETED,
    DELETE_FAILED,
    RENAME_FAILED,
    SHARE_FAILED,
    NO_VIEWER,
}

/** Estado de «Documentos guardados». */
data class DocumentLibraryUiState(
    val documents: List<LibraryDocument> = emptyList(),
    val query: String = "",
    val isBusy: Boolean = false,
    val notice: LibraryNotice? = null,
    val pendingDelete: LibraryDocument? = null,
    val pendingRename: LibraryDocument? = null,
    val renameText: String = "",
)

/**
 * Biblioteca local de PDF.
 *
 * Observa Room, carga las miniaturas en IO y guarda una caché por ruta para no
 * releerlas en cada recomposición. Borrar elimina la fila, el PDF y la
 * miniatura; renombrar mueve también el archivo.
 */
@HiltViewModel
class DocumentLibraryViewModel @Inject constructor(
    private val repository: DocumentRepository,
    private val store: DocumentStore,
    private val history: GlobalHistoryRepository,
) : ViewModel() {

    private val mutableUiState = MutableStateFlow(DocumentLibraryUiState())
    val uiState: StateFlow<DocumentLibraryUiState> = mutableUiState.asStateFlow()

    private var allDocuments: List<ScannedDocumentEntity> = emptyList()
    private var allItems: List<LibraryDocument> = emptyList()
    private val thumbnailCache = mutableMapOf<String, Bitmap?>()

    init {
        viewModelScope.launch {
            repository.observeDocuments().collect { documents ->
                allDocuments = documents
                val items = documents.map { entity ->
                    LibraryDocument(
                        id = entity.id,
                        name = entity.name,
                        filePath = entity.filePath,
                        pageCount = entity.pageCount,
                        sizeBytes = entity.sizeBytes,
                        createdAt = entity.createdAt,
                        thumbnail = thumbnail(entity),
                    )
                }
                allItems = items
                mutableUiState.update { state ->
                    state.copy(documents = filter(items, state.query))
                }
            }
        }
    }

    private suspend fun thumbnail(entity: ScannedDocumentEntity): Bitmap? {
        val key = entity.filePath + ":" + entity.sizeBytes
        if (thumbnailCache.containsKey(key)) return thumbnailCache[key]
        val bitmap = withContext(Dispatchers.IO) { store.thumbnail(entity.filePath) }
        thumbnailCache[key] = bitmap
        return bitmap
    }

    private fun filter(
        documents: List<LibraryDocument>,
        query: String,
    ): List<LibraryDocument> {
        val normalized = normalizeDocumentSearch(query)
        if (normalized.isEmpty()) return documents
        return documents.filter { document ->
            normalizeDocumentSearch(document.name).contains(normalized)
        }
    }

    fun setQuery(value: String) {
        mutableUiState.update { state ->
            state.copy(query = value, documents = filter(allItems, value))
        }
    }

    fun fileUri(document: LibraryDocument): Uri? = store.uriFor(document.filePath)

    fun recordShare(document: LibraryDocument) {
        viewModelScope.launch {
            runCatching {
                history.add(
                    kind = ToolHistoryKind.DOCUMENT_SHARE,
                    title = document.name,
                    subtitle = "PDF compartido · ${document.sizeLabel}",
                    toolId = ToolId.DOCUMENTS.name,
                )
            }
        }
    }

    fun askDelete(document: LibraryDocument) {
        mutableUiState.update { state -> state.copy(pendingDelete = document) }
    }

    fun cancelDelete() {
        mutableUiState.update { state -> state.copy(pendingDelete = null) }
    }

    fun confirmDelete() {
        val document = mutableUiState.value.pendingDelete ?: return
        mutableUiState.update { state ->
            state.copy(pendingDelete = null, isBusy = true, notice = null)
        }
        viewModelScope.launch {
            val deleted = runCatching {
                store.delete(document.filePath)
                repository.delete(document.id)
            }.isSuccess

            if (deleted) {
                thumbnailCache.remove(document.filePath + ":" + document.sizeBytes)
                runCatching {
                    history.add(
                        kind = ToolHistoryKind.DOCUMENT_DELETE,
                        title = document.name,
                        subtitle = "PDF borrado",
                        toolId = ToolId.DOCUMENTS.name,
                    )
                }
                mutableUiState.update { state ->
                    state.copy(isBusy = false, notice = LibraryNotice.DELETED)
                }
            } else {
                mutableUiState.update { state ->
                    state.copy(isBusy = false, notice = LibraryNotice.DELETE_FAILED)
                }
            }
        }
    }

    fun startRename(document: LibraryDocument) {
        mutableUiState.update { state ->
            state.copy(pendingRename = document, renameText = document.name)
        }
    }

    fun updateRenameText(value: String) {
        mutableUiState.update { state -> state.copy(renameText = value.take(80)) }
    }

    fun cancelRename() {
        mutableUiState.update { state -> state.copy(pendingRename = null, renameText = "") }
    }

    fun confirmRename() {
        val document = mutableUiState.value.pendingRename ?: return
        val clean = sanitizeDocumentName(
            mutableUiState.value.renameText,
            fallback = document.name,
        )
        mutableUiState.update { state ->
            state.copy(pendingRename = null, renameText = "", isBusy = true, notice = null)
        }
        viewModelScope.launch {
            val newPath = store.renameFile(document.filePath, clean)
            if (newPath == null) {
                mutableUiState.update { state ->
                    state.copy(isBusy = false, notice = LibraryNotice.RENAME_FAILED)
                }
                return@launch
            }
            val newName = newPath.substringAfterLast('/').removeSuffix(".pdf")
            val updated = runCatching {
                repository.rename(document.id, newName, newPath)
            }.isSuccess
            if (!updated) {
                // Si la base falla, devuelve el archivo a su nombre anterior.
                store.renameFile(newPath, document.name)
                mutableUiState.update { state ->
                    state.copy(isBusy = false, notice = LibraryNotice.RENAME_FAILED)
                }
                return@launch
            }
            thumbnailCache.clear()
            mutableUiState.update { state -> state.copy(isBusy = false) }
        }
    }

    fun onNoViewer() {
        mutableUiState.update { state -> state.copy(notice = LibraryNotice.NO_VIEWER) }
    }

    fun onNoticeShown() {
        mutableUiState.update { state -> state.copy(notice = null) }
    }
}
