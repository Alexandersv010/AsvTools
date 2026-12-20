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

/**
 * Lee puertos escritos a mano: sueltos o rangos, separados por comas o espacios.
 *
 * Ejemplos: «8000», «8000, 8081», «8000-8010». Devuelve null si algún valor
 * no es un puerto válido, si un rango va al revés o si se supera el tope.
 */
object PortScanCustomPorts {
    const val MIN_PORT = 1
    const val MAX_PORT = 65_535
    const val MAX_PORTS = 2_048

    fun parse(raw: String): List<Int>? {
        val text = raw.trim()
        if (text.isEmpty()) return emptyList()
        val tokens = text.split(Regex("[\\s,;]+")).filter { token -> token.isNotEmpty() }
        if (tokens.isEmpty()) return emptyList()
        val ports = sortedSetOf<Int>()
        tokens.forEach { token ->
            val parts = token.split("-")
            when (parts.size) {
                1 -> {
                    val port = parsePort(parts[0]) ?: return null
                    ports.add(port)
                }
                2 -> {
                    val start = parsePort(parts[0]) ?: return null
                    val end = parsePort(parts[1]) ?: return null
                    if (start > end) return null
                    if (end - start + 1 > MAX_PORTS - ports.size) return null
                    for (port in start..end) {
                        ports.add(port)
                    }
                }
                else -> return null
            }
            if (ports.size > MAX_PORTS) return null
        }
        return ports.toList()
    }

    private fun parsePort(text: String): Int? {
        if (text.isEmpty() || text.any { char -> !char.isDigit() }) return null
        val port = text.toIntOrNull() ?: return null
        return port.takeIf { it in MIN_PORT..MAX_PORT }
    }
}
