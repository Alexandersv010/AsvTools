package com.alexandersv010.asvtools.feature.texttools.json

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

/**
 * Formatea, minifica y valida JSON con el parser que ya trae el proyecto
 * (kotlinx.serialization). No hay dependencias nuevas.
 */
object JsonTools {

    const val MIN_INDENT = 0
    const val MAX_INDENT = 8

    /** Lee los espacios de sangría escritos a mano (0 a 8); null si no valen. */
    fun parseIndent(raw: String): Int? =
        com.alexandersv010.asvtools.core.ui.components.FreeValueRules.parseInteger(
            raw,
            MIN_INDENT,
            MAX_INDENT,
        )

    fun pretty(input: String, indent: Int): String {
        val element = parse(input)
        return render(element, " ".repeat(indent.coerceIn(MIN_INDENT, MAX_INDENT)))
    }

    fun minify(input: String): String = parse(input).toString()

    /** Devuelve null si es válido o un mensaje con la posición del error. */
    fun validate(input: String): String? {
        if (input.isBlank()) return "Escribe un JSON para validarlo."
        return try {
            parse(input)
            null
        } catch (error: SerializationException) {
            describe(error, input)
        }
    }

    private fun parse(input: String): JsonElement {
        if (input.isBlank()) throw SerializationException("El JSON está vacío.")
        return Json.parseToJsonElement(input)
    }

    private fun describe(error: SerializationException, input: String): String {
        val message = error.message.orEmpty().ifBlank { "JSON no válido." }
        val offset = Regex("at offset (\\d+)").find(message)?.groupValues?.get(1)?.toIntOrNull()
            ?: Regex("offset (\\d+)").find(message)?.groupValues?.get(1)?.toIntOrNull()

        if (offset == null) return "JSON no válido: $message"

        val safeOffset = offset.coerceIn(0, input.length)
        val before = input.substring(0, safeOffset)
        val line = before.count { it == '\n' } + 1
        val column = before.substringAfterLast('\n').length + 1
        val detail = message
            .substringBefore("JSON input:")
            .replace(Regex("at offset \\d+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
            .trimEnd(':')
        return "JSON no válido en línea $line, columna $column (posición $offset): $detail"
    }

    private fun render(element: JsonElement, unit: String, level: Int = 0): String =
        when (element) {
            is JsonObject -> if (element.isEmpty()) {
                "{}"
            } else {
                val inner = unit.repeat(level + 1)
                val closing = unit.repeat(level)
                element.entries.joinToString(
                    separator = ",\n",
                    prefix = "{\n",
                    postfix = "\n$closing}",
                ) { (key, value) ->
                    "$inner${JsonPrimitive(key)}: ${render(value, unit, level + 1)}"
                }
            }

            is JsonArray -> if (element.isEmpty()) {
                "[]"
            } else {
                val inner = unit.repeat(level + 1)
                val closing = unit.repeat(level)
                element.joinToString(
                    separator = ",\n",
                    prefix = "[\n",
                    postfix = "\n$closing]",
                ) { value -> "$inner${render(value, unit, level + 1)}" }
            }

            is JsonNull -> "null"
            is JsonPrimitive -> element.toString()
        }
}
