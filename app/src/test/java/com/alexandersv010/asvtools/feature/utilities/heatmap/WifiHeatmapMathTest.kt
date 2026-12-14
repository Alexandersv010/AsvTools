package com.alexandersv010.asvtools.feature.utilities.heatmap

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Cortes de señal, resumen y celdas del mapa de calor. */
class WifiHeatmapMathTest {

    private fun point(
        id: Long = 1L,
        label: String = "Salón",
        cellX: Int = 0,
        cellY: Int = 0,
        rssi: Int = -50,
    ) = HeatPoint(
        id = id,
        label = label,
        cellX = cellX,
        cellY = cellY,
        rssiDbm = rssi,
        measuredAt = 0L,
    )

    @Test
    fun `los cortes de senal son los mismos que en la leyenda`() {
        assertEquals(WifiSignalLevel.GOOD, WifiHeatmapMath.levelFor(-55))
        assertEquals(WifiSignalLevel.GOOD, WifiHeatmapMath.levelFor(-60))
        assertEquals(WifiSignalLevel.FAIR, WifiHeatmapMath.levelFor(-65))
        assertEquals(WifiSignalLevel.POOR, WifiHeatmapMath.levelFor(-75))
        assertEquals(WifiSignalLevel.VERY_POOR, WifiHeatmapMath.levelFor(-85))
    }

    @Test
    fun `la media de los puntos es entera`() {
        val points = listOf(point(rssi = -50), point(id = 2, rssi = -70))

        assertEquals(-60, WifiHeatmapMath.average(points))
        assertNull(WifiHeatmapMath.average(emptyList()))
    }

    @Test
    fun `las zonas flojas salen de la peor a la mejor`() {
        val points = listOf(
            point(id = 1, label = "Salón", rssi = -55),
            point(id = 2, label = "Cocina", rssi = -72),
            point(id = 3, label = "Dormitorio", rssi = -84),
        )

        val weak = WifiHeatmapMath.weakPoints(points)

        assertEquals(listOf("Dormitorio", "Cocina"), weak.map { point -> point.label })
    }

    @Test
    fun `sin zonas flojas no hay aviso`() {
        assertTrue(WifiHeatmapMath.weakPoints(listOf(point(rssi = -60))).isEmpty())
    }

    @Test
    fun `la cuadricula tiene cinco columnas y siete filas`() {
        assertTrue(WifiHeatmapMath.isValidCell(0, 0))
        assertTrue(WifiHeatmapMath.isValidCell(4, 6))
        assertFalse(WifiHeatmapMath.isValidCell(5, 0))
        assertFalse(WifiHeatmapMath.isValidCell(0, 7))
        assertFalse(WifiHeatmapMath.isValidCell(-1, 2))
    }

    @Test
    fun `un punto ocupa su celda`() {
        val points = listOf(point(id = 7, label = "Cocina", cellX = 2, cellY = 3))

        assertEquals(7L, WifiHeatmapMath.pointAt(points, 2, 3)?.id)
        assertNull(WifiHeatmapMath.pointAt(points, 0, 0))
    }

    @Test
    fun `la lectura se limita a un rango creible`() {
        assertEquals(-100, WifiHeatmapMath.clampRssi(-120))
        assertEquals(-30, WifiHeatmapMath.clampRssi(-10))
        assertEquals(-67, WifiHeatmapMath.clampRssi(-67))
    }

    @Test
    fun `la diferencia entre el mejor y el peor punto`() {
        val points = listOf(point(rssi = -55), point(id = 2, rssi = -81))

        assertEquals(26, WifiHeatmapMath.spreadDbm(points))
        assertNull(WifiHeatmapMath.spreadDbm(listOf(point())))
    }

    @Test
    fun `un punto sin nombre se llama Punto`() {
        assertEquals("Punto", WifiHeatmapMath.cleanLabel("   "))
        assertEquals("Cocina", WifiHeatmapMath.cleanLabel(" Cocina "))
    }
}
