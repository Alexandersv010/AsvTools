package com.alexandersv010.asvtools.feature.maps.coordinates

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoordinateMathTest {

    private fun <T> CoordParse<T>.value(): T = when (this) {
        is CoordParse.Ok -> value
        is CoordParse.Err -> throw AssertionError("Se esperaba un valor, llegó $error")
    }

    private fun CoordParse<*>.error(): CoordinateError = when (this) {
        is CoordParse.Err -> error
        is CoordParse.Ok -> throw AssertionError("Se esperaba un error, llegó $value")
    }

    private fun assertNear(expected: Double, actual: Double, tolerance: Double = 1e-7) {
        assertEquals(expected, actual, tolerance)
    }

    // --- Decimal ------------------------------------------------------------

    @Test
    fun `decimal acepta punto y coma`() {
        val point = parseDecimal("40.416775", "-3,703790").value()
        assertNear(40.416775, point.latitude)
        assertNear(-3.703790, point.longitude)
    }

    @Test
    fun `decimal rechaza latitud fuera de rango`() {
        assertEquals(CoordinateError.LATITUDE_RANGE, parseDecimal("91", "0").error())
    }

    @Test
    fun `decimal rechaza longitud fuera de rango`() {
        assertEquals(CoordinateError.LONGITUDE_RANGE, parseDecimal("0", "-181").error())
    }

    @Test
    fun `decimal rechaza texto no numerico`() {
        assertEquals(CoordinateError.INVALID_NUMBER, parseDecimal("norte", "0").error())
    }

    @Test
    fun `decimal vacio avisa de que faltan datos`() {
        assertEquals(CoordinateError.EMPTY, parseDecimal("", "").error())
    }

    // --- GMS y GDM ----------------------------------------------------------

    @Test
    fun `gms convierte hemisferio norte y oeste`() {
        val point = parseDms("40°25′30″ N", "3°42′14″ W").value()
        assertNear(40.425, point.latitude)
        assertNear(-3.7038888889, point.longitude)
    }

    @Test
    fun `gms convierte hemisferio sur y este`() {
        val point = parseDms("33 51 24 S", "151 12 55 E").value()
        assertNear(-33.8566666667, point.latitude)
        assertNear(151.2152777778, point.longitude)
    }

    @Test
    fun `gms rechaza minutos de 60`() {
        assertEquals(CoordinateError.MINUTES_RANGE, parseDms("40 60 0 N", "3 0 0 W").error())
    }

    @Test
    fun `gms rechaza segundos de 60`() {
        assertEquals(CoordinateError.SECONDS_RANGE, parseDms("40 25 60 N", "3 0 0 W").error())
    }

    @Test
    fun `gms rechaza hemisferio que no toca`() {
        assertEquals(CoordinateError.WRONG_HEMISPHERE, parseDms("40 25 30 N", "3 0 0 N").error())
    }

    @Test
    fun `gms rechaza signo y hemisferio opuestos`() {
        assertEquals(
            CoordinateError.HEMISPHERE_CONFLICT,
            parseDms("-40 25 30 S", "3 0 0 W").error(),
        )
    }

    @Test
    fun `gms rechaza formato incompleto`() {
        assertEquals(CoordinateError.INVALID_FORMAT, parseDms("40 25 N", "3 0 0 W").error())
    }

    @Test
    fun `gdm convierte grados y minutos decimales`() {
        val point = parseDdm("40 25.5 N", "3 42.2 W").value()
        assertNear(40.425, point.latitude)
        assertNear(-3.7033333333, point.longitude)
    }

    @Test
    fun `gdm rechaza minutos de 60`() {
        assertEquals(CoordinateError.MINUTES_RANGE, parseDdm("40 60 N", "3 0 W").error())
    }

    // --- Formato ------------------------------------------------------------

    @Test
    fun `formato decimal usa seis decimales`() {
        assertEquals(
            "40.416775, -3.703790",
            formatDecimal(LatLon(40.416775, -3.703790)),
        )
    }

    @Test
    fun `formato gms incluye hemisferio`() {
        assertEquals(
            "40°25′00.39″ N, 3°42′13.64″ W",
            formatDms(LatLon(40.416775, -3.703790)),
        )
    }

    @Test
    fun `formato gdm incluye hemisferio`() {
        assertEquals(
            "40°25.0065′ N, 3°42.2274′ W",
            formatDdm(LatLon(40.416775, -3.703790)),
        )
    }

    @Test
    fun `formato utm redondea al metro`() {
        val utm = toUtm(LatLon(48.858370, 2.294481)).value()
        assertEquals("31U 448251 5411952", formatUtm(utm))
    }

    // --- UTM ----------------------------------------------------------------

    @Test
    fun `utm en el origen es zona 31 norte`() {
        val utm = toUtm(LatLon(0.0, 0.0)).value()
        assertEquals(31, utm.zone)
        assertEquals('N', utm.band)
        assertNear(166021.443, utm.easting, 0.01)
        assertNear(0.0, utm.northing, 0.01)
    }

    @Test
    fun `utm de la torre eiffel`() {
        val utm = toUtm(LatLon(48.858370, 2.294481)).value()
        assertEquals(31, utm.zone)
        assertEquals('U', utm.band)
        assertNear(448250.577, utm.easting, 0.01)
        assertNear(5411951.588, utm.northing, 0.01)
    }

    @Test
    fun `utm de madrid`() {
        val utm = toUtm(LatLon(40.416775, -3.703790)).value()
        assertEquals(30, utm.zone)
        assertEquals('T', utm.band)
        assertNear(440291.284, utm.easting, 0.01)
        assertNear(4474254.600, utm.northing, 0.01)
    }

    @Test
    fun `utm de sidney usa hemisferio sur`() {
        val utm = toUtm(LatLon(-33.856784, 151.215297)).value()
        assertEquals(56, utm.zone)
        assertEquals('H', utm.band)
        assertTrue(utm.isSouth)
        assertNear(334900.261, utm.easting, 0.01)
        assertNear(6252290.522, utm.northing, 0.01)
    }

    @Test
    fun `utm vuelve a latitud y longitud`() {
        val original = LatLon(48.858370, 2.294481)
        val point = toLatLon(toUtm(original).value()).value()
        assertNear(original.latitude, point.latitude)
        assertNear(original.longitude, point.longitude)
    }

    @Test
    fun `utm vuelve a latitud y longitud en el sur`() {
        val original = LatLon(-33.856784, 151.215297)
        val point = toLatLon(toUtm(original).value()).value()
        assertNear(original.latitude, point.latitude)
        assertNear(original.longitude, point.longitude)
    }

    @Test
    fun `zona utm en los limites de longitud`() {
        assertEquals(60, toUtm(LatLon(0.0, 180.0)).value().zone)
        assertEquals(1, toUtm(LatLon(0.0, -180.0)).value().zone)
    }

    @Test
    fun `zona utm especial de noruega`() {
        val utm = toUtm(LatLon(60.0, 5.0)).value()
        assertEquals(32, utm.zone)
        assertEquals('V', utm.band)
    }

    @Test
    fun `zona utm especial de svalbard`() {
        val utm = toUtm(LatLon(78.0, 10.0)).value()
        assertEquals(33, utm.zone)
        assertEquals('X', utm.band)
    }

    @Test
    fun `utm rechaza latitudes polares`() {
        assertEquals(CoordinateError.OUTSIDE_UTM, toUtm(LatLon(85.0, 0.0)).error())
        assertEquals(CoordinateError.OUTSIDE_UTM, toUtm(LatLon(-81.0, 0.0)).error())
    }

    @Test
    fun `utm rechaza zona fuera de rango`() {
        assertEquals(
            CoordinateError.INVALID_ZONE,
            toLatLon(UtmCoordinate(0, 'N', 500000.0, 0.0)).error(),
        )
    }

    @Test
    fun `utm rechaza banda i`() {
        assertEquals(
            CoordinateError.INVALID_BAND,
            toLatLon(UtmCoordinate(31, 'I', 500000.0, 0.0)).error(),
        )
    }

    @Test
    fun `utm rechaza este fuera de rango`() {
        assertEquals(
            CoordinateError.EASTING_RANGE,
            toLatLon(UtmCoordinate(31, 'N', 900001.0, 0.0)).error(),
        )
    }

    @Test
    fun `utm rechaza norte fuera de rango`() {
        assertEquals(
            CoordinateError.NORTHING_RANGE,
            toLatLon(UtmCoordinate(31, 'N', 500000.0, 10_000_001.0)).error(),
        )
    }

    @Test
    fun `utm rechaza banda que no corresponde`() {
        assertEquals(
            CoordinateError.BAND_MISMATCH,
            toLatLon(UtmCoordinate(31, 'C', 500000.0, 5_000_000.0)).error(),
        )
    }

    @Test
    fun `utm rechaza zona que no corresponde`() {
        assertEquals(
            CoordinateError.ZONE_MISMATCH,
            toLatLon(UtmCoordinate(31, 'N', 900000.0, 0.0)).error(),
        )
    }

    // --- MGRS ---------------------------------------------------------------

    @Test
    fun `mgrs en el origen`() {
        assertEquals("31NAA6602100000", toMgrs(toUtm(LatLon(0.0, 0.0)).value(), MgrsPrecision.ONE).value())
    }

    @Test
    fun `mgrs de la torre eiffel`() {
        val utm = toUtm(LatLon(48.858370, 2.294481)).value()
        assertEquals("31UDQ4825011951", toMgrs(utm, MgrsPrecision.ONE).value())
        assertEquals("31UDQ48251195", toMgrs(utm, MgrsPrecision.TEN).value())
        assertEquals("31UDQ482119", toMgrs(utm, MgrsPrecision.HUNDRED).value())
    }

    @Test
    fun `mgrs de madrid`() {
        val utm = toUtm(LatLon(40.416775, -3.703790)).value()
        assertEquals("30TVK4029174254", toMgrs(utm, MgrsPrecision.ONE).value())
    }

    @Test
    fun `mgrs de sidney`() {
        val utm = toUtm(LatLon(-33.856784, 151.215297)).value()
        assertEquals("56HLH3490052290", toMgrs(utm, MgrsPrecision.ONE).value())
    }

    @Test
    fun `mgrs de svalbard`() {
        val utm = toUtm(LatLon(78.2232, 15.6469)).value()
        assertEquals("33XWG1473883360", toMgrs(utm, MgrsPrecision.ONE).value())
    }

    @Test
    fun `mgrs vuelve a latitud y longitud`() {
        val original = LatLon(48.858370, 2.294481)
        val point = parseMgrs("31UDQ4825011951").value()
        assertNear(original.latitude, point.latitude, 2e-5)
        assertNear(original.longitude, point.longitude, 2e-5)
    }

    @Test
    fun `mgrs de 100 metros vuelve al centro de la cuadricula`() {
        val point = parseMgrs("31UDQ482119").value()
        assertNear(48.858370, point.latitude, 0.001)
        assertNear(2.294481, point.longitude, 0.001)
    }

    @Test
    fun `mgrs rechaza numero impar de digitos`() {
        assertEquals(CoordinateError.MGRS_DIGITS, parseMgrs("31UDQ482501195").error())
    }

    @Test
    fun `mgrs rechaza letras no validas`() {
        assertEquals(CoordinateError.INVALID_MGRS, parseMgrs("31UIQ4825011951").error())
    }

    @Test
    fun `mgrs rechaza zona fuera de rango`() {
        assertEquals(CoordinateError.INVALID_ZONE, parseMgrs("61UDQ4825011951").error())
    }

    @Test
    fun `mgrs rechaza banda fuera de rango`() {
        assertEquals(CoordinateError.INVALID_BAND, parseMgrs("31IDQ4825011951").error())
    }

    // --- Ida y vuelta -------------------------------------------------------

    @Test
    fun `ida y vuelta utm en varios puntos`() {
        val points = listOf(
            LatLon(51.5007, -0.1246),
            LatLon(-33.8688, 151.2093),
            LatLon(40.7128, -74.0060),
            LatLon(69.6492, 18.9553),
            LatLon(0.0, 0.0),
        )
        points.forEach { original ->
            val point = toLatLon(toUtm(original).value()).value()
            assertNear(original.latitude, point.latitude, 1e-7)
            assertNear(original.longitude, point.longitude, 1e-7)
        }
    }

    @Test
    fun `ida y vuelta mgrs en varios puntos`() {
        val points = listOf(
            LatLon(51.5007, -0.1246),
            LatLon(-33.8688, 151.2093),
            LatLon(40.7128, -74.0060),
            LatLon(69.6492, 18.9553),
            LatLon(0.0, 0.0),
        )
        points.forEach { original ->
            val utm = toUtm(original).value()
            val mgrs = toMgrs(utm, MgrsPrecision.ONE).value()
            val point = parseMgrs(mgrs).value()
            assertNear(original.latitude, point.latitude, 2e-5)
            assertNear(original.longitude, point.longitude, 2e-5)
        }
    }

    @Test
    fun `ida y vuelta gms`() {
        val original = LatLon(40.416775, -3.703790)
        val parts = formatDms(original).split(", ")
        val point = parseDms(parts[0], parts[1]).value()
        assertNear(original.latitude, point.latitude, 1e-5)
        assertNear(original.longitude, point.longitude, 1e-5)
    }

    @Test
    fun `ida y vuelta gdm`() {
        val original = LatLon(40.416775, -3.703790)
        val parts = formatDdm(original).split(", ")
        val point = parseDdm(parts[0], parts[1]).value()
        assertNear(original.latitude, point.latitude, 1e-5)
        assertNear(original.longitude, point.longitude, 1e-5)
    }

    @Test
    fun `ida y vuelta utm con texto redondeado`() {
        val original = LatLon(40.416775, -3.703790)
        val utm = toUtm(original).value()
        val text = formatUtm(utm)
        val zoneBand = text.substringBefore(' ')
        val easting = text.substringAfter(' ').substringBefore(' ')
        val northing = text.substringAfterLast(' ')
        val point = toLatLon(parseUtm(zoneBand, easting, northing).value()).value()
        assertNear(original.latitude, point.latitude, 1e-4)
        assertNear(original.longitude, point.longitude, 1e-4)
    }
}
