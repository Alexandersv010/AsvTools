package com.alexandersv010.asvtools.feature.networktools.dns

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Modo de la pantalla DNS. */
enum class DnsMode { QUERY, PROPAGATION }

/** Errores propios de la pantalla. */
enum class DnsLookupErrorKind { INVALID_NAME, NO_TARGETS }

/** Estado de la pantalla de consultas DNS. */
data class DnsLookupUiState(
    val name: String = "",
    val type: DnsQueryType = DnsQueryType.A,
    val mode: DnsMode = DnsMode.QUERY,
    val isRunning: Boolean = false,
    val result: DnsLookupResult? = null,
    val propagation: PropagationSummary? = null,
    val error: DnsLookupErrorKind? = null,
) {
    val canRun: Boolean get() = name.isNotBlank() && !isRunning
}

/**
 * ViewModel de las consultas DNS y la propagación.
 *
 * La consulta simple usa el primer resolutor de la lista (Cloudflare); la
 * propagación pregunta a todos a la vez y deja que la lógica pura decida la
 * mayoría. Sin Room: el resultado es momentáneo.
 */
@HiltViewModel
class DnsLookupViewModel @Inject constructor(
    private val client: DnsLookupClient,
) : ViewModel() {

    private val _uiState = MutableStateFlow(DnsLookupUiState())
    val uiState: StateFlow<DnsLookupUiState> = _uiState.asStateFlow()

    fun onNameChange(value: String) {
        _uiState.update { state -> state.copy(name = value, error = null) }
    }

    fun onTypeSelected(type: DnsQueryType) {
        _uiState.update { state ->
            state.copy(type = type, result = null, propagation = null, error = null)
        }
    }

    fun onModeSelected(mode: DnsMode) {
        _uiState.update { state -> state.copy(mode = mode) }
    }

    /** Consulta simple: un solo resolutor. */
    fun query() {
        val state = _uiState.value
        val queryName = preparedName(state.name, state.type) ?: return invalid()
        if (state.isRunning) return

        _uiState.update { current ->
            current.copy(isRunning = true, error = null, result = null, propagation = null)
        }

        viewModelScope.launch {
            val targets = client.targets()
            val target = targets.firstOrNull()
            val result = if (target == null) {
                null
            } else {
                client.query(target, queryName, state.type)
            }

            _uiState.update { current ->
                if (target == null) {
                    current.copy(isRunning = false, error = DnsLookupErrorKind.NO_TARGETS)
                } else {
                    current.copy(isRunning = false, result = result, error = null)
                }
            }
        }
    }

    /** Propagación: todos los resolutores a la vez. */
    fun propagate() {
        val state = _uiState.value
        val queryName = preparedName(state.name, state.type) ?: return invalid()
        if (state.isRunning) return

        _uiState.update { current ->
            current.copy(isRunning = true, error = null, result = null, propagation = null)
        }

        viewModelScope.launch {
            val targets = client.targets()
            if (targets.isEmpty()) {
                _uiState.update { current ->
                    current.copy(isRunning = false, error = DnsLookupErrorKind.NO_TARGETS)
                }
                return@launch
            }

            val results = client.queryAll(queryName, state.type)
            _uiState.update { current ->
                current.copy(
                    isRunning = false,
                    propagation = DnsLookupMath.propagation(results),
                    error = null,
                )
            }
        }
    }

    /** Copia los registros como texto, con el nombre y el tipo. */
    fun buildCopyText(): String? {
        val state = _uiState.value
        val result = state.result ?: return null
        if (result.records.isEmpty()) return null

        val header = "${state.name.trim()} ${state.type.name} · ${result.label} (${result.address})"
        val lines = result.records.map { record ->
            "TTL ${record.ttlSeconds}s\t${record.value}"
        }
        return (listOf(header) + lines).joinToString("\n")
    }

    private fun invalid() {
        _uiState.update { state -> state.copy(error = DnsLookupErrorKind.INVALID_NAME) }
    }

    private fun preparedName(input: String, type: DnsQueryType): String? =
        DnsLookupMath.queryName(input, type)
}
