package com.alexandersv010.asvtools.feature.networktools.topology

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.feature.networkscan.DeviceMemoryRepository
import com.alexandersv010.asvtools.feature.networkscan.NetworkInfoProvider
import com.alexandersv010.asvtools.feature.networkscan.NetworkLookupResult
import com.alexandersv010.asvtools.feature.networkscan.NetworkSnapshot
import com.alexandersv010.asvtools.feature.networkscan.identify.DeviceKind
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Fase visible del mapa de topología. */
enum class TopologyPhase {
    LOADING,
    READY,
    EMPTY,
    NO_NETWORK,
    NOT_LOCAL,
    FAILED,
}

/** Estado de la pantalla del mapa. */
data class TopologyUiState(
    val phase: TopologyPhase = TopologyPhase.LOADING,
    val networkName: String? = null,
    val localIp: String? = null,
    val gatewayIp: String? = null,
    val graph: TopologyGraph? = null,
    val selectedNodeId: String? = null,
) {
    val selectedNode: TopologyNode? get() = graph?.node(selectedNodeId)
}

/**
 * ViewModel del mapa de topología.
 *
 * Lee la red actual y observa los dispositivos guardados de esa misma red (los
 * del último escaneo del analizador). No lanza ningún escaneo ni toca la red:
 * si aún no hay dispositivos, la pantalla remite al analizador de red.
 */
@HiltViewModel
class TopologyViewModel @Inject constructor(
    private val networkInfoProvider: NetworkInfoProvider,
    private val deviceMemoryRepository: DeviceMemoryRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(TopologyUiState())
    val uiState: StateFlow<TopologyUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null
    private var generation = 0

    init {
        refresh()
    }

    /** Relee la red actual y vuelve a observar los dispositivos guardados. */
    fun refresh() {
        val current = ++generation
        observeJob?.cancel()
        _uiState.update { state ->
            state.copy(phase = TopologyPhase.LOADING, selectedNodeId = null)
        }

        viewModelScope.launch {
            val result = try {
                withContext(Dispatchers.IO) { networkInfoProvider.lookup() }
            } catch (_: Exception) {
                null
            }
            if (current != generation) return@launch

            when (result) {
                is NetworkLookupResult.Available -> observeNetwork(current, result.snapshot)
                NetworkLookupResult.NoNetwork ->
                    _uiState.value = TopologyUiState(phase = TopologyPhase.NO_NETWORK)

                NetworkLookupResult.NotLocalNetwork ->
                    _uiState.value = TopologyUiState(phase = TopologyPhase.NOT_LOCAL)

                null -> _uiState.value = TopologyUiState(phase = TopologyPhase.FAILED)
            }
        }
    }

    /** Selecciona un nodo; null quita la selección. */
    fun selectNode(nodeId: String?) {
        _uiState.update { state ->
            val valid = nodeId?.takeIf { id -> state.graph?.node(id) != null }
            state.copy(selectedNodeId = valid)
        }
    }

    private fun observeNetwork(current: Int, snapshot: NetworkSnapshot) {
        val key = snapshot.networkName ?: ETHERNET_KEY
        observeJob = viewModelScope.launch {
            deviceMemoryRepository.observe(key).collect { rows ->
                if (current != generation) return@collect
                val seeds = rows.map { row ->
                    TopologySeed(
                        ip = row.ip,
                        mac = row.mac,
                        name = row.customName?.takeIf { it.isNotBlank() } ?: row.name,
                        vendor = row.vendor,
                        kind = runCatching { DeviceKind.valueOf(row.kind) }
                            .getOrDefault(DeviceKind.UNKNOWN),
                        reason = row.reason,
                    )
                }
                val graph = TopologyMath.build(seeds, snapshot.gatewayIp)
                _uiState.update { state ->
                    val selected = state.selectedNodeId
                        ?.takeIf { id -> graph.node(id) != null }
                    state.copy(
                        phase = if (graph.devices.isEmpty()) {
                            TopologyPhase.EMPTY
                        } else {
                            TopologyPhase.READY
                        },
                        networkName = snapshot.networkName,
                        localIp = snapshot.localIp,
                        gatewayIp = snapshot.gatewayIp,
                        graph = graph,
                        selectedNodeId = selected,
                    )
                }
            }
        }
    }

    override fun onCleared() {
        generation++
        observeJob?.cancel()
        super.onCleared()
    }

    private companion object {
        const val ETHERNET_KEY = "Ethernet"
    }
}
