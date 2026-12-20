package com.alexandersv010.asvtools.feature.networktools.dlna

import java.net.URI
import java.util.Locale

/** Respuesta SSDP de un dispositivo UPnP. */
data class DlnaSsdpResponse(
    val st: String?,
    val usn: String?,
    val location: String?,
    val server: String?,
    val fromIp: String? = null,
)

/** Descripción UPnP ya interpretada. */
data class DlnaDescription(
    val friendlyName: String?,
    val manufacturer: String?,
    val modelName: String?,
    val deviceType: String?,
    val udn: String?,
    val services: List<DlnaService>,
)

/**
 * Lectura y construcción de mensajes DLNA/UPnP sin red ni Android, para poder
 * probarlos con JVM: SSDP, XML de descripción, SOAP de AVTransport y URLs.
 */
object DlnaParser {

    const val AV_TRANSPORT_SERVICE = "urn:schemas-upnp-org:service:AVTransport:1"
    const val AV_TRANSPORT_FALLBACK = "urn:schemas-upnp-org:service:AVTransport:2"

    fun parseSsdpResponse(text: String, fromIp: String? = null): DlnaSsdpResponse? {
        val lines = text.split("\r\n", "\n")
        val statusLine = lines.firstOrNull()?.trim().orEmpty()
        if (!statusLine.startsWith("HTTP/1.1 200") && !statusLine.startsWith("HTTP/1.0 200")) {
            return null
        }
        val headers = linkedMapOf<String, String>()
        lines.drop(1).forEach { line ->
            if (line.isBlank()) return@forEach
            val separator = line.indexOf(':')
            if (separator > 0) {
                val key = line.substring(0, separator).trim().lowercase(Locale.ROOT)
                val value = line.substring(separator + 1).trim()
                if (key.isNotEmpty()) headers.putIfAbsent(key, value)
            }
        }
        val location = headers["location"]?.takeIf { it.startsWith("http://", ignoreCase = true) }
            ?: return null
        return DlnaSsdpResponse(
            st = headers["st"] ?: headers["nt"] ?: headers["nts"],
            usn = headers["usn"],
            location = location,
            server = headers["server"],
            fromIp = fromIp,
        )
    }

    /** Lee el primer nivel de la descripción y todos los servicios con su controlURL resuelto. */
    fun parseDeviceDescription(xml: String, baseUrl: String): DlnaDescription? {
        val friendlyName = xmlValue(xml, "friendlyName")?.take(160)
        val manufacturer = xmlValue(xml, "manufacturer")?.take(120)
        val modelName = xmlValue(xml, "modelName")?.take(120)
        val deviceType = xmlValue(xml, "deviceType")?.take(160)
        val udn = xmlValue(xml, "UDN")?.take(160)

        val services = SERVICE_BLOCK.findAll(xml).mapNotNull { match ->
            val block = match.value
            val serviceType = xmlValue(block, "serviceType") ?: return@mapNotNull null
            val rawControl = xmlValue(block, "controlURL") ?: return@mapNotNull null
            val controlUrl = resolveUrl(baseUrl, rawControl) ?: return@mapNotNull null
            DlnaService(serviceType = serviceType, controlUrl = controlUrl)
        }.distinctBy { service -> "${service.serviceType}|${service.controlUrl}" }.toList()

        if (friendlyName == null && deviceType == null && services.isEmpty() && udn == null) {
            return null
        }
        return DlnaDescription(
            friendlyName = friendlyName,
            manufacturer = manufacturer,
            modelName = modelName,
            deviceType = deviceType,
            udn = udn,
            services = services,
        )
    }

    /** Resuelve una referencia relativa contra la URL de descripción. */
    fun resolveUrl(baseUrl: String, reference: String): String? {
        val ref = reference.trim()
        if (ref.isEmpty()) return null
        if (ref.startsWith("http://", ignoreCase = true) ||
            ref.startsWith("https://", ignoreCase = true)
        ) {
            return ref
        }
        return runCatching { URI(baseUrl.trim()).resolve(ref).toString() }.getOrNull()
    }

    /** Tipo aproximado: TV, altavoz, reproductor, servidor u otro. */
    fun classify(
        deviceType: String?,
        friendlyName: String?,
        modelName: String?,
    ): DlnaCategory {
        val type = deviceType.orEmpty().lowercase(Locale.ROOT)
        val text = "$friendlyName $modelName".lowercase(Locale.ROOT)
        if ("mediarenderer" in type || "avtransport" in type) {
            if (TV_KEYWORDS.any { keyword -> keyword in text }) return DlnaCategory.TV
            if (SPEAKER_KEYWORDS.any { keyword -> keyword in text }) return DlnaCategory.SPEAKER
            if (TV_KEYWORDS.any { keyword -> keyword in type }) return DlnaCategory.TV
            return DlnaCategory.RENDERER
        }
        if ("mediaserver" in type || "contentdirectory" in type) return DlnaCategory.SERVER
        if (TV_KEYWORDS.any { keyword -> keyword in text && keyword.length >= 4 }) return DlnaCategory.TV
        if (SPEAKER_KEYWORDS.any { keyword -> keyword in text && keyword.length >= 5 }) {
            return DlnaCategory.SPEAKER
        }
        return DlnaCategory.OTHER
    }

    fun soapEnvelope(serviceType: String, bodyXml: String): String =
        "<?xml version=\"1.0\" encoding=\"utf-8\"?>" +
            "<s:Envelope xmlns:s=\"http://schemas.xmlsoap.org/soap/envelope/\" " +
            "s:encodingStyle=\"http://schemas.xmlsoap.org/soap/encoding/\">" +
            "<s:Body>$bodyXml</s:Body></s:Envelope>"

    fun setAvTransportUriEnvelope(
        mediaUrl: String,
        serviceType: String = AV_TRANSPORT_SERVICE,
    ): String {
        val body = "<u:SetAVTransportURI xmlns:u=\"$serviceType\">" +
            "<InstanceID>0</InstanceID>" +
            "<CurrentURI>${escapeXml(mediaUrl)}</CurrentURI>" +
            "<CurrentURIMetaData></CurrentURIMetaData>" +
            "</u:SetAVTransportURI>"
        return soapEnvelope(serviceType, body)
    }

    fun playEnvelope(serviceType: String = AV_TRANSPORT_SERVICE): String {
        val body = "<u:Play xmlns:u=\"$serviceType\">" +
            "<InstanceID>0</InstanceID><Speed>1</Speed></u:Play>"
        return soapEnvelope(serviceType, body)
    }

    fun stopEnvelope(serviceType: String = AV_TRANSPORT_SERVICE): String {
        val body = "<u:Stop xmlns:u=\"$serviceType\"><InstanceID>0</InstanceID></u:Stop>"
        return soapEnvelope(serviceType, body)
    }

    /** Texto de error UPnP dentro de un SOAP Fault; null si no lo hay. */
    fun parseSoapError(xml: String): String? {
        val description = xmlValue(xml, "errorDescription")
        val code = xmlValue(xml, "errorCode")
        return when {
            description != null && code != null -> "$description ($code)"
            description != null -> description
            code != null -> "UPnP $code"
            else -> null
        }
        ?.take(200)
    }

    private fun escapeXml(value: String): String = buildString(value.length) {
        value.forEach { character ->
            when (character) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&apos;")
                else -> append(character)
            }
        }
    }

    private fun xmlValue(xml: String, tag: String): String? {
        val pattern = Regex(
            "(?is)<(?:[\\w.-]+:)?$tag(?:\\s[^>]*)?>(.*?)</(?:[\\w.-]+:)?$tag\\s*>",
        )
        val raw = pattern.find(xml)?.groupValues?.get(1) ?: return null
        val withoutCdata = Regex("(?s)<!\\[CDATA\\[(.*?)]]>")
            .find(raw)?.groupValues?.get(1) ?: raw
        return withoutCdata
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&quot;", "\"")
            .replace("&apos;", "'")
            .replace("&amp;", "&")
            .replace(Regex("\\s+"), " ")
            .trim()
            .takeIf { it.isNotBlank() }
    }

    private val SERVICE_BLOCK = Regex(
        "(?is)<(?:[\\w.-]+:)?service(?:\\s[^>]*)?>(.*?)</(?:[\\w.-]+:)?service\\s*>",
    )

    private val TV_KEYWORDS = listOf(
        " tv", "tv ", "television", "televisor", "smarttv", "smart tv", "bravia",
        "aquos", "webos", "tizen", "philips", "hisense", "samsung", "fire tv",
        "chromecast", "roku",
    )

    private val SPEAKER_KEYWORDS = listOf(
        "speaker", "altavoz", "sonos", "bose", "soundbar", "audio", "music",
        "marshall", "jbl", "denon", "yamaha", "receiver", "barra de sonido",
    )
}
