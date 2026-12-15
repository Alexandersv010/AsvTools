package com.alexandersv010.asvtools.feature.printers

import java.io.ByteArrayOutputStream
import java.io.InputStream

/** Lector de fotogramas JPEG de un stream MJPEG multipart. */
object MjpegFrameReader {

    /** Corta si un fotograma ocupa más de esto: no es una imagen normal. */
    const val MAX_FRAME_BYTES = 4 * 1024 * 1024

    /**
     * Lee del flujo hasta el siguiente fotograma JPEG completo (SOI … EOI).
     * Devuelve `null` si el flujo termina o supera [maxFrameBytes].
     */
    fun readFrame(input: InputStream, maxFrameBytes: Int = MAX_FRAME_BYTES): ByteArray? {
        val frame = ByteArrayOutputStream()
        var state = 0 // 0: nada, 1: vi FF, 2: dentro del JPEG
        var previous = -1
        var size = 0
        while (true) {
            val value = input.read()
            if (value == -1) return null
            if (state == 0) {
                if (previous == 0xFF && value == 0xD8) {
                    frame.write(0xFF)
                    frame.write(0xD8)
                    state = 2
                    size = 2
                    previous = value
                } else {
                    previous = value
                }
                continue
            }
            // Dentro del JPEG: copia y busca FF D9.
            frame.write(value)
            size++
            if (size > maxFrameBytes) return null
            if (previous == 0xFF && value == 0xD9) {
                return frame.toByteArray()
            }
            previous = value
        }
    }
}
