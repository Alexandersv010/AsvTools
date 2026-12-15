package com.alexandersv010.asvtools.feature.printers

import java.io.ByteArrayInputStream
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Parseo de respuestas de OctoPrint y Moonraker, y fotogramas MJPEG. */
class PrinterResponseParserTest {

    // ---------- OctoPrint ----------

    @Test
    fun `octoprint imprimiendo se lee completo`() {
        val job = """
            {
              "job": {"file": {"name": "cube.gcode", "display": "cube.gcode"}},
              "progress": {"completion": 42.5, "printTimeLeft": 3600},
              "state": "Printing"
            }
        """.trimIndent()
        val printer = """
            {
              "temperature": {
                "tool0": {"actual": 210.2, "target": 210.0},
                "bed": {"actual": 60.0, "target": 60.0}
              },
              "state": {"text": "Printing", "flags": {"printing": true, "paused": false, "error": false}}
            }
        """.trimIndent()

        val snapshot = PrinterResponseParser.parseOctoPrint(job, printer)!!

        assertEquals(PrinterStatus.PRINTING, snapshot.status)
        assertEquals(210.2, snapshot.nozzleTemp!!, 0.001)
        assertEquals(210.0, snapshot.nozzleTarget!!, 0.001)
        assertEquals(60.0, snapshot.bedTemp!!, 0.001)
        assertEquals(60.0, snapshot.bedTarget!!, 0.001)
        assertEquals(42.5, snapshot.progress!!, 0.001)
        assertEquals(3600L, snapshot.remainingSeconds)
        assertEquals("cube.gcode", snapshot.fileName)
    }

    @Test
    fun `octoprint en pausa y en espera`() {
        val paused = PrinterResponseParser.parseOctoPrint(
            """{"job":{"file":{"name":"pieza.gcode"}},"progress":{"completion":10.0,"printTimeLeft":null},"state":"Paused"}""",
            null,
        )!!
        assertEquals(PrinterStatus.PAUSED, paused.status)
        assertEquals("pieza.gcode", paused.fileName)
        assertNull(paused.remainingSeconds)

        val ready = PrinterResponseParser.parseOctoPrint(
            """{"job":{"file":null},"progress":{"completion":null,"printTimeLeft":null},"state":"Operational"}""",
            null,
        )!!
        assertEquals(PrinterStatus.READY, ready.status)
        assertNull(ready.progress)
        assertNull(ready.fileName)
    }

    @Test
    fun `octoprint con bandera de error o sin banderas conocidas`() {
        val error = PrinterResponseParser.parseOctoPrint(
            """{"job":{"state":"Error"},"progress":{}}""",
            """{"state":{"text":"Error","flags":{"error":true}}}""",
        )!!
        assertEquals(PrinterStatus.ERROR, error.status)

        val open = PrinterResponseParser.parseOctoPrint(
            """{"state":"Operational","job":{"file":{"name":"a.gcode"}},"progress":{"completion":100.0,"printTimeLeft":0}}""",
            """{"temperature":{"tool0":{"actual":25.0,"target":0.0},"bed":{"actual":24.5,"target":0.0}},"state":{"text":"Operational","flags":{"printing":false,"paused":false,"error":false}}}""",
        )!!
        assertEquals(PrinterStatus.READY, open.status)
        assertEquals(100.0, open.progress!!, 0.001)
    }

    @Test
    fun `octoprint con json roto devuelve null`() {
        assertNull(PrinterResponseParser.parseOctoPrint("<html>error</html>", null))
        assertNull(PrinterResponseParser.parseOctoPrint("[]", null))
    }

    // ---------- Moonraker ----------

    private val moonrakerObjects = """
        {
          "result": {
            "status": {
              "print_stats": {"filename": "benchy.gcode", "state": "printing", "print_duration": 100.0},
              "virtual_sdcard": {"progress": 0.5},
              "extruder": {"temperature": 205.5, "target": 210.0},
              "heater_bed": {"temperature": 59.8, "target": 60.0}
            }
          }
        }
    """.trimIndent()

    @Test
    fun `moonraker imprimiendo con metadatos estima el tiempo restante`() {
        val info = """{"result":{"state":"ready","state_message":"Klipper ready"}}"""
        val metadata = """{"result":{"estimated_time":300.0}}"""

        val snapshot = PrinterResponseParser.parseMoonraker(moonrakerObjects, info, metadata)!!

        assertEquals(PrinterStatus.PRINTING, snapshot.status)
        assertEquals(205.5, snapshot.nozzleTemp!!, 0.001)
        assertEquals(210.0, snapshot.nozzleTarget!!, 0.001)
        assertEquals(59.8, snapshot.bedTemp!!, 0.001)
        assertEquals(60.0, snapshot.bedTarget!!, 0.001)
        assertEquals(50.0, snapshot.progress!!, 0.001)
        assertEquals(200L, snapshot.remainingSeconds)
        assertEquals("benchy.gcode", snapshot.fileName)
    }

    @Test
    fun `moonraker sin metadatos estima por duracion y progreso`() {
        val snapshot = PrinterResponseParser.parseMoonraker(moonrakerObjects, null, null)!!

        assertEquals(PrinterStatus.PRINTING, snapshot.status)
        // duration 100 s al 50 % => quedan ~100 s
        assertEquals(100L, snapshot.remainingSeconds)
    }

    @Test
    fun `moonraker en pausa espera y error`() {
        fun body(state: String) = """
            {"result":{"status":{"print_stats":{"filename":"a.gcode","state":"$state","print_duration":10.0},
            "virtual_sdcard":{"progress":0.2},"extruder":{"temperature":200.0,"target":200.0},
            "heater_bed":{"temperature":60.0,"target":60.0}}}}
        """.trimIndent()

        assertEquals(
            PrinterStatus.PAUSED,
            PrinterResponseParser.parseMoonraker(body("paused"), null, null)!!.status,
        )
        assertEquals(
            PrinterStatus.READY,
            PrinterResponseParser.parseMoonraker(body("standby"), """{"result":{"state":"ready"}}""", null)!!.status,
        )
        assertEquals(
            PrinterStatus.READY,
            PrinterResponseParser.parseMoonraker(body("complete"), null, null)!!.status,
        )
        assertEquals(
            PrinterStatus.ERROR,
            PrinterResponseParser.parseMoonraker(body("error"), null, null)!!.status,
        )

        val failed = PrinterResponseParser.parseMoonraker(
            body("standby"),
            """{"result":{"state":"error","state_message":"MCU 'mcu' shutdown"}}""",
            null,
        )!!
        assertEquals(PrinterStatus.ERROR, failed.status)
        assertEquals("MCU 'mcu' shutdown", failed.stateMessage)
    }

    @Test
    fun `moonraker con json roto devuelve null`() {
        assertNull(PrinterResponseParser.parseMoonraker("no es json"))
        assertNull(PrinterResponseParser.parseMoonraker("""{"result":{}}"""))
    }

    @Test
    fun `detectar moonraker por su json`() {
        assertEquals(
            PrinterType.MOONRAKER,
            PrinterResponseParser.detectedKindFromJson(
                """{"result":{"klippy_connected":true,"moonraker_version":"0.9.0"}}""",
            ),
        )
        assertNull(PrinterResponseParser.detectedKindFromJson("""{"ok":true}"""))
        assertNull(PrinterResponseParser.detectedKindFromJson("<html></html>"))
    }

    // ---------- MJPEG ----------

    @Test
    fun `el lector mjpeg saca dos fotogramas seguidos`() {
        val first = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 1, 2, 0xFF.toByte(), 0xD9.toByte())
        val second = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 3, 4, 5, 0xFF.toByte(), 0xD9.toByte())
        val noise = "--boundary\r\nContent-Type: image/jpeg\r\n\r\n".toByteArray()
        val all = noise + first + "\r\n--boundary\r\n".toByteArray() + second + "\r\n".toByteArray()

        val input = ByteArrayInputStream(all)
        assertArrayEquals(first, MjpegFrameReader.readFrame(input))
        assertArrayEquals(second, MjpegFrameReader.readFrame(input))
        assertNull(MjpegFrameReader.readFrame(input))
    }

    @Test
    fun `el lector mjpeg corta si el fotograma es enorme`() {
        val huge = ByteArray(64) { index ->
            if (index == 0) 0xFF.toByte() else if (index == 1) 0xD8.toByte() else 1
        }

        val input = ByteArrayInputStream(huge)
        assertNull(MjpegFrameReader.readFrame(input, maxFrameBytes = 16))
    }
}
