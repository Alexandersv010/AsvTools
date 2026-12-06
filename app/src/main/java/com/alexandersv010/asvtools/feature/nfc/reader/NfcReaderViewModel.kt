package com.alexandersv010.asvtools.feature.nfc.reader

import android.nfc.Tag
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.local.entity.NfcTagEntity
import com.alexandersv010.asvtools.data.repository.NfcTagRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Aviso de una sola vez tras guardar (o fallar) en el historial. */
enum class NfcSaveNotice {
    SAVED,
    ERROR,
}

/**
 * Estado del lector.
 *
 * [isSaved] indica que la lectura actual ya está en el historial (el botón se
 * desactiva); [notice] es el aviso efímero del snackbar.
 */
data class NfcReaderUiState(
    val isReading: Boolean = false,
    val scan: NfcTagScan? = null,
    val readError: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val notice: NfcSaveNotice? = null,
)

/**
 * ViewModel del lector NFC.
 *
 * El `ReaderCallback` llega en su propio hilo; aquí el parseo se mueve a IO y
 * el estado se publica en un StateFlow. Guardar es siempre explícito: una
 * lectura no entra en el historial hasta que el usuario lo pide.
 */
@HiltViewModel
class NfcReaderViewModel @Inject constructor(
    private val repository: NfcTagRepository,
) : ViewModel() {

    private val mutableUiState = MutableStateFlow(NfcReaderUiState())
    val uiState: StateFlow<NfcReaderUiState> = mutableUiState.asStateFlow()

    fun onTagDiscovered(tag: Tag) {
        mutableUiState.update { state ->
            state.copy(isReading = true, readError = false, notice = null)
        }

        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) { runCatching { NdefParser.read(tag) } }

            mutableUiState.update { state ->
                result.fold(
                    onSuccess = { scan ->
                        state.copy(
                            isReading = false,
                            scan = scan,
                            readError = false,
                            isSaved = false,
                            notice = null,
                        )
                    },
                    onFailure = {
                        state.copy(isReading = false, readError = true)
                    },
                )
            }
        }
    }

    /** Guarda la lectura actual en el historial y devuelve el aviso a la UI. */
    fun saveTag() {
        val scan = mutableUiState.value.scan ?: return
        if (mutableUiState.value.isSaving || mutableUiState.value.isSaved) return

        mutableUiState.update { state -> state.copy(isSaving = true, notice = null) }

        viewModelScope.launch {
            val saved = runCatching {
                repository.saveTag(
                    NfcTagEntity(
                        timestamp = System.currentTimeMillis(),
                        type = scan.kind.name,
                        summary = scan.summary,
                        content = NfcTagFormatter.describe(scan),
                        technologies = scan.technologies.joinToString(separator = ", "),
                        capacityBytes = scan.capacityBytes,
                        isWritable = scan.isWritable,
                        uid = scan.uid,
                    ),
                )
            }.isSuccess

            mutableUiState.update { state ->
                state.copy(
                    isSaving = false,
                    isSaved = saved,
                    notice = if (saved) NfcSaveNotice.SAVED else NfcSaveNotice.ERROR,
                )
            }
        }
    }

    /** La pantalla ya mostró el aviso. */
    fun onNoticeShown() {
        mutableUiState.update { state -> state.copy(notice = null) }
    }
}
