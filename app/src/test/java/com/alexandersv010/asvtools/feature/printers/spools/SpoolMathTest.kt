package com.alexandersv010.asvtools.feature.printers.spools

import com.alexandersv010.asvtools.feature.printers.gcode.FilamentMaterial
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Pruebas del cálculo de filamento restante y de la validación de una bobina. */
class SpoolMathTest {

    @Test
    fun `el porcentaje restante se calcula sobre el peso inicial`() {
        assertEquals(50.0, SpoolMath.remainingPercent(500.0, 1000.0), 1e-9)
        assertEquals(100.0, SpoolMath.remainingPercent(1200.0, 1000.0), 1e-9)
        assertEquals(0.0, SpoolMath.remainingPercent(0.0, 1000.0), 1e-9)
        assertEquals(0.0, SpoolMath.remainingPercent(500.0, 0.0), 1e-9)
        assertEquals(0.0, SpoolMath.remainingPercent(-10.0, 1000.0), 1e-9)
    }

    @Test
    fun `restar consumo descuenta gramos y nunca baja de cero`() {
        assertEquals(750.0, SpoolMath.afterConsumption(1000.0, 250.0), 1e-9)
        assertEquals(0.0, SpoolMath.afterConsumption(100.0, 250.0), 1e-9)
        assertEquals(1000.0, SpoolMath.afterConsumption(1000.0, 0.0), 1e-9)
        assertEquals(1000.0, SpoolMath.afterConsumption(1000.0, -15.0), 1e-9)
        assertEquals(0.0, SpoolMath.afterConsumption(0.0, 10.0), 1e-9)
    }

    @Test
    fun `acepta numeros con coma o punto`() {
        assertEquals(1.75, SpoolMath.parseNumber("1,75")!!, 1e-9)
        assertEquals(1.75, SpoolMath.parseNumber(" 1.75 ")!!, 1e-9)
        assertNull(SpoolMath.parseNumber(""))
        assertNull(SpoolMath.parseNumber("abc"))
    }

    @Test
    fun `normaliza el color hexadecimal a seis digitos`() {
        assertEquals("FFAABB", SpoolMath.normalizeColorHex("#ffaabb"))
        assertEquals("AABBCC", SpoolMath.normalizeColorHex("abc"))
        assertEquals("112233", SpoolMath.normalizeColorHex(" 112233 "))
        assertNull(SpoolMath.normalizeColorHex("GGGGGG"))
        assertNull(SpoolMath.normalizeColorHex("12345"))
        assertEquals(0xFFFFAABBL, SpoolMath.colorArgb("#FFAABB")!!)
        assertNull(SpoolMath.colorArgb("zzz"))
    }

    @Test
    fun `normaliza la fecha de compra a formato ISO`() {
        assertEquals("2026-01-15", SpoolMath.normalizePurchaseDate("2026-01-15"))
        assertEquals("2026-01-15", SpoolMath.normalizePurchaseDate("15/01/2026"))
        assertEquals("2026-01-15", SpoolMath.normalizePurchaseDate("15-01-2026"))
        assertEquals("", SpoolMath.normalizePurchaseDate("   "))
        assertNull(SpoolMath.normalizePurchaseDate("31/02/2026"))
        assertNull(SpoolMath.normalizePurchaseDate("15/13/2026"))
        assertNull(SpoolMath.normalizePurchaseDate("mañana"))
    }

    @Test
    fun `cada material tiene temperaturas por defecto`() {
        val pla = SpoolMath.defaultTemps(FilamentMaterial.PLA)
        assertEquals(190, pla.nozzleMinC)
        assertEquals(220, pla.nozzleMaxC)
        assertEquals(50, pla.bedMinC)
        assertEquals(60, pla.bedMaxC)

        val petg = SpoolMath.defaultTemps(FilamentMaterial.PETG)
        assertEquals(220, petg.nozzleMinC)
        assertEquals(250, petg.nozzleMaxC)
        assertEquals(70, petg.bedMinC)
        assertEquals(80, petg.bedMaxC)
    }
}
