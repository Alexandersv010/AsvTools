package com.alexandersv010.asvtools.feature.nfc.batch

import android.nfc.NdefMessage
import android.nfc.Tag
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.local.entity.NfcTagEntity
import com.alexandersv010.asvtools.data.repository.NfcTagRepository
import com.alexandersv010.asvtools.feature.nfc.reader.NdefParser
import com.alexandersv010.asvtools.feature.nfc.reader.NfcTagFormatter
import com.alexandersv010.asvtools.feature.nfc.writer.NdefMessageBuilder
import com.alexandersv010.asvtools.feature.nfc.writer.NfcTagWriter
import com.alexandersv010.asvtools.feature.nfc.writer.NfcWriteDispatcher
import com.alexandersv010.asvtools.feature.nfc.writer.NfcWriteDraft
import com.alexandersv010.asvtools.feature.nfc.writer.NfcWriteOutcome
import com.alexandersv010.asvtools.feature.nfc.writer.NfcWritePreview
import com.alexandersv010.asvtools.feature.nfc.writer.NfcWriteValidation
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

private const val BATCH_WRITE_TIMEOUT_MS = 15_000L

/**
 * ViewModel de la escritura NFC por lotes.
 *
 * Construye un solo NDEF con el contenido del formulario y lo escribe en cada
 * etiqueta que se acerca, usando el mismo [NfcTagWriter] y el mismo
 * [NfcWriteDispatcher] que el escritor de una sola etiqueta. Cada intento se
 * apunta en la lista del lote y el usuario puede detenerlo cuando quiera.
 */
@HiltViewModel
class NfcBatchWriteViewModel @Inject constructor(
    private val repository: NfcTagRepository,
) : ViewModel() {

    private val mutableUiState = MutableStateFlow(NfcBatchUiState())
    val uiState: StateFlow<NfcBatchUiState> = mutableUiState.asStateFlow()

    private var pendingMessage: NdefMessage? = null
    private var pendingPreview: NfcWritePreview? = null

    init {
        refreshPreview()
        viewModelScope.launch {
            NfcWriteDispatcher.tags.collect { tag -> onTagDiscovered(tag) }
        }
    }

    fun updateDraft(draft: NfcWriteDraft) {
        if (mutableUiState.value.phase != NfcBatchPhase.FORM) return
        mutableUiState.update { state -> state.copy(draft = draft, validation = null) }
        refreshPreview()
    }

    fun onTotalChanged(value: String) {
        if (mutableUiState.value.phase != NfcBatchPhase.FORM) return
        val digits = value.filter { char -> char.isDigit() }.take(3)
        mutableUiState.update { state -> state.copy(totalText = digits, totalError = null) }
    }

    /** Valida contenido y cantidad, y pasa a esperar la primera etiqueta. */
    fun startBatch() {
        if (mutableUiState.value.phase != NfcBatchPhase.FORM) return

        val state = mutableUiState.value
        val validation = NdefMessageBuilder.validate(state.draft)
        if (validation != null) {
            mutableUiState.update { current -> current.copy(validation = validation) }
            return
        }

        val total = NfcBatchRules.parseTotal(state.totalText)
        if (total == null) {
            mutableUiState.update { current ->
                current.copy(totalError = NfcBatchRules.totalError(state.totalText) ?: NfcBatchTotalError.RANGE)
            }
            return
        }

        val message = runCatching { NdefMessageBuilder.build(state.draft) }.getOrNull()
        if (message == null) {
            mutableUiState.update { current ->
                current.copy(validation = NfcWriteValidation.INVALID_CONTENT)
            }
            return
        }

        pendingMessage = message
        pendingPreview = previewOf(message)

        mutableUiState.update { current ->
            current.copy(
                phase = NfcBatchPhase.WAITING,
                preview = pendingPreview,
                validation = null,
                totalError = null,
                total = total,
                items = emptyList(),
                stopped = false,
            )
        }
    }

    /** Detiene el lote mientras espera la siguiente etiqueta y enseña el resumen. */
    fun stopBatch() {
        if (mutableUiState.value.phase != NfcBatchPhase.WAITING) return
        mutableUiState.update { state ->
            state.copy(phase = NfcBatchPhase.SUMMARY, stopped = true)
        }
    }

    /** Empieza otro lote con el mismo contenido confirmado. */
    fun restartBatch() {
        if (mutableUiState.value.phase != NfcBatchPhase.SUMMARY) return
        if (pendingMessage == null) {
            backToForm()
            return
        }
        mutableUiState.update { state ->
            state.copy(
                phase = NfcBatchPhase.WAITING,
                items = emptyList(),
                stopped = false,
            )
        }
    }

    fun backToForm() {
        if (mutableUiState.value.phase == NfcBatchPhase.WRITING) return
        mutableUiState.update { state ->
            state.copy(
                phase = NfcBatchPhase.FORM,
                validation = null,
                totalError = null,
                total = 0,
                items = emptyList(),
                stopped = false,
            )
        }
        refreshPreview()
    }

    private fun onTagDiscovered(tag: Tag) {
        if (mutableUiState.value.phase != NfcBatchPhase.WAITING) return
        val message = pendingMessage ?: return

        mutableUiState.update { state -> state.copy(phase = NfcBatchPhase.WRITING) }

        viewModelScope.launch {
            val outcome = try {
                withTimeout(BATCH_WRITE_TIMEOUT_MS) {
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
        val status = NfcBatchRules.statusFor(outcome)
        val uid = success?.uid?.takeIf { value -> value.isNotBlank() }
            ?: NfcBatchRules.formatUid(tag.id)

        val preview = pendingPreview
        val savedId = if (success != null && preview != null) {
            runCatching { repository.saveTag(historyEntity(preview, success)) }.getOrNull()
        } else {
            null
        }
        val historySaved = success == null || savedId != null

        mutableUiState.update { state ->
            val items = state.items + NfcBatchItem(
                index = state.items.size + 1,
                uid = uid,
                status = status,
                outcome = outcome,
                historySaved = historySaved,
            )
            state.copy(
                items = items,
                phase = if (NfcBatchRules.isComplete(items.size, state.total)) {
                    NfcBatchPhase.SUMMARY
                } else {
                    NfcBatchPhase.WAITING
                },
            )
        }
    }

    private fun historyEntity(
        preview: NfcWritePreview,
        success: NfcWriteOutcome.Success,
    ): NfcTagEntity = NfcTagEntity(
        timestamp = System.currentTimeMillis(),
        type = preview.kind.name,
        summary = preview.summary,
        content = NfcTagFormatter.describeRecords(preview.records),
        technologies = success.technologies.joinToString(separator = ","),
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
