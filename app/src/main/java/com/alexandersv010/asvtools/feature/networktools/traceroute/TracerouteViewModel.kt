package com.alexandersv010.asvtools.feature.networktools.traceroute

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import java.net.UnknownHostException
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Errores visibles del traceroute. */
enum class TraceError { INVALID_HOST, RESOLVE_FAILED, ICMP_UNAVAILABLE }

/** Estado de la pantalla de traceroute. */
data class TracerouteUiState(
    val destination: String = "",
    val maxHopsText: String = TracerouteMath.DEFAULT_MAX_HOPS.toString(),
    val isRunning: Boolean = false,
    val hops: List<TracerouteHop> = emptyList(),
    val currentTtl: Int = 0,
    val summary: TraceSummary? = null,
    val error: TraceError? = null,
    val cancelled: Boolean = false,
    val isCheckingMtu: Boolean = false,
    val mtu: MtuEstimate? = null,
    val mtuError: TraceError? = null,
) {
    val maxHops: Int get() = TracerouteMath.clampMaxHops(maxHopsText.toIntOrNull() ?: TracerouteMath.DEFAULT_MAX_HOPS)
    val canStart: Boolean get() = destination.isNotBlank() && !isRunning
}

/**
 * ViewModel del traceroute y del MTU.
 *
 * Cancela el recorrido al salir de la pantalla o al pulsar «Cancelar». El
 * resultado es momentáneo: no se guarda en Room.
 */
@HiltViewModel
class TracerouteViewModel @Inject constructor(
    private val client: TracerouteClient,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TracerouteUiState())
    val uiState: StateFlow<TracerouteUiState> = _uiState.asStateFlow()

    private var job: Job? = null

    fun onDestinationChange(value: String) {
        _uiState.update { state -> state.copy(destination = value, error = null) }
    }

    fun onMaxHopsChange(value: String) {
        _uiState.update { state -> state.copy(maxHopsText = value.filter { char -> char.isDigit() }) }
    }

    fun start() {
        val state = _uiState.value
        if (state.isRunning) return

        val host = state.destination.trim()
        if (!TracerouteMath.isValidHost(host)) {
            _uiState.update { current -> current.copy(error = TraceError.INVALID_HOST) }
            return
        }

        _uiState.update { current ->
            current.copy(
                isRunning = true,
                hops = emptyList(),
                currentTtl = 0,
                summary = null,
                error = null,
                cancelled = false,
                mtu = null,
                mtuError = null,
            )
        }

        job = viewModelScope.launch {
            try {
                val summary = client.trace(host, state.maxHops) { hop ->
                    _uiState.update { current ->
                        current.copy(hops = current.hops + hop, currentTtl = hop.number)
                    }
                }
                _uiState.update { current -> current.copy(isRunning = false, summary = summary) }
            } catch (cancelled: CancellationException) {
                _uiState.update { current ->
                    current.copy(isRunning = false, cancelled = true)
                }
                throw cancelled
            } catch (_: UnknownHostException) {
                _uiState.update { current ->
                    current.copy(isRunning = false, error = TraceError.RESOLVE_FAILED)
                }
            } catch (_: IcmpUnavailableException) {
                _uiState.update { current ->
                    current.copy(isRunning = false, error = TraceError.ICMP_UNAVAILABLE)
                }
            } catch (_: Exception) {
                _uiState.update { current ->
                    current.copy(isRunning = false, error = TraceError.RESOLVE_FAILED)
                }
            }
        }
    }

    fun cancel() {
        job?.cancel()
        job = null
        _uiState.update { state ->
            if (state.isRunning) state.copy(isRunning = false, cancelled = true) else state
        }
    }

    /** La pantalla deja de estar visible: se para el recorrido. */
    fun onScreenHidden() {
        cancel()
    }

    /** Comprueba el MTU con el destino actual. */
    fun checkMtu() {
        val host = _uiState.value.destination.trim()
        if (!TracerouteMath.isValidHost(host)) {
            _uiState.update { state -> state.copy(mtuError = TraceError.INVALID_HOST) }
            return
        }
        if (_uiState.value.isCheckingMtu) return

        _uiState.update { state ->
            state.copy(isCheckingMtu = true, mtu = null, mtuError = null)
        }

        viewModelScope.launch {
            try {
                val estimate = client.estimateMtu(host)
                _uiState.update { state -> state.copy(isCheckingMtu = false, mtu = estimate) }
            } catch (_: UnknownHostException) {
                _uiState.update { state ->
                    state.copy(isCheckingMtu = false, mtuError = TraceError.RESOLVE_FAILED)
                }
            } catch (_: IcmpUnavailableException) {
                _uiState.update { state ->
                    state.copy(isCheckingMtu = false, mtuError = TraceError.ICMP_UNAVAILABLE)
                }
            } catch (_: Exception) {
                _uiState.update { state ->
                    state.copy(isCheckingMtu = false, mtuError = TraceError.RESOLVE_FAILED)
                }
            }
        }
    }

    override fun onCleared() {
        job?.cancel()
        super.onCleared()
    }
}
