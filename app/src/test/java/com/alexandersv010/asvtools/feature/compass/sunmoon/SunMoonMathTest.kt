package com.alexandersv010.asvtools.feature.compass.sunmoon

import java.time.Instant
import java.util.TimeZone
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Posición solar y lunar con fechas y lugares conocidos. */
class SunMoonMathTest {

    private val utc = TimeZone.getTimeZone("UTC")

    private fun at(iso: String): Long = Instant.parse(iso).toEpochMilli()

    @Test
    fun `el sol de mediodia en el solsticio de junio queda al norte y alto`() {
        val time = at("2024-06-21T12:00:00Z")

        val equator = SunMoonMath.sunPosition(time, latitudeDeg = 0.0, longitudeDeg = 0.0)
        assertEquals(66.5, equator.elevationDeg, 1.0)
        assertTrue(equator.azimuthDeg < 5.0 || equator.azimuthDeg > 355.0)

        val madridParallel = SunMoonMath.sunPosition(time, latitudeDeg = 40.0, longitudeDeg = 0.0)
        assertEquals(73.4, madridParallel.elevationDeg, 1.0)
        assertTrue(madridParallel.azimuthDeg in 170.0..190.0)
    }

    @Test
    fun `el sol sale por el este en el equinoccio de marzo`() {
        val time = at("2024-03-20T09:00:00Z")
        val position = SunMoonMath.sunPosition(time, latitudeDeg = 0.0, longitudeDeg = 0.0)

        assertTrue(position.elevationDeg > 30.0)
        assertTrue(position.azimuthDeg in 60.0..120.0)
    }

    @Test
    fun `el sol esta bajo el horizonte de madrugada`() {
        val position = SunMoonMath.sunPosition(
            at("2024-06-21T00:00:00Z"),
            latitudeDeg = 40.0,
            longitudeDeg = 0.0,
        )
        assertTrue(position.elevationDeg < -10.0)
        assertFalse(SunMoonMath.isAboveHorizon(position.elevationDeg))
    }

    @Test
    fun `la salida y la puesta del sol coinciden con la tabla de junio`() {
        val result = SunMoonMath.sunRiseSet(
            at("2024-06-21T12:00:00Z"),
            latitudeDeg = 40.0,
            longitudeDeg = 0.0,
        )

        assertFalse(result.polarDay)
        assertFalse(result.polarNight)
        assertTrue(result.hasRiseAndSet)
        assertNotNull(result.riseUtcMillis)
        assertNotNull(result.setUtcMillis)
        assertTrue(result.riseUtcMillis!! < result.setUtcMillis!!)

        val rise = SunMoonMath.formatLocalTime(result.riseUtcMillis!!, utc)
        val set = SunMoonMath.formatLocalTime(result.setUtcMillis!!, utc)
        assertTrue("Salida inesperada: $rise", rise.startsWith("04:3"))
        assertTrue("Puesta inesperada: $set", set.startsWith("19:3"))
    }

    @Test
    fun `el sol sale antes cuanto mas al este esta el lugar`() {
        val time = at("2024-03-20T12:00:00Z")
        val greenwich = SunMoonMath.sunRiseSet(time, 0.0, 0.0)
        val east = SunMoonMath.sunRiseSet(time, 0.0, 30.0)

        val riseGreenwich = greenwich.riseUtcMillis!!
        val riseEast = east.riseUtcMillis!!
        val differenceMinutes = (riseGreenwich - riseEast) / 60_000.0
        assertEquals(120.0, differenceMinutes, 5.0)
    }

    @Test
    fun `en latitudes polares se distingue el sol de medianoche y la noche polar`() {
        val summer = SunMoonMath.sunRiseSet(at("2024-06-21T12:00:00Z"), 80.0, 0.0)
        assertTrue(summer.polarDay)
        assertFalse(summer.polarNight)
        assertFalse(summer.hasRiseAndSet)

        val winter = SunMoonMath.sunRiseSet(at("2024-12-21T12:00:00Z"), 80.0, 0.0)
        assertTrue(winter.polarNight)
        assertFalse(winter.polarDay)
        assertFalse(winter.hasRiseAndSet)
    }

    @Test
    fun `la luna reproduce el ejemplo 47a de Meeus`() {
        val moon = SunMoonMath.moonEcliptic(at("1992-04-12T00:00:00Z"))

        assertEquals(133.162655, moon.longitudeDeg, 0.6)
        assertEquals(-3.229126, moon.latitudeDeg, 0.6)
        assertEquals(368_409.7, moon.distanceKm, 2_500.0)
        assertTrue(moon.declinationDeg in -30.0..30.0)
    }

    @Test
    fun `la luna se mueve y siempre da acimut y elevacion validos`() {
        val first = at("2024-05-01T00:00:00Z")
        val second = first + 6 * 3_600_000L
        val moonA = SunMoonMath.moonPosition(first, 40.0, -3.0)
        val moonB = SunMoonMath.moonPosition(second, 40.0, -3.0)

        assertTrue(moonA.azimuthDeg in 0.0..360.0)
        assertTrue(moonA.elevationDeg in -90.0..90.0)
        assertTrue(moonB.azimuthDeg in 0.0..360.0)
        assertTrue(moonB.elevationDeg in -90.0..90.0)
        val movement = abs(moonA.azimuthDeg - moonB.azimuthDeg) +
            abs(moonA.elevationDeg - moonB.elevationDeg)
        assertTrue("La luna debería moverse en 6 horas: $movement", movement > 1.0)
    }

    @Test
    fun `las direcciones cardinales y los formatos son estables`() {
        assertEquals("N", SunMoonMath.cardinalDirection(0.0))
        assertEquals("N", SunMoonMath.cardinalDirection(359.0))
        assertEquals("NE", SunMoonMath.cardinalDirection(45.0))
        assertEquals("E", SunMoonMath.cardinalDirection(90.0))
        assertEquals("SE", SunMoonMath.cardinalDirection(135.0))
        assertEquals("S", SunMoonMath.cardinalDirection(180.0))
        assertEquals("SO", SunMoonMath.cardinalDirection(225.0))
        assertEquals("O", SunMoonMath.cardinalDirection(270.0))
        assertEquals("NO", SunMoonMath.cardinalDirection(315.0))

        assertEquals(350.0, SunMoonMath.normalizeDegrees(-10.0), 0.0001)
        assertEquals("4,5°", SunMoonMath.formatAzimuth(4.5))
        assertEquals("+12,0°", SunMoonMath.formatElevation(12.0))
        assertEquals("-3,5°", SunMoonMath.formatElevation(-3.5))

        val moment = at("2024-06-21T07:05:00Z")
        assertEquals("07:05", SunMoonMath.formatLocalTime(moment, utc, use24Hour = true))
        assertEquals("7:05 a. m.", SunMoonMath.formatLocalTime(moment, utc, use24Hour = false))
        assertEquals("5:05 p. m.", SunMoonMath.formatLocalTime(at("2024-06-21T17:05:00Z"), utc, false))
    }
}
