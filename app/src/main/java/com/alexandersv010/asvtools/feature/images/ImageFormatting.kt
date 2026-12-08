package com.alexandersv010.asvtools.feature.images

import java.util.Locale

/**
 * Tamaño legible con unidades decimales, como en el resto de la app.
 *
 * Usa coma decimal en español (`4,14 MB`) y se mantiene en kB por debajo del
 * megabyte. Es puro Kotlin para probarlo sin dispositivo.
 */
fun formatFileSize(bytes: Long): String = when {
    bytes >= 1_000_000L -> String.format(Locale.getDefault(), "%.2f MB", bytes / 1_000_000.0)
    bytes >= 1_000L -> String.format(Locale.getDefault(), "%d kB", bytes / 1_000L)
    else -> "$bytes B"
}

/** Dimensiones tal y como se muestran: `3000 × 4000`. */
fun formatDimensions(width: Int, height: Int): String = "$width × $height"
