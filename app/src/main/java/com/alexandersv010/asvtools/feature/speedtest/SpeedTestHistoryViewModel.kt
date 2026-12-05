package com.alexandersv010.asvtools.feature.speedtest

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.core.export.CsvExportUiState
import com.alexandersv010.asvtools.core.export.CsvShareManager
import com.alexandersv010.asvtools.data.local.entity.SpeedTestResultEntity
import com.alexandersv010.asvtools.data.repository.SpeedTestResultRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Estado del historial de velocidad. */
data class SpeedTestHistoryUiState(
    val isLoading: Boolean = true,
    val results: List<SpeedTestResultEntity> = emptyList(),
    val isError: Boolean = false,
)

/**
 * ViewModel del historial de velocidad: observa Room y exporta el historial a
 * CSV en la caché para compartirlo con el selector del sistema.
 */
@HiltViewModel
class SpeedTestHistoryViewModel @Inject constructor(
    private val resultRepository: SpeedTestResultRepository,
    private val csvShareManager: CsvShareManager,
) : ViewModel() {

    val uiState: StateFlow<SpeedTestHistoryUiState> = resultRepository.observeResults()
        .map { results -> SpeedTestHistoryUiState(isLoading = false, results = results) }
        .catch { emit(SpeedTestHistoryUiState(isLoading = false, isError = true)) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SpeedTestHistoryUiState(),
        )

    private val _exportState = MutableStateFlow(CsvExportUiState())
    val exportState: StateFlow<CsvExportUiState> = _exportState.asStateFlow()

    /** Escribe el CSV del historial y deja el URI para compartirlo. */
    fun exportCsv() {
        if (_exportState.value.isExporting) return
        _exportState.value = CsvExportUiState(isExporting = true)

        viewModelScope.launch {
            val results = try {
                resultRepository.observeResults().first()
            } catch (error: Exception) {
                _exportState.value = CsvExportUiState(hasError = true)
                return@launch
            }

            if (results.isEmpty()) {
                _exportState.value = CsvExportUiState(hasError = true)
                return@launch
            }

            val uri = csvShareManager.writeCsv(
                prefix = "velocidad",
                header = SpeedTestCsv.header,
                rows = SpeedTestCsv.rows(results),
            )
            _exportState.value = CsvExportUiState(
                exportUri = uri,
                hasError = uri == null,
            )
        }
    }

    /** La UI ya compartió el CSV o mostró el error: se limpia el estado. */
    fun onExportHandled() {
        _exportState.value = CsvExportUiState()
    }
}
