package com.alexandersv010.asvtools.core.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Recientes persistentes: tope de tres, sin repetir, solo claves válidas y formato estable. */
class HubRecentToolsMathTest {

    private val valid = setOf("NETWORK_TOOLS:1", "SYSTEM:2", "STLS:3", "CODES:4")

    @Test
    fun `la herramienta abierta pasa al principio y no se repite`() {
        val current = listOf(
            RecentTool("NETWORK_TOOLS:1", 300L),
            RecentTool("SYSTEM:2", 200L),
        )
        val updated = HubRecentToolsMath.record(current, "SYSTEM:2", 400L, valid)
        assertEquals(listOf("SYSTEM:2", "NETWORK_TOOLS:1"), updated.map { it.key })
        assertEquals(400L, updated.first().openedAt)
    }

    @Test
    fun `deja como maximo tres y descarta claves desconocidas`() {
        val current = listOf(
            RecentTool("NETWORK_TOOLS:1", 400L),
            RecentTool("SYSTEM:2", 300L),
            RecentTool("NO_EXISTE", 350L),
            RecentTool("STLS:3", 200L),
        )
        val updated = HubRecentToolsMath.record(current, "CODES:4", 500L, valid)
        assertEquals(listOf("CODES:4", "NETWORK_TOOLS:1", "SYSTEM:2"), updated.map { it.key })
    }

    @Test
    fun `parsea el texto guardado y descarta lineas invalidas y repetidas`() {
        val raw = listOf(
            "SYSTEM:2|200",
            "NO_EXISTE|999",
            "NETWORK_TOOLS:1|300",
            "SYSTEM:2|250",
            "roto",
            "CODES:4|abc",
        ).joinToString("\n")
        val parsed = HubRecentToolsMath.parse(raw, valid)
        assertEquals(listOf("NETWORK_TOOLS:1", "SYSTEM:2"), parsed.map { it.key })
        assertEquals(listOf(300L, 250L), parsed.map { it.openedAt })
    }

    @Test
    fun `serializar y parsear conservan clave y hora`() {
        val entries = listOf(
            RecentTool("NETWORK_TOOLS:1", 1_700_000_000_000L),
            RecentTool("SYSTEM:2", 1_699_999_999_000L),
        )
        val roundTrip = HubRecentToolsMath.parse(HubRecentToolsMath.serialize(entries), valid)
        assertEquals(entries, roundTrip)
    }

    @Test
    fun `sin historial o con texto vacio no hay recientes`() {
        assertTrue(HubRecentToolsMath.parse(null, valid).isEmpty())
        assertTrue(HubRecentToolsMath.parse("", valid).isEmpty())
        assertTrue(HubRecentToolsMath.parse("   ", valid).isEmpty())
    }
}
