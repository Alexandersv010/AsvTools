package com.alexandersv010.asvtools.feature.networktools.portscan

/** Un puerto TCP común con el servicio que se le estima. */
data class PortDefinition(
    val port: Int,
    val service: String,
)

/**
 * Puertos comunes del escáner.
 *
 * El servicio es una estimación por el número de puerto, no una detección
 * segura: el banner, si existe, es la única prueba adicional.
 */
object PortScanPorts {

    val common: List<PortDefinition> = listOf(
        PortDefinition(port = 21, service = "FTP"),
        PortDefinition(port = 22, service = "SSH"),
        PortDefinition(port = 23, service = "Telnet"),
        PortDefinition(port = 25, service = "SMTP"),
        PortDefinition(port = 53, service = "DNS"),
        PortDefinition(port = 80, service = "HTTP"),
        PortDefinition(port = 110, service = "POP3"),
        PortDefinition(port = 143, service = "IMAP"),
        PortDefinition(port = 443, service = "HTTPS"),
        PortDefinition(port = 445, service = "SMB"),
        PortDefinition(port = 3306, service = "MySQL"),
        PortDefinition(port = 3389, service = "RDP"),
        PortDefinition(port = 8080, service = "HTTP alternativo"),
        PortDefinition(port = 8443, service = "HTTPS alternativo"),
    )

    /** Todos los puertos que se pueden elegir de una vez. */
    val commonPorts: Set<Int> = common.map { definition -> definition.port }.toSet()

    private val serviceByPort: Map<Int, String> =
        common.associate { definition -> definition.port to definition.service }

    /** Servicio estimado; si el puerto no está en la lista, se muestra TCP. */
    fun serviceFor(port: Int): String = serviceByPort[port] ?: "TCP"
}
