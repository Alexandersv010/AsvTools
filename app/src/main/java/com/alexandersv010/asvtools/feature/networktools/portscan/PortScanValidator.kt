package com.alexandersv010.asvtools.feature.networktools.portscan

import java.net.Inet6Address
import java.net.InetAddress

/**
 * Validación de hosts y clasificación de direcciones.
 *
 * El escáner acepta IPv4 y nombres de host normales; no acepta esquemas,
 * rutas, espacios ni IPv6 literal. La dirección pública se calcula sin DNS
 * para una IPv4 y, tras resolverlo, para un nombre de host.
 */
object PortScanValidator {

    private val hostnamePattern = Regex(
        "^(?=.{1,253}$)(?:[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)" +
            "(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)*$",
    )

    fun normalize(raw: String): String = raw.trim()

    fun isValidHost(raw: String): Boolean {
        val host = raw.trim()
        if (host.isEmpty() || host.length > 253) return false
        if (host.any { character -> character.isWhitespace() }) return false
        if (host.contains('/')) return false
        return ipv4Octets(host) != null || hostnamePattern.matches(host)
    }

    /** Si el texto es una IPv4 pública, para enseñar el aviso antes de escanear. */
    fun isPublicIp(raw: String): Boolean {
        val octets = ipv4Octets(raw.trim()) ?: return false
        return !isPrivateIpv4(octets)
    }

    /** Una dirección es privada si no es enrutable desde Internet. */
    fun isPrivateAddress(address: InetAddress): Boolean {
        if (address.isAnyLocalAddress ||
            address.isLoopbackAddress ||
            address.isLinkLocalAddress ||
            address.isSiteLocalAddress
        ) {
            return true
        }

        if (address is Inet6Address) {
            val first = address.address.firstOrNull()?.toInt()?.and(0xff) ?: return false
            return (first and 0xfe) == 0xfc
        }

        return false
    }

    private fun ipv4Octets(host: String): IntArray? {
        val parts = host.split('.')
        if (parts.size != 4) return null

        val octets = IntArray(4)
        for (index in parts.indices) {
            val part = parts[index]
            if (part.isEmpty() || part.length > 3) return null
            val value = part.toIntOrNull() ?: return null
            if (value !in 0..255) return null
            octets[index] = value
        }
        return octets
    }

    private fun isPrivateIpv4(octets: IntArray): Boolean {
        val first = octets[0]
        val second = octets[1]

        return first == 0 ||
            first == 10 ||
            first == 127 ||
            (first == 100 && second in 64..127) ||
            (first == 169 && second == 254) ||
            (first == 172 && second in 16..31) ||
            (first == 192 && second == 168) ||
            first >= 224
    }
}
