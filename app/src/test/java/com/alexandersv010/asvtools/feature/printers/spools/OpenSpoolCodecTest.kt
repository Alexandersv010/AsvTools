package com.alexandersv010.asvtools.feature.printers.spools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas del JSON OpenSpool: escritura y lectura tolerante. */
class OpenSpoolCodecTest {

    private val sample = OpenSpoolData(
        material = "PLA",
        colorHex = "#ffaabb",
        brand = "Polymaker",
        weightGrams = 1000.0,
        diameterMm = 1.75,
        minTempC = 190,
        maxTempC = 220,
        bedMinTempC = 50,
        bedMaxTempC = 60,
    )

    @Test
    fun `escribe el json openspool con los campos del formato`() {
        val json = OpenSpoolCodec.encode(sample)

        assertTrue(json.contains("\"protocol\":\"openspool\""))
        assertTrue(json.contains("\"version\":\"1.0\""))
        assertTrue(json.contains("\"type\":\"PLA\""))
        assertTrue(json.contains("\"color_hex\":\"FFAABB\""))
        assertTrue(json.contains("\"brand\":\"Polymaker\""))
        assertTrue(json.contains("\"weight\":1000.0"))
        assertTrue(json.contains("\"diameter\":1.75"))
        assertTrue(json.contains("\"min_temp\":\"190\""))
        assertTrue(json.contains("\"max_temp\":\"220\""))
        assertTrue(json.contains("\"bed_min_temp\":\"50\""))
        assertTrue(json.contains("\"bed_max_temp\":\"60\""))
    }

    @Test
    fun `leer lo escrito devuelve los mismos datos`() {
        val parsed = OpenSpoolCodec.parse(OpenSpoolCodec.encode(sample))

        assertNotNull(parsed)
        assertEquals("PLA", parsed!!.material)
        assertEquals("FFAABB", parsed.colorHex)
        assertEquals("Polymaker", parsed.brand)
        assertEquals(1000.0, parsed.weightGrams!!, 1e-9)
        assertEquals(1.75, parsed.diameterMm!!, 1e-9)
        assertEquals(190, parsed.minTempC)
        assertEquals(220, parsed.maxTempC)
        assertEquals(50, parsed.bedMinTempC)
        assertEquals(60, parsed.bedMaxTempC)
    }

    @Test
    fun `acepta temperaturas y peso como texto o numero`() {
        val json = """
            {"protocol":"openspool","version":"1.0","type":"petg","color_hex":"#00ff00",
             "brand":"eSun","min_temp":230,"max_temp":"250","weight":"750","diameter":"1.75"}
        """.trimIndent()

        val parsed = OpenSpoolCodec.parse(json)
        assertNotNull(parsed)
        assertEquals("PETG", parsed!!.material)
        assertEquals("00FF00", parsed.colorHex)
        assertEquals(230, parsed.minTempC)
        assertEquals(250, parsed.maxTempC)
        assertEquals(750.0, parsed.weightGrams!!, 1e-9)
        assertEquals(1.75, parsed.diameterMm!!, 1e-9)
    }

    @Test
    fun `rechaza un json que no es openspool o no es valido`() {
        assertNull(OpenSpoolCodec.parse("{\"protocol\":\"otro\",\"type\":\"PLA\"}"))
        assertNull(OpenSpoolCodec.parse("no es json"))
        assertNull(OpenSpoolCodec.parse("[]"))
    }

    @Test
    fun `usa valores por defecto si faltan campos opcionales`() {
        val parsed = OpenSpoolCodec.parse("{\"protocol\":\"openspool\"}")
        assertNotNull(parsed)
        assertEquals("PLA", parsed!!.material)
        assertEquals("FFFFFF", parsed.colorHex)
        assertEquals("", parsed.brand)
        assertNull(parsed.weightGrams)
        assertNull(parsed.minTempC)
    }
}
