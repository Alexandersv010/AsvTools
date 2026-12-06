package com.alexandersv010.asvtools.feature.nfc.writer

import android.nfc.NdefMessage
import android.nfc.Tag
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.local.entity.NfcTagEntity
import com.alexandersv010.asvtools.data.repository.NfcTagRepository
import com.alexandersv010.asvtools.feature.nfc.reader.NdefParser
import com.alexandersv010.asvtools.feature.nfc.reader.NfcTagFormatter
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

private const val WRITE_TIMEOUT_MS = 15_000L
private const val LOCK_TIMEOUT_MS = 15_000L

/**
 * ViewModel del escritor NFC.
 *
 * Construye el NDEF, lo vuelve a parsear para la previsualización y solo
 * escribe cuando el usuario ha confirmado y acerca una etiqueta. El bloqueo
 * como solo lectura es una acción aparte, con su propia confirmación y sin
 * efecto sobre la escritura ya hecha.
 */
@HiltViewModel
class NfcWriterViewModel @Inject constructor(
    private val repository: NfcTagRepository,
) : ViewModel() {

    private val mutableUiState = MutableStateFlow(NfcWriterUiState())
    val uiState: StateFlow<NfcWriterUiState> = mutableUiState.asStateFlow()

    private var pendingMessage: NdefMessage? = null
    private var pendingPreview: NfcWritePreview? = null
    private var pendingLockTag: Tag? = null
    private var historyId: Long? = null

    init {
        refreshPreview()
        viewModelScope.launch {
            NfcWriteDispatcher.tags.collect { tag -> onTagDiscovered(tag) }
        }
    }

    fun updateDraft(draft: NfcWriteDraft) {
        if (mutableUiState.value.phase != NfcWritePhase.FORM) return
        mutableUiState.update { state -> state.copy(draft = draft, validation = null) }
        refreshPreview()
    }

    fun setLockAfterWrite(enabled: Boolean) {
        mutableUiState.update { state -> state.copy(lockAfterWrite = enabled) }
    }

    /** Valida y pasa a esperar la etiqueta; nunca escribe aquí. */
    fun startWrite() {
        if (mutableUiState.value.phase != NfcWritePhase.FORM) return

        val draft = mutableUiState.value.draft
        val validation = NdefMessageBuilder.validate(draft)
        if (validation != null) {
            mutableUiState.update { state -> state.copy(validation = validation) }
            return
        }

        val message = runCatching { NdefMessageBuilder.build(draft) }.getOrNull()
        if (message == null) {
            mutableUiState.update { state ->
                state.copy(validation = NfcWriteValidation.INVALID_CONTENT)
            }
            return
        }

        pendingMessage = message
        pendingPreview = previewOf(message)
        pendingLockTag = null
        historyId = null

        mutableUiState.update { state ->
            state.copy(
                phase = NfcWritePhase.WAITING,
                preview = pendingPreview,
                validation = null,
                failure = null,
                result = null,
                lockError = false,
            )
        }
    }

    /** Cancela la espera sin haber escrito nada. */
    fun cancelWrite() {
        if (mutableUiState.value.phase != NfcWritePhase.WAITING) return
        mutableUiState.update { state -> state.copy(phase = NfcWritePhase.FORM, failure = null) }
    }

    fun retryWrite() {
        if (mutableUiState.value.phase != NfcWritePhase.ERROR) return
        if (pendingMessage == null) {
            pendingMessage = runCatching {
                NdefMessageBuilder.build(mutableUiState.value.draft)
            }.getOrNull()
        }
        if (pendingMessage == null) {
            mutableUiState.update { state -> state.copy(phase = NfcWritePhase.FORM) }
            return
        }
        mutableUiState.update { state ->
            state.copy(phase = NfcWritePhase.WAITING, failure = null)
        }
    }

    /** Prepara otra etiqueta con el mismo mensaje ya confirmado. */
    fun writeAnother() {
        if (mutableUiState.value.phase != NfcWritePhase.SUCCESS) return
        if (mutableUiState.value.showLockConfirmation) return
        mutableUiState.update { state ->
            state.copy(phase = NfcWritePhase.WAITING, result = null, failure = null, lockError = false)
        }
    }

    fun backToForm() {
        pendingLockTag = null
        historyId = null
        mutableUiState.update { state ->
            state.copy(
                phase = NfcWritePhase.FORM,
                result = null,
                failure = null,
                showLockConfirmation = false,
                lockError = false,
            )
        }
        refreshPreview()
    }

    /** Segunda confirmación del bloqueo: aquí sí se llama a makeReadOnly. */
    fun confirmLock() {
        val tag = pendingLockTag ?: return
        if (mutableUiState.value.phase != NfcWritePhase.SUCCESS) return

        mutableUiState.update { state ->
            state.copy(showLockConfirmation = false, phase = NfcWritePhase.WRITING, lockError = false)
        }

        viewModelScope.launch {
            val outcome = try {
                withTimeout(LOCK_TIMEOUT_MS) {
                    withContext(Dispatchers.IO) { NfcTagWriter.makeReadOnly(tag) }
                }
            } catch (_: TimeoutCancellationException) {
                NfcLockOutcome.TimedOut
            }

            val locked = outcome == NfcLockOutcome.Success ||
                outcome == NfcLockOutcome.AlreadyReadOnly
            if (locked) {
                historyId?.let { id -> runCatching { repository.markNotWritable(id) } }
            }
            pendingLockTag = null

            mutableUiState.update { state ->
                state.copy(
                    phase = NfcWritePhase.SUCCESS,
                    result = state.result?.copy(locked = locked),
                    lockError = !locked,
                )
            }
        }
    }

    /** «Ahora no»: la etiqueta se queda escrita y escribible. */
    fun dismissLockConfirmation() {
        pendingLockTag = null
        mutableUiState.update { state -> state.copy(showLockConfirmation = false) }
    }

    private fun onTagDiscovered(tag: Tag) {
        if (mutableUiState.value.phase != NfcWritePhase.WAITING) return
        val message = pendingMessage ?: return

        mutableUiState.update { state ->
            state.copy(phase = NfcWritePhase.WRITING, failure = null)
        }

        viewModelScope.launch {
            val outcome = try {
                withTimeout(WRITE_TIMEOUT_MS) {
                    withContext(Dispatchers.IO) { NfcTagWriter.write(tag, message) }
                }
            } catch (_: TimeoutCancellationException) {
                NfcWriteOutcome.TimedOut
            }
            handleWriteOutcome(tag, outcome)
        }
    }

    private suspend fun handleWriteOutcome(tag: Tag, outcome: NfcWriteOutcome) {
        val success = outcome as? NfcWriteOutcome.Success
        if (success == null) {
            mutableUiState.update { state ->
                state.copy(phase = NfcWritePhase.ERROR, failure = outcome)
            }
            return
        }

        val preview = pendingPreview
        val savedId = if (preview != null) {
            runCatching { repository.saveTag(writeHistoryEntity(preview, success)) }.getOrNull()
        } else {
            null
        }
        historyId = savedId

        val shouldConfirmLock = mutableUiState.value.lockAfterWrite
        pendingLockTag = if (shouldConfirmLock) tag else null

        mutableUiState.update { state ->
            state.copy(
                phase = NfcWritePhase.SUCCESS,
                failure = null,
                result = NfcWriteSuccess(
                    uid = success.uid,
                    bytesWritten = success.bytesWritten,
                    capacityBytes = success.capacityBytes,
                    technologies = success.technologies,
                    locked = false,
                    historySaved = savedId != null,
                ),
                showLockConfirmation = shouldConfirmLock,
                lockError = false,
            )
        }
    }

    private fun writeHistoryEntity(
        preview: NfcWritePreview,
        success: NfcWriteOutcome.Success,
    ): NfcTagEntity = NfcTagEntity(
        timestamp = System.currentTimeMillis(),
        type = preview.kind.name,
        summary = preview.summary,
        content = NfcTagFormatter.describeRecords(preview.records),
        technologies = success.technologies.joinToString(separator = ", "),
        capacityBytes = success.capacityBytes,
        isWritable = true,
        uid = success.uid,
        origin = NfcTagEntity.ORIGIN_WRITE,
    )

    private fun refreshPreview() {
        val draft = mutableUiState.value.draft
        val message = if (NdefMessageBuilder.validate(draft) == null) {
            runCatching { NdefMessageBuilder.build(draft) }.getOrNull()
        } else {
            null
        }

        pendingMessage = message
        pendingPreview = message?.let { built -> previewOf(built) }

        mutableUiState.update { state -> state.copy(preview = pendingPreview) }
    }

    private fun previewOf(message: NdefMessage): NfcWritePreview {
        val content = NdefParser.parseMessage(message)
        return NfcWritePreview(
            kind = content.kind,
            summary = content.summary,
            sizeBytes = message.toByteArray().size,
            records = content.records,
        )
    }
}
