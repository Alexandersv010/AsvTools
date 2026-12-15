package com.alexandersv010.asvtools.core.tools

import org.junit.Assert.assertEquals
import org.junit.Test

/** Favoritas del hub: añadir, quitar, tope de cuatro y saneado. */
class HubFavoritesMathTest {

    private val available = listOf("a", "b", "c", "d", "e", "f")

    @Test
    fun `anadir una favorita la deja al final`() {
        assertEquals(listOf("a"), HubFavoritesMath.toggle(emptyList(), "a"))
        assertEquals(listOf("a", "b"), HubFavoritesMath.toggle(listOf("a"), "b"))
    }

    @Test
    fun `quitar una favorita la elimina sin tocar las demas`() {
        assertEquals(listOf("a", "c"), HubFavoritesMath.toggle(listOf("a", "b", "c"), "b"))
    }

    @Test
    fun `al llegar a cuatro la quinta sustituye a la mas antigua`() {
        val four = listOf("a", "b", "c", "d")
        assertEquals(
            listOf("b", "c", "d", "e"),
            HubFavoritesMath.toggle(four, "e"),
        )
        assertEquals(HubFavoritesMath.MAX_FAVORITES, HubFavoritesMath.toggle(four, "e").size)
    }

    @Test
    fun `serializar y parsear conserva orden y descarta desconocidas o repetidas`() {
        val saved = HubFavoritesMath.serialize(listOf("b", "a", "d"))
        assertEquals(listOf("b", "a", "d"), HubFavoritesMath.parse(saved, available))
        assertEquals(
            listOf("b", "a"),
            HubFavoritesMath.parse("b,a,NO_EXISTE,b", available),
        )
        assertEquals(emptyList<String>(), HubFavoritesMath.parse(null, available))
        assertEquals(emptyList<String>(), HubFavoritesMath.parse("", available))
    }

    @Test
    fun `si se guardan mas de cuatro se quedan las mas recientes`() {
        val parsed = HubFavoritesMath.parse("a,b,c,d,e,f", available)
        assertEquals(listOf("c", "d", "e", "f"), parsed)
    }
}
