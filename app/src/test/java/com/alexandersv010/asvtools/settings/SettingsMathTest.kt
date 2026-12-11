package com.alexandersv010.asvtools.settings

import org.junit.Assert.assertEquals
import org.junit.Test

/** Ajustes generales: escala de letra y formato de caché. */
class SettingsMathTest {

    @Test
    fun `sin valor guardado la letra es normal`() {
        assertEquals(1.0f, SettingsMath.clampFontScale(null), 0.001f)
    }

    @Test
    fun `una escala valida se conserva`() {
        assertEquals(1.15f, SettingsMath.clampFontScale(1.15f), 0.001f)
        assertEquals(1.3f, SettingsMath.clampFontScale(1.3f), 0.001f)
    }

    @Test
    fun `una escala fuera de rango se limita`() {
        assertEquals(1.0f, SettingsMath.clampFontScale(0.5f), 0.001f)
        assertEquals(1.3f, SettingsMath.clampFontScale(2.0f), 0.001f)
    }

    @Test
    fun `una escala no numerica cae en normal`() {
        assertEquals(1.0f, SettingsMath.clampFontScale(Float.NaN), 0.001f)
    }

    @Test
    fun `la opcion mas cercana se elige bien`() {
        assertEquals(FontScaleOption.NORMAL, SettingsMath.optionFor(1.02f))
        assertEquals(FontScaleOption.LARGE, SettingsMath.optionFor(1.14f))
        assertEquals(FontScaleOption.XLARGE, SettingsMath.optionFor(1.28f))
    }

    @Test
    fun `el tamano de cache se formatea en B KB y MB`() {
        assertEquals("0 B", SettingsMath.formatBytes(0))
        assertEquals("512 B", SettingsMath.formatBytes(512))
        assertEquals("1.5 KB", SettingsMath.formatBytes(1536))
        assertEquals("2.0 MB", SettingsMath.formatBytes(2L * 1024 * 1024))
    }
}
