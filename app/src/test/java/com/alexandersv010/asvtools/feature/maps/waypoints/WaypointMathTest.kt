package com.alexandersv010.asvtools.feature.maps.waypoints

import com.alexandersv010.asvtools.feature.maps.coordinates.LatLon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WaypointMathTest {

    private fun assertNear(expected: Double, actual: Double, tolerance: Double) {
        assertEquals(expected, actual, tolerance)
    }

    // --- Distancia ----------------------------------------------------------

    @Test
    fun `un grado de longitud en el ecuador son unos 111 km`() {
        val distance = distanceMeters(LatLon(0.0, 0.0), LatLon(0.0, 1.0))
        assertNear(111_194.93, distance, 1.0)
    }

    @Test
    fun `la distancia al mismo punto es cero`() {
        assertEquals(0.0, distanceMeters(LatLon(40.4, -3.7), LatLon(40.4, -3.7)), 0.001)
    }

    @Test
    fun `madrid y barcelona estan a unos 505 km`() {
        val distance = distanceMeters(
            LatLon(40.416775, -3.703790),
            LatLon(41.3874, 2.1686),
        )
        assertNear(505_000.0, distance, 10_000.0)
    }

    @Test
    fun `la distancia es simetrica`() {
        val a = LatLon(51.5007, -0.1246)
        val b = LatLon(48.858370, 2.294481)
        assertEquals(distanceMeters(a, b), distanceMeters(b, a), 0.001)
    }

    // --- Rumbo --------------------------------------------------------------

    @Test
    fun `el rumbo al norte es cero`() {
        assertNear(0.0, bearingDegrees(LatLon(0.0, 0.0), LatLon(1.0, 0.0)), 1e-6)
    }

    @Test
    fun `el rumbo al este es 90 grados`() {
        assertNear(90.0, bearingDegrees(LatLon(0.0, 0.0), LatLon(0.0, 1.0)), 1e-6)
    }

    @Test
    fun `el rumbo al sur es 180 grados`() {
        assertNear(180.0, bearingDegrees(LatLon(1.0, 0.0), LatLon(0.0, 0.0)), 1e-6)
    }

    @Test
    fun `el rumbo al oeste es 270 grados`() {
        assertNear(270.0, bearingDegrees(LatLon(0.0, 0.0), LatLon(0.0, -1.0)), 1e-6)
    }

    @Test
    fun `los puntos cardinales cubren las ocho direcciones`() {
        assertEquals("N", cardinalDirection(0.0))
        assertEquals("NE", cardinalDirection(45.0))
        assertEquals("E", cardinalDirection(90.0))
        assertEquals("SE", cardinalDirection(135.0))
        assertEquals("S", cardinalDirection(180.0))
        assertEquals("SW", cardinalDirection(225.0))
        assertEquals("W", cardinalDirection(270.0))
        assertEquals("NW", cardinalDirection(315.0))
    }

    @Test
    fun `el rumbo se normaliza al rango 0 a 360`() {
        assertEquals("N", cardinalDirection(360.0))
        assertEquals("N", cardinalDirection(-1.0))
    }

    // --- Enlace geo ---------------------------------------------------------

    @Test
    fun `el enlace geo tiene el formato pedido`() {
        assertEquals(
            "geo:0,0?q=40.416775,-3.703790(Casa)",
            geoUri(40.416775, -3.703790, "Casa"),
        )
    }

    @Test
    fun `el enlace geo codifica los espacios`() {
        assertEquals(
            "geo:0,0?q=40.416775,-3.703790(Mi%20casa)",
            geoUri(40.416775, -3.703790, "Mi casa"),
        )
    }

    @Test
    fun `el enlace geo codifica los acentos`() {
        assertEquals(
            "geo:0,0?q=40.416775,-3.703790(Caf%C3%A9)",
            geoUri(40.416775, -3.703790, "Café"),
        )
    }

    @Test
    fun `el enlace geo usa Waypoint si no hay nombre`() {
        assertEquals(
            "geo:0,0?q=40.416775,-3.703790(Waypoint)",
            geoUri(40.416775, -3.703790, "   "),
        )
    }

    // --- Validación ---------------------------------------------------------

    @Test
    fun `el nombre vacio no vale`() {
        assertEquals(WaypointError.EMPTY_NAME, validateWaypoint("   ", 0.0, 0.0))
    }

    @Test
    fun `el nombre demasiado largo no vale`() {
        val name = "a".repeat(WAYPOINT_NAME_MAX_LENGTH + 1)
        assertEquals(WaypointError.NAME_TOO_LONG, validateWaypoint(name, 0.0, 0.0))
    }

    @Test
    fun `la latitud fuera de rango no vale`() {
        assertEquals(WaypointError.INVALID_LATITUDE, validateWaypoint("Casa", 91.0, 0.0))
    }

    @Test
    fun `la longitud fuera de rango no vale`() {
        assertEquals(WaypointError.INVALID_LONGITUDE, validateWaypoint("Casa", 0.0, -181.0))
    }

    @Test
    fun `un waypoint correcto no tiene error`() {
        assertNull(validateWaypoint("Casa", 40.416775, -3.703790))
    }

    // --- Formato ------------------------------------------------------------

    @Test
    fun `la distancia corta se muestra en metros`() {
        assertEquals("950 m", formatDistance(950.0))
    }

    @Test
    fun `la distancia larga se muestra en kilometros`() {
        assertEquals("1,50 km", formatDistance(1_500.0))
    }

    @Test
    fun `el rumbo se muestra con grados y cardinal`() {
        assertEquals("45° NE", formatBearing(45.0))
        assertEquals("359° N", formatBearing(359.0))
    }
}
