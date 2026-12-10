package com.alexandersv010.asvtools.feature.networktools.selfports

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.feature.networktools.portscan.PortScanner
import dagger.hilt.android.lifecycle.HiltViewModel
import java.net.Inet4Address
import java.net.NetworkInterface
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Errores del escáner de puertos propios. */
enum class SelfPortsError { RANGE, NO_TARGETS }

/** Estado del escáner de puertos del propio móvil. */
data class SelfPortsUiState(
    val rangeText: String = "1-1024",
    val isScanning: Boolean = false,
    val completed: Int = 0,
    val total: Int = 0,
    val openPorts: List<OpenSelfPort> = emptyList(),
    val targets: List<SelfPortTarget> = emptyList(),
    val error: SelfPortsError? = null,
    val cancelled: Boolean = false,
)

/**
 * ViewModel de los puertos del propio móvil.
 *
 * Escanea la loopback y las IPv4 locales con el escáner TCP de la app. Solo
 * toca el propio dispositivo: nunca otras máquinas de la red.
 */
@HiltViewModel
class SelfPortsViewModel @Inject constructor(
    private val scanner: PortScanner,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SelfPortsUiState())
    val uiState: StateFlow<SelfPortsUiState> = _uiState.asStateFlow()

    private var job: Job? = null

    init {
        refreshTargets()
    }

    /** Relee las direcciones locales (pueden cambiar de red). */
    fun refreshTargets() {
        if (_uiState.value.isScanning) return
        viewModelScope.launch {
            val locals = withContext(Dispatchers.IO) { localIpv4() }
            _uiState.update { state ->
                state.copy(targets = SelfPortsMath.targets(locals))
            }
        }
    }

    fun onRangeChange(value: String) {
        if (_uiState.value.isScanning) return
        _uiState.update { state -> state.copy(rangeText = value, error = null) }
    }

    fun start() {
        if (_uiState.value.isScanning) return
        val range = SelfPortsMath.parseRange(_uiState.value.rangeText)
        if (range == null) {
            _uiState.update { state -> state.copy(error = SelfPortsError.RANGE) }
            return
        }

        val ports = SelfPortsMath.portsFor(range)
        val targets = _uiState.value.targets
        if (targets.isEmpty()) {
            _uiState.update { state -> state.copy(error = SelfPortsError.NO_TARGETS) }
            return
        }

        _uiState.update { state ->
            state.copy(
                isScanning = true,
                completed = 0,
                total = ports.size * targets.size,
                openPorts = emptyList(),
                error = null,
                cancelled = false,
            )
        }

        job = viewModelScope.launch {
            val found = mutableListOf<OpenSelfPort>()
            var previous = 0
            try {
                targets.forEach { target ->
                    val open = scanner.scan(target.address, ports) { progress ->
                        _uiState.update { state ->
                            state.copy(completed = previous + progress.completed)
                        }
                    }
                    open.forEach { port ->
                        found.add(
                            OpenSelfPort(
                                address = target.address,
                                interfaceLabel = target.interfaceLabel,
                                port = port.port,
                                service = SelfPortsMath.serviceLabel(port.port),
                            ),
                        )
                    }
                    previous += ports.size
                    _uiState.update { state ->
                        state.copy(
                            openPorts = SelfPortsMath.sortOpen(found.toList()),
                            completed = previous,
                        )
                    }
                }
                _uiState.update { state -> state.copy(isScanning = false) }
            } catch (cancelled: CancellationException) {
                _uiState.update { state -> state.copy(isScanning = false, cancelled = true) }
                throw cancelled
            }
        }
    }

    fun cancel() {
        job?.cancel()
        job = null
        _uiState.update { state ->
            if (state.isScanning) state.copy(isScanning = false, cancelled = true) else state
        }
    }

    fun onScreenHidden() {
        cancel()
    }

    fun dismissError() {
        _uiState.update { state -> state.copy(error = null) }
    }

    /** IPv4 de las interfaces activas, sin loopback ni enlace local. */
    private fun localIpv4(): List<Pair<String, String?>> = runCatching {
        NetworkInterface.getNetworkInterfaces()
            .toList()
            .filter { network -> runCatching { network.isUp }.getOrDefault(false) }
            .flatMap { network ->
                network.inetAddresses.toList()
                    .filterIsInstance<Inet4Address>()
                    .filterNot { address -> address.isLoopbackAddress || address.isLinkLocalAddress }
                    .map { address -> (address.hostAddress ?: "") to network.name }
            }
    }.getOrDefault(emptyList())
}
