package com.alexandersv010.asvtools.feature.images

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Nombres de archivo de las copias de imagen.
 *
 * Nunca se reutiliza el nombre del original: cada copia lleva la fecha y la
 * hora en que se generó, como `AsvTools-limpia-20261208-143005.jpg`.
 * Es puro Kotlin para poder probarlo sin dispositivo.
 */
object ImageFileNames {

    /** Prefijo de las copias sin metadatos. */
    const val CLEAN_PREFIX = "AsvTools-limpia"

    /** Prefijo de las copias redimensionadas o comprimidas. */
    const val COMPRESSED_PREFIX = "AsvTools-comprimida"

    /** Copia limpia en JPEG. */
    fun cleanJpeg(
        timestamp: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): String = withTimestamp(CLEAN_PREFIX, "jpg", timestamp, timeZone)

    /** Copia comprimida con la extensión del formato elegido. */
    fun compressed(
        extension: String,
        timestamp: Long = System.currentTimeMillis(),
        timeZone: TimeZone = TimeZone.getDefault(),
    ): String = withTimestamp(COMPRESSED_PREFIX, extension, timestamp, timeZone)

    /** Compone `<prefijo>-yyyyMMdd-HHmmss.<extensión>`. */
    fun withTimestamp(
        prefix: String,
        extension: String,
        timestamp: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
        locale: Locale = Locale.US,
    ): String {
        val format = SimpleDateFormat("yyyyMMdd-HHmmss", locale)
        format.timeZone = timeZone
        val cleanExtension = extension.trim().removePrefix(".").lowercase(Locale.US)
        return "$prefix-${format.format(Date(timestamp))}.$cleanExtension"
    }
}
