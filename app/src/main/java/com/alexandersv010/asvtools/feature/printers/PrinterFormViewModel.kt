package com.alexandersv010.asvtools.feature.printers

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.repository.PrinterRepository
import com.alexandersv010.asvtools.data.repository.PrinterSaveResult
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PrinterFormUiState(
    val printerId: Long? = null,
    val isEditing: Boolean = false,
    val name: String = "",
    val type: PrinterType = PrinterType.OCTOPRINT,
    val baseUrl: String = "",
    val apiKey: String = "",
    val webcamUrl: String = "",
    val loaded: Boolean = false,
    val missing: Boolean = false,
    val attempted: Boolean = false,
    val invalidFields: Set<PrinterField> = emptySet(),
    val saving: Boolean = false,
    val saveError: Boolean = false,
    val saved: Boolean = false,
)

@HiltViewModel
class PrinterFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: PrinterRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PrinterFormUiState())
    val uiState = _uiState.asStateFlow()

    init {
        val printerId = savedStateHandle.get<Long>("printerId")?.takeIf { it > 0L }
        if (printerId != null) {
            _uiState.update { state ->
                state.copy(printerId = printerId, isEditing = true)
            }
            viewModelScope.launch {
                val printer = repository.getPrinter(printerId)
                if (printer == null) {
                    _uiState.update { state ->
                        state.copy(loaded = true, missing = true)
                    }
                } else {
                    _uiState.update { state ->
                        state.copy(
                            loaded = true,
                            missing = false,
                            name = printer.name,
                            type = printer.type,
                            baseUrl = printer.baseUrl,
                            webcamUrl = printer.webcamUrl,
                            apiKey = "",
                        )
                    }
                }
            }
        } else {
            val prefillName = savedStateHandle.get<String>("prefillName").orEmpty()
            val prefillType = savedStateHandle.get<String>("prefillType").orEmpty()
            val prefillUrl = savedStateHandle.get<String>("prefillUrl").orEmpty()
            _uiState.update { state ->
                state.copy(
                    loaded = true,
                    name = prefillName,
                    type = PrinterType.fromToken(prefillType) ?: PrinterType.OCTOPRINT,
                    baseUrl = prefillUrl,
                )
            }
        }
    }

    fun onNameChange(value: String) {
        _uiState.update { state -> state.edit { copy(name = value) } }
    }

    fun onTypeChange(type: PrinterType) {
        _uiState.update { state -> state.edit { copy(type = type) } }
    }

    fun onBaseUrlChange(value: String) {
        _uiState.update { state -> state.edit { copy(baseUrl = value) } }
    }

    fun onApiKeyChange(value: String) {
        _uiState.update { state -> state.edit { copy(apiKey = value) } }
    }

    fun onWebcamUrlChange(value: String) {
        _uiState.update { state -> state.edit { copy(webcamUrl = value) } }
    }

    fun save() {
        val state = _uiState.value
        if (state.saving || state.saved || state.missing || !state.loaded) return
        val invalid = PrinterProfileValidation.invalidFields(state.toInput())
        if (invalid.isNotEmpty()) {
            _uiState.update { current ->
                current.copy(attempted = true, invalidFields = invalid, saveError = false)
            }
            return
        }
        _uiState.update { current ->
            current.copy(attempted = true, invalidFields = emptySet(), saving = true, saveError = false)
        }
        viewModelScope.launch {
            val result = repository.savePrinter(
                printerId = state.printerId,
                name = state.name,
                type = state.type,
                baseUrl = state.baseUrl,
                apiKey = state.apiKey,
                webcamUrl = state.webcamUrl,
            )
            _uiState.update { current ->
                when (result) {
                    is PrinterSaveResult.Saved -> current.copy(saving = false, saved = true)
                    is PrinterSaveResult.Invalid -> current.copy(
                        saving = false,
                        attempted = true,
                        invalidFields = result.fields,
                    )

                    PrinterSaveResult.CipherFailure -> current.copy(saving = false, saveError = true)
                    PrinterSaveResult.NotFound -> current.copy(saving = false, missing = true)
                }
            }
        }
    }

    private fun PrinterFormUiState.toInput(): PrinterFormInput = PrinterFormInput(
        name = name,
        baseUrl = baseUrl,
        apiKey = apiKey,
        webcamUrl = webcamUrl,
        isEditing = isEditing,
    )

    private inline fun PrinterFormUiState.edit(
        block: PrinterFormUiState.() -> PrinterFormUiState,
    ): PrinterFormUiState {
        val next = block()
        val invalid = if (next.attempted) {
            PrinterProfileValidation.invalidFields(next.toInput())
        } else {
            emptySet()
        }
        return next.copy(invalidFields = invalid, saveError = false)
    }
}
