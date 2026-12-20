package com.alexandersv010.asvtools.feature.docs

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Resoluciones de escaneo ofrecidas al guardar. */
enum class ScanResolution(val widthPx: Int) {
    SMALL(1_240),
    MEDIUM(1_653),
    LARGE(2_480),
}

/** Límites y lectura del ancho libre de escaneo. */
object ScanResolutionRules {
    const val MIN_WIDTH_PX = 400
    const val MAX_WIDTH_PX = 6_000

    fun parseWidthPx(raw: String): Int? =
        com.alexandersv010.asvtools.core.ui.components.FreeValueRules.parseInteger(
            raw,
            MIN_WIDTH_PX,
            MAX_WIDTH_PX,
        )
}

/** Primer nombre propuesto al crear un documento. */
fun suggestedDocumentName(
    timestamp: Long = System.currentTimeMillis(),
    zone: ZoneId = ZoneId.systemDefault(),
): String {
    val date = Instant.ofEpochMilli(timestamp).atZone(zone)
    val stamp = date.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH-mm", Locale("es", "ES")))
    return "Documento $stamp"
}

/** Largo máximo del nombre de un documento. */
const val MAX_DOCUMENT_NAME_LENGTH = 60

/**
 * Limpia un nombre para que valga como nombre de archivo.
 *
 * Quita barras, dos puntos y signos problemáticos, junta espacios y recorta el
 * largo. Si queda vacío, usa [fallback].
 */
fun sanitizeDocumentName(raw: String, fallback: String = "Documento"): String {
    val cleaned = raw
        .replace(Regex("[/\\\\:*?\"<>|\\u0000-\\u001F]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
        .trimEnd('.')
        .take(MAX_DOCUMENT_NAME_LENGTH)
        .trim()
    return cleaned.ifBlank { fallback }
}

/**
 * Nombre de archivo libre dentro de un conjunto de nombres ya usados.
 * Añade « (2)», « (3)»… antes de la extensión.
 */
fun uniqueFileName(
    baseName: String,
    extension: String = "pdf",
    existing: Set<String>,
): String {
    val cleanBase = sanitizeDocumentName(baseName)
    val cleanExtension = extension.lowercase(Locale("es", "ES"))
    val first = "$cleanBase.$cleanExtension"
    if (first !in existing) return first

    var counter = 2
    while (true) {
        val candidate = "$cleanBase ($counter).$cleanExtension"
        if (candidate !in existing) return candidate
        counter++
        if (counter > 9_999) return "$cleanBase-${System.nanoTime()}.$cleanExtension"
    }
}

/** Búsqueda del historial de documentos por nombre. */
fun filterDocuments(documents: List<String>, query: String): List<String> {
    val normalized = normalizeDocumentSearch(query)
    if (normalized.isEmpty()) return documents
    return documents.filter { name ->
        normalizeDocumentSearch(name).contains(normalized)
    }
}

/** Minúsculas y sin acentos, para que «escaneo» encuentre «Escáneo». */
fun normalizeDocumentSearch(text: String): String =
    java.text.Normalizer.normalize(text.lowercase().trim(), java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")

/** Nombre sin la extensión, para mostrarlo en la lista. */
fun displayDocumentName(fileName: String): String =
    fileName.substringBeforeLast('.', fileName)

/** Peso legible: «1,4 MB» o «820 kB». */
fun formatDocumentSize(bytes: Long): String = when {
    bytes >= 1_048_576 -> String.format(Locale("es", "ES"), "%.1f MB", bytes / 1_048_576.0)
    bytes >= 1_024 -> String.format(Locale("es", "ES"), "%.0f kB", bytes / 1_024.0)
    else -> "$bytes B"
}
