package com.alexandersv010.asvtools.core.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Temas de la app: valores guardados, migración desde el tema antiguo y respaldo. */
class ThemeModeTest {

    @Test
    fun `sin valor guardado el tema por defecto es Cristal`() {
        assertEquals(ThemeMode.CRISTAL, ThemeMode.fromStorageValue(null))
        assertEquals(ThemeMode.CRISTAL, ThemeMode.DEFAULT)
    }

    @Test
    fun `los tres temas se guardan y se leen con su nombre`() {
        ThemeMode.entries.forEach { mode ->
            assertEquals(mode, ThemeMode.fromStorageValue(mode.storageValue))
        }
    }

    @Test
    fun `el tema claro antiguo pasa a Luz y el oscuro y sistema a Cristal`() {
        assertEquals(ThemeMode.LUZ, ThemeMode.fromStorageValue("LIGHT"))
        assertEquals(ThemeMode.CRISTAL, ThemeMode.fromStorageValue("DARK"))
        assertEquals(ThemeMode.CRISTAL, ThemeMode.fromStorageValue("SYSTEM"))
    }

    @Test
    fun `un valor desconocido cae en Cristal`() {
        assertEquals(ThemeMode.CRISTAL, ThemeMode.fromStorageValue("NOCTURNO"))
        assertEquals(ThemeMode.CRISTAL, ThemeMode.fromStorageValue(""))
    }

    @Test
    fun `solo Luz es un tema claro`() {
        assertFalse(ThemeMode.LUZ.isDark)
        assertTrue(ThemeMode.CRISTAL.isDark)
        assertTrue(ThemeMode.SERENO.isDark)
    }
}
