package com.alexandersv010.asvtools.feature.printers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Validación de perfiles, direcciones locales y descubrimiento de red. */
class PrinterModelsTest {

    // ---------- Direcciones locales ----------

    @Test
    fun `las ip privadas y locales son locales`() {
        assertTrue(PrinterUrlPolicy.isLocalHost("192.168.1.50"))
        assertTrue(PrinterUrlPolicy.isLocalHost("10.0.0.8"))
        assertTrue(PrinterUrlPolicy.isLocalHost("172.16.4.2"))
        assertTrue(PrinterUrlPolicy.isLocalHost("172.31.255.254"))
        assertTrue(PrinterUrlPolicy.isLocalHost("127.0.0.1"))
        assertTrue(PrinterUrlPolicy.isLocalHost("localhost"))
        assertTrue(PrinterUrlPolicy.isLocalHost("octopi.local"))
        assertTrue(PrinterUrlPolicy.isLocalHost("octopi"))
        assertTrue(PrinterUrlPolicy.isLocalHost("::1"))
        assertTrue(PrinterUrlPolicy.isLocalHost("fe80::1"))
        assertTrue(PrinterUrlPolicy.isLocalHost("[fd00::5]"))
    }

    @Test
    fun `las direcciones publicas no son locales`() {
        assertFalse(PrinterUrlPolicy.isLocalHost("8.8.8.8"))
        assertFalse(PrinterUrlPolicy.isLocalHost("172.32.0.1"))
        assertFalse(PrinterUrlPolicy.isLocalHost("192.169.1.1"))
        assertFalse(PrinterUrlPolicy.isLocalHost("printer.example.com"))
        assertFalse(PrinterUrlPolicy.isLocalHost("2001:4860:4860::8888"))
        assertFalse(PrinterUrlPolicy.isLocalHost(""))
    }

    // ---------- Validación de URL ----------

    @Test
    fun `una url http local con puerto es valida`() {
        assertEquals(PrinterUrlResult.VALID, PrinterUrlPolicy.checkUrl("http://192.168.1.50:5000"))
        assertEquals(PrinterUrlResult.VALID, PrinterUrlPolicy.checkUrl("http://octopi.local/api"))
        assertEquals(PrinterUrlResult.VALID, PrinterUrlPolicy.checkUrl("http://localhost:7125"))
    }

    @Test
    fun `una url https vale con cualquier host`() {
        assertEquals(PrinterUrlResult.VALID, PrinterUrlPolicy.checkUrl("https://printer.example.com"))
        assertEquals(PrinterUrlResult.VALID, PrinterUrlPolicy.checkUrl("https://192.168.1.50:5443"))
    }

    @Test
    fun `http fuera de la red local se rechaza`() {
        assertEquals(
            PrinterUrlResult.HTTP_NOT_LOCAL,
            PrinterUrlPolicy.checkUrl("http://printer.example.com:5000"),
        )
        assertEquals(
            PrinterUrlResult.HTTP_NOT_LOCAL,
            PrinterUrlPolicy.checkUrl("http://8.8.8.8"),
        )
    }

    @Test
    fun `las direcciones mal formadas se rechazan`() {
        assertEquals(PrinterUrlResult.EMPTY, PrinterUrlPolicy.checkUrl("   "))
        assertEquals(PrinterUrlResult.MALFORMED, PrinterUrlPolicy.checkUrl("ftp://192.168.1.50"))
        assertEquals(PrinterUrlResult.MALFORMED, PrinterUrlPolicy.checkUrl("192.168.1.50:5000"))
        assertEquals(PrinterUrlResult.MALFORMED, PrinterUrlPolicy.checkUrl("http://"))
        assertEquals(PrinterUrlResult.MALFORMED, PrinterUrlPolicy.checkUrl("http://192.168.1.50:99999"))
        assertEquals(PrinterUrlResult.MALFORMED, PrinterUrlPolicy.checkUrl("http://usuario:clave@192.168.1.50"))
        assertEquals(PrinterUrlResult.MALFORMED, PrinterUrlPolicy.checkUrl("http://192.168.1.50 con espacio"))
    }

    @Test
    fun `la direccion base no admite parametros pero la webcam si`() {
        assertEquals(
            PrinterUrlResult.MALFORMED,
            PrinterUrlPolicy.checkUrl("http://192.168.1.50/?action=stream"),
        )
        assertEquals(
            PrinterUrlResult.VALID,
            PrinterUrlPolicy.checkUrl(
                "http://192.168.1.50/webcam/?action=stream",
                allowQuery = true,
                allowFragment = true,
            ),
        )
        assertEquals(
            PrinterUrlResult.VALID,
            PrinterUrlPolicy.checkUrl(
                "http://192.168.1.50/webcam/#view",
                allowQuery = true,
                allowFragment = true,
            ),
        )
    }

    @Test
    fun `normalizar quita espacios y barras finales`() {
        assertEquals(
            "http://192.168.1.50:5000",
            PrinterUrlPolicy.normalizeBaseUrl("  http://192.168.1.50:5000/// "),
        )
    }

    // ---------- Validación del formulario ----------

    @Test
    fun `un perfil nuevo completo es valido`() {
        val invalid = PrinterProfileValidation.invalidFields(
            PrinterFormInput(
                name = "Prusa",
                baseUrl = "http://192.168.1.50:5000/",
                apiKey = "clave-secreta",
                webcamUrl = "http://192.168.1.50/webcam/?action=stream",
                isEditing = false,
            ),
        )
        assertTrue(invalid.isEmpty())
    }

    @Test
    fun `un perfil nuevo necesita nombre url y clave`() {
        val invalid = PrinterProfileValidation.invalidFields(
            PrinterFormInput(
                name = " ",
                baseUrl = "",
                apiKey = "",
                webcamUrl = "",
                isEditing = false,
            ),
        )
        assertEquals(
            setOf(PrinterField.NAME, PrinterField.BASE_URL, PrinterField.API_KEY),
            invalid,
        )
    }

    @Test
    fun `al editar se puede dejar la clave vacia`() {
        val invalid = PrinterProfileValidation.invalidFields(
            PrinterFormInput(
                name = "Prusa",
                baseUrl = "http://192.168.1.50",
                apiKey = "",
                webcamUrl = "",
                isEditing = true,
            ),
        )
        assertTrue(invalid.isEmpty())
    }

    @Test
    fun `una webcam fuera de la red local se marca`() {
        val invalid = PrinterProfileValidation.invalidFields(
            PrinterFormInput(
                name = "Prusa",
                baseUrl = "http://192.168.1.50",
                apiKey = "clave",
                webcamUrl = "http://camara.example.com/stream",
                isEditing = false,
            ),
        )
        assertEquals(setOf(PrinterField.WEBCAM_URL), invalid)
    }

    @Test
    fun `una url base publica con http se marca`() {
        val invalid = PrinterProfileValidation.invalidFields(
            PrinterFormInput(
                name = "Prusa",
                baseUrl = "http://impresora.example.com",
                apiKey = "clave",
                webcamUrl = "",
                isEditing = false,
            ),
        )
        assertEquals(setOf(PrinterField.BASE_URL), invalid)
    }

    // ---------- Subredes ----------

    @Test
    fun `el barrido del 24 da 253 hosts y quita la propia ip`() {
        val hosts = PrinterSubnets.hosts("192.168.1.50")

        assertEquals(253, hosts.size)
        assertFalse(hosts.contains("192.168.1.50"))
        assertTrue(hosts.contains("192.168.1.1"))
        assertTrue(hosts.contains("192.168.1.254"))
    }

    @Test
    fun `solo se barren ip privadas`() {
        assertTrue(PrinterSubnets.isPrivateIpv4("192.168.1.50"))
        assertTrue(PrinterSubnets.isPrivateIpv4("10.1.2.3"))
        assertTrue(PrinterSubnets.isPrivateIpv4("172.20.0.1"))
        assertFalse(PrinterSubnets.isPrivateIpv4("8.8.8.8"))
        assertFalse(PrinterSubnets.isPrivateIpv4("172.40.0.1"))
        assertFalse(PrinterSubnets.isPrivateIpv4("no-es-ip"))
        assertTrue(PrinterSubnets.hosts("8.8.8.8").isEmpty())
    }

    @Test
    fun `la url ofrecida omite el puerto por defecto`() {
        val octo = DiscoveredPrinter(
            name = "OctoPrint",
            type = PrinterType.OCTOPRINT,
            host = "192.168.1.50",
            port = 5000,
            source = "mDNS",
            evidence = "Título: OctoPrint",
        )
        assertEquals("http://192.168.1.50:5000", octo.baseUrl)

        val web = octo.copy(port = 80)
        assertEquals("http://192.168.1.50", web.baseUrl)

        val secure = octo.copy(port = 443, useHttps = true)
        assertEquals("https://192.168.1.50", secure.baseUrl)
    }
}
