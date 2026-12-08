package com.alexandersv010.asvtools.feature.filehash

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Los dos huecos del comparador. */
enum class HashSlot {
    FIRST,
    SECOND,
}

/** Estado completo de «Comparar archivos por hash». */
data class HashUiState(
    val first: HashSlotUi = HashSlotUi(),
    val second: HashSlotUi = HashSlotUi(),
    val comparison: HashComparison? = null,
    val notice: HashNotice? = null,
) {
    /** Con tamaños distintos se puede pedir el cálculo igualmente. */
    val canHashAnyway: Boolean
        get() = comparison == HashComparison.SIZE_DIFFERENT &&
            first.status !is HashSlotStatus.Done &&
            second.status !is HashSlotStatus.Done
}

/**
 * ViewModel de «Comparar archivos por hash».
 *
 * Lee los dos archivos por bloques y calcula MD5, SHA-1 y SHA-256 a la vez.
 * Si los tamaños ya difieren no gasta tiempo hasheando: lo dice al instante.
 */
@HiltViewModel
class HashComparisonViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val reader: FileFingerprintReader,
) : ViewModel() {

    private val sharedFileUri: String =
        savedStateHandle.get<String>("sharedFileUri").orEmpty()

    private val mutableUiState = MutableStateFlow(HashUiState())
    val uiState: StateFlow<HashUiState> = mutableUiState.asStateFlow()

    private val uris = mutableMapOf<HashSlot, Uri>()
    private val jobs = mutableMapOf<HashSlot, Job>()
    private var hashAnyway = false

    init {
        if (sharedFileUri.isNotBlank()) {
            load(HashSlot.FIRST, Uri.parse(sharedFileUri))
        }
    }

    /** Carga el archivo de un hueco, con su nombre, tamaño y fecha. */
    fun load(slot: HashSlot, uri: Uri) {
        jobs.remove(slot)?.cancel()
        uris[slot] = uri
        hashAnyway = false
        updateSlot(slot) { HashSlotUi() }
        mutableUiState.update { state -> state.copy(comparison = null, notice = null) }

        viewModelScope.launch {
            val info = reader.info(uri)
            if (info == null) {
                uris.remove(slot)
                updateSlot(slot) { HashSlotUi() }
                mutableUiState.update { state -> state.copy(notice = HashNotice.FILE_FAILED) }
                return@launch
            }

            updateSlot(slot) { HashSlotUi(info = info) }
            evaluate()
        }
    }

    /** Cancela el cálculo de un hueco y lo deja listo para reintentar. */
    fun cancel(slot: HashSlot) {
        jobs.remove(slot)?.cancel()
        updateSlot(slot) { current -> current.copy(status = HashSlotStatus.Empty) }
        mutableUiState.update { state -> state.copy(comparison = null) }
    }

    /** Vacía un hueco. */
    fun clear(slot: HashSlot) {
        jobs.remove(slot)?.cancel()
        uris.remove(slot)
        hashAnyway = false
        updateSlot(slot) { HashSlotUi() }
        mutableUiState.update { state -> state.copy(comparison = null) }
    }

    /** Reintenta el cálculo de un hueco que había fallado. */
    fun retry(slot: HashSlot) {
        if (mutableUiState.value.slot(slot).info == null) return
        startHash(slot)
    }

    /** Calcula los hashes aunque los tamaños ya digan que son distintos. */
    fun hashAnyway() {
        if (mutableUiState.value.comparison != HashComparison.SIZE_DIFFERENT) return
        this.hashAnyway = true
        hashBoth()
    }

    fun onNoticeShown() {
        mutableUiState.update { state -> state.copy(notice = null) }
    }

    private fun evaluate() {
        val state = mutableUiState.value
        val firstInfo = state.first.info ?: return
        val secondInfo = state.second.info ?: return

        if (firstInfo.sizeBytes != secondInfo.sizeBytes) {
            mutableUiState.update { current ->
                current.copy(comparison = HashComparison.SIZE_DIFFERENT)
            }
            if (!hashAnyway) return
        }

        hashBoth()
    }

    private fun hashBoth() {
        listOf(HashSlot.FIRST, HashSlot.SECOND).forEach { slot ->
            if (mutableUiState.value.slot(slot).info != null) startHash(slot)
        }
    }

    private fun startHash(slot: HashSlot) {
        val uri = uris[slot] ?: return
        val info = mutableUiState.value.slot(slot).info ?: return
        jobs.remove(slot)?.cancel()
        updateSlot(slot) { current -> current.copy(status = HashSlotStatus.Working(0f)) }

        jobs[slot] = viewModelScope.launch {
            val digests = compute(uri, info, slot)
            if (digests == null) {
                updateSlot(slot) { current -> current.copy(status = HashSlotStatus.Failed) }
                mutableUiState.update { state -> state.copy(notice = HashNotice.HASH_FAILED) }
                return@launch
            }

            updateSlot(slot) { current ->
                current.copy(status = HashSlotStatus.Done(digests))
            }
            updateComparison()
        }
    }

    private suspend fun compute(
        uri: Uri,
        info: FileFingerprintInfo,
        slot: HashSlot,
    ): Map<HashAlgorithm, String>? = withContext(Dispatchers.IO) {
        val stream = reader.openStream(uri) ?: return@withContext null
        stream.use { input ->
            val job = coroutineContext[Job]
            var lastUpdate = 0L
            try {
                FileHashing.digests(
                    input = input,
                    totalBytes = info.sizeBytes.takeIf { size -> size > 0 },
                    onProgress = { value ->
                        job?.ensureActive()
                        val now = System.currentTimeMillis()
                        if (value >= 1f || now - lastUpdate >= PROGRESS_INTERVAL_MS) {
                            lastUpdate = now
                            updateSlot(slot) { current ->
                                current.copy(status = HashSlotStatus.Working(value))
                            }
                        }
                    },
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }
        }
    }

    private fun updateComparison() {
        val state = mutableUiState.value
        val first = state.first
        val second = state.second
        val comparison = when {
            first.info == null || second.info == null -> null
            first.info.sizeBytes != second.info.sizeBytes -> HashComparison.SIZE_DIFFERENT
            first.status is HashSlotStatus.Done && second.status is HashSlotStatus.Done -> {
                val firstDigests = (first.status as HashSlotStatus.Done).digests
                val secondDigests = (second.status as HashSlotStatus.Done).digests
                if (digestsMatch(firstDigests, secondDigests)) {
                    HashComparison.IDENTICAL
                } else {
                    HashComparison.DIFFERENT
                }
            }

            else -> null
        }
        mutableUiState.update { current -> current.copy(comparison = comparison) }
    }

    private fun updateSlot(slot: HashSlot, transform: (HashSlotUi) -> HashSlotUi) {
        mutableUiState.update { state ->
            when (slot) {
                HashSlot.FIRST -> state.copy(first = transform(state.first))
                HashSlot.SECOND -> state.copy(second = transform(state.second))
            }
        }
    }

    private fun HashUiState.slot(slot: HashSlot): HashSlotUi = when (slot) {
        HashSlot.FIRST -> first
        HashSlot.SECOND -> second
    }

    private companion object {
        const val PROGRESS_INTERVAL_MS = 80L
    }
}
