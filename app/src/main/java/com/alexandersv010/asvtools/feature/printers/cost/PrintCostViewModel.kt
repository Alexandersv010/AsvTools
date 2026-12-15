package com.alexandersv010.asvtools.feature.printers.cost

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.core.export.CsvExportUiState
import com.alexandersv010.asvtools.core.export.CsvShareManager
import com.alexandersv010.asvtools.data.repository.PrintCostRepository
import com.alexandersv010.asvtools.feature.printers.PrintCostDefaults
import com.alexandersv010.asvtools.feature.printers.PrinterPreferences
import dagger.hilt.android.lifecycle.HiltViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class PrintCostNotice {
    SAVED,
    SAVE_FAILED,
}

data class PrintCostUiState(
    val name: String = "",
    val draft: PrintCostDraft = PrintCostDraft(),
    val result: PrintCostResult? = null,
    val invalid: Set<PrintCostField> = emptySet(),
    val attempted: Boolean = false,
    val saved: List<PrintCostEstimate> = emptyList(),
    val loading: Boolean = true,
    val saving: Boolean = false,
    val notice: PrintCostNotice? = null,
    val showSettings: Boolean = false,
    val defaults: PrintCostDefaults = PrintCostDefaults(),
    val exportState: CsvExportUiState = CsvExportUiState(),
    val deleteTarget: PrintCostEstimate? = null,
    val showDeleteAllDialog: Boolean = false,
)

@HiltViewModel
class PrintCostViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: PrintCostRepository,
    private val preferences: PrinterPreferences,
    private val csvShareManager: CsvShareManager,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PrintCostUiState())
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeAll().collect { list ->
                _uiState.update { state -> state.copy(saved = list, loading = false) }
            }
        }
        viewModelScope.launch {
            val defaults = preferences.costDefaults.first()
            val prefillGrams = savedStateHandle.get<Double>("prefillGrams") ?: -1.0
            val prefillHours = savedStateHandle.get<Double>("prefillHours") ?: -1.0
            _uiState.update { state ->
                state.copy(
                    defaults = defaults,
                    loading = false,
                    draft = PrintCostDraft(
                        grams = if (prefillGrams > 0.0) PrintCostMath.formatInput(prefillGrams) else "",
                        pricePerKg = PrintCostMath.formatInput(defaults.pricePerKg),
                        hours = if (prefillHours > 0.0) PrintCostMath.formatInput(prefillHours) else "",
                        watts = PrintCostMath.formatInput(defaults.averageWatts),
                        pricePerKwh = PrintCostMath.formatInput(defaults.pricePerKwh),
                        machineCostPerHour = PrintCostMath.formatInput(defaults.machineCostPerHour),
                        marginPercent = PrintCostMath.formatInput(defaults.marginPercent),
                        units = defaults.units.toString(),
                    ),
                ).withEvaluation()
            }
        }
    }

    fun onNameChange(value: String) {
        _uiState.update { state -> state.copy(name = value, notice = null) }
    }

    fun updateDraft(transform: (PrintCostDraft) -> PrintCostDraft) {
        _uiState.update { state ->
            state.copy(draft = transform(state.draft), notice = null).withEvaluation()
        }
    }

    fun save() {
        val state = _uiState.value
        if (state.saving) return
        val evaluation = PrintCostMath.evaluate(state.draft)
        if (evaluation.result == null || evaluation.input == null) {
            _uiState.update { current ->
                current.copy(attempted = true, invalid = evaluation.invalid, result = null)
            }
            return
        }
        _uiState.update { current ->
            current.copy(attempted = true, saving = true, notice = null)
        }
        viewModelScope.launch {
            val name = state.name.trim().ifEmpty {
                "Cálculo " + SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date())
            }
            try {
                repository.save(name, evaluation.input)
                _uiState.update { current ->
                    current.copy(saving = false, name = "", notice = PrintCostNotice.SAVED)
                }
            } catch (_: Exception) {
                _uiState.update { current ->
                    current.copy(saving = false, notice = PrintCostNotice.SAVE_FAILED)
                }
            }
        }
    }

    fun showSettings(show: Boolean) {
        _uiState.update { state -> state.copy(showSettings = show) }
    }

    fun saveDefaults(defaults: PrintCostDefaults) {
        _uiState.update { state ->
            state.copy(
                defaults = defaults,
                showSettings = false,
                draft = state.draft.copy(
                    pricePerKg = PrintCostMath.formatInput(defaults.pricePerKg),
                    watts = PrintCostMath.formatInput(defaults.averageWatts),
                    pricePerKwh = PrintCostMath.formatInput(defaults.pricePerKwh),
                    machineCostPerHour = PrintCostMath.formatInput(defaults.machineCostPerHour),
                    marginPercent = PrintCostMath.formatInput(defaults.marginPercent),
                    units = defaults.units.toString(),
                ),
            ).withEvaluation()
        }
        viewModelScope.launch { preferences.setCostDefaults(defaults) }
    }

    fun requestDelete(estimate: PrintCostEstimate) {
        _uiState.update { state -> state.copy(deleteTarget = estimate) }
    }

    fun dismissDelete() {
        _uiState.update { state -> state.copy(deleteTarget = null) }
    }

    fun confirmDelete() {
        val target = _uiState.value.deleteTarget ?: return
        _uiState.update { state -> state.copy(deleteTarget = null) }
        viewModelScope.launch { runCatching { repository.delete(target.id) } }
    }

    fun requestDeleteAll() {
        _uiState.update { state -> state.copy(showDeleteAllDialog = true) }
    }

    fun dismissDeleteAll() {
        _uiState.update { state -> state.copy(showDeleteAllDialog = false) }
    }

    fun confirmDeleteAll() {
        _uiState.update { state -> state.copy(showDeleteAllDialog = false) }
        viewModelScope.launch { runCatching { repository.deleteAll() } }
    }

    fun exportCsv() {
        if (_uiState.value.exportState.isExporting) return
        _uiState.update { state -> state.copy(exportState = CsvExportUiState(isExporting = true)) }
        viewModelScope.launch {
            val list = try {
                repository.getAll()
            } catch (_: Exception) {
                emptyList()
            }
            if (list.isEmpty()) {
                _uiState.update { state ->
                    state.copy(exportState = CsvExportUiState(hasError = true))
                }
                return@launch
            }
            val uri = csvShareManager.writeCsv(
                prefix = "costes_impresion",
                header = PrintCostCsv.header,
                rows = PrintCostCsv.rows(list),
            )
            _uiState.update { state ->
                state.copy(exportState = CsvExportUiState(exportUri = uri, hasError = uri == null))
            }
        }
    }

    fun onExportHandled() {
        _uiState.update { state -> state.copy(exportState = CsvExportUiState()) }
    }

    fun clearNotice() {
        _uiState.update { state -> state.copy(notice = null) }
    }

    private fun PrintCostUiState.withEvaluation(): PrintCostUiState {
        val evaluation = PrintCostMath.evaluate(draft)
        return copy(invalid = evaluation.invalid, result = evaluation.result)
    }
}
