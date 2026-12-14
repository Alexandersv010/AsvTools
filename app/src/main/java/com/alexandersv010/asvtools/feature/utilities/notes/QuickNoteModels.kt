package com.alexandersv010.asvtools.feature.utilities.notes

import java.text.Normalizer

/** Una nota rápida, con sus etiquetas ya separadas. */
data class QuickNote(
    val id: Long,
    val title: String,
    val body: String,
    val tags: List<String>,
    val pinned: Boolean,
    val createdAt: Long,
    val updatedAt: Long,
)

/**
 * Lógica pura de las notas rápidas.
 *
 * Sanea etiquetas, busca sin tildes ni mayúsculas y ordena con las fijadas
 * arriba. Nada toca Android: se prueba en la JVM.
 */
object QuickNoteMath {

    const val MAX_TAGS = 6
    const val MAX_TITLE = 120

    /** Separa por comas, quita espacios, pasa a minúsculas y evita repetidas. */
    fun parseTags(raw: String): List<String> = raw
        .split(',', '\n')
        .map { tag -> tag.trim().lowercase() }
        .filter { tag -> tag.isNotEmpty() }
        .distinct()
        .take(MAX_TAGS)

    /** Texto estable para guardar las etiquetas. */
    fun joinTags(tags: List<String>): String = tags.joinToString(separator = ",")

    /** ¿La nota coincide con la búsqueda? Mira título, texto y etiquetas. */
    fun matches(note: QuickNote, query: String): Boolean {
        val needle = normalize(query)
        if (needle.isEmpty()) return true
        return normalize(note.title).contains(needle) ||
            normalize(note.body).contains(needle) ||
            note.tags.any { tag -> normalize(tag).contains(needle) }
    }

    /** Etiquetas de todas las notas, sin repetir y en orden alfabético. */
    fun allTags(notes: List<QuickNote>): List<String> =
        notes.flatMap { note -> note.tags }.distinct().sorted()

    /**
     * Filtra por texto y por etiqueta y deja las fijadas primero.
     *
     * El orden de entrada ya viene de Room (fijadas y luego por edición), así
     * que aquí solo se filtra: no se reordena dos veces.
     */
    fun visible(notes: List<QuickNote>, query: String, tag: String?): List<QuickNote> =
        notes.filter { note ->
            (tag == null || tag in note.tags) && matches(note, query)
        }

    /** Compara dos notas para el orden de la lista. */
    fun compare(a: QuickNote, b: QuickNote): Int = when {
        a.pinned != b.pinned -> if (a.pinned) -1 else 1
        a.updatedAt != b.updatedAt -> b.updatedAt.compareTo(a.updatedAt)
        else -> b.id.compareTo(a.id)
    }

    /** Título corto para la lista cuando la nota no tiene título. */
    fun displayTitle(note: QuickNote): String = when {
        note.title.isNotBlank() -> note.title
        note.body.isNotBlank() -> note.body.lineSequence().first().take(MAX_TITLE)
        else -> ""
    }

    /** Minúsculas y sin tildes, para buscar igual que el hub. */
    private fun normalize(text: String): String {
        val lowered = text.lowercase()
        val decomposed = Normalizer.normalize(lowered, Normalizer.Form.NFD)
        return decomposed.filter { char -> char.category != CharCategory.NON_SPACING_MARK }
    }
}
