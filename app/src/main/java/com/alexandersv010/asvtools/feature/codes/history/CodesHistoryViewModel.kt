package com.alexandersv010.asvtools.feature.codes.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.core.export.CsvExportUiState
import com.alexandersv010.asvtools.core.export.CsvShareManager
import com.alexandersv010.asvtools.data.local.entity.QrScanEntity
import com.alexandersv010.asvtools.data.repository.QrScanRepository
import com.alexandersv010.asvtools.feature.codes.scanner.QrContentType
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Estado del historial de códigos. */
data class CodesHistoryUiState(
    val isLoading: Boolean = true,
    /** Lecturas que pasan el filtro actual. */
    val scans: List<QrScanEntity> = emptyList(),
    /** Tipos presentes en todo el historial, para pintar los filtros. */
    val availableTypes: List<QrContentType> = emptyList(),
    /** Total de lecturas guardadas, independiente del filtro. */
    val totalCount: Int = 0,
    val filter: QrContentType? = null,
    val isError: Boolean = false,
)

/**
 * ViewModel del historial de códigos.
 *
 * Room emite la lista completa; el filtro se aplica en memoria y el CSV se
 * exporta siempre con todo el historial, no solo con lo filtrado.
 */
@HiltViewModel
class CodesHistoryViewModel @Inject constructor(
    private val repository: QrScanRepository,
    private val csvShareManager: CsvShareManager,
) : ViewModel() {

    private val selectedFilter = MutableStateFlow<QrContentType?>(null)

    val uiState: StateFlow<CodesHistoryUiState> = combine(
        repository.observeScans(),
        selectedFilter,
    ) { scans, filter ->
        val availableTypes = QrContentType.entries.filter { type ->
            scans.any { scan -> scan.detectedType == type.name }
        }
        CodesHistoryUiState(
            isLoading = false,
            scans = scans.filter { scan ->
                filter == null || scan.detectedType == filter.name
            },
            availableTypes = availableTypes,
            totalCount = scans.size,
            filter = filter,
        )
    }.catch {
        emit(CodesHistoryUiState(isLoading = false, isError = true))
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = CodesHistoryUiState(),
    )

    private val mutableExportState = MutableStateFlow(CsvExportUiState())
    val exportState: StateFlow<CsvExportUiState> = mutableExportState.asStateFlow()

    fun onFilterSelected(filter: QrContentType?) {
        selectedFilter.value = filter
    }

    fun exportCsv() {
        if (mutableExportState.value.isExporting) return
        mutableExportState.value = CsvExportUiState(isExporting = true)

        viewModelScope.launch {
            val scans = try {
                repository.observeScans().first()
            } catch (_: Exception) {
                mutableExportState.value = CsvExportUiState(hasError = true)
                return@launch
            }

            if (scans.isEmpty()) {
                mutableExportState.value = CsvExportUiState(hasError = true)
                return@launch
            }

            val uri = csvShareManager.writeCsv(
                prefix = "codigos",
                header = QrCsv.header,
                rows = QrCsv.rows(scans),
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

    fun deleteAll() {
        viewModelScope.launch {
            runCatching { repository.deleteAll() }
        }
    }
}
