package com.alexandersv010.asvtools.feature.compass.route.processing

import java.text.SimpleDateFormat
import java.time.Instant
import java.util.Date
import java.util.Locale

/** Nombre de archivo de una ruta: `AsvTools-ruta-YYYYMMDD-HHmm.ext`. */
object RouteExportNames {

    private const val PREFIX = "AsvTools-ruta"

    /** Fecha y hora de inicio de la ruta, en la zona horaria del móvil. */
    fun fileName(startedAt: Long, extension: String): String {
        val stamp = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date(startedAt))
        return "$PREFIX-$stamp.$extension"
    }
}

/** Formatos de exportación disponibles en el detalle de la ruta. */
enum class RouteExportFormat(val extension: String, val mimeType: String) {
    GPX("gpx", "application/gpx+xml"),
    CSV("csv", "text/csv"),
}

/** Construye el texto del formato pedido a partir de los puntos ya filtrados. */
fun RouteExportFormat.buildContent(routeName: String, samples: List<RouteSample>): String =
    when (this) {
        RouteExportFormat.GPX -> RouteGpxBuilder.build(routeName, samples)
        RouteExportFormat.CSV -> RouteCsvBuilder.build(samples)
    }

/**
 * Genera un GPX 1.1 con `ele`, `time` y extensiones propias `asv:speed` y
 * `asv:accuracy`. La velocidad de cada punto se calcula con el tiempo
 * transcurrido desde el punto anterior.
 */
object RouteGpxBuilder {

    private const val NAMESPACE = "http://www.topografix.com/GPX/1/1"
    private const val EXTENSION_NAMESPACE = "https://asvtools.app/gpx/1"

    fun build(routeName: String, samples: List<RouteSample>): String {
        val builder = StringBuilder()
        builder.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        builder.append("<gpx version=\"1.1\" creator=\"AsvTools\"")
        builder.append(" xmlns=\"").append(NAMESPACE).append('"')
        builder.append(" xmlns:asv=\"").append(EXTENSION_NAMESPACE).append("\">\n")
        builder.append("  <metadata>\n")
        builder.append("    <name>").append(escapeXml(routeName)).append("</name>\n")
        samples.firstOrNull()?.let { first ->
            builder.append("    <time>").append(isoTimestamp(first.timestamp)).append("</time>\n")
        }
        builder.append("  </metadata>\n")
        builder.append("  <trk>\n")
        builder.append("    <name>").append(escapeXml(routeName)).append("</name>\n")
        builder.append("    <trkseg>\n")

        samples.forEachIndexed { index, sample ->
            val speed = segmentSpeedMps(samples, index)
            builder.append("      <trkpt lat=\"").append(format(sample.latitude, 7))
            builder.append("\" lon=\"").append(format(sample.longitude, 7)).append("\">\n")
            sample.altitude?.takeIf { it.isFinite() }?.let { altitude ->
                builder.append("        <ele>").append(format(altitude, 1)).append("</ele>\n")
            }
            builder.append("        <time>").append(isoTimestamp(sample.timestamp)).append("</time>\n")
            builder.append("        <extensions>\n")
            builder.append("          <asv:speed>").append(format(speed, 2)).append("</asv:speed>\n")
            builder.append("          <asv:accuracy>").append(format(sample.accuracy, 1))
            builder.append("</asv:accuracy>\n")
            builder.append("        </extensions>\n")
            builder.append("      </trkpt>\n")
        }

        builder.append("    </trkseg>\n")
        builder.append("  </trk>\n")
        builder.append("</gpx>\n")
        return builder.toString()
    }

    private fun segmentSpeedMps(samples: List<RouteSample>, index: Int): Double {
        if (index == 0) return 0.0
        val previous = samples[index - 1]
        val current = samples[index]
        val deltaMs = current.timestamp - previous.timestamp
        if (deltaMs <= 0L) return 0.0
        val distance = distanceBetweenMeters(
            previous.latitude,
            previous.longitude,
            current.latitude,
            current.longitude,
        )
        return distance * 1_000.0 / deltaMs
    }
}

/**
 * Genera el CSV de la ruta con la cabecera
 * `timestamp,latitud,longitud,altitud,velocidad,precisión`.
 *
 * Los campos de texto se entrecomillan si hace falta, así el archivo se abre
 * igual en hojas de cálculo.
 */
object RouteCsvBuilder {

    val HEADER: List<String> = listOf(
        "timestamp",
        "latitud",
        "longitud",
        "altitud",
        "velocidad",
        "precisión",
    )

    fun build(samples: List<RouteSample>): String {
        val builder = StringBuilder()
        builder.append(HEADER.joinToString(separator = ",")).append('\n')
        samples.forEachIndexed { index, sample ->
            val speed = if (index == 0) {
                0.0
            } else {
                val previous = samples[index - 1]
                val deltaMs = sample.timestamp - previous.timestamp
                if (deltaMs > 0L) {
                    distanceBetweenMeters(
                        previous.latitude,
                        previous.longitude,
                        sample.latitude,
                        sample.longitude,
                    ) * 1_000.0 / deltaMs
                } else {
                    0.0
                }
            }
            val row = listOf(
                isoTimestamp(sample.timestamp),
                format(sample.latitude, 7),
                format(sample.longitude, 7),
                sample.altitude?.takeIf { it.isFinite() }?.let { format(it, 1) }.orEmpty(),
                format(speed, 2),
                format(sample.accuracy, 1),
            )
            builder.append(row.joinToString(separator = ",") { escapeCsv(it) }).append('\n')
        }
        return builder.toString()
    }
}

/** Instante en ISO 8601 UTC; java.time está disponible desde Android 8. */
internal fun isoTimestamp(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis).toString()

/** Número con separador decimal inglés, como exige GPX. */
internal fun format(value: Double, decimals: Int): String =
    String.format(Locale.US, "%.${decimals}f", value)

/** Escapa los caracteres reservados de XML. */
internal fun escapeXml(value: String): String = buildString(value.length) {
    value.forEach { character ->
        when (character) {
            '&' -> append("&amp;")
            '<' -> append("&lt;")
            '>' -> append("&gt;")
            '"' -> append("&quot;")
            '\'' -> append("&apos;")
            else -> append(character)
        }
    }
}

/** Entrecomilla un campo CSV solo si contiene coma, comilla o salto de línea. */
internal fun escapeCsv(value: String): String {
    val needsQuotes = value.any { character ->
        character == ',' || character == '"' || character == '\n' || character == '\r'
    }
    if (!needsQuotes) return value
    return "\"" + value.replace("\"", "\"\"") + "\""
}
