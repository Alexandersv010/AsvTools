package com.alexandersv010.asvtools.feature.images.exif

import java.util.Locale
import kotlin.math.abs
import kotlin.math.round

/**
 * Metadatos de la imagen tal y como se muestran antes de limpiar.
 *
 * Es un modelo sin Android para que la pantalla y las pruebas no dependan de
 * `ExifInterface`.
 */
data class ExifSnapshot(
    val width: Int,
    val height: Int,
    val fileSizeBytes: Long,
    val mimeType: String?,
    val displayName: String?,
    val dateTimeOriginal: String?,
    val make: String?,
    val model: String?,
    val software: String?,
    val orientation: Int,
    val iso: String?,
    val exposureTime: String?,
    val focalLength: String?,
    val aperture: String?,
    val latitude: Double?,
    val longitude: Double?,
) {
    /** Hay coordenadas que mostrar y que quitar. */
    val hasLocation: Boolean get() = latitude != null && longitude != null

    /** «Fabricante modelo» sin repetir textos ni dejar huecos. */
    val cameraLabel: String?
        get() = listOfNotNull(
            make?.trim()?.takeIf { it.isNotEmpty() },
            model?.trim()?.takeIf { it.isNotEmpty() && it != make?.trim() },
        ).joinToString(" ").takeIf { it.isNotEmpty() }

    /** Coordenadas con cuatro decimales, que es lo que muestra la pantalla. */
    fun coordinatesLabel(): String? {
        val lat = latitude ?: return null
        val lon = longitude ?: return null
        return String.format(Locale.getDefault(), "%.4f, %.4f", lat, lon)
    }

    /** Enlace para abrir el punto en el mapa (solo se abre si el usuario toca). */
    fun openStreetMapUrl(): String? {
        val lat = latitude ?: return null
        val lon = longitude ?: return null
        return "https://www.openstreetmap.org/?mlat=$lat&mlon=$lon#map=17/$lat/$lon"
    }
}

/**
 * Apertura EXIF en formato visible, por ejemplo `f/1.8`.
 *
 * Acepta valores decimales (`1.8`) y racionales (`18/10`), con o sin `f/`
 * delante. Devuelve null si está vacío o no es un número positivo.
 */
fun formatAperture(raw: String?): String? {
    val value = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val clean = value.removePrefix("f/").removePrefix("F/").replace(',', '.').trim()
    val parts = clean.split('/')
    val number = when (parts.size) {
        1 -> parts[0].trim().toDoubleOrNull()
        2 -> {
            val numerator = parts[0].trim().toDoubleOrNull() ?: return null
            val denominator = parts[1].trim().toDoubleOrNull() ?: return null
            if (denominator == 0.0) null else numerator / denominator
        }
        else -> null
    } ?: return null
    if (!number.isFinite() || number <= 0.0) return null
    val rounded = round(number * 10.0) / 10.0
    val text = if (abs(rounded - rounded.toInt()) < 0.0001) {
        rounded.toInt().toString()
    } else {
        String.format(Locale.US, "%.1f", rounded)
    }
    return "f/$text"
}

/**
 * Normaliza la fecha EXIF (`2026:12:08 14:30:05`) al formato visible
 * (`08/12/2026 14:30:05`). Si no encaja, se devuelve el texto original.
 */
fun formatExifDate(raw: String?): String? {
    val value = raw?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    val match = Regex("""(\d{4}):(\d{2}):(\d{2})[ T](\d{2}):(\d{2}):(\d{2})""").find(value)
        ?: return value
    val (year, month, day, hour, minute, second) = match.destructured
    return "$day/$month/$year $hour:$minute:$second"
}
