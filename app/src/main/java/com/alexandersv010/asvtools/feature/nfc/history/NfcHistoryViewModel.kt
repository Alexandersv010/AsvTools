package com.alexandersv010.asvtools.feature.nfc.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.core.export.CsvExportUiState
import com.alexandersv010.asvtools.core.export.CsvShareManager
import com.alexandersv010.asvtools.data.local.entity.NfcTagEntity
import com.alexandersv010.asvtools.data.repository.NfcTagRepository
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

/** Estado del historial de etiquetas NFC. */
data class NfcHistoryUiState(
    val isLoading: Boolean = true,
    /** Etiquetas que pasan la búsqueda actual. */
    val tags: List<NfcTagEntity> = emptyList(),
    val isError: Boolean = false,
    val hasAnyTags: Boolean = false,
    val query: String = "",
)

/** ViewModel del historial NFC, con exportación CSV y borrado completo. */
@HiltViewModel
class NfcHistoryViewModel @Inject constructor(
    private val repository: NfcTagRepository,
    private val csvShareManager: CsvShareManager,
) : ViewModel() {

    private val queryState = MutableStateFlow("")

    val uiState: StateFlow<NfcHistoryUiState> = combine(
        repository.observeTags(),
        queryState,
    ) { tags, query ->
        NfcHistoryUiState(
            isLoading = false,
            tags = filterNfcHistory(tags, query),
            hasAnyTags = tags.isNotEmpty(),
            query = query,
        )
    }
        .catch { emit(NfcHistoryUiState(isLoading = false, isError = true)) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = NfcHistoryUiState(),
        )

    private val mutableExportState = MutableStateFlow(CsvExportUiState())
    val exportState: StateFlow<CsvExportUiState> = mutableExportState.asStateFlow()

    fun onQueryChange(value: String) {
        queryState.value = value
    }

    fun exportCsv() {
        if (mutableExportState.value.isExporting) return
        mutableExportState.value = CsvExportUiState(isExporting = true)

        viewModelScope.launch {
            val tags = try {
                repository.observeTags().first()
            } catch (_: Exception) {
                mutableExportState.value = CsvExportUiState(hasError = true)
                return@launch
            }

            if (tags.isEmpty()) {
                mutableExportState.value = CsvExportUiState(hasError = true)
                return@launch
            }

            val uri = csvShareManager.writeCsv(
                prefix = "nfc",
                header = NfcCsv.header,
                rows = NfcCsv.rows(tags),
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
