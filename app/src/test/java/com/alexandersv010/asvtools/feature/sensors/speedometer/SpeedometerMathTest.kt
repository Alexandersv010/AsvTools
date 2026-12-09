package com.alexandersv010.asvtools.feature.sensors.speedometer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeedometerMathTest {

    @Test
    fun `diez metros por segundo son 36 kilometros por hora`() {
        assertEquals(36.0, SpeedometerMath.toKmh(10.0), 0.001)
    }

    @Test
    fun `diez metros por segundo son 22 millas por hora`() {
        assertEquals(22.37, SpeedometerMath.toMph(10.0), 0.01)
    }

    @Test
    fun `convertir una velocidad no finita da cero`() {
        assertEquals(0.0, SpeedometerMath.toKmh(Double.NaN), 0.0)
        assertEquals(0.0, SpeedometerMath.convert(Double.POSITIVE_INFINITY, SpeedUnit.MPH), 0.0)
    }

    @Test
    fun `la validacion de velocidad usa el rango fisico`() {
        assertTrue(SpeedometerMath.isValidSpeed(0.0))
        assertTrue(SpeedometerMath.isValidSpeed(30.0))
        assertFalse(SpeedometerMath.isValidSpeed(-0.1))
        assertFalse(SpeedometerMath.isValidSpeed(121.0))
        assertFalse(SpeedometerMath.isValidSpeed(Double.NaN))
    }

    @Test
    fun `la velocidad derivada usa distancia y tiempo`() {
        assertEquals(
            10.0,
            SpeedometerMath.derivedSpeedMps(distanceMeters = 100.0, elapsedMillis = 10_000L) ?: 0.0,
            0.001,
        )
    }

    @Test
    fun `la velocidad derivada descarta tiempos y saltos imposibles`() {
        assertNull(SpeedometerMath.derivedSpeedMps(100.0, 0L))
        assertNull(SpeedometerMath.derivedSpeedMps(100.0, -5L))
        assertNull(SpeedometerMath.derivedSpeedMps(5000.0, 1_000L))
    }

    @Test
    fun `un grado de latitud ronda 111 kilometros`() {
        val distance = SpeedometerMath.distanceMeters(0.0, 0.0, 0.0, 1.0)

        assertEquals(111_195.0, distance, 250.0)
    }

    @Test
    fun `la media movil usa las ultimas lecturas`() {
        val average = SpeedometerMath.movingAverage(
            values = listOf(10.0, 20.0, 30.0, 40.0, 50.0, 60.0),
            window = 5,
        )

        assertEquals(40.0, average, 0.001)
    }

    @Test
    fun `la media movil de una lista vacia es cero`() {
        assertEquals(0.0, SpeedometerMath.movingAverage(emptyList()), 0.0)
    }

    @Test
    fun `el suavizado devuelve la primera lectura y luego acerca la nueva`() {
        assertEquals(10.0, SpeedometerMath.smoothedSpeed(null, 10.0), 0.001)
        assertEquals(15.0, SpeedometerMath.smoothedSpeed(10.0, 20.0, alpha = 0.5), 0.001)
    }

    @Test
    fun `el suavizado ignora lecturas no validas`() {
        assertEquals(12.0, SpeedometerMath.smoothedSpeed(12.0, -3.0), 0.001)
        assertEquals(0.0, SpeedometerMath.smoothedSpeed(null, 500.0), 0.0)
    }

    @Test
    fun `la distancia suma tramos validos y descarta saltos grandes`() {
        assertEquals(150.0, SpeedometerMath.accumulateDistance(100.0, 50.0), 0.001)
        assertEquals(100.0, SpeedometerMath.accumulateDistance(100.0, 2000.0), 0.001)
        assertEquals(100.0, SpeedometerMath.accumulateDistance(100.0, -5.0), 0.001)
    }

    @Test
    fun `la velocidad maxima solo sube con lecturas validas`() {
        assertEquals(30.0, SpeedometerMath.updateMax(0.0, 30.0), 0.001)
        assertEquals(50.0, SpeedometerMath.updateMax(50.0, 10.0), 0.001)
        assertEquals(50.0, SpeedometerMath.updateMax(50.0, 500.0), 0.001)
    }

    @Test
    fun `la media del viaje usa la distancia y el tiempo`() {
        val average = SpeedometerMath.averageSpeedMps(
            distanceMeters = 1000.0,
            elapsedMillis = 300_000L,
        )

        assertEquals(3.333, average, 0.01)
        assertEquals(0.0, SpeedometerMath.averageSpeedMps(1000.0, 0L), 0.0)
    }

    @Test
    fun `la cifra de velocidad se redondea y cambia de unidad`() {
        assertEquals("36", SpeedometerMath.formatSpeed(10.0, SpeedUnit.KMH))
        assertEquals("22", SpeedometerMath.formatSpeed(10.0, SpeedUnit.MPH))
        assertEquals("0", SpeedometerMath.formatSpeed(0.0, SpeedUnit.KMH))
    }

    @Test
    fun `la distancia usa metros y kilometros o millas`() {
        assertEquals("850 m", SpeedometerMath.formatDistance(850.0, SpeedUnit.KMH))
        assertEquals("1,24 km", SpeedometerMath.formatDistance(1240.0, SpeedUnit.KMH))
        assertEquals("1,00 mi", SpeedometerMath.formatDistance(1609.344, SpeedUnit.MPH))
    }

    @Test
    fun `la calidad de la senal usa la precision y la presencia de posicion`() {
        assertEquals(SignalQuality.SEARCHING, SpeedometerMath.signalQuality(null, hasFix = false))
        assertEquals(SignalQuality.GOOD, SpeedometerMath.signalQuality(null, hasFix = true))
        assertEquals(SignalQuality.GOOD, SpeedometerMath.signalQuality(5f, hasFix = true))
        assertEquals(SignalQuality.WEAK, SpeedometerMath.signalQuality(35f, hasFix = true))
    }

    @Test
    fun `la precision se muestra en metros o se omite`() {
        assertEquals("±8 m", SpeedometerMath.formatAccuracy(8f))
        assertNull(SpeedometerMath.formatAccuracy(null))
    }
}
