package com.alexandersv010.asvtools.core.tools

import java.text.Normalizer

/**
 * Búsqueda del hub y de una sección.
 *
 * Lógica pura y sin Android: quita tildes, ignora mayúsculas y exige que
 * todas las palabras escritas aparezcan en alguno de los campos de la
 * herramienta (nombre, sección, descripción o palabras clave).
 */
object HubSearch {

    private val marks = Regex("\\p{M}+")
    private val punctuation = Regex("[^a-z0-9\\s]+")
    private val spaces = Regex("\\s+")

    /**
     * Texto comparable: sin tildes, en minúsculas, sin signos y con un solo
     * espacio entre palabras. Así «G-code» y «gcode», o «Wi-Fi» y «wifi»,
     * encuentran lo mismo.
     */
    fun normalize(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFD)
        .replace(marks, "")
        .lowercase()
        .replace(punctuation, "")
        .replace(spaces, " ")
        .trim()

    /** Si la consulta está vacía no hay búsqueda; si tiene palabras, deben encajar todas. */
    fun matches(query: String, fields: List<String>): Boolean {
        val normalizedQuery = normalize(query)
        if (normalizedQuery.isEmpty()) return false
        val tokens = normalizedQuery.split(spaces).filter { token -> token.isNotEmpty() }
        val haystack = normalize(fields.joinToString(separator = " "))
        return tokens.all { token -> haystack.contains(token) }
    }

    /**
     * Ordena resultados de búsqueda para la pantalla a pantalla completa.
     *
     * Primero el título exacto o que empieza por la consulta; después las
     * coincidencias en el título, la sección y la descripción. Las iguales
     * conservan el orden original.
     */
    fun rank(query: String, candidates: List<SearchCandidate>): List<SearchCandidate> {
        val normalizedQuery = normalize(query)
        if (normalizedQuery.isEmpty()) return emptyList()
        return candidates
            .filter { candidate ->
                matches(
                    query = query,
                    fields = listOf(candidate.title, candidate.section, candidate.description),
                )
            }
            .sortedByDescending { candidate -> score(normalizedQuery, candidate) }
    }

    private fun score(query: String, candidate: SearchCandidate): Int {
        val title = normalize(candidate.title)
        val tokens = query.split(spaces).filter { token -> token.isNotEmpty() }
        var total = 0
        if (title == query) total += 100
        if (title.startsWith(query)) total += 60
        if (tokens.all { token -> title.contains(token) }) total += 40
        if (title.split(spaces).any { word -> word.startsWith(tokens.first()) }) total += 20
        if (normalize(candidate.section).contains(query)) total += 10
        if (normalize(candidate.description).contains(query)) total += 5
        return total
    }
}

/** Candidato mínimo para ordenar la búsqueda sin depender de Android. */
data class SearchCandidate(
    val key: String,
    val title: String,
    val section: String,
    val description: String,
)
