package com.alexandersv010.asvtools.feature.networktools.routerdiagnosis

/** Semáforo de un punto del diagnóstico. */
enum class CheckState { OK, WARNING, PROBLEM, UNKNOWN }

/** Situación de NAT entre el móvil, el router y la IP pública. */
enum class NatSituation { NONE, ROUTER, DOUBLE, CGNAT, UNKNOWN }

/** Resultado explicado de un punto del diagnóstico. */
data class DiagnosisCheck(
    val state: CheckState,
    val title: String,
    val detail: String,
)

/** Una redirección de puertos del router, tal como la da UPnP. */
data class UpnpPortMapping(
    val externalPort: Int?,
    val protocol: String,
    val internalClient: String,
    val internalPort: Int?,
    val description: String,
    val enabled: Boolean,
)

/** Resultado de probar un puerto hacia fuera. */
enum class PortTestResult { OPEN, CLOSED_OR_NO_LOOPBACK, UNKNOWN }

/** Prueba de un puerto concreto contra la IP pública. */
data class PortCheck(
    val port: Int,
    val result: PortTestResult,
    val detail: String,
)

/**
 * Lógica pura del diagnóstico del router.
 *
 * Decide el doble NAT, el semáforo y el texto en lenguaje llano, y lee las
 * respuestas UPnP. Sin Android ni red, para poder probarla en la JVM.
 */
object RouterDiagnosisMath {

    /** Rangos privados de la RFC 1918, loopback y enlace local. */
    fun isPrivateIpv4(ip: String?): Boolean {
        val octets = octetsOf(ip) ?: return false
        return when {
            octets[0] == 10 -> true
            octets[0] == 172 && octets[1] in 16..31 -> true
            octets[0] == 192 && octets[1] == 168 -> true
            octets[0] == 127 -> true
            octets[0] == 169 && octets[1] == 254 -> true
            else -> false
        }
    }

    /** CGNAT: 100.64.0.0/10, la IP compartida de las operadoras. */
    fun isCgnatIpv4(ip: String?): Boolean {
        val octets = octetsOf(ip) ?: return false
        return octets[0] == 100 && octets[1] in 64..127
    }

    /** True si las dos IP están en la misma /24 (la red típica de casa). */
    fun sameSubnet(first: String?, second: String?): Boolean {
        val a = octetsOf(first) ?: return false
        val b = octetsOf(second) ?: return false
        return a[0] == b[0] && a[1] == b[1] && a[2] == b[2]
    }

    /**
     * Doble NAT y CGNAT.
     *
     * No se puede leer la IP WAN del router, así que se usan las señales que sí
     * se ven: la IP pública privada (otro router delante) o en 100.64/10
     * (CGNAT del operador). Si la pública es pública, se dice que no hay señal
     * de doble NAT, sin prometer que no exista.
     */
    fun natCheck(
        localIp: String?,
        gatewayIp: String?,
        publicIp: String?,
    ): DiagnosisCheck {
        val local = localIp?.takeIf { isIpv4(it) }
        val gateway = gatewayIp?.takeIf { isIpv4(it) }
        val public = publicIp?.takeIf { isIpv4(it) }

        if (local == null) {
            return DiagnosisCheck(
                state = CheckState.UNKNOWN,
                title = "Sin datos de la red",
                detail = "No se pudo leer la IP del móvil. Conéctate a la WiFi y vuelve a intentarlo.",
            )
        }

        if (public == null) {
            return DiagnosisCheck(
                state = CheckState.UNKNOWN,
                title = "Sin IP pública",
                detail = "No se pudo consultar la IP pública. Comprueba la conexión y vuelve a intentarlo.",
            )
        }

        if (isCgnatIpv4(public) || isCgnatIpv4(local)) {
            return DiagnosisCheck(
                state = CheckState.WARNING,
                title = "CGNAT del operador",
                detail = "La IP pública ($public) está en el rango compartido 100.64.0.0/10. " +
                    "Varias casas usan la misma IP: abrir un puerto en el router no bastará. " +
                    "Pide al operador una IP pública o usa otro método para entrar desde fuera.",
            )
        }

        if (isPrivateIpv4(public)) {
            return DiagnosisCheck(
                state = CheckState.PROBLEM,
                title = "Doble NAT",
                detail = "La IP pública que se ve desde internet es privada ($public). " +
                    "Hay al menos otro router delante del tuyo. Para abrir puertos, " +
                    "pon el router de casa en modo puente o conecta el equipo al router " +
                    "que sí tiene la conexión.",
            )
        }

        if (gateway == null) {
            return DiagnosisCheck(
                state = CheckState.UNKNOWN,
                title = "Sin puerta de enlace",
                detail = "No se leyó la puerta de enlace. La IP pública no es privada, " +
                    "así que no hay señal de doble NAT.",
            )
        }

        if (!sameSubnet(local, gateway)) {
            return DiagnosisCheck(
                state = CheckState.WARNING,
                title = "Puerta de enlace fuera de tu red",
                detail = "Tu IP ($local) y la puerta de enlace ($gateway) no están en la misma /24. " +
                    "Puede haber otra red privada en medio. Revisa la configuración del router.",
            )
        }

        return DiagnosisCheck(
            state = CheckState.OK,
            title = "Un solo NAT",
            detail = "La IP pública ($public) no es privada y la puerta de enlace ($gateway) " +
                "está en tu misma red. No hay señal de dos redes privadas encadenadas. " +
                "El router podría ocultar su IP de fuera; esto es lo que se puede ver desde el móvil.",
        )
    }

    /** Puerto válido: entre 1 y 65535. */
    fun parsePort(text: String): Int? =
        text.trim().toIntOrNull()?.takeIf { port -> port in 1..65535 }

    /** Resultado de la prueba de puerto con su explicación. */
    fun portCheck(port: Int, publicIp: String?, open: Boolean?): PortCheck {
        if (publicIp == null) {
            return PortCheck(
                port = port,
                result = PortTestResult.UNKNOWN,
                detail = "No hay IP pública para probar el puerto $port desde fuera.",
            )
        }

        return when (open) {
            true -> PortCheck(
                port = port,
                result = PortTestResult.OPEN,
                detail = "El puerto $port respondió en $publicIp. Está abierto hacia fuera.",
            )

            false -> PortCheck(
                port = port,
                result = PortTestResult.CLOSED_OR_NO_LOOPBACK,
                detail = "El puerto $port no respondió en $publicIp. Puede estar cerrado, " +
                    "o el router no deja volver desde dentro (hairpin). Para saberlo seguro, " +
                    "pruébalo desde otra red, por ejemplo con datos móviles.",
            )

            null -> PortCheck(
                port = port,
                result = PortTestResult.UNKNOWN,
                detail = "No se pudo probar el puerto $port hacia fuera.",
            )
        }
    }

    /** Pasos para abrir un puerto en el router, en lenguaje llano. */
    fun portForwardingSteps(port: Int): List<String> = listOf(
        "Averigua la IP local del equipo que va a escuchar: por ejemplo, el Chromecast o el ordenador.",
        "Entra en la página del router desde el navegador, con la dirección de la puerta de enlace.",
        "Busca «Redirección de puertos», «Port forwarding» o «NAT».",
        "Crea una regla: puerto externo $port, puerto interno $port, el protocolo que use el servicio y la IP local del equipo.",
        "Guarda y reinicia el router si lo pide.",
        "Comprueba el puerto desde otra red. Desde la misma WiFi muchos routers no dejan probarlo.",
        "AsvTools no puede cambiar la configuración del router: solo te dice lo que ve.",
    )

    /** Semáforo general: manda el peor resultado, salvo que no haya datos. */
    fun overallState(states: List<CheckState>): CheckState {
        if (states.isEmpty()) return CheckState.UNKNOWN
        return when {
            CheckState.PROBLEM in states -> CheckState.PROBLEM
            CheckState.WARNING in states -> CheckState.WARNING
            CheckState.OK in states -> CheckState.OK
            else -> CheckState.UNKNOWN
        }
    }

    /** Texto del resumen general. */
    fun overallText(state: CheckState): String = when (state) {
        CheckState.OK -> "Todo en orden: no se vio ningún problema en lo que se pudo comprobar."
        CheckState.WARNING -> "Hay algo que revisar. Lee el aviso marcado en ámbar."
        CheckState.PROBLEM -> "Hay un problema que impide abrir puertos tal como está la red."
        CheckState.UNKNOWN -> "No se pudo comprobar todo. Conéctate a la WiFi y vuelve a intentarlo."
    }

    /** Nombre del estado para la UI. */
    fun stateLabel(state: CheckState): String = when (state) {
        CheckState.OK -> "Bien"
        CheckState.WARNING -> "Aviso"
        CheckState.PROBLEM -> "Problema"
        CheckState.UNKNOWN -> "Sin datos"
    }

    // --- Lectura de las respuestas UPnP ---

    /** Primera etiqueta del XML, sin atributos. */
    fun firstTag(xml: String, tag: String): String? {
        val match = Regex("<$tag[^>]*>(.*?)</$tag>", RegexOption.DOT_MATCHES_ALL)
            .find(xml)
            ?: return null
        return match.groupValues[1].trim().takeIf { value -> value.isNotEmpty() }
    }

    /** URL de control del servicio WANIPConnection o WANPPPConnection. */
    fun parseControlUrl(descriptionXml: String): String? {
        val serviceBlock = Regex("<service>(.*?)</service>", RegexOption.DOT_MATCHES_ALL)
            .findAll(descriptionXml)
            .map { match -> match.groupValues[1] }
            .firstOrNull { block ->
                block.contains("WANIPConnection") || block.contains("WANPPPConnection")
            }
            ?: return null

        return firstTag(serviceBlock, "controlURL")
    }

    /** Tipo de servicio del IGD, para la cabecera SOAP. */
    fun parseServiceType(descriptionXml: String): String? =
        if (descriptionXml.contains("WANIPConnection")) {
            "urn:schemas-upnp-org:service:WANIPConnection:1"
        } else if (descriptionXml.contains("WANPPPConnection")) {
            "urn:schemas-upnp-org:service:WANPPPConnection:1"
        } else {
            null
        }

    /** IP pública que declara el router. */
    fun parseExternalIp(soapXml: String): String? =
        firstTag(soapXml, "NewExternalIPAddress")?.takeIf { ip -> isIpv4(ip) }

    /** Redirecciones de la respuesta GetGenericPortMappingEntry. */
    fun parsePortMapping(soapXml: String): UpnpPortMapping? {
        val externalPort = firstTag(soapXml, "NewExternalPort")
            ?.toIntOrNull()
            ?: return null
        return UpnpPortMapping(
            externalPort = externalPort,
            protocol = firstTag(soapXml, "NewProtocol").orEmpty(),
            internalClient = firstTag(soapXml, "NewInternalClient").orEmpty(),
            internalPort = firstTag(soapXml, "NewInternalPort")?.toIntOrNull(),
            description = firstTag(soapXml, "NewPortMappingDescription").orEmpty(),
            enabled = firstTag(soapXml, "NewEnabled")?.equals("1", ignoreCase = true) != false,
        )
    }

    /** Resuelve la URL de control relativa a la del XML de descripción. */
    fun resolveUrl(baseUrl: String, controlUrl: String): String? = runCatching {
        java.net.URL(java.net.URL(baseUrl), controlUrl).toString()
    }.getOrNull()

    private fun isIpv4(ip: String): Boolean = octetsOf(ip) != null

    private fun octetsOf(ip: String?): List<Int>? {
        val clean = ip?.trim().orEmpty()
        val parts = clean.split('.')
        if (parts.size != 4) return null
        return parts.map { part ->
            part.toIntOrNull()?.takeIf { value -> value in 0..255 } ?: return null
        }
    }
}
