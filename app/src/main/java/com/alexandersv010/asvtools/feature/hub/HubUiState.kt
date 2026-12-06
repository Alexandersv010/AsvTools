package com.alexandersv010.asvtools.feature.hub

import com.alexandersv010.asvtools.core.tools.Tool
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.feature.wifi.SignalQuality

/**
 * Dato de estado real de una herramienta. La UI lo convierte en texto con
 * `strings.xml`; el ViewModel no conoce cadenas ni recursos.
 */
sealed interface HubToolStatus {
    /** Sin datos todavía (nunca se usó la herramienta). */
    data object Empty : HubToolStatus

    /** Último escaneo de red guardado. */
    data class LastScan(val timestamp: Long, val deviceCount: Int) : HubToolStatus

    /** Último test de velocidad guardado. */
    data class LastSpeedTest(
        val downloadMbps: Double,
        val uploadMbps: Double,
        val timestamp: Long,
    ) : HubToolStatus

    /** Última etiqueta NFC guardada en el historial. */
    data class LastNfcTag(
        val type: String,
        val summary: String,
        val timestamp: Long,
    ) : HubToolStatus

    /** Red actual; [hasWifi] es false en datos móviles o Ethernet. */
    data class Wifi(
        val hasWifi: Boolean,
        val ssid: String?,
        val quality: SignalQuality?,
    ) : HubToolStatus
}

/** Estado de la pantalla del hub. */
data class HubUiState(
    val tools: List<Tool> = emptyList(),
    val statuses: Map<ToolId, HubToolStatus> = emptyMap(),
    /** Si al menos una herramienta tiene datos (para el pie discreto). */
    val hasAnyData: Boolean = false,
)
