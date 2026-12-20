package com.alexandersv010.asvtools.feature.bluetooth.gatt

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class GattValueCodecTest {

    @Test
    fun `interpreta el ritmo cardiaco de 8 y 16 bits`() {
        val short = GattValueCodec.interpret("2A37", byteArrayOf(0x00, 72))
        assertEquals(GattInterpretationKind.HEART_RATE, short?.kind)
        assertEquals("72", short?.value)

        val wide = GattValueCodec.interpret("2A37", byteArrayOf(0x01, 0x2C, 0x01))
        assertEquals(GattInterpretationKind.HEART_RATE, wide?.kind)
        assertEquals("300", wide?.value)

        assertNull(GattValueCodec.interpret("2A37", byteArrayOf(0x01, 0x2C)))
        assertNull(GattValueCodec.interpret("2A37", byteArrayOf(0x00)))
    }

    @Test
    fun `interpreta la medicion de temperatura en Celsius y Fahrenheit`() {
        // 36,50 C = 3650 = 0x0E42
        val celsius = GattValueCodec.interpret("2A1C", byteArrayOf(0x00, 0x42, 0x0E))
        assertEquals(GattInterpretationKind.TEMPERATURE, celsius?.kind)
        assertEquals("36,5", celsius?.value)

        // 98,60 F = 37,0 C
        val fahrenheit = GattValueCodec.interpret("2A1C", byteArrayOf(0x01, 0x84.toByte(), 0x26))
        assertEquals(GattInterpretationKind.TEMPERATURE, fahrenheit?.kind)
        assertEquals("37,0", fahrenheit?.value)
    }

    @Test
    fun `interpreta la temperatura ambiental con valores negativos`() {
        val cold = GattValueCodec.interpret("2A6E", byteArrayOf(0x0C, 0xFE.toByte()))
        assertEquals(GattInterpretationKind.TEMPERATURE, cold?.kind)
        assertEquals("-5,0", cold?.value)
        assertNull(GattValueCodec.interpret("2A6E", byteArrayOf(0x0C)))
    }

    @Test
    fun `interpreta la humedad y la limita al 100 por ciento`() {
        // 45,20 % = 4520 = 0x11A8
        val humidity = GattValueCodec.interpret("2A6F", byteArrayOf(0xA8.toByte(), 0x11))
        assertEquals(GattInterpretationKind.HUMIDITY, humidity?.kind)
        assertEquals("45,2", humidity?.value)

        val overflow = GattValueCodec.interpret("2A6F", byteArrayOf(0xFF.toByte(), 0xFF.toByte()))
        assertEquals("100,0", overflow?.value)
        assertNull(GattValueCodec.interpret("2A6F", byteArrayOf(0x01)))
    }

    @Test
    fun `interpreta la presion en hectopascales`() {
        // 1013,20 hPa = 1.013.200 x 0,1 Pa = 0x0F75D0
        val pressure = GattValueCodec.interpret(
            "2A6D",
            byteArrayOf(0xD0.toByte(), 0x75, 0x0F, 0x00),
        )
        assertEquals(GattInterpretationKind.PRESSURE, pressure?.kind)
        assertEquals("1013,2", pressure?.value)
        assertNull(GattValueCodec.interpret("2A6D", byteArrayOf(0x01, 0x02, 0x03)))
    }

    @Test
    fun `mantiene la bateria y el texto de siempre`() {
        val battery = GattValueCodec.interpret("2A19", byteArrayOf(85))
        assertEquals(GattInterpretationKind.BATTERY_LEVEL, battery?.kind)
        assertEquals("85", battery?.value)

        val name = GattValueCodec.interpret("2A00", "AsvTools".toByteArray())
        assertEquals(GattInterpretationKind.DEVICE_NAME, name?.kind)
        assertEquals("AsvTools", name?.value)
    }
}
