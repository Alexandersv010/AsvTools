package com.alexandersv010.asvtools.feature.networktools.selfports

/** Rango de puertos elegido. */
data class SelfPortRange(val start: Int, val end: Int)

/** Dirección que se escanea, con su etiqueta de interfaz. */
data class SelfPortTarget(val address: String, val interfaceLabel: String)

/** Puerto abierto en el propio móvil. */
data class OpenSelfPort(
    val address: String,
    val interfaceLabel: String,
    val port: Int,
    val service: String,
)

/**
 * Lógica pura del escáner de puertos del propio móvil: rangos, destinos,
 * nombres de servicio y orden de resultados.
 */
object SelfPortsMath {

    const val MAX_PORTS = 2_048
    const val LOOPBACK = "127.0.0.1"

    /** Puertos que suelen abrir las apps Android y servicios del sistema. */
    val commonPorts: List<Int> = listOf(
        53, 80, 443, 3000, 5037, 5353, 5555, 8000, 8080, 8443, 8888, 9090,
    )

    private val services: Map<Int, String> = mapOf(
        21 to "FTP",
        22 to "SSH",
        53 to "DNS",
        80 to "HTTP",
        110 to "POP3",
        143 to "IMAP",
        443 to "HTTPS",
        445 to "SMB",
        3000 to "Servidor de desarrollo",
        3306 to "MySQL",
        5037 to "ADB",
        5353 to "mDNS",
        5555 to "ADB inalámbrico",
        5900 to "VNC",
        8000 to "HTTP alternativo",
        8080 to "HTTP alternativo",
        8443 to "HTTPS alternativo",
        8888 to "HTTP alternativo",
        9090 to "Panel web",
    )

    fun isValidPort(port: Int?): Boolean = port != null && port in 1..65535

    /**
     * Lee un rango como «1-1024», «8080» o «1–1024».
     *
     * Devuelve null si no es válido o si supera [MAX_PORTS]. El orden se
     * corrige si viene al revés.
     */
    fun parseRange(text: String): SelfPortRange? {
        val clean = text.trim().replace('–', '-').replace('—', '-')
        if (clean.isEmpty()) return null

        val parts = clean.split('-').map { part -> part.trim() }
        val start: Int
        val end: Int
        when (parts.size) {
            1 -> {
                val single = parts[0].toIntOrNull() ?: return null
                if (!isValidPort(single)) return null
                start = single
                end = single
            }

            2 -> {
                start = parts[0].toIntOrNull() ?: return null
                end = parts[1].toIntOrNull() ?: return null
                if (!isValidPort(start) || !isValidPort(end)) return null
            }

            else -> return null
        }

        val low = minOf(start, end)
        val high = maxOf(start, end)
        if (high - low + 1 > MAX_PORTS) return null
        return SelfPortRange(start = low, end = high)
    }

    /** Puertos del rango, sin pasar del tope. */
    fun portsFor(range: SelfPortRange): List<Int> {
        val low = range.start.coerceIn(1, 65535)
        val high = range.end.coerceIn(1, 65535)
        if (high < low) return emptyList()
        return (low..high).take(MAX_PORTS)
    }

    /** Servicio probable del puerto o «TCP». */
    fun serviceLabel(port: Int): String = services[port] ?: "TCP"

    /**
     * Direcciones a escanear: la loopback y las IPv4 locales, sin repetir.
     *
     * [locals] son pares de IP e interfaz; la etiqueta vacía cae en «Interfaz
     * local».
     */
    fun targets(locals: List<Pair<String, String?>>): List<SelfPortTarget> {
        val targets = mutableListOf(SelfPortTarget(LOOPBACK, "Loopback"))
        locals.forEach { (ip, label) ->
            val clean = ip.trim()
            if (clean.isEmpty()) return@forEach
            if (targets.any { target -> target.address == clean }) return@forEach
            targets.add(SelfPortTarget(clean, label?.takeIf { it.isNotBlank() } ?: "Interfaz local"))
        }
        return targets
    }

    /** Progreso de 0 a 1. */
    fun progress(completed: Int, total: Int): Float {
        if (total <= 0) return 0f
        return (completed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
    }

    /** Ordena por dirección y luego por puerto. */
    fun sortOpen(ports: List<OpenSelfPort>): List<OpenSelfPort> =
        ports.sortedWith(
            compareBy<OpenSelfPort> { item -> item.address }
                .thenBy { item -> item.port },
        )
}
