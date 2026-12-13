package com.alexandersv010.asvtools.feature.networkscan

import com.alexandersv010.asvtools.feature.networkscan.identify.DeviceKind

/**
 * Dispositivo encontrado en el escaneo, ya enriquecido.
 *
 * No es una entidad de Room: se convierte en una al guardar el escaneo.
 *
 * [mac] solo tiene valor si Android deja leer la tabla ARP. [name] es el nombre
 * detectado (UPnP o DNS inverso). El tipo y el motivo salen de la capa pura
 * [com.alexandersv010.asvtools.feature.networkscan.identify.identifyDevice].
 */
data class ScannedDevice(
    val ip: String,
    val mac: String?,
    val hostname: String?,
    val vendor: String?,
    val kind: DeviceKind,
    val reason: String,
    val name: String?,
    val mdnsServices: List<String> = emptyList(),
    val openPorts: List<Int> = emptyList(),
    val serverHeader: String? = null,
    val responseTimeMs: Long,
) {
    /** Tipo antiguo, para guardar en la tabla `devices` del historial. */
    val deviceType: DeviceType get() = kind.toLegacyDeviceType()
}

/** Fase del escaneo, en el orden en que se ejecutan. */
enum class ScanStage { SWEEP, NAMES, SERVICES, PORTS }

/** Progreso del escaneo: fase, hosts probados e IPs que ya respondieron. */
data class ScanProgress(
    val stage: ScanStage,
    val scanned: Int,
    val total: Int,
    val foundIps: List<String>,
)

/** Resultado final del escaneo. */
data class ScanResult(
    val devices: List<ScannedDevice>,
    val durationMs: Long,
    val macAvailable: Boolean = false,
)

/** Traduce el tipo nuevo al tipo que ya se guardaba en el historial. */
fun DeviceKind.toLegacyDeviceType(): DeviceType = when (this) {
    DeviceKind.ROUTER -> DeviceType.GATEWAY
    DeviceKind.CHROMECAST, DeviceKind.APPLE_TV, DeviceKind.TV -> DeviceType.TV
    DeviceKind.PRINTER -> DeviceType.PRINTER
    DeviceKind.NAS, DeviceKind.CAMERA -> DeviceType.IOT
    DeviceKind.MOBILE -> DeviceType.MOBILE
    DeviceKind.COMPUTER -> DeviceType.COMPUTER
    DeviceKind.IOT -> DeviceType.IOT
    DeviceKind.UNKNOWN -> DeviceType.UNKNOWN
}
