package com.alexandersv010.asvtools.feature.networktools.traceroute

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.tasks.TaskManager
import com.alexandersv010.asvtools.core.tasks.TaskReporter
import com.alexandersv010.asvtools.core.tasks.TaskTool
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.net.UnknownHostException
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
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
 * El recorrido corre en el gestor central de tareas: sigue aunque se salga de
 * la pantalla y se puede cancelar desde la tarjeta o la notificación. El
 * estado se comparte para mostrar el progreso real al volver.
 */
@HiltViewModel
class TracerouteViewModel @Inject constructor(
    private val client: TracerouteClient,
    private val taskManager: TaskManager,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    private val _uiState: MutableStateFlow<TracerouteUiState> get() = sharedState
    val uiState: StateFlow<TracerouteUiState> = sharedState.asStateFlow()

    fun onDestinationChange(value: String) {
        _uiState.update { state -> state.copy(destination = value, error = null) }
    }

    fun onMaxHopsChange(value: String) {
        _uiState.update { state -> state.copy(maxHopsText = value.filter { char -> char.isDigit() }) }
    }

    fun start() {
        val state = _uiState.value
        if (state.isRunning || taskManager.isActive(TASK_ID)) return

        val host = state.destination.trim()
        if (!TracerouteMath.isValidHost(host)) {
            _uiState.update { current -> current.copy(error = TraceError.INVALID_HOST) }
            return
        }

        val maxHops = state.maxHops
        val tracingPhase = context.getString(R.string.task_phase_tracing)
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

        taskManager.launch(
            id = TASK_ID,
            toolId = TaskTool.TRACEROUTE.key,
            title = context.getString(R.string.task_tool_traceroute),
            phase = tracingPhase,
        ) {
            runTrace(host = host, maxHops = maxHops, phase = tracingPhase)
        }
    }

    private suspend fun TaskReporter.runTrace(host: String, maxHops: Int, phase: String) {
        try {
            val summary = client.trace(host, maxHops) { hop ->
                _uiState.update { current ->
                    current.copy(hops = current.hops + hop, currentTtl = hop.number)
                }
                val fraction = if (maxHops > 0) hop.number.toFloat() / maxHops.toFloat() else null
                update(fraction, phase)
            }
            _uiState.update { current -> current.copy(isRunning = false, summary = summary) }
            update(1f, phase)
        } catch (cancelled: CancellationException) {
            _uiState.update { current ->
                current.copy(isRunning = false, cancelled = true)
            }
            throw cancelled
        } catch (_: UnknownHostException) {
            _uiState.update { current ->
                current.copy(isRunning = false, error = TraceError.RESOLVE_FAILED)
            }
            throw IllegalStateException("resolve failed")
        } catch (_: IcmpUnavailableException) {
            _uiState.update { current ->
                current.copy(isRunning = false, error = TraceError.ICMP_UNAVAILABLE)
            }
            throw IllegalStateException("icmp unavailable")
        } catch (error: Exception) {
            _uiState.update { current ->
                current.copy(isRunning = false, error = TraceError.RESOLVE_FAILED)
            }
            throw error
        }
    }

    fun cancel() {
        val running = _uiState.value.isRunning
        if (running) {
            _uiState.update { state -> state.copy(isRunning = false, cancelled = true) }
        }
        taskManager.cancel(TASK_ID)
    }

    /** La pantalla deja de estar visible: la tarea sigue en segundo plano. */
    @Suppress("UNUSED_PARAMETER")
    fun onScreenHidden() = Unit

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

    private companion object {
        const val TASK_ID = "traceroute"
        val sharedState = MutableStateFlow(TracerouteUiState())
    }
}
