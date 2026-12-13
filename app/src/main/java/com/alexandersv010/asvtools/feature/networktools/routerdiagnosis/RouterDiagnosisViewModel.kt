package com.alexandersv010.asvtools.feature.networktools.routerdiagnosis

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.feature.networkscan.NetworkInfoProvider
import com.alexandersv010.asvtools.feature.networkscan.NetworkLookupResult
import com.alexandersv010.asvtools.feature.networktools.publicip.PublicIpClient
import dagger.hilt.android.lifecycle.HiltViewModel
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

/** Aviso de la pantalla del diagnóstico. */
enum class DiagnosisNotice {
    NO_NETWORK,
    NO_PUBLIC_IP,
    INVALID_PORT,
    FAILED,
}

/** Estado de la pantalla de diagnóstico del router. */
data class RouterDiagnosisUiState(
    val isLoadingNetwork: Boolean = true,
    val isRunning: Boolean = false,
    val networkName: String? = null,
    val localIp: String? = null,
    val gatewayIp: String? = null,
    val portText: String = "80",
    val portError: Boolean = false,
    val notice: DiagnosisNotice? = null,
    val nat: DiagnosisCheck? = null,
    val upnp: IgdResult? = null,
    val port: PortCheck? = null,
    val overall: CheckState? = null,
) {
    /** Estado del punto UPnP: disponible o sin datos. */
    val upnpState: CheckState
        get() = if (upnp?.available == true) CheckState.OK else CheckState.UNKNOWN
}

/**
 * ViewModel del diagnóstico del router.
 *
 * Lee la red, consulta la IP pública, decide el doble NAT, pregunta por UPnP y
 * prueba el puerto elegido. No cambia nada del router: solo informa.
 */
@HiltViewModel
class RouterDiagnosisViewModel @Inject constructor(
    private val networkInfoProvider: NetworkInfoProvider,
    private val publicIpClient: PublicIpClient,
    private val upnpIgdClient: UpnpIgdClient,
    private val portProbe: PortReachabilityProbe,
) : ViewModel() {

    private val _uiState = MutableStateFlow(RouterDiagnosisUiState())
    val uiState: StateFlow<RouterDiagnosisUiState> = _uiState.asStateFlow()

    private var diagnosisJob: Job? = null

    init {
        loadNetwork()
    }

    /** Relee la red actual. */
    fun loadNetwork() {
        _uiState.update { state -> state.copy(isLoadingNetwork = true) }
        viewModelScope.launch {
            val snapshot = try {
                (networkInfoProvider.lookup() as? NetworkLookupResult.Available)?.snapshot
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                null
            }

            _uiState.update { state ->
                state.copy(
                    isLoadingNetwork = false,
                    networkName = snapshot?.networkName,
                    localIp = snapshot?.localIp,
                    gatewayIp = snapshot?.gatewayIp,
                    notice = if (snapshot == null) DiagnosisNotice.NO_NETWORK else state.notice,
                )
            }
        }
    }

    fun onPortChanged(text: String) {
        if (_uiState.value.isRunning) return
        val clean = text.filter { char -> char.isDigit() }.take(5)
        _uiState.update { state ->
            state.copy(portText = clean, portError = false)
        }
    }

    /** Lanza el diagnóstico completo. */
    fun startDiagnosis() {
        if (_uiState.value.isRunning) return

        val port = RouterDiagnosisMath.parsePort(_uiState.value.portText)
        if (port == null) {
            _uiState.update { state ->
                state.copy(portError = true, notice = DiagnosisNotice.INVALID_PORT)
            }
            return
        }

        diagnosisJob?.cancel()
        _uiState.update { state ->
            state.copy(
                isRunning = true,
                portError = false,
                notice = null,
                nat = null,
                upnp = null,
                port = null,
                overall = null,
            )
        }

        diagnosisJob = viewModelScope.launch {
            try {
                val snapshot = withContext(Dispatchers.IO) {
                    (networkInfoProvider.lookup() as? NetworkLookupResult.Available)?.snapshot
                }

                if (snapshot == null) {
                    _uiState.update { state ->
                        state.copy(isRunning = false, notice = DiagnosisNotice.NO_NETWORK)
                    }
                    return@launch
                }

                _uiState.update { state ->
                    state.copy(
                        networkName = snapshot.networkName,
                        localIp = snapshot.localIp,
                        gatewayIp = snapshot.gatewayIp,
                    )
                }

                val publicIp = runCatching { publicIpClient.lookup().ipv4 }.getOrNull()
                val nat = RouterDiagnosisMath.natCheck(
                    localIp = snapshot.localIp,
                    gatewayIp = snapshot.gatewayIp,
                    publicIp = publicIp,
                )

                _uiState.update { state -> state.copy(nat = nat) }

                val upnp = snapshot.gatewayIp?.let { gateway ->
                    runCatching { upnpIgdClient.query(gateway) }.getOrNull()
                }

                val open = publicIp?.let { ip ->
                    runCatching { portProbe.probe(ip, port) }.getOrNull()
                }
                val portCheck = RouterDiagnosisMath.portCheck(
                    port = port,
                    publicIp = publicIp,
                    open = open,
                )

                _uiState.update { state ->
                    state.copy(
                        isRunning = false,
                        upnp = upnp,
                        port = portCheck,
                        overall = RouterDiagnosisMath.overallState(
                            listOf(
                                nat.state,
                                if (upnp?.available == true) CheckState.OK else CheckState.UNKNOWN,
                                when (portCheck.result) {
                                    PortTestResult.OPEN -> CheckState.OK
                                    PortTestResult.CLOSED_OR_NO_LOOPBACK -> CheckState.WARNING
                                    PortTestResult.UNKNOWN -> CheckState.UNKNOWN
                                },
                            ),
                        ),
                        notice = if (publicIp == null) {
                            DiagnosisNotice.NO_PUBLIC_IP
                        } else {
                            null
                        },
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.update { state ->
                    state.copy(isRunning = false, notice = DiagnosisNotice.FAILED)
                }
            }
        }
    }

    /** La UI ya mostró el aviso. */
    fun onNoticeShown() {
        _uiState.update { state -> state.copy(notice = null) }
    }
}
