package com.alexandersv010.asvtools.feature.networktools.whois

/** Valor JSON reducido; solo lo que necesita la respuesta RDAP. */
sealed interface JsonValue {
    data class Obj(val fields: Map<String, JsonValue>) : JsonValue
    data class Arr(val items: List<JsonValue>) : JsonValue
    data class Str(val value: String) : JsonValue
    data class Num(val value: Double) : JsonValue
    data class Bool(val value: Boolean) : JsonValue
    data object Null : JsonValue
}

/**
 * Parser JSON mínimo para RDAP.
 *
 * La app no usa org.json fuera de Android y las pruebas JVM lo necesitan, así
 * que este parser pequeño convierte la respuesta en objetos y listas. No
 * pretende ser un JSON completo: ignora espacios y acepta los tipos básicos.
 */
object RdapJsonParser {

    fun parse(text: String): JsonValue? {
        val reader = Reader(text)
        return runCatching {
            val value = reader.readValue() ?: return null
            reader.skipWhitespace()
            value
        }.getOrNull()
    }

    private class Reader(private val text: String) {
        private var index = 0

        fun skipWhitespace() {
            while (index < text.length && text[index].isWhitespace()) index++
        }

        fun readValue(): JsonValue? {
            skipWhitespace()
            if (index >= text.length) return null
            return when (val char = text[index]) {
                '{' -> readObject()
                '[' -> readArray()
                '"' -> readString()?.let { value -> JsonValue.Str(value) }
                't' -> readLiteral("true", JsonValue.Bool(true))
                'f' -> readLiteral("false", JsonValue.Bool(false))
                'n' -> readLiteral("null", JsonValue.Null)
                else -> if (char == '-' || char.isDigit()) readNumber() else null
            }
        }

        private fun readObject(): JsonValue? {
            index++ // {
            val fields = LinkedHashMap<String, JsonValue>()
            skipWhitespace()
            if (index < text.length && text[index] == '}') {
                index++
                return JsonValue.Obj(fields)
            }

            while (index < text.length) {
                skipWhitespace()
                val key = readString() ?: return null
                skipWhitespace()
                if (index >= text.length || text[index] != ':') return null
                index++
                val value = readValue() ?: return null
                fields[key] = value

                skipWhitespace()
                if (index >= text.length) return null
                when (text[index]) {
                    ',' -> index++
                    '}' -> {
                        index++
                        return JsonValue.Obj(fields)
                    }

                    else -> return null
                }
            }
            return null
        }

        private fun readArray(): JsonValue? {
            index++ // [
            val items = mutableListOf<JsonValue>()
            skipWhitespace()
            if (index < text.length && text[index] == ']') {
                index++
                return JsonValue.Arr(items)
            }

            while (index < text.length) {
                val value = readValue() ?: return null
                items.add(value)

                skipWhitespace()
                if (index >= text.length) return null
                when (text[index]) {
                    ',' -> index++
                    ']' -> {
                        index++
                        return JsonValue.Arr(items)
                    }

                    else -> return null
                }
            }
            return null
        }

        private fun readString(): String? {
            if (index >= text.length || text[index] != '"') return null
            index++
            val builder = StringBuilder()

            while (index < text.length) {
                val char = text[index]
                when {
                    char == '"' -> {
                        index++
                        return builder.toString()
                    }

                    char == '\\' -> {
                        index++
                        if (index >= text.length) return null
                        when (val escaped = text[index]) {
                            '"' -> builder.append('"')
                            '\\' -> builder.append('\\')
                            '/' -> builder.append('/')
                            'b' -> builder.append('\b')
                            'f' -> builder.append('\u000C')
                            'n' -> builder.append('\n')
                            'r' -> builder.append('\r')
                            't' -> builder.append('\t')
                            'u' -> {
                                if (index + 4 >= text.length) return null
                                val hex = text.substring(index + 1, index + 5)
                                val code = hex.toIntOrNull(16) ?: return null
                                builder.append(code.toChar())
                                index += 4
                            }

                            else -> return null
                        }
                        index++
                    }

                    else -> {
                        builder.append(char)
                        index++
                    }
                }
            }
            return null
        }

        private fun readNumber(): JsonValue? {
            val start = index
            while (index < text.length &&
                (text[index].isDigit() || text[index] in "+-.eE")
            ) {
                index++
            }
            val number = text.substring(start, index).toDoubleOrNull() ?: return null
            return JsonValue.Num(number)
        }

        private fun readLiteral(literal: String, value: JsonValue): JsonValue? {
            if (!text.startsWith(literal, index)) return null
            index += literal.length
            return value
        }
    }
}

/** Atajo para leer un campo de texto de un objeto. */
internal fun JsonValue.Obj.string(key: String): String? =
    (fields[key] as? JsonValue.Str)?.value?.takeIf { value -> value.isNotBlank() }

/** Atajo para leer una lista de textos de un objeto. */
internal fun JsonValue.Obj.stringList(key: String): List<String> =
    (fields[key] as? JsonValue.Arr)?.items
        ?.mapNotNull { item -> (item as? JsonValue.Str)?.value }
        ?.filter { value -> value.isNotBlank() }
        ?: emptyList()

/** Atajo para leer una lista de objetos. */
internal fun JsonValue.Obj.objects(key: String): List<JsonValue.Obj> =
    (fields[key] as? JsonValue.Arr)?.items?.mapNotNull { item -> item as? JsonValue.Obj }
        ?: emptyList()
