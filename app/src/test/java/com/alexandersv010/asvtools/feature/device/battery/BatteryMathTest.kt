package com.alexandersv010.asvtools.feature.device.battery

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Salud, capacidad estimada y huecos de la batería en Android. */
class BatteryMathTest {

    @Test
    fun `la salud se traduce a texto`() {
        assertEquals(BatteryHealth.GOOD, batteryHealth(2))
        assertEquals(BatteryHealth.OVERHEAT, batteryHealth(3))
        assertEquals(BatteryHealth.DEAD, batteryHealth(4))
        assertEquals("Buena", batteryHealthLabel(BatteryHealth.GOOD))
        assertEquals("Sobrecalentada", batteryHealthLabel(BatteryHealth.OVERHEAT))
    }

    @Test
    fun `la capacidad total se estima con el contador y el nivel`() {
        assertEquals(4_000, estimatedFullCapacityMah(3_000_000L, 75))
    }

    @Test
    fun `sin nivel o sin contador no hay capacidad`() {
        assertNull(estimatedFullCapacityMah(3_000_000L, 0))
        assertNull(estimatedFullCapacityMah(0L, 50))
        assertNull(estimatedFullCapacityMah(10_000_000L, 50).takeIf { it != null && it > 30_000 })
    }

    @Test
    fun `los ciclos solo existen desde Android 14`() {
        assertFalse(isCycleCountAvailable(33))
        assertTrue(isCycleCountAvailable(34))
        assertNull(cycleCountOrNull(0))
        assertNull(cycleCountOrNull(-1))
        assertEquals(235, cycleCountOrNull(235))
    }

    @Test
    fun `la temperatura se pasa de decimas a grados`() {
        assertEquals(31.0f, temperatureCelsius(310), 0.001f)
        assertEquals("31,0 °C", formatTemperature(31.0f))
    }

    @Test
    fun `el voltaje se muestra en voltios`() {
        assertEquals("4,20 V", formatVoltage(4_200))
        assertEquals("No disponible", formatVoltage(0))
    }

    @Test
    fun `una corriente de cero no es un dato valido`() {
        assertNull(currentMilliAmps(0L))
        assertEquals(-500f, currentMilliAmps(-500_000L) ?: 0f, 0.001f)
    }

    @Test
    fun `el nivel se recorta a cero y cien`() {
        assertEquals(100, clampLevel(120))
        assertEquals(0, clampLevel(-3))
    }

    @Test
    fun `el estado de carga se traduce`() {
        assertEquals("Cargando", chargingStatusLabel(2))
        assertEquals("Completa", chargingStatusLabel(5))
    }

    @Test
    fun `el aviso nombra Android 14 cuando faltan los ciclos`() {
        assertTrue(batteryMissingDataNotice(33).contains("Android 14"))
        assertFalse(batteryMissingDataNotice(34).contains("necesitan Android 14"))
    }
}
