package com.alexandersv010.asvtools.feature.networktools.whois

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Errores visibles del whois. */
enum class WhoisError { INVALID_INPUT, NOT_FOUND, NETWORK }

/** Estado de la pantalla whois. */
data class WhoisUiState(
    val query: String = "",
    val isLoading: Boolean = false,
    val record: RdapRecord? = null,
    val error: WhoisError? = null,
    val showRaw: Boolean = false,
) {
    val canQuery: Boolean get() = query.isNotBlank() && !isLoading
}

/**
 * ViewModel del whois/RDAP.
 *
 * Valida el objetivo, consulta rdap.org y conserva el resultado. Al reintentar
 * repite la última consulta válida. No guarda nada en Room.
 */
@HiltViewModel
class WhoisViewModel @Inject constructor(
    private val client: WhoisClient,
) : ViewModel() {

    private val _uiState = MutableStateFlow(WhoisUiState())
    val uiState: StateFlow<WhoisUiState> = _uiState.asStateFlow()

    private var lastTarget: WhoisTarget? = null

    fun onQueryChange(value: String) {
        _uiState.update { state -> state.copy(query = value, error = null) }
    }

    /** Consulta el texto actual; si no vale, avisa sin salir a internet. */
    fun lookup() {
        val target = WhoisMath.target(_uiState.value.query)
        if (target == null) {
            _uiState.update { state -> state.copy(error = WhoisError.INVALID_INPUT) }
            return
        }
        lastTarget = target
        run(target, resetRaw = true)
    }

    /** Reintenta la última consulta válida. */
    fun retry() {
        val target = lastTarget ?: return
        run(target, resetRaw = false)
    }

    fun toggleRaw() {
        _uiState.update { state -> state.copy(showRaw = !state.showRaw) }
    }

    private fun run(target: WhoisTarget, resetRaw: Boolean) {
        _uiState.update { state ->
            state.copy(
                isLoading = true,
                error = null,
                record = if (resetRaw) null else state.record,
                showRaw = if (resetRaw) false else state.showRaw,
            )
        }

        viewModelScope.launch {
            val result = client.lookup(target)
            _uiState.update { state ->
                when (result) {
                    is WhoisResult.Success -> state.copy(
                        isLoading = false,
                        record = result.record,
                        error = null,
                    )

                    WhoisResult.NotFound -> state.copy(
                        isLoading = false,
                        record = null,
                        error = WhoisError.NOT_FOUND,
                    )

                    WhoisResult.NetworkError -> state.copy(
                        isLoading = false,
                        error = WhoisError.NETWORK,
                    )
                }
            }
        }
    }
}
