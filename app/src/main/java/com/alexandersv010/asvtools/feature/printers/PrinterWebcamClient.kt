package com.alexandersv010.asvtools.feature.printers

import javax.inject.Inject
import javax.inject.Singleton

/** Abre la URL de la webcam de una impresora (foto o stream MJPEG). */
@Singleton
class PrinterWebcamClient @Inject constructor(
    private val http: PrinterHttpClient,
) {
    fun openStream(url: String): PrinterHttpStream = http.openStream(
        url = url,
        connectTimeoutMs = PrinterHttpClient.CONNECT_TIMEOUT_MS,
        readTimeoutMs = PrinterHttpClient.STREAM_READ_TIMEOUT_MS,
    )
}
