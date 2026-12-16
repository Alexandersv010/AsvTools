package com.alexandersv010.asvtools.feature.system.storage

import android.content.IntentSender
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Aviso efímero del analizador. */
enum class StorageNotice {
    DELETED,
    DELETE_FAILED,
    OPEN_FAILED,
    HASH_LIMIT,
}

/** Petición de borrado que debe confirmar el sistema. */
data class SystemDeleteRequest(
    val id: Long,
    val intentSender: IntentSender,
)

/** Estado visible del analizador de almacenamiento. */
data class StorageUiState(
    val isLoading: Boolean = true,
    val hasMediaAccess: Boolean = false,
    val hasUsageAccess: Boolean = false,
    val totalBytes: Long = 0L,
    val freeBytes: Long = 0L,
    val files: List<StorageFileInfo> = emptyList(),
    val categories: List<CategoryTotal> = emptyList(),
    val largest: List<StorageFileInfo> = emptyList(),
    val appsBytes: Long? = null,
    val appsCount: Int? = null,
    val isScanningDuplicates: Boolean = false,
    val duplicateProgress: Int = 0,
    val duplicateTotal: Int = 0,
    val duplicatesScanned: Boolean = false,
    val duplicates: List<DuplicateGroup> = emptyList(),
    val selectedDuplicateIds: Set<Long> = emptySet(),
    val pendingLegacyDelete: List<String>? = null,
    val systemDeleteRequest: SystemDeleteRequest? = null,
    val notice: StorageNotice? = null,
) {
    val usedBytes: Long get() = (totalBytes - freeBytes).coerceAtLeast(0L)
    val usedFraction: Float
        get() = if (totalBytes > 0L) (usedBytes.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
}

/**
 * Analizador de almacenamiento.
 *
 * Escanea MediaStore al momento (sin Room), mide apps con StorageStatsManager
 * si hay acceso de uso y busca duplicados por tamaño + SHA-256 parcial y
 * completo. Los borrados siempre pasan por confirmación del sistema o por un
 * diálogo claro: nunca se borra nada en silencio.
 */
@HiltViewModel
class StorageAnalyzerViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val scanner: StorageScanner,
) : ViewModel() {

    private val mutableUiState = MutableStateFlow(StorageUiState())
    val uiState: StateFlow<StorageUiState> = mutableUiState.asStateFlow()

    private var duplicateJob: Job? = null
    private var deleteRequestCounter = 0L

    init {
        refresh()
    }

    /** Al volver a la pantalla: comprueba permisos y escanea si ya hay acceso. */
    fun onScreenVisible() {
        val media = scanner.hasMediaAccess()
        val usage = scanner.hasUsageAccess()
        val state = mutableUiState.value
        if (media != state.hasMediaAccess || usage != state.hasUsageAccess) {
            refresh()
        }
    }

    fun refresh(keepNotice: Boolean = false) {
        duplicateJob?.cancel()
        quickHashes.clear()
        val mediaAccess = scanner.hasMediaAccess()
        val usageAccess = scanner.hasUsageAccess()
        mutableUiState.update { state ->
            state.copy(
                isLoading = true,
                hasMediaAccess = mediaAccess,
                hasUsageAccess = usageAccess,
                notice = if (keepNotice) state.notice else null,
                pendingLegacyDelete = null,
                systemDeleteRequest = null,
                isScanningDuplicates = false,
                duplicatesScanned = false,
                duplicates = emptyList(),
                selectedDuplicateIds = emptySet(),
            )
        }
        viewModelScope.launch {
            val result = scanner.scan()
            val files = result.files
            val categories = buildCategories(
                files = files,
                appsBytes = result.appsBytes,
                appsCount = result.appsCount,
            )
            mutableUiState.update { state ->
                state.copy(
                    isLoading = false,
                    hasMediaAccess = mediaAccess,
                    hasUsageAccess = usageAccess,
                    totalBytes = result.totalBytes,
                    freeBytes = result.freeBytes,
                    files = files,
                    categories = categories,
                    largest = StorageMath.largest(files, LARGEST_LIMIT),
                    appsBytes = result.appsBytes,
                    appsCount = result.appsCount,
                )
            }
        }
    }

    fun requiredPermissions(): List<String> = scanner.requiredMediaPermissions()

    fun startDuplicateScan() {
        if (mutableUiState.value.isScanningDuplicates) return
        quickHashes.clear()
        val files = mutableUiState.value.files
        if (files.isEmpty()) {
            mutableUiState.update { state ->
                state.copy(duplicatesScanned = true, duplicates = emptyList())
            }
            return
        }

        val sizeGroups = StorageMath.sizeGroups(files)
        val candidates = sizeGroups.flatMap { group -> group.files }.take(MAX_HASH_FILES)
        if (candidates.isEmpty()) {
            mutableUiState.update { state ->
                state.copy(
                    duplicatesScanned = true,
                    duplicates = emptyList(),
                    selectedDuplicateIds = emptySet(),
                    duplicateProgress = 0,
                    duplicateTotal = 0,
                )
            }
            return
        }

        mutableUiState.update { state ->
            state.copy(
                isScanningDuplicates = true,
                duplicatesScanned = false,
                duplicates = emptyList(),
                selectedDuplicateIds = emptySet(),
                duplicateProgress = 0,
                duplicateTotal = candidates.size,
                notice = null,
            )
        }
        duplicateJob = viewModelScope.launch {
            val entries = mutableListOf<DuplicateEntry>()
            var processed = 0
            candidates.forEach { file ->
                val quick = scanner.quickHash(file.uri)
                if (quick != null) {
                    // Se guarda el hash rápido en un mapa temporal por tamaño.
                    quickHashes.getOrPut(file.sizeBytes) { mutableMapOf() }
                        .getOrPut(quick) { mutableListOf() }
                        .add(file)
                }
                processed += 1
                if (processed % PROGRESS_EVERY == 0) {
                    mutableUiState.update { state -> state.copy(duplicateProgress = processed) }
                }
            }

            // Solo los grupos con el mismo tamaño y el mismo hash rápido pasan a hash completo.
            val fullCandidates = buildList {
                quickHashes.values.forEach { byHash ->
                    byHash.values.forEach { group ->
                        if (group.size >= 2) addAll(group)
                    }
                }
            }
            quickHashes.clear()
            val fullTotal = fullCandidates.size
            mutableUiState.update { state ->
                state.copy(duplicateTotal = fullTotal.coerceAtLeast(1), duplicateProgress = 0)
            }
            var fullDone = 0
            fullCandidates.forEach { file ->
                val full = scanner.fullHash(file.uri)
                if (full != null) entries += DuplicateEntry(file, full)
                fullDone += 1
                if (fullDone % PROGRESS_EVERY == 0 || fullDone == fullTotal) {
                    mutableUiState.update { state -> state.copy(duplicateProgress = fullDone) }
                }
            }
            val groups = StorageMath.groupDuplicates(entries)
            val truncated = candidates.size >= MAX_HASH_FILES
            mutableUiState.update { state ->
                state.copy(
                    isScanningDuplicates = false,
                    duplicatesScanned = true,
                    duplicates = groups,
                    duplicateProgress = 0,
                    duplicateTotal = 0,
                    notice = if (truncated) StorageNotice.HASH_LIMIT else state.notice,
                )
            }
        }
    }

    fun cancelDuplicateScan() {
        duplicateJob?.cancel()
        duplicateJob = null
        quickHashes.clear()
        mutableUiState.update { state ->
            state.copy(
                isScanningDuplicates = false,
                duplicateProgress = 0,
                duplicateTotal = 0,
                duplicatesScanned = false,
                duplicates = emptyList(),
                selectedDuplicateIds = emptySet(),
            )
        }
    }

    fun toggleDuplicateSelection(fileId: Long) {
        mutableUiState.update { state ->
            val selected = state.selectedDuplicateIds.toMutableSet().apply {
                if (!add(fileId)) remove(fileId)
            }
            state.copy(selectedDuplicateIds = selected)
        }
    }

    /** Pide borrar las URIs indicadas con confirmación del sistema o diálogo. */
    fun requestDelete(uriStrings: List<String>) {
        val uris = uriStrings.mapNotNull { raw ->
            runCatching { Uri.parse(raw) }.getOrNull()
        }.filter { uri -> uri.scheme != null }
        if (uris.isEmpty()) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val pending = runCatching {
                MediaStore.createDeleteRequest(context.contentResolver, uris)
            }.getOrNull()
            if (pending != null) {
                deleteRequestCounter += 1
                mutableUiState.update { state ->
                    state.copy(
                        systemDeleteRequest = SystemDeleteRequest(
                            id = deleteRequestCounter,
                            intentSender = pending.intentSender,
                        ),
                    )
                }
            } else {
                mutableUiState.update { state -> state.copy(notice = StorageNotice.DELETE_FAILED) }
            }
        } else {
            mutableUiState.update { state ->
                state.copy(pendingLegacyDelete = uris.map { uri -> uri.toString() })
            }
        }
    }

    /** Confirmación propia en Android 9 y anteriores; en Android 10 pide permiso al sistema. */
    fun confirmLegacyDelete() {
        val uris = mutableUiState.value.pendingLegacyDelete ?: return
        mutableUiState.update { state -> state.copy(pendingLegacyDelete = null) }
        viewModelScope.launch {
            var deleted = 0
            var recoverable: IntentSender? = null
            withContext(Dispatchers.IO) {
                uris.forEach { raw ->
                    runCatching {
                        context.contentResolver.delete(Uri.parse(raw), null, null)
                    }.onSuccess { count ->
                        if (count > 0) deleted += 1
                    }.onFailure { error ->
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                            error is android.app.RecoverableSecurityException &&
                            recoverable == null
                        ) {
                            recoverable = error.userAction.actionIntent.intentSender
                        }
                    }
                }
            }
            when {
                recoverable != null -> {
                    deleteRequestCounter += 1
                    mutableUiState.update { state ->
                        state.copy(
                            systemDeleteRequest = SystemDeleteRequest(
                                id = deleteRequestCounter,
                                intentSender = recoverable!!,
                            ),
                        )
                    }
                }

                deleted > 0 -> {
                    mutableUiState.update { state -> state.copy(notice = StorageNotice.DELETED) }
                    refresh(keepNotice = true)
                }

                else -> mutableUiState.update { state ->
                    state.copy(notice = StorageNotice.DELETE_FAILED)
                }
            }
        }
    }

    fun dismissLegacyDelete() {
        mutableUiState.update { state -> state.copy(pendingLegacyDelete = null) }
    }

    fun onSystemDeleteResult(confirmed: Boolean) {
        mutableUiState.update { state ->
            state.copy(
                systemDeleteRequest = null,
                notice = if (confirmed) StorageNotice.DELETED else state.notice,
            )
        }
        if (confirmed) refresh(keepNotice = true)
    }

    fun onOpenFailed() {
        mutableUiState.update { state -> state.copy(notice = StorageNotice.OPEN_FAILED) }
    }

    fun onNoticeShown() {
        mutableUiState.update { state -> state.copy(notice = null) }
    }

    /** Borra por id las URIs seleccionadas de los duplicados. */
    fun deleteSelectedDuplicates() {
        val selectedIds = mutableUiState.value.selectedDuplicateIds
        if (selectedIds.isEmpty()) return
        val uris = mutableUiState.value.duplicates
            .flatMap { group -> group.files }
            .filter { file -> file.id in selectedIds }
            .map { file -> file.uri }
        requestDelete(uris)
    }

    private fun buildCategories(
        files: List<StorageFileInfo>,
        appsBytes: Long?,
        appsCount: Int?,
    ): List<CategoryTotal> {
        val base = StorageMath.groupByCategory(files)
        if (appsBytes == null) return base
        val existing = base.firstOrNull { total -> total.category == StorageCategory.APPS }
        val merged = CategoryTotal(
            category = StorageCategory.APPS,
            bytes = (existing?.bytes ?: 0L) + appsBytes,
            fileCount = (existing?.fileCount ?: 0) + (appsCount ?: 0),
        )
        return (base.filterNot { total -> total.category == StorageCategory.APPS } + merged)
            .sortedWith(
                compareByDescending<CategoryTotal> { total -> total.bytes }
                    .thenBy { total -> total.category.ordinal },
            )
    }

    private val quickHashes = mutableMapOf<Long, MutableMap<String, MutableList<StorageFileInfo>>>()

    private companion object {
        const val LARGEST_LIMIT = 25
        const val MAX_HASH_FILES = 4_000
        const val PROGRESS_EVERY = 8
    }
}
