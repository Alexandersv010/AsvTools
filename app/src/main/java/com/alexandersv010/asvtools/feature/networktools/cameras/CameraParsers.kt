package com.alexandersv010.asvtools.feature.networktools.cameras

import com.alexandersv010.asvtools.feature.networktools.discovery.DnsPacketParser
import com.alexandersv010.asvtools.feature.networktools.discovery.DnsRecord
import com.alexandersv010.asvtools.feature.networktools.discovery.DnsRecordData
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.Locale

/** Respuesta WS-Discovery (ONVIF) ya interpretada. */
data class WsDiscoveryDevice(
    val uuid: String?,
    val xaddrs: List<String>,
    val types: List<String>,
    val scopes: Map<String, String>,
    val name: String?,
    val manufacturer: String?,
    val hardware: String?,
    val location: String?,
)

/** Datos del dispositivo que da la descripción ONVIF. */
data class OnvifDeviceInfo(
    val manufacturer: String?,
    val model: String?,
    val firmware: String?,
    val hardwareId: String?,
    val serialNumber: String?,
)

/** Primera respuesta de un OPTIONS de RTSP. */
data class RtspProbeResponse(
    val statusCode: Int,
    val server: String?,
    val publicMethods: String?,
    val realm: String?,
)

/** Servicio mDNS de cámara (_rtsp._tcp o _onvif._tcp). */
data class MdnsCameraService(
    val serviceType: String,
    val instanceName: String?,
    val host: String?,
    val port: Int?,
    val ipv4: String?,
    val txt: Map<String, String>,
)

/** Lectura de respuestas de cámara sin depender de Android ni de la red. */
object CameraParsers {

    private val CAMERA_SERVICE_TYPES = setOf("_rtsp._tcp.local", "_onvif._tcp.local")
    private val IPV4_PATTERN = Regex(
        "^((25[0-5]|2[0-4][0-9]|1?[0-9]{1,2})\\.){3}(25[0-5]|2[0-4][0-9]|1?[0-9]{1,2})$",
    )

    fun isIpv4(value: String): Boolean = IPV4_PATTERN.matches(value.trim())

    /** Cabeceras HTTP/1.x con estado 200; null si no es una respuesta válida. */
    fun parseOkHeaders(text: String): Map<String, String>? {
        val lines = text.split("\r\n", "\n")
        val statusLine = lines.firstOrNull().orEmpty().trim()
        if (!statusLine.startsWith("HTTP/1.1 200") && !statusLine.startsWith("HTTP/1.0 200")) {
            return null
        }
        val headers = linkedMapOf<String, String>()
        lines.drop(1).forEach { line ->
            if (line.isBlank()) return headers
            val separator = line.indexOf(':')
            if (separator > 0) {
                val key = line.substring(0, separator).trim().lowercase(Locale.ROOT)
                val value = line.substring(separator + 1).trim()
                if (key.isNotEmpty()) headers[key] = value
            }
        }
        return headers
    }

    /**
     * Lee la respuesta SOAP de WS-Discovery. Toma XAddrs, Types y los Scopes
     * ONVIF (`onvif://www.onvif.org/name/...`, `manufacturer/...`, etc.).
     */
    fun parseWsDiscoveryResponse(xml: String): WsDiscoveryDevice? {
        val address = xmlValue(xml, "Address")
        val xaddrsText = xmlValue(xml, "XAddrs")
        val xaddrs = xaddrsText.orEmpty().split(Regex("\\s+"))
            .map { value -> value.trim() }
            .filter { value -> value.startsWith("http://", ignoreCase = true) }
        val types = xmlValue(xml, "Types").orEmpty().split(Regex("\\s+"))
            .filter { value -> value.isNotBlank() }
        val scopes = parseScopes(xmlValue(xml, "Scopes"))

        if (xaddrs.isEmpty() && address == null && types.isEmpty()) return null
        return WsDiscoveryDevice(
            uuid = address?.takeIf { it.startsWith("urn:uuid:", ignoreCase = true) }
                ?: address,
            xaddrs = xaddrs.distinct(),
            types = types,
            scopes = scopes,
            name = scopes["name"],
            manufacturer = scopes["manufacturer"],
            hardware = scopes["hardware"],
            location = scopes["location"],
        )
    }

    private fun parseScopes(raw: String?): Map<String, String> {
        val scopes = linkedMapOf<String, String>()
        raw.orEmpty().split(Regex("\\s+")).forEach { token ->
            if (!token.startsWith("onvif://", ignoreCase = true)) return@forEach
            val path = token.substringAfter("://").substringAfter('/', "")
            if (path.isBlank()) return@forEach
            val key = path.substringBefore('/').lowercase(Locale.ROOT)
            val value = path.substringAfter('/', "").replace('+', ' ')
            val decoded = runCatching {
                URLDecoder.decode(value, StandardCharsets.UTF_8.name())
            }.getOrDefault(value).trim()
            if (key.isNotEmpty() && decoded.isNotEmpty()) scopes.putIfAbsent(key, decoded)
        }
        return scopes
    }

    /** Lee Manufacturer, Model y versiones de la respuesta GetDeviceInformation. */
    fun parseOnvifDeviceInfo(xml: String): OnvifDeviceInfo? {
        val manufacturer = xmlValue(xml, "Manufacturer")?.take(120)
        val model = xmlValue(xml, "Model")?.take(120)
        val firmware = xmlValue(xml, "FirmwareVersion")?.take(120)
        val hardwareId = xmlValue(xml, "HardwareId")?.take(120)
        val serialNumber = xmlValue(xml, "SerialNumber")?.take(120)
        if (manufacturer == null && model == null && firmware == null &&
            hardwareId == null && serialNumber == null
        ) {
            return null
        }
        return OnvifDeviceInfo(
            manufacturer = manufacturer,
            model = model,
            firmware = firmware,
            hardwareId = hardwareId,
            serialNumber = serialNumber,
        )
    }

    /** Lee la primera línea y cabeceras de una respuesta RTSP (OPTIONS). */
    fun parseRtspResponse(text: String): RtspProbeResponse? {
        val lines = text.split("\r\n", "\n")
        val statusLine = lines.firstOrNull()?.trim().orEmpty()
        if (!statusLine.startsWith("RTSP/")) return null
        val statusCode = statusLine.split(Regex("\\s+")).getOrNull(1)?.toIntOrNull() ?: return null
        val headers = linkedMapOf<String, String>()
        lines.drop(1).forEach { line ->
            if (line.isBlank()) return@forEach
            val separator = line.indexOf(':')
            if (separator > 0) {
                val key = line.substring(0, separator).trim().lowercase(Locale.ROOT)
                val value = line.substring(separator + 1).trim()
                if (key.isNotEmpty()) headers[key] = value
            }
        }
        val realm = headers["www-authenticate"]
            ?.let { header ->
                Regex("realm=\"([^\"]*)\"", RegexOption.IGNORE_CASE).find(header)?.groupValues?.get(1)
                    ?: Regex("realm=([^,\\s]+)", RegexOption.IGNORE_CASE).find(header)?.groupValues?.getOrNull(1)
            }
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
        return RtspProbeResponse(
            statusCode = statusCode,
            server = headers["server"]?.takeIf { it.isNotBlank() },
            publicMethods = headers["public"]?.takeIf { it.isNotBlank() },
            realm = realm,
        )
    }

    /** Nombres de fabricante deducibles de la cabecera Server de RTSP. */
    fun vendorFromServer(server: String?): String? {
        val text = server?.lowercase(Locale.ROOT) ?: return null
        return when {
            "hikvision" in text -> "Hikvision"
            "dahua" in text -> "Dahua"
            "axis" in text -> "Axis"
            "reolink" in text -> "Reolink"
            "tapo" in text || "tp-link" in text || "tp link" in text -> "TP-Link"
            "xiaomi" in text -> "Xiaomi"
            "ezviz" in text -> "EZVIZ"
            "amcrest" in text -> "Amcrest"
            "foscam" in text -> "Foscam"
            "vivotek" in text -> "Vivotek"
            "panasonic" in text -> "Panasonic"
            "sony" in text -> "Sony"
            "bosch" in text -> "Bosch"
            "samsung" in text -> "Samsung"
            "uniview" in text || "unv" in text -> "Uniview"
            else -> null
        }
    }

    /**
     * URLs RTSP probables para una IP y un puerto. La raíz siempre se incluye;
     * las rutas de fabricante solo se añaden si el nombre lo menciona.
     */
    fun rtspUrlCandidates(
        ip: String,
        port: Int,
        manufacturer: String? = null,
        model: String? = null,
    ): List<String> {
        val base = "rtsp://$ip:$port"
        val vendor = "${manufacturer.orEmpty()} ${model.orEmpty()}".lowercase(Locale.ROOT)
        val urls = mutableListOf<String>()
        when {
            "hikvision" in vendor || "ezviz" in vendor -> {
                urls += "$base/Streaming/Channels/101"
                urls += "$base/Streaming/Channels/102"
            }
            "dahua" in vendor || "amcrest" in vendor -> {
                urls += "$base/cam/realmonitor?channel=1&subtype=0"
                urls += "$base/cam/realmonitor?channel=1&subtype=1"
            }
            "axis" in vendor -> urls += "$base/axis-media/media.amp"
            "reolink" in vendor -> {
                urls += "$base/h264Preview_01_main"
                urls += "$base/h264Preview_01_sub"
            }
            "tapo" in vendor || "tp-link" in vendor || "tp link" in vendor -> {
                urls += "$base/stream1"
                urls += "$base/stream2"
            }
        }
        if ("$base/" !in urls) urls += "$base/"
        return urls
    }

    /**
     * Junta PTR → SRV → TXT → A de los tipos `_rtsp._tcp.local` y
     * `_onvif._tcp.local`, igual que hace el descubrimiento general de mDNS.
     */
    fun extractMdnsServices(records: List<DnsRecord>): List<MdnsCameraService> {
        val instances = linkedMapOf<String, Pair<String, String>>() // clave -> (nombre, tipo)

        records.forEach { record ->
            if (record.type != DnsPacketParser.TYPE_PTR) return@forEach
            val type = record.name.trimEnd('.').lowercase(Locale.ROOT)
            if ("$type." !in CAMERA_SERVICE_TYPES.map { value -> value + "." } &&
                type !in CAMERA_SERVICE_TYPES
            ) {
                return@forEach
            }
            val target = (record.data as? DnsRecordData.Ptr)?.target ?: return@forEach
            if (target.startsWith("_")) return@forEach
            val key = target.trimEnd('.').lowercase(Locale.ROOT)
            instances.putIfAbsent(key, target.trimEnd('.') to type)
        }

        records.forEach { record ->
            if (record.type != DnsPacketParser.TYPE_SRV &&
                record.type != DnsPacketParser.TYPE_TXT
            ) {
                return@forEach
            }
            val name = record.name.trimEnd('.')
            if (name.startsWith("_")) return@forEach
            val lower = name.lowercase(Locale.ROOT)
            if (lower in instances) return@forEach
            val type = CAMERA_SERVICE_TYPES.firstOrNull { serviceType ->
                lower.endsWith(".$serviceType")
            } ?: return@forEach
            instances[lower] = name to type
        }

        val srvByInstance = records
            .filter { record -> record.type == DnsPacketParser.TYPE_SRV }
            .associateBy { record -> record.name.trimEnd('.').lowercase(Locale.ROOT) }
        val txtByInstance = records
            .filter { record -> record.type == DnsPacketParser.TYPE_TXT }
            .associateBy { record -> record.name.trimEnd('.').lowercase(Locale.ROOT) }
        val ipv4ByHost = records
            .asSequence()
            .filter { record -> record.type == DnsPacketParser.TYPE_A }
            .mapNotNull { record ->
                val address = (record.data as? DnsRecordData.A)?.address ?: return@mapNotNull null
                record.name.trimEnd('.').lowercase(Locale.ROOT) to address
            }
            .toMap()

        return instances.mapNotNull { (key, entry) ->
            val srv = srvByInstance[key]?.data as? DnsRecordData.Srv
            val txt = txtByInstance[key]?.data as? DnsRecordData.Txt
            val host = srv?.target?.trimEnd('.')?.takeIf { it.isNotBlank() }
            val ipv4 = host?.lowercase(Locale.ROOT)?.let { ipv4ByHost[it] }
            val instanceName = entry.first.substringBefore(".$").let { raw ->
                if (raw == entry.first) entry.first.substringBefore("._") else raw
            }.trim().takeIf { it.isNotBlank() }
            MdnsCameraService(
                serviceType = entry.second,
                instanceName = instanceName,
                host = host,
                port = srv?.port,
                ipv4 = ipv4,
                txt = txt?.values.orEmpty(),
            )
        }.distinctBy { service ->
            listOf(service.serviceType, service.instanceName, service.host, service.port).joinToString("|")
        }
    }

    private fun xmlValue(xml: String, tag: String): String? {
        val pattern = Regex(
            "(?is)<(?:[\\w.-]+:)?$tag(?:\\s[^>]*)?>(.*?)</(?:[\\w.-]+:)?$tag\\s*>",
        )
        val raw = pattern.find(xml)?.groupValues?.get(1) ?: return null
        val withoutCdata = Regex("(?s)<!\\[CDATA\\[(.*?)]]>")
            .find(raw)?.groupValues?.get(1) ?: raw
        return unescapeXml(withoutCdata)
            .replace(Regex("\\s+"), " ")
            .trim()
            .takeIf { it.isNotBlank() }
    }

    private fun unescapeXml(value: String): String = value
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")
        .replace("&#39;", "'")
        .replace("&amp;", "&")
}
