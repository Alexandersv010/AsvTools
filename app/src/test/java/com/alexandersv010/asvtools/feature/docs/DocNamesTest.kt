package com.alexandersv010.asvtools.feature.docs

import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Nombres, búsqueda y textos de tamaño de los documentos. */
class DocNamesTest {

    @Test
    fun `el nombre automatico lleva la fecha y la hora sin dos puntos`() {
        val timestamp = 1_765_465_200_000L // 2025-12-11 15:00 UTC

        val name = suggestedDocumentName(timestamp, ZoneId.of("UTC"))

        assertEquals("Documento 2025-12-11 15-00", name)
        assertFalse(name.contains(":"))
    }

    @Test
    fun `limpia barras y signos prohibidos del nombre`() {
        val clean = sanitizeDocumentName("  Informe/final: \"2026\" *?  ")

        assertEquals("Informe final 2026", clean)
    }

    @Test
    fun `un nombre vacio usa el de reserva`() {
        assertEquals("Documento", sanitizeDocumentName("   "))
        assertEquals("Contrato", sanitizeDocumentName("///", fallback = "Contrato"))
    }

    @Test
    fun `recorta nombres demasiado largos`() {
        val clean = sanitizeDocumentName("a".repeat(120))

        assertEquals(MAX_DOCUMENT_NAME_LENGTH, clean.length)
    }

    @Test
    fun `el primer nombre libre no lleva sufijo`() {
        assertEquals(
            "Factura.pdf",
            uniqueFileName("Factura", "pdf", setOf("Otro.pdf")),
        )
    }

    @Test
    fun `un nombre repetido recibe el siguiente numero libre`() {
        val existing = setOf("Factura.pdf", "Factura (2).pdf")

        assertEquals("Factura (3).pdf", uniqueFileName("Factura", "pdf", existing))
    }

    @Test
    fun `la busqueda ignora acentos y mayusculas`() {
        val names = listOf("Escáner de casa", "Contrato 2026", "Recibo")

        assertEquals(listOf("Escáner de casa"), filterDocuments(names, "escaner"))
        assertEquals(listOf("Contrato 2026"), filterDocuments(names, "CONTRATO"))
        assertEquals(names, filterDocuments(names, ""))
    }

    @Test
    fun `el nombre visible quita la extension`() {
        assertEquals("Factura", displayDocumentName("Factura.pdf"))
        assertEquals("Sin extension", displayDocumentName("Sin extension"))
    }

    @Test
    fun `el tamano se muestra en kB o MB`() {
        assertEquals("820 kB", formatDocumentSize(820 * 1_024L))
        assertEquals("1,4 MB", formatDocumentSize(1_468_006L))
        assertTrue(formatDocumentSize(900).endsWith("B"))
    }

    @Test
    fun `las resoluciones ofrecen tres anchos conocidos`() {
        assertEquals(1_240, ScanResolution.SMALL.widthPx)
        assertEquals(1_653, ScanResolution.MEDIUM.widthPx)
        assertEquals(2_480, ScanResolution.LARGE.widthPx)
    }
}
