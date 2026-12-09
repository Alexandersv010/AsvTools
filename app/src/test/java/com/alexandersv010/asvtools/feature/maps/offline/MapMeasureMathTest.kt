package com.alexandersv010.asvtools.feature.maps.offline

import com.alexandersv010.asvtools.feature.maps.coordinates.LatLon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MapMeasureMathTest {

    @Test
    fun `sin puntos la distancia es cero`() {
        assertEquals(0.0, totalDistanceMeters(emptyList()), 0.0)
    }

    @Test
    fun `un solo punto no tiene distancia`() {
        assertEquals(0.0, totalDistanceMeters(listOf(LatLon(40.0, -3.0))), 0.0)
    }

    @Test
    fun `distancia de un grado de latitud`() {
        val distance = totalDistanceMeters(
            listOf(LatLon(0.0, 0.0), LatLon(1.0, 0.0)),
        )
        assertEquals(111_195.0, distance, 200.0)
    }

    @Test
    fun `la distancia suma todos los tramos`() {
        val points = listOf(
            LatLon(0.0, 0.0),
            LatLon(0.0, 0.001),
            LatLon(0.001, 0.001),
        )
        val distance = totalDistanceMeters(points)
        assertEquals(222.4, distance, 2.0)
    }

    @Test
    fun `un punto invalido anula la distancia`() {
        val points = listOf(LatLon(0.0, 0.0), LatLon(Double.NaN, 0.0))
        assertEquals(0.0, totalDistanceMeters(points), 0.0)
    }

    @Test
    fun `menos de tres puntos no tienen superficie`() {
        val points = listOf(LatLon(0.0, 0.0), LatLon(0.0, 0.001))
        assertEquals(0.0, polygonAreaSquareMeters(points), 0.0)
    }

    @Test
    fun `area de un cuadrado pequeno`() {
        val points = listOf(
            LatLon(40.0, -3.0),
            LatLon(40.0, -2.999),
            LatLon(40.001, -2.999),
            LatLon(40.001, -3.0),
        )
        val area = polygonAreaSquareMeters(points)
        assertEquals(9_482.0, area, 120.0)
    }

    @Test
    fun `el orden inverso da la misma area`() {
        val points = listOf(
            LatLon(40.0, -3.0),
            LatLon(40.0, -2.999),
            LatLon(40.001, -2.999),
            LatLon(40.001, -3.0),
        )
        val forward = polygonAreaSquareMeters(points)
        val reverse = polygonAreaSquareMeters(points.reversed())
        assertEquals(forward, reverse, 0.001)
    }

    @Test
    fun `area de un triangulo`() {
        val points = listOf(
            LatLon(0.0, 0.0),
            LatLon(0.0, 0.01),
            LatLon(0.01, 0.0),
        )
        val area = polygonAreaSquareMeters(points)
        assertEquals(618_216.0, area, 2_000.0)
    }

    @Test
    fun `un punto invalido anula la superficie`() {
        val points = listOf(
            LatLon(0.0, 0.0),
            LatLon(0.0, 0.01),
            LatLon(91.0, 0.0),
        )
        assertEquals(0.0, polygonAreaSquareMeters(points), 0.0)
    }

    @Test
    fun `valida latitud y longitud`() {
        assertTrue(isValidMeasurePoint(LatLon(0.0, 0.0)))
        assertTrue(isValidMeasurePoint(LatLon(-90.0, 180.0)))
        assertFalse(isValidMeasurePoint(LatLon(90.1, 0.0)))
        assertFalse(isValidMeasurePoint(LatLon(0.0, -180.1)))
        assertFalse(isValidMeasurePoint(LatLon(Double.POSITIVE_INFINITY, 0.0)))
    }

    @Test
    fun `formato de distancia en metros`() {
        assertEquals("950 m", formatMeasureDistance(950.0))
    }

    @Test
    fun `formato de distancia en kilometros`() {
        assertEquals("1,50 km", formatMeasureDistance(1_500.0))
    }

    @Test
    fun `formato de distancia invalida`() {
        assertEquals("—", formatMeasureDistance(-1.0))
        assertEquals("—", formatMeasureDistance(Double.NaN))
    }

    @Test
    fun `formato de superficie en metros cuadrados`() {
        assertEquals("5000 m²", formatMeasureArea(5_000.0))
    }

    @Test
    fun `formato de superficie en hectareas`() {
        assertEquals("2,50 ha", formatMeasureArea(25_000.0))
    }

    @Test
    fun `formato de superficie en kilometros cuadrados`() {
        assertEquals("2,50 km²", formatMeasureArea(2_500_000.0))
    }

    @Test
    fun `formato de superficie invalida`() {
        assertEquals("—", formatMeasureArea(-0.1))
    }
}
