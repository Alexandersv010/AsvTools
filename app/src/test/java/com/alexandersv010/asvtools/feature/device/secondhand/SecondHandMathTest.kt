package com.alexandersv010.asvtools.feature.device.secondhand

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SecondHandMathTest {

    private val perfect = SecondHandInput(
        writeMbps = 200.0,
        readMbps = 600.0,
        pixelsTested = true,
        pixelsOk = true,
        sensorCount = 12,
        accelerometerOk = true,
        batteryHealthGood = true,
        batteryLevelPercent = 80,
        cycleCount = 120,
    )

    @Test
    fun `un movil perfecto saca cien puntos`() {
        val report = SecondHandMath.evaluate(perfect)
        assertEquals(100, report.total)
        assertEquals(SecondHandGrade.EXCELLENT, report.grade)
        assertFalse(report.pendingPixelTest)
    }

    @Test
    fun `desglose de puntos por apartado`() {
        val report = SecondHandMath.evaluate(perfect)
        assertEquals(30, report.storageScore)
        assertEquals(20, report.pixelScore)
        assertEquals(20, report.sensorScore)
        assertEquals(30, report.batteryScore)
    }

    @Test
    fun `pixeles sin probar quedan pendientes y no suman`() {
        val report = SecondHandMath.evaluate(perfect.copy(pixelsTested = false))
        assertEquals(0, report.pixelScore)
        assertEquals(80, report.total)
        assertTrue(report.pendingPixelTest)
    }

    @Test
    fun `pixeles muertos y bateria mala bajan la puntuacion`() {
        val report = SecondHandMath.evaluate(
            perfect.copy(
                pixelsTested = true,
                pixelsOk = false,
                batteryHealthGood = false,
                batteryLevelPercent = 5,
                cycleCount = 900,
            ),
        )
        assertEquals(0, report.pixelScore)
        assertEquals(0, report.batteryScore)
        assertEquals(50, report.total)
        assertEquals(SecondHandGrade.FAIR, report.grade)
    }

    @Test
    fun `sin acelerometro el apartado de sensores es cero`() {
        assertEquals(0, SecondHandMath.sensorScore(12, false))
        assertTrue(SecondHandMath.sensorScore(1, true) > 0)
        assertEquals(20, SecondHandMath.sensorScore(50, true))
    }

    @Test
    fun `almacenamiento escala y se limita a treinta puntos`() {
        assertEquals(0, SecondHandMath.storageScore(0.0, 0.0))
        assertEquals(15, SecondHandMath.storageScore(100.0, 0.0))
        assertEquals(15, SecondHandMath.storageScore(0.0, 300.0))
        assertEquals(30, SecondHandMath.storageScore(500.0, 1000.0))
    }

    @Test
    fun `notas por tramos`() {
        assertEquals(SecondHandGrade.EXCELLENT, SecondHandMath.grade(90))
        assertEquals(SecondHandGrade.GOOD, SecondHandMath.grade(75))
        assertEquals(SecondHandGrade.FAIR, SecondHandMath.grade(55))
        assertEquals(SecondHandGrade.CHECK, SecondHandMath.grade(30))
    }
}
