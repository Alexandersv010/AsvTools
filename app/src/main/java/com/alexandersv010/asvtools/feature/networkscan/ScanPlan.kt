package com.alexandersv010.asvtools.feature.networkscan

/**
 * Plan de un escaneo: qué IPs se van a probar.
 *
 * [isLimitedToLocal24] indica que la red es más grande que /24 y solo se va a
 * escanear el bloque /24 del dispositivo. [isHostCapReached] indica que el
 * subnet tiene más hosts que [MAX_HOSTS] y se corta en ese máximo.
 */
data class ScanPlan(
    val hosts: List<String>,
    val gatewayIp: String?,
    val subnetLabel: String,
    val isLimitedToLocal24: Boolean,
    val isHostCapReached: Boolean,
) {

    val totalHosts: Int get() = hosts.size

    companion object {

        /** Límite de hosts por escaneo para no tardar una eternidad. */
        const val MAX_HOSTS = 512

        fun fromSnapshot(snapshot: NetworkSnapshot): ScanPlan? {
            val local = Ipv4.parse(snapshot.localIp) ?: return null

            val prefixLength = snapshot.prefixLength.coerceIn(1, 32)
            // Red más grande que /24: se escanea solo el /24 del dispositivo.
            val isLimitedToLocal24 = prefixLength < 24
            val effectivePrefix = if (isLimitedToLocal24) 24 else prefixLength

            val mask = Ipv4.maskOf(effectivePrefix)
            val network = local and mask
            val broadcast = network or (mask.inv() and Ipv4.MAX)

            val firstHost = network + 1
            val lastHost = broadcast - 1
            if (lastHost < firstHost) return null

            val available = lastHost - firstHost + 1
            val hostCount = minOf(available, MAX_HOSTS.toLong()).toInt()
            val hosts = (0 until hostCount).map { offset -> Ipv4.format(firstHost + offset) }

            return ScanPlan(
                hosts = hosts,
                gatewayIp = snapshot.gatewayIp,
                subnetLabel = "${Ipv4.format(network)}/$effectivePrefix",
                isLimitedToLocal24 = isLimitedToLocal24,
                isHostCapReached = available > MAX_HOSTS,
            )
        }
    }
}

/** Utilidades mínimas para trabajar con IPv4 como número de 32 bits. */
internal object Ipv4 {

    const val MAX = 0xFFFFFFFFL

    fun parse(text: String): Long? {
        val parts = text.split('.')
        if (parts.size != 4) return null

        var value = 0L
        for (part in parts) {
            val octet = part.toIntOrNull() ?: return null
            if (octet !in 0..255) return null
            value = (value shl 8) or octet.toLong()
        }
        return value
    }

    fun maskOf(prefixLength: Int): Long = when {
        prefixLength <= 0 -> 0L
        prefixLength >= 32 -> MAX
        else -> (MAX shl (32 - prefixLength)) and MAX
    }

    fun format(value: Long): String = buildString {
        append((value shr 24) and 0xFF).append('.')
        append((value shr 16) and 0xFF).append('.')
        append((value shr 8) and 0xFF).append('.')
        append(value and 0xFF)
    }
}
