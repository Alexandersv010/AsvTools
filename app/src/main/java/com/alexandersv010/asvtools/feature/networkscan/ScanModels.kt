package com.alexandersv010.asvtools.feature.networkscan

/**
 * Dispositivo encontrado en el escaneo, ya enriquecido.
 *
 * No es una entidad de Room: se convierte en una al guardar el escaneo.
 */
data class ScannedDevice(
    val ip: String,
    val mac: String?,
    val hostname: String?,
    val vendor: String?,
    val deviceType: DeviceType,
    val responseTimeMs: Long,
)

/** Progreso del escaneo: hosts probados y IPs que ya respondieron. */
data class ScanProgress(
    val scanned: Int,
    val total: Int,
    val foundIps: List<String>,
)

/** Resultado final del escaneo. */
data class ScanResult(
    val devices: List<ScannedDevice>,
    val durationMs: Long,
)
