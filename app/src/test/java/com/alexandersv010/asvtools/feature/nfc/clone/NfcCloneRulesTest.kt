package com.alexandersv010.asvtools.feature.nfc.clone

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Validaciones de la copia NDEF entre etiquetas. */
class NfcCloneRulesTest {

    @Test
    fun `el origen debe tener NDEF no vacio y con tamano razonable`() {
        assertNull(NfcCloneRules.validateSource(hasNdef = true, messageBytes = 128))
        assertEquals(NfcCloneSourceError.NO_NDEF, NfcCloneRules.validateSource(false, 128))
        assertEquals(NfcCloneSourceError.EMPTY_MESSAGE, NfcCloneRules.validateSource(true, 0))
        assertEquals(
            NfcCloneSourceError.TOO_LARGE,
            NfcCloneRules.validateSource(true, NfcCloneRules.MAX_SOURCE_BYTES + 1),
        )
    }

    @Test
    fun `el destino debe tener capacidad suficiente`() {
        assertTrue(NfcCloneRules.fitsTarget(messageBytes = 128, targetMaxSize = 128))
        assertTrue(NfcCloneRules.fitsTarget(128, 256))
        assertFalse(NfcCloneRules.fitsTarget(128, 127))
        assertFalse(NfcCloneRules.fitsTarget(0, 256))
    }

    @Test
    fun `el resumen cuenta registros y bytes`() {
        assertEquals("1 registro · 128 bytes", NfcCloneRules.summary(1, 128))
        assertEquals("3 registros · 256 bytes", NfcCloneRules.summary(3, 256))
        assertEquals("0 registros · 0 bytes", NfcCloneRules.summary(0, 0))
    }
}
