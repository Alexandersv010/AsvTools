package com.alexandersv010.asvtools.feature.networktools.bufferbloat

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.local.entity.BufferbloatResultEntity
import com.alexandersv010.asvtools.data.repository.BufferbloatRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado del detalle de un resultado de bufferbloat. */
data class BufferbloatDetailUiState(
    val isLoading: Boolean = true,
    val result: BufferbloatResultEntity? = null,
    val isMissing: Boolean = false,
    val isDeleting: Boolean = false,
    val isDeleted: Boolean = false,
    val deleteError: Boolean = false,
)

/** ViewModel del detalle y borrado de un resultado de bufferbloat. */
@HiltViewModel
class BufferbloatDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: BufferbloatRepository,
) : ViewModel() {

    private val resultId: Long = savedStateHandle.get<Long>("resultId") ?: -1L

    private val mutableUiState = MutableStateFlow(BufferbloatDetailUiState())
    val uiState: StateFlow<BufferbloatDetailUiState> = mutableUiState.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                val result = repository.getResult(resultId)
                mutableUiState.value = if (result == null) {
                    BufferbloatDetailUiState(isLoading = false, isMissing = true)
                } else {
                    BufferbloatDetailUiState(isLoading = false, result = result)
                }
            } catch (_: Exception) {
                mutableUiState.value = BufferbloatDetailUiState(
                    isLoading = false,
                    isMissing = true,
                )
            }
        }
    }

    fun deleteResult() {
        if (mutableUiState.value.isDeleting) return
        mutableUiState.update { state -> state.copy(isDeleting = true, deleteError = false) }

        viewModelScope.launch {
            val deleted = runCatching { repository.deleteResult(resultId) }.isSuccess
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
