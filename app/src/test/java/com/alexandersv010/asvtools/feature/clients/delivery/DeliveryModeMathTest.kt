package com.alexandersv010.asvtools.feature.clients.delivery

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas del asistente de entrega: pasos, resumen y tamaño del QR. */
class DeliveryModeMathTest {

    @Test
    fun `el progreso cuenta los pasos marcados`() {
        assertEquals("0 de 4", DeliveryModeMath.progressText(emptySet()))
        assertEquals(
            "2 de 4",
            DeliveryModeMath.progressText(setOf(DeliveryStep.NETWORK, DeliveryStep.ACCOUNT)),
        )
    }

    @Test
    fun `el siguiente paso sigue el orden del asistente`() {
        assertEquals(DeliveryStep.NETWORK, DeliveryModeMath.nextStep(emptySet()))
        assertEquals(
            DeliveryStep.CAST,
            DeliveryModeMath.nextStep(setOf(DeliveryStep.NETWORK, DeliveryStep.ACCOUNT)),
        )
        assertNull(DeliveryModeMath.nextStep(DeliveryStep.entries.toSet()))
    }

    @Test
    fun `esta completo solo con los cuatro pasos`() {
        assertFalse(DeliveryModeMath.isComplete(setOf(DeliveryStep.NETWORK)))
        assertTrue(DeliveryModeMath.isComplete(DeliveryStep.entries.toSet()))
    }

    @Test
    fun `el resumen dice los datos y las marcas de cada paso`() {
        val summary = DeliveryModeMath.summary(
            fields = DeliveryFields(
                client = "Ana",
                network = "CasaAna",
                device = "Chromecast salón",
                account = "asv.ana@gmail.com",
                notes = "Dejar el mando",
            ),
            done = setOf(DeliveryStep.NETWORK, DeliveryStep.ACCOUNT),
            dateLabel = "14 dic 2026",
        )

        assertTrue(summary.contains("Cliente: Ana"))
        assertTrue(summary.contains("Red WiFi: CasaAna"))
        assertTrue(summary.contains("Dispositivo: Chromecast salón"))
        assertTrue(summary.contains("Cuenta de Google: asv.ana@gmail.com"))
        assertTrue(summary.contains("Pasos: 2 de 4"))
        assertTrue(summary.contains("✓ ${DeliveryModeMath.stepText(DeliveryStep.NETWORK)}"))
        assertTrue(summary.contains("· ${DeliveryModeMath.stepText(DeliveryStep.CAST)}"))
        assertTrue(summary.contains("Notas: Dejar el mando"))
    }

    @Test
    fun `un dato vacio se ve como sin dato`() {
        val summary = DeliveryModeMath.summary(
            fields = DeliveryFields(client = "  "),
            done = emptySet(),
            dateLabel = "14 dic 2026",
        )

        assertTrue(summary.contains("Cliente: sin dato"))
        assertTrue(summary.contains("Notas: sin dato"))
    }

    @Test
    fun `el QR admite hasta su capacidad y no mas`() {
        assertTrue(DeliveryModeMath.fitsQr("a".repeat(DeliveryModeMath.QR_MAX_BYTES)))
        assertFalse(DeliveryModeMath.fitsQr("a".repeat(DeliveryModeMath.QR_MAX_BYTES + 1)))
        assertTrue(DeliveryModeMath.fitsQr("Entrega de Chromecast"))
    }

    @Test
    fun `el nombre se compara sin tildes ni mayusculas`() {
        assertEquals("ana lopez", DeliveryModeMath.normalizeName("  Ana López "))
        assertEquals(
            DeliveryModeMath.normalizeName("ANA LOPEZ"),
            DeliveryModeMath.normalizeName("Ana López"),
        )
    }
}
