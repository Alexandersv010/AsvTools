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
}
