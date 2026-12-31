package com.alexandersv010.asvtools.feature.utilities.duplicates

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.tasks.TaskManager
import com.alexandersv010.asvtools.core.tasks.TaskReporter
import com.alexandersv010.asvtools.core.tasks.TaskTool
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Carpeta elegida con el selector del sistema. */
data class DuplicateFolder(
    val uri: String,
    val label: String,
)

/** Aviso de la última operación. */
sealed interface DuplicateNotice {
    data object ScanFailed : DuplicateNotice
    data object Cancelled : DuplicateNotice
    data class Deleted(
        val deletedCount: Int,
        val failedNames: List<String>,
        val freedBytes: Long,
    ) : DuplicateNotice
}

/** Estado de la pantalla de duplicados. */
data class DuplicateFinderUiState(
    val folders: List<DuplicateFolder> = emptyList(),
    val isScanning: Boolean = false,
    val progress: DuplicateScanProgress? = null,
    val scannedFiles: Int = 0,
    val truncated: Boolean = false,
    val hasScanned: Boolean = false,
    val groups: List<DuplicateGroup> = emptyList(),
    val selected: Set<String> = emptySet(),
    val isDeleting: Boolean = false,
    val showConfirm: Boolean = false,
    val notice: DuplicateNotice? = null,
) {
    val potentialBytes: Long get() = groups.sumOf { group -> group.wastedBytes }
    val selectedCount: Int get() = DuplicateMath.selectedCount(groups, selected)
    val selectedBytes: Long get() = DuplicateMath.selectedBytes(groups, selected)
    val busy: Boolean get() = isScanning || isDeleting
    val canDelete: Boolean get() = selectedCount > 0 && !busy
}

/**
 * Buscador de duplicados por tamaño y SHA-256 sobre carpetas elegidas con el
 * selector del sistema. Los resultados viven solo en la sesión; no se guarda
 * nada en disco ni se toca ningún archivo hasta que el usuario confirma.
 */
@HiltViewModel
class DuplicateFinderViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val scanner: DuplicateScanner,
    private val taskManager: TaskManager,
) : ViewModel() {

    private val _uiState: MutableStateFlow<DuplicateFinderUiState> get() = sharedState
    val uiState: StateFlow<DuplicateFinderUiState> = sharedState.asStateFlow()

    fun addFolder(uri: Uri) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        }
        val entry = DuplicateFolder(uri = uri.toString(), label = folderLabel(uri))
        _uiState.update { state ->
            if (state.folders.any { folder -> folder.uri == entry.uri }) {
                state
            } else {
                state.copy(folders = state.folders + entry).withoutResults()
            }
        }
    }

    fun removeFolder(uriString: String) {
        if (_uiState.value.busy) return
        _uiState.update { state ->
            state.copy(folders = state.folders.filterNot { folder -> folder.uri == uriString })
                .withoutResults()
        }
    }

    fun startScan() {
        val state = _uiState.value
        if (state.folders.isEmpty() || state.busy || taskManager.isActive(TASK_ID)) return
        val enumerating = context.getString(R.string.task_phase_enumerating)
        _uiState.update { current ->
            current.copy(
                isScanning = true,
                progress = null,
                hasScanned = false,
                scannedFiles = 0,
                truncated = false,
                groups = emptyList(),
                selected = emptySet(),
                showConfirm = false,
                notice = null,
            )
        }
        val treeUris = state.folders.map { folder -> Uri.parse(folder.uri) }
        taskManager.launch(
            id = TASK_ID,
            toolId = TaskTool.DUPLICATES.key,
            title = context.getString(R.string.task_tool_duplicates),
            phase = enumerating,
        ) {
            runScan(treeUris)
        }
    }

    private suspend fun TaskReporter.runScan(treeUris: List<Uri>) {
        val enumerating = context.getString(R.string.task_phase_enumerating)
        val hashing = context.getString(R.string.task_phase_hashing)
        try {
            val outcome = scanner.scan(treeUris) { progress ->
                _uiState.update { current -> current.copy(progress = progress) }
                val fraction = if (progress.total > 0) {
                    progress.done.toFloat() / progress.total.toFloat()
                } else {
                    null
                }
                val phase = if (progress.phase == DuplicateScanPhase.HASHING) hashing else enumerating
                update(fraction, phase)
            }
            _uiState.update { current ->
                current.copy(
                    isScanning = false,
                    progress = null,
                    hasScanned = true,
                    scannedFiles = outcome.filesScanned,
                    truncated = outcome.truncated,
                    groups = outcome.groups,
                    selected = emptySet(),
                )
            }
            update(1f, hashing)
        } catch (error: CancellationException) {
            _uiState.update { current ->
                current.copy(
                    isScanning = false,
                    progress = null,
                    hasScanned = false,
                    scannedFiles = 0,
                    truncated = false,
                    groups = emptyList(),
                    selected = emptySet(),
                    notice = DuplicateNotice.Cancelled,
                )
            }
            throw error
        } catch (error: Exception) {
            _uiState.update { current ->
                current.copy(
                    isScanning = false,
                    progress = null,
                    hasScanned = false,
                    scannedFiles = 0,
                    truncated = false,
                    groups = emptyList(),
                    selected = emptySet(),
                    notice = DuplicateNotice.ScanFailed,
                )
            }
            throw error
        }
    }

    fun cancelScan() {
        if (_uiState.value.isScanning) {
            taskManager.cancel(TASK_ID)
        }
    }

    fun toggle(uri: String) {
        val state = _uiState.value
        if (state.busy) return
        val group = state.groups.firstOrNull { item -> item.files.any { it.uri == uri } } ?: return
        _uiState.update { current ->
            current.copy(selected = DuplicateMath.toggle(group, current.selected, uri))
        }
    }

    /** Marca todas las copias del grupo menos la primera. */
    fun selectExtras(groupKey: String) {
        val state = _uiState.value
        if (state.busy) return
        val group = state.groups.firstOrNull { item -> item.key == groupKey } ?: return
        _uiState.update { current ->
            current.copy(selected = DuplicateMath.keepFirst(group, current.selected))
        }
    }

    fun requestDelete() {
        if (_uiState.value.canDelete) {
            _uiState.update { current -> current.copy(showConfirm = true) }
        }
    }

    fun dismissConfirm() {
        _uiState.update { current -> current.copy(showConfirm = false) }
    }

    fun confirmDelete() {
        val state = _uiState.value
        if (state.busy) return
        val candidates = DuplicateMath.deleteCandidates(state.groups, state.selected)
        if (candidates.isEmpty()) return
        _uiState.update { current ->
            current.copy(showConfirm = false, isDeleting = true, notice = null)
        }
        viewModelScope.launch {
            val outcome = scanner.delete(candidates)
            val deletedUris = outcome.deleted.map { file -> file.uri }.toSet()
            val freedBytes = outcome.deleted.sumOf { file -> file.sizeBytes }
            _uiState.update { current ->
                current.copy(
                    isDeleting = false,
                    groups = DuplicateMath.afterDelete(current.groups, deletedUris),
                    selected = current.selected - deletedUris,
                    notice = DuplicateNotice.Deleted(
                        deletedCount = outcome.deleted.size,
                        failedNames = outcome.failed.map { failure -> failure.file.name },
                        freedBytes = freedBytes,
                    ),
                )
            }
        }
    }

    private fun DuplicateFinderUiState.withoutResults(): DuplicateFinderUiState = copy(
        progress = null,
        scannedFiles = 0,
        truncated = false,
        hasScanned = false,
        groups = emptyList(),
        selected = emptySet(),
        notice = null,
    )

    private fun folderLabel(uri: Uri): String {
        val queried = try {
            val rootUri = DocumentsContract.buildDocumentUriUsingTree(
                uri,
                DocumentsContract.getTreeDocumentId(uri),
            )
            context.contentResolver.query(
                rootUri,
                arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
        } catch (_: Exception) {
            null
        }
        if (!queried.isNullOrBlank()) return queried
        val decoded = Uri.decode(uri.lastPathSegment.orEmpty())
        return decoded.substringAfterLast(':').ifBlank { "Carpeta" }
    }

    private companion object {
        const val TASK_ID = "duplicates"
        val sharedState = MutableStateFlow(DuplicateFinderUiState())
    }
}
