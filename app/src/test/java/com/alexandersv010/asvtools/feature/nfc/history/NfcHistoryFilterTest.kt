package com.alexandersv010.asvtools.feature.nfc.history

import com.alexandersv010.asvtools.data.local.entity.NfcTagEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NfcHistoryFilterTest {

    private val tags = listOf(
        tag(
            id = 1,
            type = "URI",
            summary = "https://asvtools.example",
            uid = "04:A2:1B:9C",
            content = "UID: 04:A2:1B:9C\n1) URL\n   https://asvtools.example",
        ),
        tag(
            id = 2,
            type = "WIFI",
            summary = "MiRed",
            uid = "04:11:22:33",
            content = "SSID: MiRed\nClave: secreto",
        ),
        tag(
            id = 3,
            type = "TEXT",
            summary = "Café de la esquina",
            uid = "AA:BB:CC:DD",
            content = "Idioma: es\nCafé de la esquina",
        ),
        tag(
            id = 4,
            type = "NOT_NDEF",
            summary = "",
            uid = "01:02:03:04",
            content = "UID: 01:02:03:04\nNDEF: la etiqueta no tiene NDEF",
        ),
    )

    @Test
    fun `una consulta vacia devuelve todo el historial`() {
        assertEquals(tags, filterNfcHistory(tags, ""))
        assertEquals(tags, filterNfcHistory(tags, "   "))
    }

    @Test
    fun `busca por resumen sin distinguir mayusculas ni tildes`() {
        assertEquals(listOf(3L), filterNfcHistory(tags, "cafe").map { it.id })
        assertEquals(listOf(2L), filterNfcHistory(tags, "MIRED").map { it.id })
    }

    @Test
    fun `busca por UID con o sin dos puntos`() {
        assertEquals(listOf(1L), filterNfcHistory(tags, "04a21b9c").map { it.id })
        assertEquals(listOf(1L), filterNfcHistory(tags, "04:A2:1B").map { it.id })
    }

    @Test
    fun `busca por el tipo visible`() {
        assertEquals(listOf(1L), filterNfcHistory(tags, "url").map { it.id })
        assertEquals(listOf(2L), filterNfcHistory(tags, "wifi").map { it.id })
        assertEquals(listOf(4L), filterNfcHistory(tags, "sin ndef").map { it.id })
    }

    @Test
    fun `busca dentro del contenido guardado`() {
        assertEquals(listOf(2L), filterNfcHistory(tags, "secreto").map { it.id })
    }

    @Test
    fun `exige que aparezcan todas las palabras`() {
        assertEquals(listOf(2L), filterNfcHistory(tags, "wifi mired").map { it.id })
        assertTrue(filterNfcHistory(tags, "wifi cafe").isEmpty())
    }

    @Test
    fun `devuelve vacio si nada coincide`() {
        assertTrue(filterNfcHistory(tags, "zzzz-no-existe").isEmpty())
    }

    private fun tag(
        id: Long,
        type: String,
        summary: String,
        uid: String,
        content: String,
    ) = NfcTagEntity(
        id = id,
        timestamp = id,
        type = type,
        summary = summary,
        content = content,
        technologies = "Ndef",
        capacityBytes = 128,
        isWritable = true,
        uid = uid,
    )
}
