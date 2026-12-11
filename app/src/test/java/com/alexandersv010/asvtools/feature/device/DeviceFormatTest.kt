package com.alexandersv010.asvtools.feature.device

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Formato de bytes, porcentajes y datos del sistema. */
class DeviceFormatTest {

    @Test
    fun `los bytes usan la unidad adecuada`() {
        assertEquals("512 B", formatDeviceBytes(512))
        assertEquals("2 kB", formatDeviceBytes(2_048))
        assertEquals("1,5 MB", formatDeviceBytes(1_572_864))
        assertEquals("1,5 GB", formatDeviceBytes(1_610_612_736))
    }

    @Test
    fun `el porcentaje se limita a cero y cien`() {
        assertEquals(12, percentOf(25, 200))
        assertEquals(0, percentOf(10, 0))
        assertEquals(100, percentOf(300, 100))
    }

    @Test
    fun `la fraccion usada resta el espacio libre`() {
        assertEquals(0.75f, usedFraction(200, 50), 0.0001f)
        assertEquals(0f, usedFraction(0, 0), 0.0001f)
    }

    @Test
    fun `las frecuencias se muestran en GHz o MHz`() {
        assertEquals("2,4 GHz", formatFrequencyMhz(2_400_000))
        assertEquals("800 MHz", formatFrequencyMhz(800_000))
        assertEquals("1,8 GHz", formatFrequencyMhz(1_800_000))
        assertEquals("No disponible", formatFrequencyMhz(0))
    }

    @Test
    fun `la densidad incluye su grupo`() {
        assertEquals("420 dpi (xxhdpi)", formatDensity(420))
        assertEquals("No disponible", formatDensity(0))
    }

    @Test
    fun `la resolucion vacia se marca como no disponible`() {
        assertEquals("1080 × 2400 px", formatResolution(1_080, 2_400))
        assertEquals("No disponible", formatResolution(0, 2_400))
    }

    @Test
    fun `la version de Android lleva la API`() {
        assertEquals("Android 14 (API 34)", formatAndroidVersion("14", 34))
    }

    @Test
    fun `el texto de no disponible explica el motivo`() {
        assertTrue(unavailable("requiere Android 14").contains("requiere Android 14"))
    }

    @Test
    fun `las operaciones por segundo se abrevian`() {
        assertEquals("12,4 M ops/s", formatOpsPerSecond(12_400_000.0))
        assertEquals("850 ops/s", formatOpsPerSecond(850.0))
    }

    @Test
    fun `el tamano del APK vacio no se inventa`() {
        assertEquals("No disponible", formatApkSize(0))
        assertEquals("2,0 MB", formatApkSize(2_097_152))
    }
}
