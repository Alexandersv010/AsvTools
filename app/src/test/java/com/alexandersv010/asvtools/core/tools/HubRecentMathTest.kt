package com.alexandersv010.asvtools.core.tools

import org.junit.Assert.assertEquals
import org.junit.Test

/** Recientes del hub: secciones válidas, títulos repetidos y tope de tres. */
class HubRecentMathTest {

    private val valid = setOf("NETWORK_TOOLS", "SYSTEM", "STLS")

    @Test
    fun `descarta entradas sin seccion valida`() {
        val picked = HubRecentMath.pick(
            entries = listOf(
                HubRecentSource("Carga", "SYSTEM"),
                HubRecentSource("Vieja", "NO_EXISTE"),
                HubRecentSource("Sin sección", ""),
            ),
            validSections = valid,
        )
        assertEquals(listOf("Carga"), picked.map { it.title })
    }

    @Test
    fun `quita titulos repetidos y conserva el orden del historial`() {
        val picked = HubRecentMath.pick(
            entries = listOf(
                HubRecentSource("Carga", "SYSTEM"),
                HubRecentSource("Carga", "SYSTEM"),
                HubRecentSource("Visor STL", "STLS"),
            ),
            validSections = valid,
        )
        assertEquals(listOf("Carga", "Visor STL"), picked.map { it.title })
    }

    @Test
    fun `deja como maximo tres y descarta titulos vacios`() {
        val picked = HubRecentMath.pick(
            entries = listOf(
                HubRecentSource("Uno", "SYSTEM"),
                HubRecentSource("  ", "SYSTEM"),
                HubRecentSource("Dos", "NETWORK_TOOLS"),
                HubRecentSource("Tres", "STLS"),
                HubRecentSource("Cuatro", "SYSTEM"),
            ),
            validSections = valid,
        )
        assertEquals(3, picked.size)
        assertEquals(listOf("Uno", "Dos", "Tres"), picked.map { it.title })
    }
}
