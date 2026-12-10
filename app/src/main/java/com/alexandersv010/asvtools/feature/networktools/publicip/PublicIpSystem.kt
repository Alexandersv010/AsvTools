package com.alexandersv010.asvtools.feature.networktools.publicip

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkProperties
import android.net.NetworkCapabilities
import dagger.hilt.android.qualifiers.ApplicationContext
import java.net.Inet4Address
import javax.inject.Inject
import javax.inject.Singleton

/** Estado de la red local según el sistema. */
data class LocalNetworkStatus(
    val localIpv4: String?,
    val transport: ConnectionTransport,
    val vpn: VpnStatus,
)

/**
 * Lee del sistema la VPN y la IP local.
 *
 * La VPN se decide con `TRANSPORT_VPN` de la red activa y, como respaldo, con
 * el nombre de la interfaz (`tun`, `ppp`, `wg`). No depende del servicio de IP
 * pública, así que funciona sin internet.
 */
@Singleton
class PublicIpSystem @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    fun status(): LocalNetworkStatus {
        val connectivityManager = context.getSystemService(ConnectivityManager::class.java)
            ?: return LocalNetworkStatus(
                localIpv4 = null,
                transport = ConnectionTransport.OTHER,
                vpn = VpnStatus(active = false, interfaceName = null),
            )

        val network = connectivityManager.activeNetwork
        val capabilities = network?.let { active ->
            connectivityManager.getNetworkCapabilities(active)
        }
        val linkProperties = network?.let { active ->
            connectivityManager.getLinkProperties(active)
        }

        val vpnByCapability = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
        val interfaceName = linkProperties?.interfaceName
        val vpnByInterface = interfaceName?.let { name ->
            VPN_INTERFACE_PREFIXES.any { prefix -> name.startsWith(prefix) }
        } == true

        val transport = when {
            vpnByCapability || vpnByInterface -> ConnectionTransport.VPN
            capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true ->
                ConnectionTransport.WIFI

            capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true ->
                ConnectionTransport.MOBILE

            capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true ->
                ConnectionTransport.ETHERNET

            else -> ConnectionTransport.OTHER
        }

        return LocalNetworkStatus(
            localIpv4 = localAddress(linkProperties),
            transport = transport,
            vpn = VpnStatus(
                active = vpnByCapability || vpnByInterface,
                interfaceName = interfaceName,
            ),
        )
    }

    private fun localAddress(linkProperties: LinkProperties?): String? =
        linkProperties?.linkAddresses
            ?.map { link -> link.address }
            ?.filterIsInstance<Inet4Address>()
            ?.firstOrNull { address ->
                !address.isLoopbackAddress && !address.isLinkLocalAddress
            }
            ?.hostAddress

    private companion object {
        val VPN_INTERFACE_PREFIXES = listOf("tun", "ppp", "wg", "ipsec")
    }
}
