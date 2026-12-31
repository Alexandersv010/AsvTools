package com.alexandersv010.asvtools.feature.system.battery

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Reglas puras de los avisos de carga: umbrales, disparo e histéresis. */
class BatteryAlertMathTest {

    @Test
    fun `lee umbrales de porcentaje entero y temperatura con coma`() {
        assertEquals(90.0, BatteryAlertMath.parseThreshold(BatteryAlertKind.HIGH_LEVEL, "90")!!, 0.0)
        assertEquals(20.0, BatteryAlertMath.parseThreshold(BatteryAlertKind.LOW_LEVEL, "20")!!, 0.0)
        assertEquals(42.5, BatteryAlertMath.parseThreshold(BatteryAlertKind.HIGH_TEMP, "42,5")!!, 0.0)
        assertNull(BatteryAlertMath.parseThreshold(BatteryAlertKind.HIGH_LEVEL, "90,5"))
        assertNull(BatteryAlertMath.parseThreshold(BatteryAlertKind.HIGH_LEVEL, "0"))
        assertNull(BatteryAlertMath.parseThreshold(BatteryAlertKind.HIGH_LEVEL, "101"))
        assertNull(BatteryAlertMath.parseThreshold(BatteryAlertKind.HIGH_TEMP, "19"))
        assertNull(BatteryAlertMath.parseThreshold(BatteryAlertKind.HIGH_TEMP, "71"))
        assertNull(BatteryAlertMath.parseThreshold(BatteryAlertKind.HIGH_TEMP, "abc"))
    }

    @Test
    fun `formatea el umbral para editarlo`() {
        assertEquals("90", BatteryAlertMath.formatThreshold(BatteryAlertKind.HIGH_LEVEL, 90.0))
        assertEquals("42,5", BatteryAlertMath.formatThreshold(BatteryAlertKind.HIGH_TEMP, 42.5))
        assertEquals("42", BatteryAlertMath.formatThreshold(BatteryAlertKind.HIGH_TEMP, 42.0))
    }

    @Test
    fun `el aviso de carga alta salta al llegar y no repite hasta bajar`() {
        val alert = BatteryAlert(1L, BatteryAlertKind.HIGH_LEVEL, 90.0)
        val first = BatteryAlertMath.evaluate(
            alerts = listOf(alert),
            snapshot = BatterySnapshot(level = 90, temperatureC = 30.0),
            latched = emptySet(),
        )
        assertEquals(listOf(alert), first.triggered)
        assertEquals(setOf(1L), first.nextLatched)

        val repeated = BatteryAlertMath.evaluate(
            alerts = listOf(alert),
            snapshot = BatterySnapshot(level = 95, temperatureC = 30.0),
            latched = setOf(1L),
        )
        assertTrue(repeated.triggered.isEmpty())
        assertEquals(setOf(1L), repeated.nextLatched)

        val rearmed = BatteryAlertMath.evaluate(
            alerts = listOf(alert),
            snapshot = BatterySnapshot(level = 86, temperatureC = 30.0),
            latched = setOf(1L),
        )
        assertTrue(rearmed.triggered.isEmpty())
        assertTrue(rearmed.nextLatched.isEmpty())
    }

    @Test
    fun `el aviso de carga baja salta al bajar y se rearma al subir`() {
        val alert = BatteryAlert(2L, BatteryAlertKind.LOW_LEVEL, 20.0)
        val first = BatteryAlertMath.evaluate(
            alerts = listOf(alert),
            snapshot = BatterySnapshot(level = 18, temperatureC = 30.0),
            latched = emptySet(),
        )
        assertEquals(listOf(alert), first.triggered)

        val stillLow = BatteryAlertMath.evaluate(
            alerts = listOf(alert),
            snapshot = BatterySnapshot(level = 22, temperatureC = 30.0),
            latched = setOf(2L),
        )
        assertTrue(stillLow.triggered.isEmpty())
        assertEquals(setOf(2L), stillLow.nextLatched)

        val rearmed = BatteryAlertMath.evaluate(
            alerts = listOf(alert),
            snapshot = BatterySnapshot(level = 24, temperatureC = 30.0),
            latched = setOf(2L),
        )
        assertTrue(rearmed.nextLatched.isEmpty())
    }

    @Test
    fun `el aviso de temperatura salta al superar el umbral y espera a enfriar`() {
        val alert = BatteryAlert(3L, BatteryAlertKind.HIGH_TEMP, 42.0)
        val hot = BatteryAlertMath.evaluate(
            alerts = listOf(alert),
            snapshot = BatterySnapshot(level = 60, temperatureC = 42.3),
            latched = emptySet(),
        )
        assertEquals(listOf(alert), hot.triggered)

        val stillWarm = BatteryAlertMath.evaluate(
            alerts = listOf(alert),
            snapshot = BatterySnapshot(level = 60, temperatureC = 41.0),
            latched = setOf(3L),
        )
        assertTrue(stillWarm.triggered.isEmpty())
        assertEquals(setOf(3L), stillWarm.nextLatched)

        val cooled = BatteryAlertMath.evaluate(
            alerts = listOf(alert),
            snapshot = BatterySnapshot(level = 60, temperatureC = 39.9),
            latched = setOf(3L),
        )
        assertTrue(cooled.nextLatched.isEmpty())
    }

    @Test
    fun `un aviso desactivado no salta ni queda armado`() {
        val alert = BatteryAlert(4L, BatteryAlertKind.HIGH_LEVEL, 90.0, enabled = false)
        val result = BatteryAlertMath.evaluate(
            alerts = listOf(alert),
            snapshot = BatterySnapshot(level = 100, temperatureC = 50.0),
            latched = setOf(4L),
        )
        assertTrue(result.triggered.isEmpty())
        assertTrue(result.nextLatched.isEmpty())
    }

    @Test
    fun `varios avisos saltan a la vez sin pisarse`() {
        val alerts = listOf(
            BatteryAlert(1L, BatteryAlertKind.HIGH_LEVEL, 90.0),
            BatteryAlert(2L, BatteryAlertKind.LOW_LEVEL, 20.0),
            BatteryAlert(3L, BatteryAlertKind.HIGH_TEMP, 42.0),
        )
        val result = BatteryAlertMath.evaluate(
            alerts = alerts,
            snapshot = BatterySnapshot(level = 95, temperatureC = 44.0),
            latched = emptySet(),
        )
        assertEquals(listOf(alerts[0], alerts[2]), result.triggered)
        assertEquals(setOf(1L, 3L), result.nextLatched)
    }
}
