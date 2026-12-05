package com.alexandersv010.asvtools.feature.networktools.dnstest

import java.net.InetAddress
import java.util.Locale

/** Utilidades de direcciones IP para DNS. */
internal object DnsAddresses {

    /** Normaliza una IP para comparar, sin el sufijo de interfaz de IPv6. */
    fun normalize(host: String): String =
        host.trim().substringBefore('%').lowercase(Locale.US)

    /**
     * IP privada, loopback, link-local, ULA IPv6 o CGNAT.
     *
     * No resuelve nombres: los DNS configurados son direcciones literales.
     */
    fun isPrivate(host: String): Boolean {
        val address = try {
            InetAddress.getByName(host)
        } catch (_: Exception) {
            return false
        }

        if (address.isSiteLocalAddress ||
            address.isLoopbackAddress ||
            address.isLinkLocalAddress
        ) {
            return true
        }

        val bytes = address.address
        if (bytes.size == 4) {
            val first = bytes[0].toInt() and 0xff
            val second = bytes[1].toInt() and 0xff
            // CGNAT 100.64.0.0/10, también fuera de la red pública.
            if (first == 100 && second in 64..127) return true
        }

        // ULA IPv6 fc00::/7.
        if (bytes.size == 16) {
            val first = bytes[0].toInt() and 0xfe
            if (first == 0xfc) return true
        }

        return false
    }
}
