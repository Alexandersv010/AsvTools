package com.alexandersv010.asvtools.feature.device.sensors

import android.hardware.Sensor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Serie circular y nombres de sensores. */
class SensorSeriesTest {

    @Test
    fun `la serie guarda como maximo su capacidad`() {
        val series = SensorSeries(capacity = 3)
        repeat(5) { index -> series.add(index.toFloat()) }

        assertEquals(3, series.size)
        assertEquals(4f, series.latest()?.get(0) ?: -1f, 0.001f)
    }

    @Test
    fun `el pico y la escala salen de los valores absolutos`() {
        val series = SensorSeries(capacity = 10)
        series.add(1f, -4f, 2f)

        assertEquals(4f, series.peak(), 0.001f)
        assertEquals(4.4f, series.autoScale(), 0.001f)
    }

    @Test
    fun `sin datos la escala minima es uno`() {
        val series = SensorSeries()

        assertEquals(1f, series.autoScale(), 0.001f)
        assertNull(series.latest())
    }

    @Test
    fun `reiniciar borra las muestras y el pico`() {
        val series = SensorSeries()
        series.add(9f, 0f, 0f)
        series.reset()

        assertEquals(0, series.size)
        assertEquals(1f, series.autoScale(), 0.001f)
    }

    @Test
    fun `el nombre del tipo de sensor esta en espanol`() {
        assertEquals("Acelerómetro", sensorTypeName(Sensor.TYPE_ACCELEROMETER))
        assertEquals("Giroscopio", sensorTypeName(Sensor.TYPE_GYROSCOPE))
        assertEquals("Luz ambiental", sensorTypeName(Sensor.TYPE_LIGHT))
        assertEquals("Sensor tipo 9999", sensorTypeName(9999))
    }

    @Test
    fun `la unidad depende del sensor`() {
        assertEquals("m/s²", sensorUnit(Sensor.TYPE_ACCELEROMETER))
        assertEquals("µT", sensorUnit(Sensor.TYPE_MAGNETIC_FIELD))
        assertEquals("lx", sensorUnit(Sensor.TYPE_LIGHT))
    }

    @Test
    fun `un valor ausente se muestra como sin datos`() {
        assertEquals("Sin datos", sensorValueLabel(null, "m/s²"))
        assertEquals("1,50 lx", sensorValueLabel(1.5f, "lx"))
    }
}
