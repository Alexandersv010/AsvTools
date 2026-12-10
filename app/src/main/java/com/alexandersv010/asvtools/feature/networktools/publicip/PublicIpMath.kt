package com.alexandersv010.asvtools.feature.networktools.publicip

/**
 * Lógica pura de la IP pública.
 *
 * Parsea las respuestas de los servicios, separa ASN y nombre, decide la
 * situación de NAT y detecta direcciones privadas y de CGNAT. Sin Android, para
 * poder probarlo en la JVM.
 */
object PublicIpMath {

    private val IPV4 = Regex("""^(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})$""")
    private val IPV6 = Regex("""^[0-9a-fA-F:]{2,45}$""")
    private val ASN = Regex("""(?i)^as\s*(\d{1,10})\s*(.*)$""")
    private val FIELD = Regex(""""([a-zA-Z0-9_]+)"\s*:\s*(?:"([^"]*)"|(true|false|null))""")

    /** IP de una respuesta de ipify: {"ip":"1.2.3.4"}. */
    fun ipFromJson(json: String?): String? {
        if (json.isNullOrBlank()) return null
        val value = fieldValue(json, "ip") ?: return null
        return value.trim().takeIf { ip -> isIpv4(ip) || isIpv6(ip) }
    }

    /**
     * Datos de la respuesta de ipapi.co.
     *
     * Si el servicio marca el estado como false, devuelve null. Acepta los
     * campos que falten: solo exige una IP.
     */
    fun parseGeo(json: String?): IpGeo? {
        if (json.isNullOrBlank()) return null
        if (fieldValue(json, "error")?.toBoolean() == true) return null

        val ip = fieldValue(json, "ip")?.trim()
        if (ip.isNullOrEmpty()) return null

        val org = fieldValue(json, "org")?.trim()?.takeIf { value -> value.isNotEmpty() }
        val asnField = fieldValue(json, "asn")?.trim()?.takeIf { value -> value.isNotEmpty() }
        val asnFromField = parseAsn(asnField)
        val asnFromOrg = parseAsn(org)

        return IpGeo(
            ip = ip,
            country = fieldValue(json, "country_name")?.trim()?.takeIf { it.isNotEmpty() }
                ?: fieldValue(json, "country")?.trim()?.takeIf { it.isNotEmpty() },
            city = fieldValue(json, "city")?.trim()?.takeIf { it.isNotEmpty() },
            organization = org,
            asn = AsnInfo(
                number = asnFromField.number ?: asnFromOrg.number,
                name = asnFromField.name ?: asnFromOrg.name,
            ),
            isProxy = fieldValue(json, "proxy")?.toBoolean() == true,
            isHosting = fieldValue(json, "hosting")?.toBoolean() == true,
        )
    }

    /** «AS15169 Google LLC» → número 15169 y nombre «Google LLC». */
    fun parseAsn(text: String?): AsnInfo {
        val clean = text?.trim().orEmpty()
        if (clean.isEmpty()) return AsnInfo(number = null, name = null)

        val match = ASN.matchEntire(clean)
            ?: return AsnInfo(number = null, name = clean.takeIf { value -> value.isNotEmpty() })

        val number = match.groupValues[1].toIntOrNull()
        val name = match.groupValues[2].trim().takeIf { value -> value.isNotEmpty() }
        return AsnInfo(number = number, name = name)
    }

    fun isIpv4(text: String?): Boolean = octetsOf(text) != null

    fun isIpv6(text: String?): Boolean {
        val clean = text?.trim().orEmpty()
        if (clean.isEmpty() || !IPV6.matches(clean)) return false
        return clean.count { char -> char == ':' } >= 2
    }

    /** Rangos privados de la RFC 1918, loopback y enlace local. */
    fun isPrivateIpv4(text: String?): Boolean {
        val octets = octetsOf(text) ?: return false
        return when {
            octets[0] == 10 -> true
            octets[0] == 172 && octets[1] in 16..31 -> true
            octets[0] == 192 && octets[1] == 168 -> true
            octets[0] == 127 -> true
            octets[0] == 169 && octets[1] == 254 -> true
            else -> false
        }
    }

    /** CGNAT: 100.64.0.0/10, el rango compartido de las operadoras. */
    fun isCgnatIpv4(text: String?): Boolean {
        val octets = octetsOf(text) ?: return false
        return octets[0] == 100 && octets[1] in 64..127
    }

    /**
     * Compara la IP local con la pública IPv4.
     *
     * CGNAT si la pública o la local están en 100.64/10; NAT del router si la
     * local es privada; sin NAT si son la misma dirección. Sin datos, UNKNOWN.
     */
    fun natSituation(localIp: String?, publicIpv4: String?): NatSituation {
        val local = localIp?.trim()?.takeIf { ip -> isIpv4(ip) } ?: return NatSituation.UNKNOWN
        val public = publicIpv4?.trim()?.takeIf { ip -> isIpv4(ip) } ?: return NatSituation.UNKNOWN

        return when {
            local == public -> NatSituation.NONE
            isCgnatIpv4(public) || isCgnatIpv4(local) -> NatSituation.CGNAT
            isPrivateIpv4(local) -> NatSituation.ROUTER
            else -> NatSituation.UNKNOWN
        }
    }

    /**
     * VPN activa si el sistema lo dice o si el servicio externo lo marca.
     *
     * La marca del servicio nunca desactiva la del sistema: una VPN puede
     * ocultarse al servicio y seguir activa en el móvil.
     */
    fun vpnActive(systemVpn: Boolean, serviceProxy: Boolean): Boolean =
        systemVpn || serviceProxy

    private fun octetsOf(text: String?): List<Int>? {
        val match = IPV4.matchEntire(text?.trim().orEmpty()) ?: return null
        val octets = match.groupValues.drop(1).map { part ->
            part.toIntOrNull()?.takeIf { value -> value in 0..255 } ?: return null
        }
        return octets
    }

    private fun fieldValue(json: String, key: String): String? {
        FIELD.findAll(json).forEach { match ->
            if (match.groupValues[1] == key) {
                val text = match.groupValues[2]
                if (text.isNotEmpty()) return text
                return when (match.groupValues[3]) {
                    "true" -> "true"
                    "false" -> "false"
                    else -> null
                }
            }
        }
        return null
    }
}
