package com.alexandersv010.asvtools.feature.networktools.stability

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.core.export.CsvExportUiState
import com.alexandersv010.asvtools.core.export.CsvShareManager
import com.alexandersv010.asvtools.data.local.entity.StabilitySessionEntity
import com.alexandersv010.asvtools.data.local.entity.StabilitySessionWithSamples
import com.alexandersv010.asvtools.data.repository.StabilityRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado del detalle de una sesión de estabilidad. */
data class StabilityDetailUiState(
    val isLoading: Boolean = true,
    val session: StabilitySessionWithSamples? = null,
    val previous: StabilitySessionEntity? = null,
    val isMissing: Boolean = false,
    val isDeleting: Boolean = false,
    val isDeleted: Boolean = false,
    val deleteError: Boolean = false,
)

/**
 * ViewModel del detalle de estabilidad.
 *
 * Carga la sesión y la inmediatamente anterior para comparar, exporta la sesión
 * a CSV y borra la sesión con confirmación desde la pantalla.
 */
@HiltViewModel
class StabilityDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: StabilityRepository,
    private val csvShareManager: CsvShareManager,
) : ViewModel() {

    private val sessionId: Long = savedStateHandle.get<Long>("sessionId") ?: -1L

    private val mutableUiState = MutableStateFlow(StabilityDetailUiState())
    val uiState: StateFlow<StabilityDetailUiState> = mutableUiState.asStateFlow()

    private val mutableExportState = MutableStateFlow(CsvExportUiState())
    val exportState: StateFlow<CsvExportUiState> = mutableExportState.asStateFlow()

    init {
        load()
    }

    private fun load() {
        viewModelScope.launch {
            try {
                val session = repository.getSession(sessionId)
                if (session == null) {
                    mutableUiState.value = StabilityDetailUiState(
                        isLoading = false,
                        isMissing = true,
                    )
                    return@launch
                }

                val previous = repository.getPreviousSession(session.session.startedAt)?.session
                mutableUiState.value = StabilityDetailUiState(
                    isLoading = false,
                    session = session,
                    previous = previous,
                )
            } catch (_: Exception) {
                mutableUiState.value = StabilityDetailUiState(
                    isLoading = false,
                    isMissing = true,
                )
            }
        }
    }

    /** Exporta la sesión completa (metadatos y muestras) a CSV y la comparte. */
    fun exportCsv() {
        val session = mutableUiState.value.session ?: return
        if (mutableExportState.value.isExporting) return

        mutableExportState.value = CsvExportUiState(isExporting = true)

        viewModelScope.launch {
            val rows = StabilityCsv.rows(session = session.session, samples = session.samples)
            val uri = csvShareManager.writeCsv(
                prefix = "estabilidad",
                header = StabilityCsv.header,
                rows = rows,
            )

            mutableExportState.value = CsvExportUiState(
                exportUri = uri,
                hasError = uri == null,
            )
        }
    }

    fun onExportHandled() {
        mutableExportState.value = CsvExportUiState()
    }

    /** Borra la sesión; la pantalla vuelve al historial cuando termina. */
    fun deleteSession() {
        if (mutableUiState.value.isDeleting) return
        mutableUiState.update { state -> state.copy(isDeleting = true, deleteError = false) }

        viewModelScope.launch {
            val deleted = runCatching { repository.deleteSession(sessionId) }.isSuccess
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
