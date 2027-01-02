package com.alexandersv010.asvtools.feature.networktools.captiveportal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Interpretación de la respuesta del portal cautivo y URL del sistema. */
class CaptivePortalMathTest {

    private val systemUrl = "http://connectivitycheck.gstatic.com/generate_204"

    private fun response(
        status: Int? = null,
        body: String = "",
        location: String? = null,
        contentType: String? = null,
        error: String? = null,
        url: String = systemUrl,
    ) = PortalHttpResponse(
        requestedUrl = url,
        status = status,
        location = location,
        contentType = contentType,
        body = body,
        error = error,
    )

    @Test
    fun `la URL del sistema prefiere http, luego https, luego servidor y por defecto`() {
        assertEquals(
            "http://captivo.local/generate_204",
            CaptivePortalMath.resolveSystemUrl(
                httpsUrl = "https://www.google.com/generate_204",
                httpUrl = " http://captivo.local/generate_204 ",
                server = "otro.local",
            ),
        )
        assertEquals(
            "https://www.google.com/generate_204",
            CaptivePortalMath.resolveSystemUrl(
                httpsUrl = "https://www.google.com/generate_204",
                httpUrl = null,
                server = "otro.local",
            ),
        )
        assertEquals(
            "http://otro.local/generate_204",
            CaptivePortalMath.resolveSystemUrl(server = "otro.local"),
        )
        assertEquals(
            "http://connectivitycheck.gstatic.com/generate_204",
            CaptivePortalMath.resolveSystemUrl(
                httpsUrl = "ftp://mal",
                httpUrl = "no es url",
                server = " ",
            ),
        )
    }

    @Test
    fun `una respuesta 204 vacia confirma red abierta`() {
        val analysis = CaptivePortalMath.analyze(response(status = 204))
        assertEquals(PortalVerdict.OPEN, analysis.verdict)
        assertFalse(analysis.isPortal)
        assertNull(analysis.portalUrl)
        assertEquals(204, analysis.status)
        assertEquals(0, analysis.bodyBytes)
    }

    @Test
    fun `una redireccion absoluta marca portal y abre su destino`() {
        val analysis = CaptivePortalMath.analyze(
            response(
                status = 302,
                location = "http://hotel.local/login?from=wifi",
            ),
        )
        assertEquals(PortalVerdict.REDIRECTED, analysis.verdict)
        assertTrue(analysis.isPortal)
        assertEquals("http://hotel.local/login?from=wifi", analysis.location)
        assertEquals("http://hotel.local/login?from=wifi", analysis.portalUrl)
        assertEquals(302, analysis.status)
    }

    @Test
    fun `una redireccion relativa se resuelve contra la URL pedida`() {
        val analysis = CaptivePortalMath.analyze(
            response(status = 301, location = "/captive/portal"),
        )
        assertEquals(PortalVerdict.REDIRECTED, analysis.verdict)
        assertEquals(
            "http://connectivitycheck.gstatic.com/captive/portal",
            analysis.portalUrl,
        )
        assertEquals(
            "http://connectivitycheck.gstatic.com/otro",
            CaptivePortalMath.absoluteLocation(systemUrl, "/otro"),
        )
    }

    @Test
    fun `una pagina HTML de acceso es un portal cautivo`() {
        val html = """
            <!doctype html>
            <html><body><form action="/login"><h1>Wi-Fi del hotel</h1>
            <input name="room"><button>Aceptar y conectar</button></form></body></html>
        """.trimIndent()
        val analysis = CaptivePortalMath.analyze(
            response(
                status = 200,
                body = html,
                contentType = "text/html; charset=utf-8",
            ),
        )
        assertEquals(PortalVerdict.PORTAL, analysis.verdict)
        assertTrue(analysis.isPortal)
        assertEquals(systemUrl, analysis.portalUrl)
        assertEquals(200, analysis.status)
        assertTrue(analysis.bodyPreview.startsWith("<!doctype html>"))
    }

    @Test
    fun `un mensaje de autenticacion sin HTML tambien se detecta como portal`() {
        val analysis = CaptivePortalMath.analyze(
            response(status = 200, body = "Captive portal authentication required"),
        )
        assertEquals(PortalVerdict.PORTAL, analysis.verdict)
    }

    @Test
    fun `el codigo 511 pide autenticacion en la red`() {
        val analysis = CaptivePortalMath.analyze(response(status = 511))
        assertEquals(PortalVerdict.PORTAL, analysis.verdict)
        assertTrue(analysis.isPortal)
    }

    @Test
    fun `una respuesta 200 sin contenido util se marca manipulada`() {
        val text = CaptivePortalMath.analyze(response(status = 200, body = "hola"))
        assertEquals(PortalVerdict.MANIPULATED, text.verdict)
        assertTrue(text.isPortal)
        assertEquals(systemUrl, text.portalUrl)

        val prefixed = CaptivePortalMath.analyze(
            response(status = 204, body = "contenido inesperado"),
        )
        assertEquals(PortalVerdict.MANIPULATED, prefixed.verdict)

        val errorStatus = CaptivePortalMath.analyze(response(status = 500))
        assertEquals(PortalVerdict.MANIPULATED, errorStatus.verdict)
    }

    @Test
    fun `un fallo de red queda como error sin portal`() {
        val analysis = CaptivePortalMath.analyze(
            response(error = "timeout"),
        )
        assertEquals(PortalVerdict.ERROR, analysis.verdict)
        assertFalse(analysis.isPortal)
        assertEquals("timeout", analysis.reason)
        assertNull(analysis.status)
        assertNull(analysis.portalUrl)
    }

    @Test
    fun `la vista previa compacta espacios y corta a seiscientos caracteres`() {
        val longBody = "  uno\n\n  dos\t tres " + "x".repeat(700)
        val preview = CaptivePortalMath.previewOf(longBody)
        assertTrue(preview.startsWith("uno dos tres"))
        assertEquals(CaptivePortalMath.MAX_PREVIEW_CHARS + 1, preview.length)
        assertTrue(preview.endsWith("…"))
        assertEquals("", CaptivePortalMath.previewOf("   \n "))
        assertEquals("texto corto", CaptivePortalMath.previewOf("texto   corto"))
    }

    @Test
    fun `las URLs invalidas no pasan la validacion`() {
        assertNull(CaptivePortalMath.validUrl(null))
        assertNull(CaptivePortalMath.validUrl(""))
        assertNull(CaptivePortalMath.validUrl("ftp://host/generate_204"))
        assertNull(CaptivePortalMath.validUrl("http:///sin-host"))
        assertNull(CaptivePortalMath.validUrl("http://host con espacio"))
        assertEquals(systemUrl, CaptivePortalMath.validUrl(" $systemUrl "))
    }
}
