package com.alexandersv010.asvtools.feature.nfc.clone

import android.nfc.NdefMessage
import android.nfc.Tag
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.feature.nfc.reader.NdefParser
import com.alexandersv010.asvtools.feature.nfc.writer.NfcTagWriter
import com.alexandersv010.asvtools.feature.nfc.writer.NfcWriteOutcome
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Locale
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

/**
 * ViewModel de la copia de etiquetas NFC.
 *
 * La primera etiqueta que se acerca se lee y se guarda en memoria; la
 * siguiente se escribe con el mismo mensaje NDEF. La copia es exacta, byte a
 * byte, y no toca el historial ni internet. Si la etiqueta de destino falla,
 * se puede reintentar sin volver a leer el origen.
 */
@HiltViewModel
class NfcCloneViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(NfcCloneUiState())
    val uiState: StateFlow<NfcCloneUiState> = _uiState.asStateFlow()

    private var pendingMessage: NdefMessage? = null
    private var sourceUid: String = ""

    fun onTagDiscovered(tag: Tag) {
        val state = _uiState.value
        if (state.isWorking || state.phase == NfcClonePhase.WRITING) return

        val uid = tag.id?.joinToString(":") { byte ->
            String.format(Locale.US, "%02X", byte)
        }.orEmpty()

        when (state.phase) {
            NfcClonePhase.WAITING_SOURCE -> readSource(tag, uid)
            NfcClonePhase.WAITING_TARGET -> {
                if (uid.isNotEmpty() && uid == sourceUid) {
                    _uiState.update { current -> current.copy(message = NfcCloneMessage.SAME_TAG) }
                } else {
                    writeTarget(tag, uid)
                }
            }

            NfcClonePhase.ERROR -> {
                if (uid.isNotEmpty() && uid == sourceUid) {
                    _uiState.update { current -> current.copy(message = NfcCloneMessage.SAME_TAG) }
                } else {
                    writeTarget(tag, uid)
                }
            }

            NfcClonePhase.WRITING, NfcClonePhase.SUCCESS -> Unit
        }
    }

    /** Prepara la escritura en otra etiqueta con el mismo origen. */
    fun writeAnother() {
        if (_uiState.value.phase != NfcClonePhase.SUCCESS) return
        _uiState.update { state ->
            state.copy(
                phase = NfcClonePhase.WAITING_TARGET,
                targetUid = null,
                bytesWritten = null,
                failure = null,
                message = null,
            )
        }
    }

    /** Tras un error de escritura, vuelve a esperar la etiqueta de destino. */
    fun retryTarget() {
        if (_uiState.value.phase != NfcClonePhase.ERROR) return
        _uiState.update { state ->
            state.copy(
                phase = NfcClonePhase.WAITING_TARGET,
                failure = null,
                message = null,
            )
        }
    }

    /** Descarta el origen y vuelve al paso 1. */
    fun changeSource() {
        pendingMessage = null
        sourceUid = ""
        _uiState.update {
            NfcCloneUiState(phase = NfcClonePhase.WAITING_SOURCE)
        }
    }

    private fun readSource(tag: Tag, uid: String) {
        _uiState.update { state -> state.copy(isWorking = true, message = null) }

        viewModelScope.launch {
            val outcome = withContext(Dispatchers.IO) {
                when (val raw = runCatching { NfcRawReader.read(tag) }.getOrNull()) {
                    is NfcRawReadOutcome.Success -> {
                        val content = runCatching { NdefParser.parseMessage(raw.message) }.getOrNull()
                        Triple(raw, content, null)
                    }

                    is NfcRawReadOutcome.Failure -> Triple(null, null, raw.error)
                    else -> Triple(null, null, null)
                }
            }

            val raw = outcome.first
            if (raw == null) {
                val message = when (outcome.third) {
                    NfcCloneSourceError.NO_NDEF -> NfcCloneMessage.SOURCE_NO_NDEF
                    NfcCloneSourceError.EMPTY_MESSAGE -> NfcCloneMessage.SOURCE_EMPTY
                    NfcCloneSourceError.TOO_LARGE -> NfcCloneMessage.SOURCE_TOO_LARGE
                    else -> NfcCloneMessage.SOURCE_READ_FAILED
                }
                _uiState.update { state ->
                    state.copy(isWorking = false, phase = NfcClonePhase.WAITING_SOURCE, message = message)
                }
                return@launch
            }

            val content = outcome.second
            pendingMessage = raw.message
            sourceUid = uid
            _uiState.update { state ->
                state.copy(
                    isWorking = false,
                    phase = NfcClonePhase.WAITING_TARGET,
                    source = NfcCloneSource(
                        uid = uid,
                        bytes = raw.bytes,
                        kind = content?.kind ?: com.alexandersv010.asvtools.feature.nfc.reader.NfcTagKind.UNKNOWN,
                        summary = content?.summary.orEmpty(),
                        records = content?.records.orEmpty(),
                    ),
                    message = null,
                    failure = null,
                    targetUid = null,
                    bytesWritten = null,
                )
            }
        }
    }

    private fun writeTarget(tag: Tag, uid: String) {
        val message = pendingMessage ?: run {
            changeSource()
            return
        }

        _uiState.update { state ->
            state.copy(
                isWorking = true,
                phase = NfcClonePhase.WRITING,
                failure = null,
                message = null,
            )
        }

        viewModelScope.launch {
            val outcome = try {
                withTimeout(WRITE_TIMEOUT_MS) {
                    withContext(Dispatchers.IO) { NfcTagWriter.write(tag, message) }
                }
            } catch (_: TimeoutCancellationException) {
                NfcWriteOutcome.TimedOut
            }

            val success = outcome as? NfcWriteOutcome.Success
            _uiState.update { state ->
                if (success != null) {
                    state.copy(
                        isWorking = false,
                        phase = NfcClonePhase.SUCCESS,
                        targetUid = uid.ifEmpty { success.uid },
                        bytesWritten = success.bytesWritten,
                        failure = null,
                    )
                } else {
                    state.copy(
                        isWorking = false,
                        phase = NfcClonePhase.ERROR,
                        failure = outcome,
                    )
                }
            }
        }
    }
}
