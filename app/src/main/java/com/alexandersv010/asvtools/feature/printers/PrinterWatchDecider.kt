package com.alexandersv010.asvtools.feature.printers

/**
 * Decide si un cambio de estado merece aviso mientras se vigila una impresión.
 *
 * Solo avisa de una impresión que estaba en marcha (imprimiendo o en pausa):
 * READY es «terminada» y ERROR es «fallida».
 */
object PrinterWatchDecider {

    fun evaluate(previous: PrinterStatus?, current: PrinterStatus): PrinterWatchEvent? {
        if (previous == null) return null
        val wasActive = previous == PrinterStatus.PRINTING || previous == PrinterStatus.PAUSED
        if (!wasActive) return null
        return when (current) {
            PrinterStatus.READY -> PrinterWatchEvent.FINISHED
            PrinterStatus.ERROR -> PrinterWatchEvent.FAILED
            else -> null
        }
    }
}
