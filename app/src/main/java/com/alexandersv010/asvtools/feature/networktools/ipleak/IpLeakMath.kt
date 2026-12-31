package com.alexandersv010.asvtools.feature.networktools.ipleak

/** Resultado global del test de fuga de IP y DNS. */
enum class LeakStatus {
    VPN_OK,
    NO_VPN,
    IP_MISMATCH,
    DNS_RISK,
    UNKNOWN,
}

/** Datos ya normalizados para valorar posibles fugas. */
data class IpLeakReport(
    val publicIps: List<String>,
    val distinctIps: List<String>,
    val ipConsistent: Boolean,
    val vpnActive: Boolean,
    val systemDns: List<String>,
    val localDns: List<String>,
    val dohAnswers: List<String>,
    val dohConsistent: Boolean,
    val status: LeakStatus,
) {
    val hasPublicIp: Boolean get() = publicIps.isNotEmpty()
    val hasDoh: Boolean get() = dohAnswers.isNotEmpty()
}

/** Lógica pura para valorar IP pública, DNS del sistema y respuestas DoH. */
object IpLeakMath {

    private val knownPublicDns = setOf(
        "1.1.1.1", "1.0.0.1", "8.8.8.8", "8.8.4.4", "9.9.9.9", "9.9.9.10",
        "149.112.112.112", "208.67.222.222", "208.67.220.220", "94.140.14.14",
        "94.140.15.15", "76.76.2.0", "76.76.19.19",
    )

    fun normalizeIp(raw: String?): String? {
        val clean = raw?.trim()?.trim('"', '\'', '.', ' ', '\n', '\r', '[', ']').orEmpty()
        if (clean.isEmpty() || clean.length > 45) return null
        if (!clean.all { character -> character.isDigit() || character == '.' || character == ':' || character.lowercaseChar() in 'a'..'f' }) return null
        return clean.lowercase()
    }

    fun isPrivateOrLocalIp(raw: String): Boolean {
        val ip = normalizeIp(raw) ?: return false
        if (ip.contains(':')) {
            return ip == "::1" || ip.startsWith("fc") || ip.startsWith("fd") || ip.startsWith("fe80")
        }
        val parts = ip.split('.').mapNotNull { part -> part.toIntOrNull() }
        if (parts.size != 4) return false
        val a = parts[0]
        val b = parts[1]
        return a == 10 || a == 127 ||
            (a == 172 && b in 16..31) ||
            (a == 192 && b == 168) ||
            (a == 169 && b == 254) ||
            a == 0
    }

    fun isKnownPublicDns(raw: String): Boolean = normalizeIp(raw) in knownPublicDns

    fun uniqueSortedIps(values: List<String?>): List<String> =
        values.mapNotNull(::normalizeIp).distinct()

    fun assess(
        rawPublicIps: List<String?>,
        vpnActive: Boolean,
        systemDns: List<String>,
        rawDohAnswers: List<String?>,
    ): IpLeakReport {
        val publicIps = uniqueSortedIps(rawPublicIps)
        val dns = systemDns.mapNotNull(::normalizeIp)
        val localDns = dns.filter(::isPrivateOrLocalIp)
        val dohAnswers = uniqueSortedIps(rawDohAnswers)
        val ipConsistent = publicIps.size == 1
        val dohConsistent = dohAnswers.size == 1
        val status = when {
            publicIps.isEmpty() && dns.isEmpty() && dohAnswers.isEmpty() -> LeakStatus.UNKNOWN
            publicIps.size > 1 -> LeakStatus.IP_MISMATCH
            vpnActive && localDns.isNotEmpty() -> LeakStatus.DNS_RISK
            vpnActive && publicIps.isNotEmpty() -> LeakStatus.VPN_OK
            !vpnActive && publicIps.isNotEmpty() -> LeakStatus.NO_VPN
            else -> LeakStatus.UNKNOWN
        }
        return IpLeakReport(
            publicIps = publicIps,
            distinctIps = publicIps,
            ipConsistent = ipConsistent,
            vpnActive = vpnActive,
            systemDns = dns,
            localDns = localDns,
            dohAnswers = dohAnswers,
            dohConsistent = dohConsistent,
            status = status,
        )
    }
}
