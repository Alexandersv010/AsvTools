package com.alexandersv010.asvtools.feature.texttools.dataconv

import java.time.ZoneId
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Lógica pura del conversor de datos: CSV ↔ JSON, unidades y epoch. */
class DataConverterMathTest {

    @Test
    fun `detecta coma y punto y coma en la cabecera`() {
        assertEquals(',', DataConverterMath.detectDelimiter("a,b\n1,2"))
        assertEquals(';', DataConverterMath.detectDelimiter("a;b\n1;2"))
        assertEquals(';', DataConverterMath.detectDelimiter("\uFEFFa;b;c\n1,2;3"))
    }

    @Test
    fun `csv con punto y coma conserva ceros a la izquierda como texto`() {
        val conversion = DataConverterMath.csvToJson("codigo;nombre\n00123;Ana\n00007;Luis")
        assertEquals(';', conversion.delimiter)
        assertEquals(2, conversion.rowCount)
        assertEquals(2, conversion.columnCount)
        assertTrue(conversion.warnings.isEmpty())
        assertTrue(conversion.output.contains("\"codigo\": \"00123\""))
        assertTrue(conversion.output.contains("\"codigo\": \"00007\""))
    }

    @Test
    fun `csv con comillas comas y saltos de línea se parsea bien`() {
        val csv = "nombre;nota\n\"Pérez, Ana\";\"dice \"\"hola\"\"\"\n\"Luis\";\"dos\nlíneas\""
        val rows = DataConverterMath.parseCsv(csv, ';')
        assertEquals(3, rows.size)
        assertEquals(listOf("Pérez, Ana", "dice \"hola\""), rows[1])
        assertEquals(listOf("Luis", "dos\nlíneas"), rows[2])
    }

    @Test
    fun `avisa de filas con más o menos columnas y rellena las que faltan`() {
        val conversion = DataConverterMath.csvToJson("a,b\n1,2,3\n4")
        assertEquals(2, conversion.warnings.size)
        assertEquals(CsvWarningKind.TOO_MANY_COLUMNS, conversion.warnings[0].kind)
        assertEquals(2, conversion.warnings[0].line)
        assertEquals(3, conversion.warnings[0].actual)
        assertEquals(CsvWarningKind.TOO_FEW_COLUMNS, conversion.warnings[1].kind)
        assertEquals(3, conversion.warnings[1].line)
        assertTrue(conversion.output.contains("\"b\": \"\""))
    }

    @Test
    fun `cabeceras repetidas o vacías reciben nombre único`() {
        val conversion = DataConverterMath.csvToJson("a,,a\n1,2,3")
        assertTrue(conversion.output.contains("\"columna_2\": \"2\""))
        assertTrue(conversion.output.contains("\"a_2\": \"3\""))
    }

    @Test
    fun `json a csv une las claves de todos los objetos y escapa campos`() {
        val json = "[{\"a\":\"00123\",\"b\":\"x;y\"},{\"a\":2,\"c\":\"dice \\\"hola\\\"\"}]"
        val conversion = DataConverterMath.jsonToCsv(json, ';')
        val lines = conversion.output.lines()
        assertEquals("a;b;c", lines[0])
        assertEquals("00123;\"x;y\";", lines[1])
        assertEquals("2;;\"dice \"\"hola\"\"\"", lines[2])
        assertEquals(3, conversion.columnCount)
        assertEquals(2, conversion.rowCount)
    }

    @Test
    fun `json a csv rechaza textos que no son lista de objetos`() {
        val failed = runCatching { DataConverterMath.jsonToCsv("{\"a\":1}") }
        assertTrue(failed.isFailure)
        assertTrue(runCatching { DataConverterMath.jsonToCsv("[1,2]") }.isFailure)
        assertTrue(runCatching { DataConverterMath.jsonToCsv("no es json") }.isFailure)
    }

    @Test
    fun `csv vacío o solo con cabeceras`() {
        assertTrue(runCatching { DataConverterMath.csvToJson("") }.isFailure)
        val onlyHeader = DataConverterMath.csvToJson("a,b\n")
        assertEquals("[]", onlyHeader.output)
        assertEquals(0, onlyHeader.rowCount)
    }

    @Test
    fun `convierte unidades SI e IEC`() {
        assertEquals(1_000_000.0, DataConverterMath.convertBytes(1.0, DataUnit.MB, DataUnit.BYTE)!!, 0.001)
        assertEquals(1048576.0, DataConverterMath.convertBytes(1.0, DataUnit.MIB, DataUnit.BYTE)!!, 0.001)
        assertEquals(0.953674, DataConverterMath.convertBytes(1.0, DataUnit.MB, DataUnit.MIB)!!, 0.000001)
        assertEquals(1024.0, DataConverterMath.convertBytes(1.0, DataUnit.GIB, DataUnit.MIB)!!, 0.001)
        assertEquals(0.0, DataConverterMath.convertBytes(0.0, DataUnit.GB, DataUnit.KB)!!, 0.0)
        assertNull(DataConverterMath.convertBytes(-1.0, DataUnit.MB, DataUnit.KB))
        assertNull(DataConverterMath.convertBytes(Double.NaN, DataUnit.MB, DataUnit.KB))
    }

    @Test
    fun `formatea números con coma y sin ceros sobrantes`() {
        assertEquals("0,5", DataConverterMath.formatNumber(0.5))
        assertEquals("1", DataConverterMath.formatNumber(1.0))
        assertEquals("0", DataConverterMath.formatNumber(0.0))
        assertEquals("1,5", DataConverterMath.formatNumber(1.5))
    }

    @Test
    fun `epoch en segundos y milisegundos pasa a fecha local UTC`() {
        val utc = ZoneId.of("UTC")
        val seconds = DataConverterMath.epochToLocal("1700000000", utc)!!
        assertEquals(1_700_000_000L, seconds.seconds)
        assertEquals(1_700_000_000_000L, seconds.millis)
        assertEquals("2023-11-14 22:13:20 +00:00", seconds.localText)

        val millis = DataConverterMath.epochToLocal("1700000000123", utc)!!
        assertEquals(1_700_000_000L, millis.seconds)
        assertEquals(1_700_000_000_123L, millis.millis)
        assertNull(DataConverterMath.epochToLocal("abc", utc))
        assertNull(DataConverterMath.epochToLocal("", utc))
    }

    @Test
    fun `fecha local vuelve a epoch en segundos y milisegundos`() {
        val utc = ZoneOffset.UTC
        val result = DataConverterMath.localToEpoch("2023-11-14 22:13:20", utc)!!
        assertEquals(1_700_000_000L, result.seconds)
        assertEquals(1_700_000_000_000L, result.millis)

        val startOfDay = DataConverterMath.localToEpoch("2023-11-14", utc)!!
        assertEquals(1_699_920_000L, startOfDay.seconds)
        assertNull(DataConverterMath.localToEpoch("14/11/2023", utc))
        assertNull(DataConverterMath.localToEpoch("", utc))
    }
}
