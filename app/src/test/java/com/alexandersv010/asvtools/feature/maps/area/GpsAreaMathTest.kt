package com.alexandersv010.asvtools.feature.maps.area

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GpsAreaMathTest {

    private fun square(sideM: Double, accuracy: Double = 3.0, centerLat: Double = 0.0): List<GeoAreaPoint> {
        val dLat = sideM / 111_194.9
        val dLon = sideM / (111_320.0 * Math.cos(Math.toRadians(centerLat)))
        return listOf(
            GeoAreaPoint(centerLat, 0.0, accuracy),
            GeoAreaPoint(centerLat, dLon, accuracy),
            GeoAreaPoint(centerLat + dLat, dLon, accuracy),
            GeoAreaPoint(centerLat + dLat, 0.0, accuracy),
        )
    }

    @Test
    fun `calcula superficie y perimetro de un cuadrado de cien metros`() {
        val result = GpsAreaMath.calculate(square(100.0))
        assertEquals(10_000.0, result.areaM2, 40.0)
        assertEquals(400.0, result.perimeterM, 1.5)
    }

    @Test
    fun `con menos de tres puntos no hay superficie ni perimetro`() {
        val points = square(50.0).take(2)
        assertEquals(0.0, GpsAreaMath.areaM2(points), 0.0)
        assertEquals(0.0, GpsAreaMath.perimeterM(points), 0.0)
    }

    @Test
    fun `area en hectareas y acres`() {
        val result = GpsAreaMath.calculate(square(100.0))
        assertEquals(1.0, result.areaHectares, 0.005)
        assertEquals(2.47, result.areaAcres, 0.02)
    }

    @Test
    fun `avisa en parcela pequena con precision mala`() {
        val poor = square(10.0, accuracy = 8.0)
        assertTrue(GpsAreaMath.hasSmallPlotWarning(poor))
        val good = square(10.0, accuracy = 2.0)
        assertFalse(GpsAreaMath.hasSmallPlotWarning(good))
    }

    @Test
    fun `no avisa en parcelas grandes`() {
        val large = square(100.0, accuracy = 12.0)
        assertFalse(GpsAreaMath.hasSmallPlotWarning(large))
    }

    @Test
    fun `avisa con triangulo pequeno aunque la precision sea buena`() {
        val triangle = listOf(
            GeoAreaPoint(0.0, 0.0, 2.0),
            GeoAreaPoint(0.0, 0.0003, 2.0),
            GeoAreaPoint(0.0003, 0.0, 2.0),
        )
        assertTrue(GpsAreaMath.hasSmallPlotWarning(triangle))
    }
}
