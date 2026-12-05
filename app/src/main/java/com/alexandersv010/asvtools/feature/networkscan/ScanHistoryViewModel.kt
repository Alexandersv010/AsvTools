package com.alexandersv010.asvtools.feature.networkscan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.core.export.CsvExportUiState
import com.alexandersv010.asvtools.core.export.CsvShareManager
import com.alexandersv010.asvtools.data.local.entity.ScanWithDevices
import com.alexandersv010.asvtools.data.repository.ScanRepository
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

/** Estado del historial de escaneos. */
data class ScanHistoryUiState(
    val isLoading: Boolean = true,
    val scans: List<ScanWithDevices> = emptyList(),
    val isError: Boolean = false,
)

/**
 * ViewModel del historial.
 *
 * Observa los escaneos de Room con un Flow y exporta el historial a CSV en la
 * caché para compartirlo con el selector del sistema.
 */
@HiltViewModel
class ScanHistoryViewModel @Inject constructor(
    private val scanRepository: ScanRepository,
    private val csvShareManager: CsvShareManager,
) : ViewModel() {

    val uiState: StateFlow<ScanHistoryUiState> = scanRepository.observeScans()
        .map { scans -> ScanHistoryUiState(isLoading = false, scans = scans) }
        .catch { emit(ScanHistoryUiState(isLoading = false, isError = true)) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ScanHistoryUiState(),
        )

    private val _exportState = MutableStateFlow(CsvExportUiState())
    val exportState: StateFlow<CsvExportUiState> = _exportState.asStateFlow()

    /** Escribe el CSV del historial y deja el URI para compartirlo. */
    fun exportCsv() {
        if (_exportState.value.isExporting) return
        _exportState.value = CsvExportUiState(isExporting = true)

        viewModelScope.launch {
            val scans = try {
                scanRepository.observeScans().first()
            } catch (error: Exception) {
                _exportState.value = CsvExportUiState(hasError = true)
                return@launch
            }

            if (scans.isEmpty()) {
                _exportState.value = CsvExportUiState(hasError = true)
                return@launch
            }

            val uri = csvShareManager.writeCsv(
                prefix = "escaneos",
                header = ScanCsv.header,
                rows = ScanCsv.rows(scans),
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
