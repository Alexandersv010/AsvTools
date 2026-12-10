package com.alexandersv010.asvtools.feature.networktools.publicip

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * ViewModel de la IP pública.
 *
 * Lee la VPN y la IP local del sistema y consulta los servicios externos al
 * abrir la pantalla o al pulsar actualizar. Si la consulta falla, se conserva
 * la IP que ya hubiera y se muestra un aviso.
 */
@HiltViewModel
class PublicIpViewModel @Inject constructor(
    private val client: PublicIpClient,
    private val system: PublicIpSystem,
) : ViewModel() {

    private val _uiState = MutableStateFlow(PublicIpUiState())
    val uiState: StateFlow<PublicIpUiState> = _uiState.asStateFlow()

    private var requested = false

    /** La pantalla vuelve a estar visible; solo consulta la primera vez. */
    fun onScreenVisible() {
        refreshSystemStatus()
        if (!requested) {
            requested = true
            lookup()
        }
    }

    /** Botón de actualizar. */
    fun refresh() {
        refreshSystemStatus()
        lookup()
    }

    private fun refreshSystemStatus() {
        val status = system.status()
        _uiState.update { state ->
            state.copy(
                vpn = VpnStatus(
                    active = PublicIpMath.vpnActive(status.vpn.active, state.geo?.isProxy == true),
                    interfaceName = status.vpn.interfaceName,
                ),
                localIp = status.localIpv4,
                transport = status.transport,
                nat = PublicIpMath.natSituation(status.localIpv4, state.ipv4),
            )
        }
    }

    private fun lookup() {
        _uiState.update { state -> state.copy(isLoading = true, notice = null) }

        viewModelScope.launch {
            val result = client.lookup()
            val now = System.currentTimeMillis()
            val systemStatus = system.status()

            _uiState.update { state ->
                val geo = result.geo ?: state.geo
                val ipv4 = result.ipv4 ?: state.ipv4
                val vpnActive = PublicIpMath.vpnActive(
                    systemVpn = systemStatus.vpn.active,
                    serviceProxy = geo?.isProxy == true,
                )

                state.copy(
                    isLoading = false,
                    ipv4 = ipv4,
                    ipv6 = result.ipv6 ?: state.ipv6,
                    geo = geo,
                    vpn = state.vpn.copy(active = vpnActive),
                    lastQueryAt = now,
                    nat = PublicIpMath.natSituation(state.localIp, ipv4),
                    notice = when {
                        result.failed && ipv4 == null && state.ipv6 == null ->
                            PublicIpNotice.ALL_FAILED

                        result.geoFailed && geo == null -> PublicIpNotice.GEO_FAILED
                        else -> null
                    },
                )
            }

            // Relee el sistema por si la VPN cambió durante la consulta.
            refreshSystemStatus()
        }
    }
}
