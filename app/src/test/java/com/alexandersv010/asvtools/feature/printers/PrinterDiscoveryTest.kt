package com.alexandersv010.asvtools.feature.printers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Clasificación de lo que responde la red y formato de cifras del monitor. */
class PrinterDiscoveryTest {

    @Test
    fun `una pagina con titulo octoprint se clasifica como octoprint`() {
        val headers = mapOf("server" to "nginx")
        val body = "<html><head><title>OctoPrint</title></head><body><div id=\"octoprint\"></div></body></html>"

        assertEquals(PrinterDiscoveryKind.OCTOPRINT, PrinterDiscoveryClassifier.classify(headers, body))
        assertEquals("OctoPrint", PrinterDiscoveryClassifier.pageTitle(body))
        assertTrue(PrinterDiscoveryClassifier.evidence(PrinterDiscoveryKind.OCTOPRINT, headers, body).contains("OctoPrint"))
    }

    @Test
    fun `mainsail o fluidd se detectan como web de klipper`() {
        assertEquals(
            PrinterDiscoveryKind.MOONRAKER_WEB,
            PrinterDiscoveryClassifier.classify(
                emptyMap(),
                "<html><head><title>Mainsail</title></head><body></body></html>",
            ),
        )
        assertEquals(
            PrinterDiscoveryKind.MOONRAKER_WEB,
            PrinterDiscoveryClassifier.classify(
                emptyMap(),
                "<html><head><title>Fluidd</title></head><body></body></html>",
            ),
        )
    }

    @Test
    fun `la cabecera del servidor o el cuerpo pueden delatar moonraker`() {
        assertEquals(
            PrinterDiscoveryKind.MOONRAKER,
            PrinterDiscoveryClassifier.classify(mapOf("server" to "Moonraker"), "{}"),
        )
        assertEquals(
            PrinterDiscoveryKind.MOONRAKER_WEB,
            PrinterDiscoveryClassifier.classify(emptyMap(), "Bienvenido a Klipper"),
        )
        assertEquals(
            PrinterDiscoveryKind.OCTOPRINT,
            PrinterDiscoveryClassifier.classify(mapOf("x-powered-by" to "OctoPrint"), "<html></html>"),
        )
    }

    @Test
    fun `una pagina cualquiera no se clasifica`() {
        assertEquals(
            PrinterDiscoveryKind.UNKNOWN,
            PrinterDiscoveryClassifier.classify(
                mapOf("server" to "nginx"),
                "<html><head><title>Router de casa</title></head><body>Admin</body></html>",
            ),
        )
    }

    @Test
    fun `el titulo se limpia y se limita`() {
        assertEquals(
            "Mi impresora",
            PrinterDiscoveryClassifier.pageTitle("<title>\n  Mi   impresora \n</title>"),
        )
        assertEquals(null, PrinterDiscoveryClassifier.pageTitle("<html></html>"))
        assertEquals(null, PrinterDiscoveryClassifier.pageTitle("<title>${"x".repeat(80)}</title>"))
    }

    @Test
    fun `el formato de tiempo y temperatura`() {
        assertEquals("1 h 02 min", PrinterFormat.remaining(3725))
        assertEquals("2 min 05 s", PrinterFormat.remaining(125))
        assertEquals("45 s", PrinterFormat.remaining(45))
        assertEquals("0 s", PrinterFormat.remaining(-5))
        assertEquals("—", PrinterFormat.remaining(null))
        assertEquals("210", PrinterFormat.temperature(210.0))
        assertEquals("210.5", PrinterFormat.temperature(210.5))
        assertEquals("—", PrinterFormat.temperature(null))
        assertEquals("42 %", PrinterFormat.progress(42.7))
        assertEquals("100 %", PrinterFormat.progress(120.0))
        assertEquals("—", PrinterFormat.progress(null))
    }
}
