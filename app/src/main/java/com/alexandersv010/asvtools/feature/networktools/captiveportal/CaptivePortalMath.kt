package com.alexandersv010.asvtools.feature.networktools.captiveportal

import java.net.URI
import java.util.Locale

/** Resultado de una petición HTTP a la URL de detección del sistema. */
data class PortalHttpResponse(
    val requestedUrl: String,
    val status: Int? = null,
    val reason: String? = null,
    val location: String? = null,
    val contentType: String? = null,
    val body: String = "",
    val error: String? = null,
)

/** Qué se ha encontrado al pedir la URL de detección. */
enum class PortalVerdict {
    /** Respuesta 204 sin cuerpo: la red no pide ningún portal. */
    OPEN,

    /** Redirección a otra dirección: probable portal de hotel o aeropuerto. */
    REDIRECTED,

    /** Página HTML o de acceso devuelta en lugar de la respuesta esperada. */
    PORTAL,

    /** Respuesta distinta de la esperada sin señales claras de portal. */
    MANIPULATED,

    /** No se pudo completar la petición. */
    ERROR,
}

/** Interpretación de la respuesta HTTP, sin dependencias de Android. */
data class PortalAnalysis(
    val verdict: PortalVerdict,
    val status: Int? = null,
    val reason: String? = null,
    val location: String? = null,
    val portalUrl: String? = null,
    val contentType: String? = null,
    val bodyPreview: String = "",
    val bodyBytes: Int = 0,
) {
    val isPortal: Boolean
        get() = verdict == PortalVerdict.REDIRECTED ||
            verdict == PortalVerdict.PORTAL ||
            verdict == PortalVerdict.MANIPULATED
}

/**
 * Lógica pura del comprobador de portal cautivo.
 *
 * Resuelve la URL del sistema, interpreta código y contenido y decide si la
 * respuesta es la esperada (204 vacío), una redirección o una página de portal.
 */
object CaptivePortalMath {

    const val DEFAULT_SERVER_URL = "http://connectivitycheck.gstatic.com/generate_204"
    const val EXPECTED_STATUS = 204
    const val MAX_PREVIEW_CHARS = 600

    private val whitespace = Regex("\\s+")
    private val portalWords = listOf(
        "captive",
        "portal",
        "login",
        "log in",
        "sign in",
        "iniciar sesión",
        "iniciar sesion",
        "aceptar",
        "autentic",
        "hotspot",
        "network authentication",
        "wi-fi",
        "wifi",
        "hotel",
        "aeropuerto",
        "airport",
        "conectar",
    )

    /**
     * Elige la URL de detección publicada por el sistema.
     *
     * Se prefiere el HTTP sin cifrar (lo usan los portales para interceptar),
     * luego el HTTPS, luego el servidor suelto con `/generate_204` y, si todo
     * falta, el valor por defecto de Android.
     */
    fun resolveSystemUrl(
        httpsUrl: String? = null,
        httpUrl: String? = null,
        server: String? = null,
    ): String {
        validUrl(httpUrl)?.let { return it }
        validUrl(httpsUrl)?.let { return it }
        val host = server?.trim().orEmpty()
        if (host.isNotEmpty() && !host.contains(' ')) {
            if (host.startsWith("http://") || host.startsWith("https://")) {
                validUrl(host)?.let { return it }
            } else {
                validUrl("http://$host/generate_204")?.let { return it }
            }
        }
        return DEFAULT_SERVER_URL
    }

    fun validUrl(url: String?): String? {
        val value = url?.trim().orEmpty()
        if (value.isEmpty() || value.contains(' ')) return null
        val uri = runCatching { URI(value) }.getOrNull() ?: return null
        val scheme = uri.scheme?.lowercase(Locale.ROOT) ?: return null
        if (scheme != "http" && scheme != "https") return null
        if (uri.host.isNullOrBlank()) return null
        return value
    }

    /** Convierte una cabecera Location relativa en URL absoluta. */
    fun absoluteLocation(requestedUrl: String, location: String?): String? {
        val value = location?.trim().orEmpty()
        if (value.isEmpty()) return null
        return runCatching {
            URI(requestedUrl).resolve(value).toString()
        }.getOrNull() ?: value
    }

    /** Interpreta la respuesta del sistema y decide el veredicto. */
    fun analyze(
        response: PortalHttpResponse,
        expectedStatus: Int = EXPECTED_STATUS,
    ): PortalAnalysis {
        val preview = previewOf(response.body)
        val bytes = response.body.toByteArray(Charsets.UTF_8).size

        if (response.error != null || response.status == null) {
            return PortalAnalysis(
                verdict = PortalVerdict.ERROR,
                status = response.status,
                reason = response.error ?: response.reason,
                contentType = response.contentType,
                bodyPreview = preview,
                bodyBytes = bytes,
            )
        }

        val status = response.status
        val location = absoluteLocation(response.requestedUrl, response.location)
        val redirected = status in 300..399 ||
            (location != null && location != response.requestedUrl)

        if (redirected) {
            return PortalAnalysis(
                verdict = PortalVerdict.REDIRECTED,
                status = status,
                reason = response.reason,
                location = location,
                portalUrl = location ?: response.requestedUrl,
                contentType = response.contentType,
                bodyPreview = preview,
                bodyBytes = bytes,
            )
        }

        if (status == expectedStatus && response.body.isBlank()) {
            return PortalAnalysis(
                verdict = PortalVerdict.OPEN,
                status = status,
                reason = response.reason,
                contentType = response.contentType,
                bodyPreview = preview,
                bodyBytes = bytes,
            )
        }

        if (status == 511 || looksLikePortal(response, preview)) {
            return PortalAnalysis(
                verdict = PortalVerdict.PORTAL,
                status = status,
                reason = response.reason,
                portalUrl = response.requestedUrl,
                contentType = response.contentType,
                bodyPreview = preview,
                bodyBytes = bytes,
            )
        }

        return PortalAnalysis(
            verdict = PortalVerdict.MANIPULATED,
            status = status,
            reason = response.reason,
            portalUrl = response.requestedUrl,
            contentType = response.contentType,
            bodyPreview = preview,
            bodyBytes = bytes,
        )
    }

    /** Vista corta del cuerpo para mostrar en pantalla. */
    fun previewOf(body: String): String {
        val clean = body.trim().replace(whitespace, " ")
        if (clean.isEmpty()) return ""
        return if (clean.length > MAX_PREVIEW_CHARS) {
            clean.take(MAX_PREVIEW_CHARS).trimEnd() + "…"
        } else {
            clean
        }
    }

    private fun looksLikePortal(response: PortalHttpResponse, preview: String): Boolean {
        val contentType = response.contentType?.lowercase(Locale.ROOT).orEmpty()
        val lower = response.body.lowercase(Locale.ROOT)
        val looksHtml = "html" in contentType ||
            "<html" in lower ||
            "<!doctype html" in lower ||
            "<form" in lower ||
            "<script" in lower
        if (looksHtml && preview.isNotEmpty()) return true
        return portalWords.any { word -> word in lower }
    }
}
