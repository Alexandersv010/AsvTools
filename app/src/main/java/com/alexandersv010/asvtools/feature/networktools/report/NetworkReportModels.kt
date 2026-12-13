package com.alexandersv010.asvtools.feature.networktools.report

import com.alexandersv010.asvtools.feature.networkscan.identify.DeviceKind

/** Un dispositivo que entra en el informe. */
data class ReportDevice(
    val ip: String,
    val name: String?,
    val kind: DeviceKind,
    val mac: String?,
    val isNew: Boolean,
)

/** Un puerto abierto del router. */
data class ReportPort(
    val port: Int,
    val service: String,
    val banner: String? = null,
)

/** Último test de velocidad, con su fecha. */
data class ReportSpeed(
    val timestamp: Long,
    val downloadMbps: Double,
    val uploadMbps: Double,
    val pingMs: Long,
    val serverName: String,
    val network: String,
)

/** Resultado corto de la comprobación del DNS del móvil. */
data class ReportDns(
    val servers: List<String>,
    val responds: Boolean,
    val latencyMs: Long?,
)

/**
 * Todo lo que el informe sabe de la red en el momento de crearlo.
 *
 * No hay datos inventados: si una parte falta, el texto lo dice.
 */
data class NetworkReportData(
    val generatedAt: Long,
    val title: String,
    val networkName: String?,
    val localIp: String,
    val gatewayIp: String?,
    val devices: List<ReportDevice>,
    val routerPorts: List<ReportPort>?,
    val dns: ReportDns?,
    val speed: ReportSpeed?,
)

/** Qué secciones entran en el PDF. */
data class ReportSections(
    val devices: Boolean = true,
    val ports: Boolean = true,
    val dns: Boolean = true,
    val speed: Boolean = true,
)

/** Sección que se puede quitar de la vista previa. */
enum class ReportSection { DEVICES, PORTS, DNS, SPEED }

/** Una línea del informe: los títulos van en negrita y más grandes. */
data class ReportEntry(
    val text: String,
    val isHeading: Boolean = false,
)

/**
 * Texto del informe, sin Android.
 *
 * Lo usa el PDF y la vista previa, así lo que se ve es exactamente lo que se
 * escribe. Las etiquetas están en español porque la app solo tiene español.
 */
object NetworkReportText {

    fun entries(data: NetworkReportData, sections: ReportSections): List<ReportEntry> {
        val entries = mutableListOf<ReportEntry>()

        entries += ReportEntry("Red", isHeading = true)
        entries += ReportEntry("Nombre: ${data.networkName ?: "Ethernet"}")
        entries += ReportEntry("IP del móvil: ${data.localIp}")
        entries += ReportEntry("Puerta de enlace: ${data.gatewayIp ?: "no disponible"}")
        entries += ReportEntry(
            "Servidores DNS: " + data.dns?.servers?.takeIf { it.isNotEmpty() }
                ?.joinToString(", ")
                .orEmpty().ifBlank { "no disponibles" },
        )

        if (sections.devices) {
            entries += ReportEntry("Dispositivos detectados (${data.devices.size})", isHeading = true)
            if (data.devices.isEmpty()) {
                entries += ReportEntry(
                    "No hay dispositivos guardados de esta red. Abre el analizador de red " +
                        "y haz un escaneo para que aparezcan aquí.",
                )
            } else {
                data.devices.forEach { device ->
                    entries += ReportEntry(deviceLine(device))
                }
            }
        }

        if (sections.ports) {
            val ports = data.routerPorts
            entries += ReportEntry(
                "Puertos abiertos del router (${ports?.size ?: 0})",
                isHeading = true,
            )
            when {
                ports == null -> entries += ReportEntry(
                    "No se pudo revisar el router: no hay puerta de enlace o no respondió.",
                )

                ports.isEmpty() -> entries += ReportEntry(
                    "No se encontró ningún puerto abierto entre los habituales del router.",
                )

                else -> ports.forEach { port ->
                    val banner = port.banner?.takeIf { it.isNotBlank() }
                    entries += ReportEntry(
                        "- ${port.port}/tcp · ${port.service}" +
                            if (banner != null) " · $banner" else "",
                    )
                }
            }
        }

        if (sections.dns) {
            entries += ReportEntry("DNS", isHeading = true)
            val dns = data.dns
            entries += ReportEntry(
                when {
                    dns == null -> "No se pudo comprobar el DNS del móvil."
                    dns.responds && dns.latencyMs != null ->
                        "El DNS respondió en ${dns.latencyMs} ms a una consulta de prueba."
                    dns.responds -> "El DNS respondió a una consulta de prueba."
                    else -> "El DNS no resolvió la consulta de prueba."
                },
            )
        }

        if (sections.speed) {
            entries += ReportEntry("Último test de velocidad", isHeading = true)
            val speed = data.speed
            if (speed == null) {
                entries += ReportEntry(
                    "No hay ningún test de velocidad guardado. Haz uno en «Test de " +
                        "velocidad» para que salga en el próximo informe.",
                )
            } else {
                entries += ReportEntry(
                    "- ${formatDate(speed.timestamp)} · red ${speed.network}",
                )
                entries += ReportEntry(
                    "- ${formatNumber(speed.downloadMbps)} Mbps de bajada · " +
                        "${formatNumber(speed.uploadMbps)} Mbps de subida · " +
                        "${speed.pingMs} ms de ping",
                )
                if (speed.serverName.isNotBlank()) {
                    entries += ReportEntry("- Servidor: ${speed.serverName}")
                }
            }
        }

        return entries
    }

    /** Una línea por dispositivo, con su tipo y su MAC si se leyó. */
    fun deviceLine(device: ReportDevice): String {
        val parts = mutableListOf(device.ip)
        parts += device.name?.takeIf { it.isNotBlank() } ?: "Sin nombre"
        parts += kindLabel(device.kind)
        device.mac?.let { mac -> parts += mac }
        if (device.isNew) parts += "nuevo"
        return "- " + parts.joinToString(" · ")
    }

    /** Nombre en español del tipo probable. */
    fun kindLabel(kind: DeviceKind): String = when (kind) {
        DeviceKind.ROUTER -> "Router"
        DeviceKind.CHROMECAST -> "Chromecast"
        DeviceKind.APPLE_TV -> "Apple TV"
        DeviceKind.TV -> "Televisor"
        DeviceKind.PRINTER -> "Impresora"
        DeviceKind.NAS -> "NAS"
        DeviceKind.CAMERA -> "Cámara IP"
        DeviceKind.MOBILE -> "Móvil"
        DeviceKind.COMPUTER -> "Ordenador"
        DeviceKind.IOT -> "Dispositivo IoT"
        DeviceKind.UNKNOWN -> "Sin identificar"
    }

    private fun formatNumber(value: Double): String =
        String.format(java.util.Locale.getDefault(), "%.1f", value)

    private fun formatDate(millis: Long): String =
        java.text.DateFormat.getDateTimeInstance(
            java.text.DateFormat.MEDIUM,
            java.text.DateFormat.SHORT,
        ).format(java.util.Date(millis))
}
