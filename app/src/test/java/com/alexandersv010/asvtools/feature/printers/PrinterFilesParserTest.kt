package com.alexandersv010.asvtools.feature.printers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pruebas del parseo de las listas de archivos de OctoPrint y Moonraker. */
class PrinterFilesParserTest {

    @Test
    fun `parsea archivos anidados de OctoPrint y filtra lo que no es G-code`() {
        val body = """
            {
              "files": [
                {"name": "caja.gcode", "path": "caja.gcode", "type": "machinecode", "size": 1234},
                {
                  "name": "fotos",
                  "path": "fotos",
                  "type": "folder",
                  "children": [
                    {"name": "pieza.gco", "path": "fotos/pieza.gco", "type": "machinecode", "size": 500},
                    {"name": "notas.txt", "path": "fotos/notas.txt", "type": "file", "size": 10}
                  ]
                },
                {"name": "readme.txt", "path": "readme.txt", "type": "file", "size": 20},
                {"name": "suelto.g", "path": "suelto.g", "type": "machinecode", "size": 99}
              ]
            }
        """.trimIndent()

        val files = PrinterFilesParser.parseOctoPrintFiles(body)

        assertEquals(listOf("caja.gcode", "fotos/pieza.gco", "suelto.g"), files.map { file -> file.path })
        assertEquals(listOf("caja.gcode", "pieza.gco", "suelto.g"), files.map { file -> file.displayName })
        assertEquals(listOf(1234L, 500L, 99L), files.map { file -> file.sizeBytes })
    }

    @Test
    fun `parsea la lista de Moonraker y ordena por ruta`() {
        val body = """
            {
              "result": [
                {"path": "piezas/banco.gcode", "size": 2048},
                {"path": "config.txt", "size": 12},
                {"path": "root.g", "size": 99},
                {"path": "piezas/tapa.GCO", "size": 321}
              ]
            }
        """.trimIndent()

        val files = PrinterFilesParser.parseMoonrakerFiles(body)

        assertEquals(
            listOf("piezas/banco.gcode", "piezas/tapa.GCO", "root.g"),
            files.map { file -> file.path },
        )
        assertEquals(listOf("banco.gcode", "tapa.GCO", "root.g"), files.map { file -> file.displayName })
        assertEquals(listOf(2048L, 321L, 99L), files.map { file -> file.sizeBytes })
    }

    @Test
    fun `un JSON roto o sin lista devuelve una lista vacia`() {
        assertTrue(PrinterFilesParser.parseOctoPrintFiles("no es json").isEmpty())
        assertTrue(PrinterFilesParser.parseOctoPrintFiles("{}").isEmpty())
        assertTrue(PrinterFilesParser.parseMoonrakerFiles("{\"result\": 3}").isEmpty())
        assertTrue(PrinterFilesParser.parseMoonrakerFiles("[").isEmpty())
    }

    @Test
    fun `reconoce extensiones de G-code sin distinguir mayusculas`() {
        assertTrue(PrinterFilesParser.isGcodeName("pieza.gcode"))
        assertTrue(PrinterFilesParser.isGcodeName("PIEZA.GCO"))
        assertTrue(PrinterFilesParser.isGcodeName("pieza.g"))
        assertFalse(PrinterFilesParser.isGcodeName("pieza.stl"))
        assertFalse(PrinterFilesParser.isGcodeName("notas.txt"))
    }

    @Test
    fun `construye las URLs de descarga y codifica espacios`() {
        assertEquals(
            "http://192.168.1.50/api/files/local/piezas/banco%20final.gcode",
            PrinterFilesParser.octoPrintFileUrl(
                "http://192.168.1.50",
                "piezas/banco final.gcode",
            ),
        )
        assertEquals(
            "http://klipper.local/server/files/gcodes/caja%20grande/pieza%202.gcode",
            PrinterFilesParser.moonrakerFileUrl(
                "http://klipper.local",
                "caja grande/pieza 2.gcode",
            ),
        )
        assertEquals("carpeta%20uno/archivo%20final.gcode", PrinterFilesParser.encodePath("/carpeta uno/archivo final.gcode"))
        assertEquals("a/b", PrinterFilesParser.encodePath("/a/b/"))
        assertEquals("pieza.gcode", PrinterFilesParser.displayNameFromPath("carpeta/pieza.gcode"))
    }
}
