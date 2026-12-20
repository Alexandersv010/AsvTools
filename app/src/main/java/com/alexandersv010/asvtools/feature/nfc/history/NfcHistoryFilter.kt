package com.alexandersv010.asvtools.feature.nfc.history

import com.alexandersv010.asvtools.data.local.entity.NfcTagEntity
import java.text.Normalizer
import java.util.Locale

/**
 * Filtra el historial NFC por texto libre.
 *
 * Mira el resumen, el UID (con o sin dos puntos), el tipo visible, las
 * tecnologías y el contenido guardado. No distingue mayúsculas ni tildes y
 * todas las palabras de la consulta deben aparecer. Una consulta vacía devuelve
 * la lista tal cual.
 */
internal fun filterNfcHistory(tags: List<NfcTagEntity>, query: String): List<NfcTagEntity> {
    val tokens = normalizeSearch(query)
        .trim()
        .split(Regex("\\s+"))
        .filter { token -> token.isNotEmpty() }
    if (tokens.isEmpty()) return tags

    return tags.filter { tag ->
        val haystack = normalizeSearch(
            listOf(
                tag.summary,
                tag.uid,
                tag.type,
                typeSearchLabel(tag.type),
                tag.technologies,
                tag.content,
            ).joinToString(separator = " "),
        )
        tokens.all { token -> token in haystack }
    }
}

private fun normalizeSearch(value: String): String {
    val stripped = Normalizer.normalize(value, Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "")
    return stripped.lowercase(Locale.ROOT)
        .replace(":", "")
        .replace("-", "")
}

/** Palabras que el usuario ve en la lista para cada tipo guardado. */
private fun typeSearchLabel(type: String): String = when (type.uppercase(Locale.ROOT)) {
    "URI" -> "URL"
    "TEXT" -> "texto"
    "SMART_POSTER" -> "smart poster"
    "WIFI" -> "wifi"
    "VCARD" -> "vcard"
    "MIME" -> "mime"
    "EMPTY" -> "etiqueta vacia"
    "UNKNOWN" -> "desconocida"
    "NOT_NDEF" -> "sin ndef"
    else -> type
}
