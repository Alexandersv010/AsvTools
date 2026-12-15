package com.alexandersv010.asvtools.feature.printers

import java.util.Locale
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.longOrNull

/**
 * Parseo de las respuestas de OctoPrint y Moonraker.
 *
 * Todo es lógica pura: recibe el texto JSON y devuelve un [PrinterSnapshot].
 * Una respuesta que no es un objeto JSON válido devuelve `null` (o se queda
 * con lo que sí coincide con la forma esperada); el cliente lo convierte en un
 * error claro de respuesta no válida.
 */
object PrinterResponseParser {

    /** Lee /api/job y, si la hay, /api/printer de OctoPrint. */
    fun parseOctoPrint(jobBody: String, printerBody: String?): PrinterSnapshot? {
        val jobRoot = parseObject(jobBody) ?: return null
        val job = jobRoot["job"] as? JsonObject
        val progress = jobRoot["progress"] as? JsonObject
        val printerRoot = printerBody?.let { parseObject(it) }

        val stateText = stringOrNull((printerRoot?.get("state") as? JsonObject)?.get("text"))
            ?: stringOrNull(jobRoot["state"])
        val flags = printerRoot?.get("state") as? JsonObject
        val status = octoPrintStatus(stateText, flags) ?: return null

        val temperature = printerRoot?.get("temperature") as? JsonObject
        val tool = temperature?.get("tool0") as? JsonObject
        val bed = temperature?.get("bed") as? JsonObject

        val fileName = stringOrNull(job?.get("file"))
            ?: (job?.get("file") as? JsonObject)?.let { file ->
                stringOrNull(file["display"]) ?: stringOrNull(file["name"])
            }

        val completion = doubleOrNull(progress?.get("completion"))
        val printTimeLeft = numberOrNull(progress?.get("printTimeLeft"))

        return PrinterSnapshot(
            status = status,
            nozzleTemp = doubleOrNull(tool?.get("actual")),
            nozzleTarget = doubleOrNull(tool?.get("target")),
            bedTemp = doubleOrNull(bed?.get("actual")),
            bedTarget = doubleOrNull(bed?.get("target")),
            progress = completion?.coerceIn(0.0, 100.0),
            remainingSeconds = printTimeLeft?.takeIf { it >= 0 }?.toLong(),
            fileName = fileName,
        )
    }

    private fun octoPrintStatus(text: String?, flags: JsonObject?): PrinterStatus? {
        if (flags != null) {
            if (boolOrNull(flags["error"]) == true) return PrinterStatus.ERROR
            if (boolOrNull(flags["paused"]) == true) return PrinterStatus.PAUSED
            if (boolOrNull(flags["printing"]) == true) return PrinterStatus.PRINTING
        }
        val token = text?.trim()?.lowercase(Locale.ROOT)
        if (token.isNullOrEmpty()) {
            return if (flags != null) PrinterStatus.READY else null
        }
        return when {
            token.contains("paused") || token.contains("pausing") -> PrinterStatus.PAUSED
            token.contains("printing") || token.contains("cancelling") -> PrinterStatus.PRINTING
            token.contains("error") || token.contains("offline") || token.contains("closed") -> PrinterStatus.ERROR
            token.contains("operational") || token.contains("ready") ||
                token.contains("starting") || token.contains("startup") -> PrinterStatus.READY
            else -> PrinterStatus.UNKNOWN
        }
    }

    /**
     * Lee /printer/objects/query de Moonraker. [infoBody] es /printer/info y
     * [metadataBody] es /server/files/metadata del archivo en curso.
     */
    fun parseMoonraker(
        objectsBody: String,
        infoBody: String? = null,
        metadataBody: String? = null,
    ): PrinterSnapshot? {
        val root = parseObject(objectsBody) ?: return null
        val result = root["result"] as? JsonObject ?: return null
        val statusObject = result["status"] as? JsonObject ?: return null

        val printStats = statusObject["print_stats"] as? JsonObject
        val virtualSd = statusObject["virtual_sdcard"] as? JsonObject
        val display = statusObject["display_status"] as? JsonObject
        val extruder = statusObject["extruder"] as? JsonObject
        val heaterBed = statusObject["heater_bed"] as? JsonObject

        val info = infoBody?.let { parseObject(it) }?.get("result") as? JsonObject
        val infoState = stringOrNull(info?.get("state"))?.lowercase(Locale.ROOT)
        val infoMessage = stringOrNull(info?.get("state_message"))?.takeIf { it.isNotBlank() }

        val printState = stringOrNull(printStats?.get("state"))?.lowercase(Locale.ROOT) ?: ""
        val status = when {
            printState == "printing" -> PrinterStatus.PRINTING
            printState == "paused" -> PrinterStatus.PAUSED
            printState == "error" -> PrinterStatus.ERROR
            printState == "standby" || printState == "complete" || printState == "cancelled" -> {
                if (infoState == "error" || infoState == "shutdown") PrinterStatus.ERROR else PrinterStatus.READY
            }
            infoState == "error" || infoState == "shutdown" -> PrinterStatus.ERROR
            infoState == "ready" -> PrinterStatus.READY
            else -> PrinterStatus.UNKNOWN
        }

        val fileName = stringOrNull(printStats?.get("filename"))?.takeIf { it.isNotBlank() }
        val fraction = doubleOrNull(virtualSd?.get("progress"))
            ?: doubleOrNull(display?.get("progress"))
        val progress = fraction?.coerceIn(0.0, 1.0)?.times(100.0)
        val duration = numberOrNull(printStats?.get("print_duration"))
            ?: numberOrNull(printStats?.get("total_duration"))
        val estimated = metadataBody
            ?.let { parseObject(it) }
            ?.let { it["result"] as? JsonObject }
            ?.let { doubleOrNull(it["estimated_time"]) }
            ?.takeIf { it > 0 }

        val remaining = estimateRemainingSeconds(
            estimated = estimated,
            duration = duration,
            fraction = fraction,
            status = status,
        )

        return PrinterSnapshot(
            status = status,
            nozzleTemp = doubleOrNull(extruder?.get("temperature")),
            nozzleTarget = doubleOrNull(extruder?.get("target")),
            bedTemp = doubleOrNull(heaterBed?.get("temperature")),
            bedTarget = doubleOrNull(heaterBed?.get("target")),
            progress = progress,
            remainingSeconds = remaining,
            fileName = fileName,
            stateMessage = infoMessage?.takeIf { status == PrinterStatus.ERROR },
        )
    }

    private fun estimateRemainingSeconds(
        estimated: Double?,
        duration: Double?,
        fraction: Double?,
        status: PrinterStatus,
    ): Long? {
        if (status != PrinterStatus.PRINTING && status != PrinterStatus.PAUSED) return null
        if (estimated != null && duration != null) {
            return (estimated - duration).toLong().coerceAtLeast(0L)
        }
        if (fraction != null && fraction > 0.0 && duration != null && duration > 0.0) {
            val remaining = duration * (1.0 - fraction) / fraction
            if (remaining.isFinite() && remaining >= 0.0) return remaining.toLong()
        }
        return null
    }

    /** Estado de la impresora según el título o el cuerpo de una página web. */
    fun detectedKindFromJson(body: String): PrinterType? {
        val root = parseObject(body) ?: return null
        val text = root.toString().lowercase(Locale.ROOT)
        return when {
            text.contains("result") && (text.contains("klippy") || text.contains("print_stats") ||
                text.contains("moonraker_version")) -> PrinterType.MOONRAKER
            text.contains("octoprint") -> PrinterType.OCTOPRINT
            else -> null
        }
    }

    private fun parseObject(text: String): JsonObject? = try {
        Json.parseToJsonElement(text) as? JsonObject
    } catch (_: Exception) {
        null
    }

    private fun stringOrNull(element: Any?): String? {
        val primitive = element as? JsonPrimitive ?: return null
        if (!primitive.isString) return null
        return primitive.content
    }

    private fun doubleOrNull(element: Any?): Double? {
        val primitive = element as? JsonPrimitive ?: return null
        if (primitive.isString) return primitive.content.toDoubleOrNull()
        return primitive.doubleOrNull
    }

    private fun numberOrNull(element: Any?): Double? {
        val primitive = element as? JsonPrimitive ?: return null
        if (primitive.isString) return null
        return primitive.doubleOrNull ?: primitive.longOrNull?.toDouble()
    }

    private fun boolOrNull(element: Any?): Boolean? {
        val primitive = element as? JsonPrimitive ?: return null
        return primitive.booleanOrNull
    }

}
