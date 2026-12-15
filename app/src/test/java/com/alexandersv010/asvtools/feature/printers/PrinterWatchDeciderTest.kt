package com.alexandersv010.asvtools.feature.printers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Avisos de fin o fallo solo cuando la impresión vigilada estaba en marcha. */
class PrinterWatchDeciderTest {

    @Test
    fun `imprimiendo que pasa a espera avisa de terminada`() {
        assertEquals(
            PrinterWatchEvent.FINISHED,
            PrinterWatchDecider.evaluate(PrinterStatus.PRINTING, PrinterStatus.READY),
        )
    }

    @Test
    fun `en pausa que pasa a espera avisa de terminada`() {
        assertEquals(
            PrinterWatchEvent.FINISHED,
            PrinterWatchDecider.evaluate(PrinterStatus.PAUSED, PrinterStatus.READY),
        )
    }

    @Test
    fun `imprimiendo o en pausa que pasa a error avisa de fallida`() {
        assertEquals(
            PrinterWatchEvent.FAILED,
            PrinterWatchDecider.evaluate(PrinterStatus.PRINTING, PrinterStatus.ERROR),
        )
        assertEquals(
            PrinterWatchEvent.FAILED,
            PrinterWatchDecider.evaluate(PrinterStatus.PAUSED, PrinterStatus.ERROR),
        )
    }

    @Test
    fun `sin estado anterior no avisa`() {
        assertNull(PrinterWatchDecider.evaluate(null, PrinterStatus.READY))
        assertNull(PrinterWatchDecider.evaluate(null, PrinterStatus.ERROR))
    }

    @Test
    fun `si no habia impresion en marcha no avisa`() {
        assertNull(PrinterWatchDecider.evaluate(PrinterStatus.READY, PrinterStatus.READY))
        assertNull(PrinterWatchDecider.evaluate(PrinterStatus.READY, PrinterStatus.ERROR))
        assertNull(PrinterWatchDecider.evaluate(PrinterStatus.ERROR, PrinterStatus.READY))
        assertNull(PrinterWatchDecider.evaluate(PrinterStatus.UNKNOWN, PrinterStatus.READY))
    }

    @Test
    fun `seguir imprimiendo o pausar no avisa`() {
        assertNull(PrinterWatchDecider.evaluate(PrinterStatus.PRINTING, PrinterStatus.PRINTING))
        assertNull(PrinterWatchDecider.evaluate(PrinterStatus.PRINTING, PrinterStatus.PAUSED))
        assertNull(PrinterWatchDecider.evaluate(PrinterStatus.PAUSED, PrinterStatus.PRINTING))
    }
}
