package com.alexandersv010.asvtools.feature.codes.scanner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Validación Luhn de IMEI y reglas puras de la cola de escaneo múltiple. */
class MultiScanTest {

    @Test
    fun `un IMEI valido de 15 digitos pasa Luhn`() {
        assertTrue(ImeiLuhn.isImeiCandidate("490154203237518"))
        assertTrue(ImeiLuhn.isValid("490154203237518"))
        assertEquals(ImeiStatus.VALID, ImeiLuhn.status("490154203237518"))
    }

    @Test
    fun `un IMEI con el digito de control cambiado es invalido`() {
        assertTrue(ImeiLuhn.isImeiCandidate("490154203237519"))
        assertFalse(ImeiLuhn.isValid("490154203237519"))
        assertEquals(ImeiStatus.INVALID, ImeiLuhn.status("490154203237519"))
    }

    @Test
    fun `textos que no son IMEI de 15 digitos no se marcan`() {
        assertFalse(ImeiLuhn.isImeiCandidate("49015420323751"))
        assertFalse(ImeiLuhn.isImeiCandidate("4901542032375189"))
        assertFalse(ImeiLuhn.isImeiCandidate("49015420323751A"))
        assertNull(ImeiLuhn.status("https://example.com"))
        assertNull(ImeiLuhn.status("49015420323751"))
    }

    @Test
    fun `la cola anade codigos sin duplicar valor y respeta el maximo`() {
        val incoming = listOf(
            ZxingScan("QR_CODE", "https://example.com"),
            ZxingScan("QR_CODE", "https://example.com"),
            ZxingScan("DATA_MATRIX", "490154203237518"),
        )
        val result = MultiScanQueue.add(emptyList(), incoming, nextId = 1L, maxEntries = 10)
        assertEquals(2, result.added)
        assertEquals(3L, result.nextId)
        assertEquals(1L, result.entries[0].id)
        assertEquals(2L, result.entries[1].id)
        assertEquals(ImeiStatus.VALID, result.entries[1].imei)
        assertNull(result.entries[0].imei)

        val again = MultiScanQueue.add(
            existing = result.entries,
            incoming = listOf(ZxingScan("QR_CODE", "https://example.com")),
            nextId = result.nextId,
        )
        assertEquals(0, again.added)
        assertEquals(2, again.entries.size)
    }

    @Test
    fun `la cola respeta el limite de entradas`() {
        val incoming = (1..5).map { index -> ZxingScan("QR_CODE", "code-$index") }
        val result = MultiScanQueue.add(emptyList(), incoming, nextId = 1L, maxEntries = 3)
        assertEquals(3, result.added)
        assertEquals(3, result.entries.size)
    }

    @Test
    fun `los valores unidos van uno por linea`() {
        val entries = listOf(
            MultiScanEntry(1L, "QR_CODE", "uno", QrContentDetector.detect("uno"), null),
            MultiScanEntry(2L, "QR_CODE", "dos", QrContentDetector.detect("dos"), null),
        )
        assertEquals("uno\ndos", MultiScanQueue.joinedValues(entries))
    }

}
