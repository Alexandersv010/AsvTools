package com.alexandersv010.asvtools.feature.wifi.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import android.os.Build
import com.alexandersv010.asvtools.feature.networkscan.OuiLookup
import com.alexandersv010.asvtools.feature.wifi.ConnectedNetworkInfo
import com.alexandersv010.asvtools.feature.wifi.NetworkTransport
import com.alexandersv010.asvtools.feature.wifi.WifiStandard
import com.alexandersv010.asvtools.feature.wifi.bandForFrequency
import com.alexandersv010.asvtools.feature.wifi.channelForFrequency
import com.alexandersv010.asvtools.feature.wifi.channelWidthFromScan
import com.alexandersv010.asvtools.feature.wifi.cleanBssid
import com.alexandersv010.asvtools.feature.wifi.cleanSsid
import com.alexandersv010.asvtools.feature.wifi.securityFromCapabilities
import com.alexandersv010.asvtools.feature.wifi.signalPercent
import dagger.hilt.android.qualifiers.ApplicationContext
import java.net.Inet4Address
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Datos de la red conectada.
 *
 * IP, máscara, gateway y DNS salen de ConnectivityManager/LinkProperties (así
 * funciona también con datos móviles y Ethernet); SSID, BSSID, enlace,
 * frecuencia y señal solo existen en WifiManager cuando la red es WiFi. Lo que
 * la ROM no expone se queda en null y la UI lo pinta como "No disponible".
 */
@Singleton
class WifiInfoProvider @Inject constructor(
    @ApplicationContext private val context: Context,
    private val ouiLookup: OuiLookup,
) {

    private val wifiManager: WifiManager? =
        context.applicationContext.getSystemService(WifiManager::class.java)

    private val connectivityManager: ConnectivityManager? =
        context.applicationContext.getSystemService(ConnectivityManager::class.java)

    /** Red conectada, o null si no hay ninguna red activa. */
    @Suppress("DEPRECATION")
    fun lookup(): ConnectedNetworkInfo? {
        val manager = connectivityManager ?: return null
        val network = manager.activeNetwork ?: return null
        val capabilities = manager.getNetworkCapabilities(network) ?: return null
        val linkProperties = manager.getLinkProperties(network)

        val transport = when {
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> NetworkTransport.WIFI
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> NetworkTransport.CELLULAR
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> NetworkTransport.ETHERNET
            else -> NetworkTransport.OTHER
        }

        val wifiInfo = if (transport == NetworkTransport.WIFI) wifiManager?.connectionInfo else null
        val bssid = cleanBssid(wifiInfo?.bssid)
        val scanMatch = bssid?.let { value ->
            wifiManager?.scanResults?.firstOrNull { result ->
                value.equals(result.BSSID, ignoreCase = true)
            }
        }

        val ipv4 = linkProperties?.linkAddresses?.firstOrNull { it.address is Inet4Address }
        val fallback = ipv4 ?: linkProperties?.linkAddresses?.firstOrNull()

        val dhcp = if (transport == NetworkTransport.WIFI) wifiManager?.dhcpInfo else null
        val gateway = linkProperties?.routes
            ?.firstOrNull { route -> route.isDefaultRoute && route.gateway is Inet4Address }
            ?.gateway?.hostAddress
            ?: dhcp?.gateway?.takeIf { it != 0 }?.let(::intToIpv4)

        val dnsServers = linkProperties?.dnsServers.orEmpty()
        val frequency = wifiInfo?.frequency?.takeIf { it > 0 }
        val rssi = wifiInfo?.rssi?.takeIf { it > MIN_VALID_RSSI }

        return ConnectedNetworkInfo(
            transport = transport,
            ssid = cleanSsid(wifiInfo?.ssid),
            bssid = bssid,
            routerVendor = ouiLookup.lookup(bssid),
            localIp = fallback?.address?.hostAddress,
            subnetMask = ipv4?.let { address -> maskFromPrefix(address.prefixLength) },
            gateway = gateway,
            dns1 = dnsServers.getOrNull(0)?.hostAddress,
            dns2 = dnsServers.getOrNull(1)?.hostAddress,
            dhcpServer = dhcp?.serverAddress?.takeIf { it != 0 }?.let(::intToIpv4),
            linkSpeedMbps = wifiInfo?.linkSpeed?.takeIf { it > 0 },
            frequencyMhz = frequency,
            channel = channelForFrequency(frequency),
            band = bandForFrequency(frequency),
            channelWidthMhz = scanMatch?.let(::channelWidthFromScan),
            security = scanMatch?.let { result -> securityFromCapabilities(result.capabilities) },
            standard = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                standardFromValue(wifiInfo?.wifiStandard)
            } else {
                null
            },
            rssiDbm = rssi,
            signalPercent = signalPercent(wifiManager, rssi),
        )
    }

    /** Mapa de bits → "255.255.255.0" a partir de la longitud del prefijo. */
    private fun maskFromPrefix(prefixLength: Int): String? {
        if (prefixLength !in 0..IPV4_BITS) return null
        val mask = if (prefixLength == 0) 0 else -1 shl (IPV4_BITS - prefixLength)
        return listOf(24, 16, 8, 0)
            .joinToString(".") { shift -> ((mask shr shift) and 0xFF).toString() }
    }

    /** DhcpInfo devuelve el IPv4 con el primer byte en los bits bajos. */
    private fun intToIpv4(value: Int): String =
        listOf(0, 8, 16, 24)
            .joinToString(".") { shift -> ((value shr shift) and 0xFF).toString() }

    /** Valores de `WifiInfo.getWifiStandard` (las constantes están en [ScanResult]). */
    private fun standardFromValue(value: Int?): WifiStandard? = when (value) {
        ScanResult.WIFI_STANDARD_11N -> WifiStandard.WIFI_4
        ScanResult.WIFI_STANDARD_11AC -> WifiStandard.WIFI_5
        ScanResult.WIFI_STANDARD_11AX -> WifiStandard.WIFI_6
        ScanResult.WIFI_STANDARD_11AD -> WifiStandard.WIGIG
        ScanResult.WIFI_STANDARD_LEGACY -> WifiStandard.LEGACY
        ScanResult.WIFI_STANDARD_11BE -> WifiStandard.WIFI_7
        else -> null
    }

    private companion object {
        const val IPV4_BITS = 32

        /** `WifiInfo.getRssi` devuelve -127 cuando no hay valor válido. */
        const val MIN_VALID_RSSI = -126
    }
}
