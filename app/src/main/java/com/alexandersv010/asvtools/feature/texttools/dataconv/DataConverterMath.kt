package com.alexandersv010.asvtools.feature.texttools.dataconv

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject

/** Modos de la pantalla de conversión de datos. */
enum class DataConverterMode {
    CSV_TO_JSON,
    JSON_TO_CSV,
    UNITS,
    EPOCH,
}

/** Aviso de una fila CSV con más o menos columnas que la cabecera. */
enum class CsvWarningKind {
    TOO_MANY_COLUMNS,
    TOO_FEW_COLUMNS,
}

data class CsvWarning(
    val line: Int,
    val expected: Int,
    val actual: Int,
    val kind: CsvWarningKind,
)

/** Resultado de una conversión CSV ↔ JSON. */
data class CsvConversion(
    val output: String,
    val delimiter: Char,
    val columnCount: Int,
    val rowCount: Int,
    val warnings: List<CsvWarning>,
)

/** Unidades de datos decimales (SI) y binarias (IEC). */
enum class DataUnit(val label: String, val bytes: Double) {
    BYTE("B", 1.0),
    KB("KB", 1_000.0),
    MB("MB", 1_000_000.0),
    GB("GB", 1_000_000_000.0),
    TB("TB", 1_000_000_000_000.0),
    KIB("KiB", 1024.0),
    MIB("MiB", 1024.0 * 1024.0),
    GIB("GiB", 1024.0 * 1024.0 * 1024.0),
    TIB("TiB", 1024.0 * 1024.0 * 1024.0 * 1024.0),
}

/** Epoch en segundos y milisegundos con la fecha local ya formateada. */
data class EpochResult(
    val seconds: Long,
    val millis: Long,
    val localText: String,
)

/**
 * Lógica pura del conversor de datos: CSV ↔ JSON, unidades SI/IEC y marcas de
 * tiempo epoch. No toca Android ni depende de la zona del sistema en las
 * pruebas: la zona se pasa como parámetro.
 */
object DataConverterMath {

    private val prettyJson = Json { prettyPrint = true }
    private val epochFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss xxx")

    // --- CSV ↔ JSON ---------------------------------------------------------

    /** Detecta coma o punto y coma mirando la primera línea con contenido. */
    fun detectDelimiter(csv: String): Char {
        val clean = csv.removePrefix("\uFEFF")
        val firstLine = clean.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty()
        var commas = 0
        var semicolons = 0
        var inQuotes = false
        var i = 0
        while (i < firstLine.length) {
            val c = firstLine[i]
            if (c == '"') {
                if (inQuotes && i + 1 < firstLine.length && firstLine[i + 1] == '"') {
                    i += 2
                    continue
                }
                inQuotes = !inQuotes
            } else if (!inQuotes) {
                when (c) {
                    ',' -> commas++
                    ';' -> semicolons++
                }
            }
            i++
        }
        return if (semicolons > commas) ';' else ','
    }

    /**
     * Parsea CSV con comillas dobles, comillas escapadas y saltos de línea
     * dentro de un campo. Quita el BOM y las líneas vacías del final.
     */
    fun parseCsv(csv: String, delimiter: Char): List<List<String>> {
        val text = csv.removePrefix("\uFEFF")
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < text.length) {
            val c = text[i]
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < text.length && text[i + 1] == '"') {
                        field.append('"')
                        i += 2
                        continue
                    }
                    inQuotes = false
                    i++
                    continue
                }
                field.append(c)
                i++
                continue
            }
            when (c) {
                '"' -> if (field.isEmpty()) {
                    inQuotes = true
                    i++
                } else {
                    field.append(c)
                    i++
                }

                delimiter -> {
                    row.add(field.toString())
                    field.clear()
                    i++
                }

                '\r', '\n' -> {
                    if (c == '\r' && i + 1 < text.length && text[i + 1] == '\n') i++
                    row.add(field.toString())
                    field.clear()
                    rows.add(row)
                    row = mutableListOf()
                    i++
                }

                else -> {
                    field.append(c)
                    i++
                }
            }
        }
        if (field.isNotEmpty() || row.isNotEmpty()) {
            row.add(field.toString())
            rows.add(row)
        }
        while (rows.isNotEmpty() && rows.last().size == 1 && rows.last()[0].isEmpty()) {
            rows.removeAt(rows.lastIndex)
        }
        return rows
    }

    /**
     * Convierte CSV a una lista JSON de objetos. La primera fila son las
     * cabeceras y todos los valores se guardan como texto, así se conservan
     * los ceros a la izquierda (`"00123"`).
     */
    fun csvToJson(csv: String, delimiter: Char? = null): CsvConversion {
        if (csv.isBlank()) throw IllegalArgumentException("El CSV está vacío.")
        val used = delimiter ?: detectDelimiter(csv)
        val rows = parseCsv(csv, used)
        if (rows.isEmpty()) throw IllegalArgumentException("El CSV está vacío.")
        val rawHeader = rows.first()
        if (rawHeader.all { it.isBlank() }) {
            throw IllegalArgumentException("La primera fila debe tener cabeceras.")
        }
        val headers = uniqueHeaders(rawHeader)
        val dataRows = rows.drop(1)
        val warnings = mutableListOf<CsvWarning>()
        val array = buildJsonArray {
            dataRows.forEachIndexed { index, row ->
                val line = index + 2
                if (row.size > headers.size) {
                    warnings += CsvWarning(
                        line = line,
                        expected = headers.size,
                        actual = row.size,
                        kind = CsvWarningKind.TOO_MANY_COLUMNS,
                    )
                } else if (row.size < headers.size) {
                    warnings += CsvWarning(
                        line = line,
                        expected = headers.size,
                        actual = row.size,
                        kind = CsvWarningKind.TOO_FEW_COLUMNS,
                    )
                }
                add(
                    buildJsonObject {
                        headers.forEachIndexed { column, header ->
                            put(header, JsonPrimitive(row.getOrElse(column) { "" }))
                        }
                    },
                )
            }
        }
        val output = if (dataRows.isEmpty()) "[]" else prettyJson.encodeToString(
            JsonElement.serializer(),
            array,
        )
        return CsvConversion(
            output = output,
            delimiter = used,
            columnCount = headers.size,
            rowCount = dataRows.size,
            warnings = warnings,
        )
    }

    /**
     * Convierte una lista JSON de objetos a CSV. Usa la unión de claves en el
     * orden en que aparecen; los valores que faltan quedan vacíos y los objetos
     * o listas anidados se escriben como JSON compacto.
     */
    fun jsonToCsv(json: String, delimiter: Char = ','): CsvConversion {
        if (json.isBlank()) throw IllegalArgumentException("El JSON está vacío.")
        val element = try {
            Json.parseToJsonElement(json)
        } catch (_: SerializationException) {
            throw IllegalArgumentException("El JSON no es válido.")
        } catch (_: IllegalArgumentException) {
            throw IllegalArgumentException("El JSON no es válido.")
        }
        val array = element as? JsonArray
            ?: throw IllegalArgumentException("El JSON debe ser una lista de objetos.")
        if (array.isEmpty()) throw IllegalArgumentException("La lista JSON está vacía.")
        val objects = array.map { item ->
            item as? JsonObject
                ?: throw IllegalArgumentException("Cada fila debe ser un objeto JSON.")
        }
        val headers = mutableListOf<String>()
        objects.forEach { obj ->
            obj.keys.forEach { key -> if (key !in headers) headers += key }
        }
        if (headers.isEmpty()) throw IllegalArgumentException("Los objetos no tienen campos.")

        val lines = mutableListOf<String>()
        lines += headers.joinToString(delimiter.toString()) { escapeCsv(it, delimiter) }
        objects.forEach { obj ->
            lines += headers.joinToString(delimiter.toString()) { header ->
                escapeCsv(csvValue(obj[header]), delimiter)
            }
        }
        return CsvConversion(
            output = lines.joinToString("\n"),
            delimiter = delimiter,
            columnCount = headers.size,
            rowCount = objects.size,
            warnings = emptyList(),
        )
    }

    private fun uniqueHeaders(raw: List<String>): List<String> {
        val seen = mutableMapOf<String, Int>()
        return raw.mapIndexed { index, value ->
            val base = value.trim().ifEmpty { "columna_${index + 1}" }
            val count = (seen[base] ?: 0) + 1
            seen[base] = count
            if (count == 1) base else "${base}_$count"
        }
    }

    private fun csvValue(value: JsonElement?): String = when (value) {
        null, is JsonNull -> ""
        is JsonPrimitive -> if (value.isString) value.content else value.toString()
        else -> value.toString()
    }

    private fun escapeCsv(value: String, delimiter: Char): String =
        if (value.any { it == delimiter || it == '"' || it == '\n' || it == '\r' }) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }

    // --- Unidades de datos --------------------------------------------------

    /** Convierte entre unidades SI/IEC; null si el valor no es válido. */
    fun convertBytes(value: Double, from: DataUnit, to: DataUnit): Double? {
        if (!value.isFinite() || value < 0.0) return null
        val result = value * from.bytes / to.bytes
        return result.takeIf { it.isFinite() }
    }

    /** Número con hasta 6 decimales, sin ceros sobrantes y con coma decimal. */
    fun formatNumber(value: Double): String {
        if (!value.isFinite()) return "—"
        val text = String.format(Locale.US, "%.6f", value)
            .trimEnd('0')
            .trimEnd('.')
            .ifEmpty { "0" }
        return text.replace('.', ',')
    }

    // --- Epoch ↔ fecha local -----------------------------------------------

    /**
     * Convierte una marca epoch a fecha local. Los valores con 12 o más
     * dígitos (o su equivalente negativo) se tratan como milisegundos; el
     * resto, como segundos.
     */
    fun epochToLocal(raw: String, zone: ZoneId = ZoneId.systemDefault()): EpochResult? {
        val clean = raw.trim()
        if (!Regex("-?\\d+").matches(clean)) return null
        val value = clean.toLongOrNull() ?: return null
        val isMillis = value >= 100_000_000_000L || value <= -100_000_000_000L
        val instant = try {
            if (isMillis) Instant.ofEpochMilli(value) else Instant.ofEpochSecond(value)
        } catch (_: Exception) {
            return null
        }
        val seconds = instant.epochSecond
        val millis = instant.toEpochMilli()
        val localText = instant.atZone(zone).format(epochFormatter)
        return EpochResult(seconds = seconds, millis = millis, localText = localText)
    }

    /** Convierte una fecha local escrita a mano a epoch en segundos y ms. */
    fun localToEpoch(raw: String, zone: ZoneId = ZoneId.systemDefault()): EpochResult? {
        val clean = raw.trim()
        if (clean.isEmpty()) return null
        val dateTimePatterns = listOf(
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd HH:mm",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd'T'HH:mm",
            "yyyy/MM/dd HH:mm:ss",
            "yyyy/MM/dd HH:mm",
        )
        val localDateTime = dateTimePatterns.firstNotNullOfOrNull { pattern ->
            try {
                LocalDateTime.parse(clean, DateTimeFormatter.ofPattern(pattern))
            } catch (_: DateTimeParseException) {
                null
            }
        }
        val date = localDateTime?.toLocalDate() ?: try {
            LocalDate.parse(clean)
        } catch (_: DateTimeParseException) {
            return null
        }
        val instant = try {
            (localDateTime ?: date.atStartOfDay()).atZone(zone).toInstant()
        } catch (_: Exception) {
            return null
        }
        val seconds = instant.epochSecond
        val millis = instant.toEpochMilli()
        val localText = instant.atZone(zone).format(epochFormatter)
        return EpochResult(seconds = seconds, millis = millis, localText = localText)
    }
}
