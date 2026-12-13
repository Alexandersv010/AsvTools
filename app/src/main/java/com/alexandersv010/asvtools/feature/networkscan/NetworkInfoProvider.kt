package com.alexandersv010.asvtools.feature.networkscan

import android.content.Context
import android.net.ConnectivityManager
import android.net.LinkAddress
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import dagger.hilt.android.qualifiers.ApplicationContext
import java.net.Inet4Address
import javax.inject.Inject
import javax.inject.Singleton

/** Tipo de red local que se puede escanear. */
enum class NetworkTransport { WIFI, ETHERNET }

/**
 * Resumen de la red local actual.
 *
 * [networkName] es el SSID en WiFi y null en Ethernet (la UI muestra "Ethernet").
 */
data class NetworkSnapshot(
    val networkName: String?,
    val transport: NetworkTransport,
    val localIp: String,
    val prefixLength: Int,
    val gatewayIp: String?,
    val dnsServers: List<String>,
    val interfaceName: String?,
)

/** Resultado de leer la red actual. */
sealed interface NetworkLookupResult {

    /** Hay una red WiFi o Ethernet con IPv4 utilizable. */
    data class Available(val snapshot: NetworkSnapshot) : NetworkLookupResult

    /** No hay ninguna red conectada. */
    data object NoNetwork : NetworkLookupResult

    /** Hay red, pero no es local (datos móviles, VPN u otra). */
    data object NotLocalNetwork : NetworkLookupResult
}

/**
 * Lee la red actual desde ConnectivityManager y LinkProperties.
 *
 * En Android 12+ `LinkProperties` es la forma recomendada de obtener IP, prefijo
 * y gateway; el SSID se lee de WifiManager (puede ser null si falta permiso de
 * ubicación, y no es un error).
 */
@Singleton
class NetworkInfoProvider @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    fun lookup(): NetworkLookupResult {
        val connectivityManager = context.getSystemService(ConnectivityManager::class.java)
            ?: return NetworkLookupResult.NoNetwork

        val network = connectivityManager.activeNetwork ?: return NetworkLookupResult.NoNetwork
        val capabilities = connectivityManager.getNetworkCapabilities(network)
            ?: return NetworkLookupResult.NoNetwork

        val transport = when {
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkTransport.WIFI
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkTransport.ETHERNET
            // Datos móviles, VPN u otras: no hay red local que escanear.
            else -> return NetworkLookupResult.NotLocalNetwork
        }

        val linkProperties = connectivityManager.getLinkProperties(network)
            ?: return NetworkLookupResult.NoNetwork

        val localAddress = linkProperties.linkAddresses.firstOrNull { link -> link.isUsableIpv4() }
            ?: return NetworkLookupResult.NoNetwork

        val gatewayRoute = linkProperties.routes.firstOrNull { route ->
            route.isDefaultRoute && route.gateway is Inet4Address
        }
        val gatewayIp = (gatewayRoute?.gateway as? Inet4Address)?.hostAddress

        return NetworkLookupResult.Available(
            NetworkSnapshot(
                networkName = if (transport == NetworkTransport.WIFI) readSsid() else null,
                transport = transport,
                localIp = localAddress.address.hostAddress.orEmpty(),
                prefixLength = localAddress.prefixLength,
                gatewayIp = gatewayIp,
                dnsServers = linkProperties.dnsServers.mapNotNull { server -> server.hostAddress },
                interfaceName = linkProperties.interfaceName,
            ),
        )
    }

    /** True si la conexión activa son datos móviles (no WiFi ni Ethernet). */
    fun isMobileNetwork(): Boolean {
        val connectivityManager = context.getSystemService(ConnectivityManager::class.java)
            ?: return false
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
    }

    /**
     * SSID actual. Puede devolver null si la app no tiene permiso de ubicación o
     * si la ROM oculta el nombre; el analizador funciona igual sin él.
     */
    @Suppress("DEPRECATION")
    private fun readSsid(): String? = try {
        val wifiManager = context.applicationContext.getSystemService(WifiManager::class.java)
        val ssid = wifiManager?.connectionInfo?.ssid
        ssid?.trim('"')?.takeIf { name -> name.isNotBlank() && name != "<unknown ssid>" }
    } catch (error: SecurityException) {
        null
    }

    private fun LinkAddress.isUsableIpv4(): Boolean {
        val inetAddress = address
        return inetAddress is Inet4Address &&
            !inetAddress.isLoopbackAddress &&
            !inetAddress.isLinkLocalAddress
    }
}
