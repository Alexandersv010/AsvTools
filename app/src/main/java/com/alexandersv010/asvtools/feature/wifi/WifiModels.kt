package com.alexandersv010.asvtools.feature.wifi

import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import android.os.Build
import com.alexandersv010.asvtools.feature.networkscan.OuiLookup
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow

/** Banda de la frecuencia de la red. */
enum class WifiBand {
    GHZ_2_4,
    GHZ_5,
    GHZ_6,
    UNKNOWN,
}

/** Seguridad declarada por la red. */
enum class WifiSecurity {
    OPEN,
    WEP,
    WPA,
    WPA2,
    WPA3,
    WPA2_WPA3,
    UNKNOWN,
    ;

    /** WPA/WPA2/WPA3 cifran el tráfico; WEP y las abiertas, no. */
    val isSecure: Boolean
        get() = this == WPA || this == WPA2 || this == WPA3 || this == WPA2_WPA3
}

/** Estándar WiFi que expone la ROM, si lo expone. */
enum class WifiStandard {
    WIFI_4,
    WIFI_5,
    WIFI_6,
    WIFI_7,
    WIGIG,
    LEGACY,
    UNKNOWN,
}

/** Calidad cualitativa de la señal. */
enum class SignalQuality {
    EXCELLENT,
    GOOD,
    FAIR,
    WEAK,
}

/** Transporte de la red conectada. */
enum class NetworkTransport {
    WIFI,
    CELLULAR,
    ETHERNET,
    OTHER,
}

/** Datos de la red conectada; null significa "no disponible". */
data class ConnectedNetworkInfo(
    val transport: NetworkTransport,
    val ssid: String? = null,
    val bssid: String? = null,
    val routerVendor: String? = null,
    val localIp: String? = null,
    val subnetMask: String? = null,
    val gateway: String? = null,
    val dns1: String? = null,
    val dns2: String? = null,
    val dhcpServer: String? = null,
    val linkSpeedMbps: Int? = null,
    val frequencyMhz: Int? = null,
    val channel: Int? = null,
    val band: WifiBand = WifiBand.UNKNOWN,
    val channelWidthMhz: Int? = null,
    val security: WifiSecurity? = null,
    val standard: WifiStandard? = null,
    val rssiDbm: Int? = null,
    val signalPercent: Int? = null,
)

/** Una red cercana del último escaneo. */
data class NearbyNetwork(
    val ssid: String?,
    val bssid: String,
    val vendor: String?,
    val frequencyMhz: Int?,
    val channel: Int?,
    val band: WifiBand,
    val channelWidthMhz: Int?,
    val security: WifiSecurity,
    val capabilities: String,
    val rssiDbm: Int?,
    val signalPercent: Int?,
    val groupKey: String,
    val distanceMeters: Double?,
) {
    val isHidden: Boolean
        get() = ssid.isNullOrEmpty()
}

/** Varios APs que comparten SSID (red mesh). */
data class NearbyGroup(
    val key: String,
    val label: String?,
    val accessPoints: List<NearbyNetwork>,
) {
    val strongestRssi: Int
        get() = accessPoints.firstOrNull()?.rssiDbm ?: Int.MIN_VALUE

    val isMesh: Boolean
        get() = accessPoints.size > 1
}

/** Redes por canal, para el gráfico de congestión. */
data class ChannelLoad(
    val channel: Int,
    val band: WifiBand,
    val count: Int,
    val averageRssiDbm: Double?,
)

/** Banda de una frecuencia en MHz; null o desconocida da [WifiBand.UNKNOWN]. */
internal fun bandForFrequency(frequencyMhz: Int?): WifiBand = when {
    frequencyMhz == null || frequencyMhz <= 0 -> WifiBand.UNKNOWN
    frequencyMhz in 2400..2500 -> WifiBand.GHZ_2_4
    frequencyMhz in 5150..5925 -> WifiBand.GHZ_5
    frequencyMhz in 5925..7125 -> WifiBand.GHZ_6
    else -> WifiBand.UNKNOWN
}

/**
 * Canal de una frecuencia en MHz.
 *
 * 2,4 GHz usa la tabla clásica (incluido el canal 14 a 2484 MHz); 5 y 6 GHz
 * usan la separación de 5 MHz de cada canal.
 */
internal fun channelForFrequency(frequencyMhz: Int?): Int? {
    if (frequencyMhz == null || frequencyMhz <= 0) return null
    return when (bandForFrequency(frequencyMhz)) {
        WifiBand.GHZ_2_4 -> when {
            frequencyMhz == 2484 -> 14
            frequencyMhz >= 2412 && (frequencyMhz - 2412) % 5 == 0 ->
                (frequencyMhz - 2412) / 5 + 1
            else -> null
        }

        WifiBand.GHZ_5 -> (frequencyMhz - 5000)
            .takeIf { channel -> channel > 0 && channel % 5 == 0 }
            ?.div(5)

        WifiBand.GHZ_6 -> (frequencyMhz - 5950)
            .takeIf { channel -> channel >= 0 && channel % 5 == 0 }
            ?.div(5)

        else -> null
    }
}

/**
 * Ancho de canal de un [ScanResult].
 *
 * `channelWidth` ya lo trae casi siempre; si no, se infiere de la distancia
 * entre la frecuencia central y la primaria (20/40/80/160 MHz).
 */
@Suppress("DEPRECATION")
internal fun channelWidthFromScan(result: ScanResult): Int? {
    if (result.channelWidth > 0) return result.channelWidth

    val center = result.centerFreq0
    val primary = result.frequency
    if (center <= 0 || primary <= 0 || center == primary) return null

    return when (abs(center - primary)) {
        10 -> 40
        30 -> 80
        70 -> 160
        else -> null
    }
}

/**
 * Seguridad a partir de las capacidades de [ScanResult].
 *
 * Las capacidades son cadenas como "[WPA2-PSK-CCMP][RSN-PSK-CCMP][ESS]"; SAE
 * es WPA3 y la mezcla de SAE con PSK es WPA2/WPA3.
 */
internal fun securityFromCapabilities(capabilities: String?): WifiSecurity {
    val caps = capabilities?.uppercase(Locale.US) ?: return WifiSecurity.UNKNOWN
    val hasSae = caps.contains("SAE")
    val hasPsk = caps.contains("PSK")

    return when {
        hasSae && hasPsk -> WifiSecurity.WPA2_WPA3
        hasSae -> WifiSecurity.WPA3
        caps.contains("RSN") || caps.contains("WPA2") -> WifiSecurity.WPA2
        caps.contains("WPA") -> WifiSecurity.WPA
        caps.contains("WEP") -> WifiSecurity.WEP
        caps.contains("ESS") || caps.contains("OWE") -> WifiSecurity.OPEN
        else -> WifiSecurity.UNKNOWN
    }
}

/** Calidad de la señal en dBm (umbrales habituales de Android). */
internal fun signalQuality(rssiDbm: Int?): SignalQuality? = when {
    rssiDbm == null -> null
    rssiDbm >= -50 -> SignalQuality.EXCELLENT
    rssiDbm >= -60 -> SignalQuality.GOOD
    rssiDbm >= -70 -> SignalQuality.FAIR
    else -> SignalQuality.WEAK
}

/**
 * Porcentaje de señal.
 *
 * Android 11+ expone `WifiManager.calculateSignalLevel` como estático; en
 * versiones anteriores el método es de instancia (de ahí el `@Suppress`).
 */
@Suppress("DEPRECATION")
internal fun signalPercent(wifiManager: WifiManager?, rssiDbm: Int?): Int? {
    if (wifiManager == null || rssiDbm == null) return null
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        // Android 11+ expone el cálculo con niveles como estático.
        WifiManager.calculateSignalLevel(rssiDbm, PERCENT_LEVELS)
    } else {
        // En API 26..29 el método de instancia con niveles ya está
        // obsoleto; se aproxima linealmente de -100 a -30 dBm.
        ((rssiDbm + 100) * 100 / 70).coerceIn(0, 100)
    }
}

/**
 * Distancia aproximada por el modelo log-distance (RSSI de referencia -59 dBm
 * a 1 m y exponente de pérdida 2 en espacio libre). Es una estimación tosca:
 * paredes, orientación y potencia del AP la cambian mucho.
 */
internal fun estimatedDistanceMeters(rssiDbm: Int?): Double? = rssiDbm?.let { rssi ->
    10.0.pow((REFERENCE_RSSI_AT_ONE_METER - rssi) / (10.0 * PATH_LOSS_EXPONENT))
}

/** Capacidades de un [ScanResult] en texto legible, separadas por " · ". */
internal fun readableCapabilities(capabilities: String): String =
    capabilities.split("][")
        .map { part -> part.trim('[', ']', ' ') }
        .filter { part -> part.isNotEmpty() }
        .joinToString(" · ")

/** SSID limpio: sin comillas y sin "<unknown ssid>". */
internal fun cleanSsid(raw: String?): String? {
    val value = raw?.removeSurrounding("\"")?.trim().orEmpty()
    return value.takeIf { it.isNotEmpty() && it != WifiManager.UNKNOWN_SSID }
}

/** BSSID limpio: null si Android devuelve el valor de "desconocido". */
internal fun cleanBssid(raw: String?): String? {
    val value = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    if (value.equals(UNKNOWN_BSSID, ignoreCase = true) || value == ZERO_BSSID) return null
    return value.takeIf { OuiLookup.formatOui(it) != null }
}

/** Redes que pasan el filtro elegido. */
internal fun filterNetworks(
    networks: List<NearbyNetwork>,
    filter: WifiFilter,
): List<NearbyNetwork> = when (filter) {
    WifiFilter.ALL -> networks
    WifiFilter.BAND_24 -> networks.filter { network -> network.band == WifiBand.GHZ_2_4 }
    WifiFilter.BAND_5 -> networks.filter { network -> network.band == WifiBand.GHZ_5 }
    WifiFilter.BAND_6 -> networks.filter { network -> network.band == WifiBand.GHZ_6 }
    WifiFilter.SECURE -> networks.filter { network -> network.security.isSecure }
    WifiFilter.OPEN -> networks.filter { network -> network.security == WifiSecurity.OPEN }
}

/** Agrupa por SSID (las ocultas, por BSSID) y ordena por la señal más fuerte. */
internal fun groupNetworks(networks: List<NearbyNetwork>): List<NearbyGroup> =
    networks.groupBy { network -> network.groupKey }
        .map { (key, accessPoints) ->
            NearbyGroup(
                key = key,
                label = accessPoints.firstNotNullOfOrNull { network -> network.ssid },
                accessPoints = accessPoints.sortedByDescending { network ->
                    network.rssiDbm ?: Int.MIN_VALUE
                },
            )
        }
        .sortedByDescending { group -> group.strongestRssi }

/** Cuántas redes hay por canal y su fuerza media, ordenado por banda y canal. */
internal fun channelLoads(networks: List<NearbyNetwork>): List<ChannelLoad> =
    networks
        .filter { network -> network.channel != null && network.band != WifiBand.UNKNOWN }
        .groupBy { network -> network.band to network.channel!! }
        .map { (key, group) ->
            ChannelLoad(
                channel = key.second,
                band = key.first,
                count = group.size,
                averageRssiDbm = group.mapNotNull { network -> network.rssiDbm }
                    .average()
                    .takeUnless { value -> value.isNaN() },
            )
        }
        .sortedWith(compareBy<ChannelLoad> { load -> load.band.ordinal }.thenBy { load -> load.channel })

/** BSSID que Android usa cuando no conoce el real. */
private const val UNKNOWN_BSSID = "02:00:00:00:00:00"

/** BSSID todo ceros: tampoco es una MAC real. */
private const val ZERO_BSSID = "00:00:00:00:00:00"

private const val PERCENT_LEVELS = 100

private const val REFERENCE_RSSI_AT_ONE_METER = -59.0
private const val PATH_LOSS_EXPONENT = 2.0
