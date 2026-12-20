package com.alexandersv010.asvtools.feature.nfc.cards

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NfcCardDatabaseTest {

    @Test
    fun `la base tiene familias distintas y completas`() {
        val cards = NfcCardDatabase.cards
        assertTrue(cards.size >= 12)
        assertEquals(cards.size, cards.map { card -> card.id }.distinct().size)
        cards.forEach { card ->
            assertTrue(card.name.isNotBlank())
            assertTrue(card.standard.isNotBlank())
            assertTrue(card.frequency.isNotBlank())
            assertTrue(card.whatIs.isNotBlank())
            assertTrue(card.phoneReadDetail.isNotBlank())
            assertTrue(card.risks.isNotBlank())
        }
    }

    @Test
    fun `una consulta vacia devuelve todas las familias`() {
        assertEquals(NfcCardDatabase.cards, NfcCardDatabase.search(""))
        assertEquals(NfcCardDatabase.cards, NfcCardDatabase.search("   "))
    }

    @Test
    fun `busca por nombre sin distinguir mayusculas ni tildes`() {
        val results = NfcCardDatabase.search("mifare")
        val names = results.map { card -> card.name }
        assertTrue(names.any { name -> "Classic 1K" in name })
        assertTrue(names.any { name -> "DESFire" in name })
        assertTrue(NfcCardDatabase.search("desfire").any { card -> card.id == "mifare-desfire" })
        assertTrue(NfcCardDatabase.search("FELICA").any { card -> card.id == "felica" })
    }

    @Test
    fun `busca por ATQA y SAK en hex con o sin 0x y en orden invertido`() {
        assertTrue(NfcCardDatabase.search("0x0004").any { card -> card.id == "mifare-classic-1k" })
        assertTrue(NfcCardDatabase.search("0004").any { card -> card.id == "mifare-classic-1k" })
        assertTrue(NfcCardDatabase.search("0400").any { card -> card.id == "mifare-classic-1k" })
        assertTrue(NfcCardDatabase.search("0x0344").any { card -> card.id == "mifare-desfire" })
        assertTrue(NfcCardDatabase.search("0x08").any { card -> card.id == "mifare-classic-1k" })
        assertTrue(NfcCardDatabase.search("0x20").any { card -> card.id == "mifare-desfire" })
    }

    @Test
    fun `busca por estandar y frecuencia`() {
        assertTrue(NfcCardDatabase.search("iso 15693").any { card -> card.id == "icode-slix" })
        assertTrue(NfcCardDatabase.search("15693").any { card -> card.id == "iso15693-generic" })
        assertTrue(NfcCardDatabase.search("14443-b").any { card -> card.id == "iso14443b" })
        assertTrue(NfcCardDatabase.search("18092").any { card -> card.id == "felica" })
        assertTrue(NfcCardDatabase.search("125 khz").any { card -> card.id == "lf-125khz" })
        assertTrue(NfcCardDatabase.search("13,56").isNotEmpty())
    }

    @Test
    fun `la tarjeta de 125 kHz indica que el movil no puede leerla`() {
        val card = NfcCardDatabase.cards.first { it.id == "lf-125khz" }
        assertEquals(NfcPhoneSupport.NO, card.phoneSupport)
        assertTrue(card.phoneReadDetail.contains("13,56"))
    }

    @Test
    fun `devuelve vacio si nada coincide`() {
        assertTrue(NfcCardDatabase.search("zzzz-no-existe").isEmpty())
        assertFalse(NfcCardDatabase.search("mifare").isEmpty())
    }

    @Test
    fun `identifica la familia por ATQA y SAK en los dos ordenes de bytes`() {
        // MIFARE Classic 1K: ATQA 0x0004 y SAK 0x08.
        assertEquals(
            "mifare-classic-1k",
            NfcCardDatabase.identify(byteArrayOf(0x04, 0x00), 0x08, listOf("NfcA"))?.id,
        )
        assertEquals(
            "mifare-classic-1k",
            NfcCardDatabase.identify(byteArrayOf(0x00, 0x04), 0x08, listOf("NfcA"))?.id,
        )
        // MIFARE DESFire: ATQA 0x0344 y SAK 0x20.
        assertEquals(
            "mifare-desfire",
            NfcCardDatabase.identify(byteArrayOf(0x44, 0x03), 0x20, listOf("NfcA", "IsoDep"))?.id,
        )
        // Ultralight y NTAG comparten ATQA 0x0044 y SAK 0x00.
        val type2 = NfcCardDatabase.identify(byteArrayOf(0x44, 0x00), 0x00, listOf("NfcA"))
        assertTrue(type2?.id in setOf("mifare-ultralight", "ntag21x"))
        // La tarjeta bancaria EMV usa ATQA 0x0004 y SAK 0x20.
        assertEquals(
            "emv-payment",
            NfcCardDatabase.identify(byteArrayOf(0x04, 0x00), 0x20, listOf("NfcA", "IsoDep"))?.id,
        )
    }

    @Test
    fun `identifica por tecnologia cuando no hay ATQA`() {
        assertEquals("felica", NfcCardDatabase.identify(null, null, listOf("NfcF"))?.id)
        assertEquals(
            "iso15693-generic",
            NfcCardDatabase.identify(null, null, listOf("NfcV"))?.id,
        )
        assertEquals("iso14443b", NfcCardDatabase.identify(null, null, listOf("NfcB"))?.id)
        assertNull(NfcCardDatabase.identify(null, null, listOf("NfcA")))
    }
}
