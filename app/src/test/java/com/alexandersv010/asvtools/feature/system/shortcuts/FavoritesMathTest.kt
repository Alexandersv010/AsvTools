package com.alexandersv010.asvtools.feature.system.shortcuts

import com.alexandersv010.asvtools.core.tools.ToolId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Favoritas: lectura, orden, alternado y límite de atajos. */
class FavoritesMathTest {

    @Test
    fun `una lista vacía no tiene favoritas`() {
        assertTrue(parseFavoriteIds(emptySet()).isEmpty())
    }

    @Test
    fun `se ignoran nombres desconocidos y repetidos`() {
        val parsed = parseFavoriteIds(
            setOf("NFC", "NO_EXISTE", "NFC", "CODES"),
        )
        assertEquals(listOf(ToolId.NFC, ToolId.CODES), parsed)
    }

    @Test
    fun `las favoritas siguen el orden del hub`() {
        val parsed = parseFavoriteIds(setOf("SYSTEM", "AUDIO", "NFC"))
        assertEquals(listOf(ToolId.NFC, ToolId.AUDIO, ToolId.SYSTEM), parsed)
    }

    @Test
    fun `alternar añade y quita sin perder el orden`() {
        val added = toggledFavorites(listOf(ToolId.NFC), ToolId.SYSTEM)
        assertEquals(listOf(ToolId.NFC, ToolId.SYSTEM), added)

        val removed = toggledFavorites(added, ToolId.NFC)
        assertEquals(listOf(ToolId.SYSTEM), removed)
    }

    @Test
    fun `los atajos y el widget usan como mucho cuatro`() {
        val many = listOf(
            ToolId.NETWORK_TOOLS,
            ToolId.NFC,
            ToolId.CODES,
            ToolId.TEXT_TOOLS,
            ToolId.BLUETOOTH,
        )
        assertEquals(4, shortcutFavorites(many).size)
        assertEquals(4, widgetFavorites(many).size)
        assertEquals(MAX_DYNAMIC_SHORTCUTS, shortcutFavorites(many).size)
    }
}
