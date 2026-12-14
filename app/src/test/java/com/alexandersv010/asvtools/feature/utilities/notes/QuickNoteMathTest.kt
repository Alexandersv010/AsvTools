package com.alexandersv010.asvtools.feature.utilities.notes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lógica de notas: etiquetas, búsqueda y orden. */
class QuickNoteMathTest {

    private fun note(
        id: Long = 1L,
        title: String = "",
        body: String = "",
        tags: List<String> = emptyList(),
        pinned: Boolean = false,
        updatedAt: Long = 0L,
    ) = QuickNote(
        id = id,
        title = title,
        body = body,
        tags = tags,
        pinned = pinned,
        createdAt = 0L,
        updatedAt = updatedAt,
    )

    @Test
    fun `las etiquetas se limpian, se pasan a minusculas y no se repiten`() {
        val tags = QuickNoteMath.parseTags(" Casa, trabajo ,CASA,  , compras ")

        assertEquals(listOf("casa", "trabajo", "compras"), tags)
    }

    @Test
    fun `las etiquetas se guardan separadas por comas`() {
        assertEquals("casa,trabajo", QuickNoteMath.joinTags(listOf("casa", "trabajo")))
    }

    @Test
    fun `la busqueda ignora tildes y mayusculas`() {
        val item = note(title = "Presupuesto del salón", tags = listOf("casa"))

        assertTrue(QuickNoteMath.matches(item, "SALON"))
        assertTrue(QuickNoteMath.matches(item, "presupuesto"))
        assertTrue(QuickNoteMath.matches(item, "casa"))
    }

    @Test
    fun `el filtro por etiqueta quita las demas notas`() {
        val notes = listOf(
            note(id = 1, title = "Uno", tags = listOf("casa")),
            note(id = 2, title = "Dos", tags = listOf("trabajo")),
        )

        val visible = QuickNoteMath.visible(notes, query = "", tag = "casa")

        assertEquals(1, visible.size)
        assertEquals("Uno", visible.first().title)
    }

    @Test
    fun `las fijadas van antes que las demas`() {
        val olderPinned = note(id = 1, title = "Fija", pinned = true, updatedAt = 10L)
        val newer = note(id = 2, title = "Nueva", updatedAt = 99L)

        val sorted = listOf(newer, olderPinned).sortedWith { first, second ->
            QuickNoteMath.compare(first, second)
        }

        assertEquals(listOf("Fija", "Nueva"), sorted.map { note -> note.title })
    }

    @Test
    fun `sin titulo se usa la primera linea del texto`() {
        val item = note(body = "Primera línea\nSegunda")

        assertEquals("Primera línea", QuickNoteMath.displayTitle(item))
    }

    @Test
    fun `las etiquetas de todas las notas salen sin repetir y ordenadas`() {
        val notes = listOf(
            note(id = 1, tags = listOf("trabajo", "casa")),
            note(id = 2, tags = listOf("casa")),
        )

        assertEquals(listOf("casa", "trabajo"), QuickNoteMath.allTags(notes))
    }
}
