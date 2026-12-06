package com.alexandersv010.asvtools.feature.nfc.history

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.local.entity.NfcTagEntity
import com.alexandersv010.asvtools.data.repository.NfcTagRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado del detalle de una etiqueta NFC guardada. */
data class NfcDetailUiState(
    val isLoading: Boolean = true,
    val tag: NfcTagEntity? = null,
    val isMissing: Boolean = false,
    val isDeleting: Boolean = false,
    val isDeleted: Boolean = false,
    val deleteError: Boolean = false,
)

/** ViewModel del detalle de una etiqueta NFC, con borrado. */
@HiltViewModel
class NfcDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: NfcTagRepository,
) : ViewModel() {

    private val tagId: Long = savedStateHandle.get<Long>("tagId") ?: -1L

    private val mutableUiState = MutableStateFlow(NfcDetailUiState())
    val uiState: StateFlow<NfcDetailUiState> = mutableUiState.asStateFlow()

    init {
        load()
    }

    private fun load() {
        viewModelScope.launch {
            try {
                val tag = repository.getTag(tagId)
                mutableUiState.value = NfcDetailUiState(
                    isLoading = false,
                    tag = tag,
                    isMissing = tag == null,
                )
            } catch (_: Exception) {
                mutableUiState.value = NfcDetailUiState(
                    isLoading = false,
                    isMissing = true,
                )
            }
        }
    }

    /** Borra la etiqueta; la pantalla vuelve al historial cuando termina. */
    fun deleteTag() {
        if (mutableUiState.value.isDeleting) return
        mutableUiState.update { state -> state.copy(isDeleting = true, deleteError = false) }

        viewModelScope.launch {
            val deleted = runCatching { repository.deleteTag(tagId) }.isSuccess
            mutableUiState.update { state ->
                state.copy(
                    isDeleting = false,
                    isDeleted = deleted,
                    deleteError = !deleted,
                )
            }
        }
    }

    fun onDeleteErrorDismissed() {
        mutableUiState.update { state -> state.copy(deleteError = false) }
    }
}
