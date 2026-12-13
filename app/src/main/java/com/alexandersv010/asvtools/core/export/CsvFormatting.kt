package com.alexandersv010.asvtools.core.export

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Fecha y hora del CSV en un formato estable, independiente del idioma. */
internal fun csvDate(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date(millis))

/** Número del CSV con punto decimal, para que cualquier hoja lo lea igual. */
internal fun csvNumber(value: Double): String =
    String.format(Locale.US, "%.2f", value)

/** Entrecomilla un campo si lleva coma, comillas o saltos de línea. */
internal fun csvField(value: String): String {
    val needsQuotes = value.any { character ->
        character == ',' || character == '"' || character == '\n' || character == '\r'
    }
    if (!needsQuotes) return value
    return "\"" + value.replace("\"", "\"\"") + "\""
}

/** Una línea del CSV con todos sus campos escapados. */
internal fun csvLine(values: List<String>): String =
    values.joinToString(separator = ",") { value -> csvField(value) }
