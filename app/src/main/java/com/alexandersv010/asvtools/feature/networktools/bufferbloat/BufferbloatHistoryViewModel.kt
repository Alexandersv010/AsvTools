package com.alexandersv010.asvtools.feature.networktools.bufferbloat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.core.export.CsvExportUiState
import com.alexandersv010.asvtools.core.export.CsvShareManager
import com.alexandersv010.asvtools.data.local.entity.BufferbloatResultEntity
import com.alexandersv010.asvtools.data.repository.BufferbloatRepository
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

/** Estado del historial de bufferbloat. */
data class BufferbloatHistoryUiState(
    val isLoading: Boolean = true,
    val results: List<BufferbloatResultEntity> = emptyList(),
    val isError: Boolean = false,
)

/** ViewModel del historial de bufferbloat, con exportación CSV. */
@HiltViewModel
class BufferbloatHistoryViewModel @Inject constructor(
    private val repository: BufferbloatRepository,
    private val csvShareManager: CsvShareManager,
) : ViewModel() {

    val uiState: StateFlow<BufferbloatHistoryUiState> = repository.observeResults()
        .map { results -> BufferbloatHistoryUiState(isLoading = false, results = results) }
        .catch { emit(BufferbloatHistoryUiState(isLoading = false, isError = true)) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = BufferbloatHistoryUiState(),
        )

    private val mutableExportState = MutableStateFlow(CsvExportUiState())
    val exportState: StateFlow<CsvExportUiState> = mutableExportState.asStateFlow()

    fun exportCsv() {
        if (mutableExportState.value.isExporting) return
        mutableExportState.value = CsvExportUiState(isExporting = true)

        viewModelScope.launch {
            val results = try {
                repository.observeResults().first()
            } catch (_: Exception) {
                mutableExportState.value = CsvExportUiState(hasError = true)
                return@launch
            }

            if (results.isEmpty()) {
                mutableExportState.value = CsvExportUiState(hasError = true)
                return@launch
            }

            val uri = csvShareManager.writeCsv(
                prefix = "bufferbloat",
                header = BufferbloatCsv.header,
                rows = BufferbloatCsv.rows(results),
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
