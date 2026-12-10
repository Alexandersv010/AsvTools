package com.alexandersv010.asvtools.feature.networktools.wol

/**
 * Lógica pura de Wake-on-LAN.
 *
 * Normaliza y valida la MAC, construye el paquete mágico, valida el puerto y
 * calcula la difusión de la red a partir de la IP y el prefijo. Sin Android.
 */
object WolMath {

    const val DEFAULT_PORT = 9
    const val ALTERNATE_PORT = 7
    const val MAGIC_REPEATS = 16
    const val MAGIC_LENGTH = 6 + MAGIC_REPEATS * 6

    /** MAC en mayúsculas con dos puntos; null si no es válida. */
    fun normalizeMac(text: String?): String? {
        val clean = text?.trim()
            ?.replace("-", "")
            ?.replace(":", "")
            ?.replace(".", "")
            ?.replace(" ", "")
            ?.uppercase()
            ?: return null

        if (clean.length != 12 || clean.any { char -> char.digitToIntOrNull(16) == null }) {
            return null
        }

        return clean.chunked(2).joinToString(":")
    }

    /** 6 bytes 0xFF y 16 repeticiones de la MAC; null si la MAC no vale. */
    fun magicPacket(mac: String?): ByteArray? {
        val normalized = normalizeMac(mac) ?: return null
        val raw = normalized.replace(":", "").chunked(2)
            .map { pair -> pair.toInt(16).toByte() }
            .toByteArray()

        val packet = ByteArray(MAGIC_LENGTH)
        for (index in 0 until 6) packet[index] = 0xFF.toByte()
        for (repeat in 0 until MAGIC_REPEATS) {
            raw.copyInto(
                destination = packet,
                destinationOffset = 6 + repeat * 6,
                startIndex = 0,
                endIndex = 6,
            )
        }
        return packet
    }

    /** Puerto UDP válido (1–65535). */
    fun isValidPort(port: Int?): Boolean = port != null && port in 1..65535

    /** Puerto listo para usar: el pedido si vale y, si no, el 9. */
    fun safePort(port: Int?): Int = if (isValidPort(port)) port!! else DEFAULT_PORT

    /**
     * Difusión de la red a partir de la IP y el prefijo.
     *
     * Solo IPv4: se usa la máscara del prefijo y se pone a 1 la parte de host.
     */
    fun broadcastFor(ip: String?, prefixLength: Int?): String? {
        val octets = parseIpv4(ip) ?: return null
        val prefix = prefixLength ?: return null
        if (prefix !in 0..32) return null

        val address = ((octets[0].toLong() shl 24) or
            (octets[1].toLong() shl 16) or
            (octets[2].toLong() shl 8) or
            octets[3].toLong())

        val mask = when {
            prefix == 0 -> 0L
            prefix == 32 -> 0xFFFFFFFFL
            else -> (0xFFFFFFFFL shl (32 - prefix)) and 0xFFFFFFFFL
        }
        val broadcast = (address and mask) or (mask.inv() and 0xFFFFFFFFL)

        return listOf(
            (broadcast shr 24) and 0xFF,
            (broadcast shr 16) and 0xFF,
            (broadcast shr 8) and 0xFF,
            broadcast and 0xFF,
        ).joinToString(".")
    }

    /** Difusión de la red actual o la de todos los equipos si no hay datos. */
    fun broadcastOrDefault(ip: String?, prefixLength: Int?): String =
        broadcastFor(ip, prefixLength) ?: "255.255.255.255"

    private fun parseIpv4(text: String?): List<Int>? {
        val parts = text?.trim()?.split('.') ?: return null
        if (parts.size != 4) return null
        return parts.map { part ->
            val value = part.toIntOrNull() ?: return null
            if (value !in 0..255) return null
            value
        }
    }
}
