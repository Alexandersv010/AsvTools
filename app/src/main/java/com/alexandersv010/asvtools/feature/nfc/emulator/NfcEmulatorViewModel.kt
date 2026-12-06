package com.alexandersv010.asvtools.feature.nfc.emulator

import android.nfc.NfcAdapter
import android.nfc.cardemulation.CardEmulation
import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.feature.nfc.reader.NdefParser
import com.alexandersv010.asvtools.feature.nfc.writer.NdefMessageBuilder
import com.alexandersv010.asvtools.feature.nfc.writer.NfcWriteDraft
import com.alexandersv010.asvtools.feature.nfc.writer.NfcWritePreview
import com.alexandersv010.asvtools.feature.nfc.writer.NfcWriteValidation
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Error de arranque del emulador; se muestra en la pantalla. */
enum class NfcEmulatorError {
    NOT_PREFERRED,
    START_FAILED,
    TOO_LARGE,
}

/** Estado de la pantalla del emulador. */
data class NfcEmulatorUiState(
    val draft: NfcWriteDraft = NfcWriteDraft(),
    val preview: NfcWritePreview? = null,
    val validation: NfcWriteValidation? = null,
    /** Solo es true si el servicio preferido se marcó correctamente. */
    val isEmulating: Boolean = false,
    val selectCount: Int = 0,
    val readerConnected: Boolean = false,
    val error: NfcEmulatorError? = null,
)

/**
 * ViewModel del emulador.
 *
 * Mantiene el estado real de la emulación (no una variable suelta de la
 * pantalla), construye el NDEF con el mismo constructor del escritor y marca
 * o limpia el servicio preferido de HCE.
 */
@HiltViewModel
class NfcEmulatorViewModel @Inject constructor(
    private val preferences: NfcEmulatorPreferences,
) : ViewModel() {

    private val mutableUiState = MutableStateFlow(NfcEmulatorUiState())
    val uiState: StateFlow<NfcEmulatorUiState> = mutableUiState.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = preferences.lastDraft.firstOrNull() ?: return@launch
            if (mutableUiState.value.draft == NfcWriteDraft()) {
                mutableUiState.update { state -> state.copy(draft = saved) }
                refreshPreview()
            }
        }
        viewModelScope.launch {
            NfcEmulatorState.selectCount.collect { count ->
                mutableUiState.update { state -> state.copy(selectCount = count) }
            }
        }
        viewModelScope.launch {
            NfcEmulatorState.readerConnected.collect { connected ->
                mutableUiState.update { state -> state.copy(readerConnected = connected) }
            }
        }
    }

    fun updateDraft(draft: NfcWriteDraft) {
        if (mutableUiState.value.isEmulating) return
        mutableUiState.update { state -> state.copy(draft = draft, validation = null) }
        refreshPreview()
    }

    fun dismissError() {
        mutableUiState.update { state -> state.copy(error = null) }
    }

    /** Construye el NDEF y marca el servicio HCE como preferido. */
    fun startEmulation(activity: ComponentActivity) {
        if (mutableUiState.value.isEmulating) return

        val draft = mutableUiState.value.draft
        val validation = NdefMessageBuilder.validate(draft)
        if (validation != null) {
            mutableUiState.update { state -> state.copy(validation = validation) }
            return
        }

        val message = runCatching { NdefMessageBuilder.build(draft) }.getOrNull()
        if (message == null) {
            mutableUiState.update { state -> state.copy(error = NfcEmulatorError.START_FAILED) }
            return
        }

        val bytes = message.toByteArray()
        if (bytes.size > Type4TagLimits.MAX_NDEF_MESSAGE_SIZE) {
            mutableUiState.update { state -> state.copy(error = NfcEmulatorError.TOO_LARGE) }
            return
        }

        NfcEmulatorState.begin(bytes)

        val started = runCatching {
            val adapter = NfcAdapter.getDefaultAdapter(activity) ?: return@runCatching false
            // El lector usa reader mode; aquí no puede estar activo.
            runCatching { adapter.disableReaderMode(activity) }
            CardEmulation.getInstance(adapter).setPreferredService(
                activity,
                android.content.ComponentName(activity, AsvHceService::class.java),
            )
        }.getOrDefault(false)

        if (!started) {
            NfcEmulatorState.end()
            mutableUiState.update { state ->
                state.copy(
                    isEmulating = false,
                    error = NfcEmulatorError.NOT_PREFERRED,
                    readerConnected = false,
                    selectCount = 0,
                )
            }
            return
        }

        mutableUiState.update { state ->
            state.copy(
                isEmulating = true,
                validation = null,
                error = null,
                selectCount = 0,
                readerConnected = false,
            )
        }
        viewModelScope.launch { preferences.save(draft) }
    }

    /** Suelta el servicio preferido; se llama al parar y al salir de la pantalla. */
    fun stopEmulation(activity: ComponentActivity) {
        if (!mutableUiState.value.isEmulating) return

        runCatching {
            val adapter = NfcAdapter.getDefaultAdapter(activity)
            if (adapter != null) {
                CardEmulation.getInstance(adapter).unsetPreferredService(activity)
            }
        }

        NfcEmulatorState.end()
        mutableUiState.update { state ->
            state.copy(
                isEmulating = false,
                readerConnected = false,
                selectCount = 0,
            )
        }
    }

    private fun refreshPreview() {
        val draft = mutableUiState.value.draft
        val preview = if (NdefMessageBuilder.validate(draft) == null) {
            runCatching { NdefMessageBuilder.build(draft) }.getOrNull()?.let { message ->
                val content = NdefParser.parseMessage(message)
                NfcWritePreview(
                    kind = content.kind,
                    summary = content.summary,
                    sizeBytes = message.toByteArray().size,
                    records = content.records,
                )
            }
        } else {
            null
        }

        mutableUiState.update { state -> state.copy(preview = preview) }
    }
}
