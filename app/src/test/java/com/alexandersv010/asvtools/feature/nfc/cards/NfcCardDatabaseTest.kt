package com.alexandersv010.asvtools.feature.nfc.cards

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
}
