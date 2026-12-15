package com.alexandersv010.asvtools.feature.printers

import java.net.URLEncoder

/** Direcciones de la API local de OctoPrint y de Klipper/Moonraker. */
object PrinterApiUrls {

    fun octoPrintJob(baseUrl: String): String = "$baseUrl/api/job"

    fun octoPrintPrinter(baseUrl: String): String = "$baseUrl/api/printer"

    fun octoPrintSettings(baseUrl: String): String = "$baseUrl/api/settings"

    /** Objetos que pide el monitor a Moonraker: impresión, extrusor, cama y progreso. */
    const val MOONRAKER_OBJECTS_QUERY =
        "print_stats&extruder&heater_bed&virtual_sdcard&display_status"

    fun moonrakerObjects(baseUrl: String): String =
        "$baseUrl/printer/objects/query?$MOONRAKER_OBJECTS_QUERY"

    fun moonrakerInfo(baseUrl: String): String = "$baseUrl/printer/info"

    /** Listado de archivos de OctoPrint con subcarpetas. */
    fun octoPrintFiles(baseUrl: String): String = "$baseUrl/api/files/local?recursive=true"

    /** Listado de archivos de Moonraker. */
    fun moonrakerFiles(baseUrl: String): String = "$baseUrl/server/files/list?root=gcodes"

    fun moonrakerMetadata(baseUrl: String, fileName: String): String {
        val encoded = URLEncoder.encode(fileName, "UTF-8").replace("+", "%20")
        return "$baseUrl/server/files/metadata?filename=$encoded"
    }

    fun moonrakerCommand(baseUrl: String, command: PrinterCommand): String = when (command) {
        PrinterCommand.PAUSE -> "$baseUrl/printer/print/pause"
        PrinterCommand.RESUME -> "$baseUrl/printer/print/resume"
        PrinterCommand.CANCEL -> "$baseUrl/printer/print/cancel"
    }

    fun octoPrintCommandBody(command: PrinterCommand): String = when (command) {
        PrinterCommand.PAUSE -> """{"command":"pause","action":"pause"}"""
        PrinterCommand.RESUME -> """{"command":"pause","action":"resume"}"""
        PrinterCommand.CANCEL -> """{"command":"cancel"}"""
    }
}

/** Detalles de la URL de la webcam: foto o stream MJPEG. */
object PrinterWebcamUrls {

    fun looksLikeStream(url: String): Boolean {
        val lower = url.lowercase()
        return lower.contains("action=stream") ||
            lower.contains("/stream") ||
            lower.contains("mjpg") ||
            lower.contains("mjpeg") ||
            lower.contains("/video")
    }

    fun isMultipartStream(contentType: String?): Boolean =
        contentType?.lowercase()?.contains("multipart/x-mixed-replace") == true

    fun isImage(contentType: String?): Boolean =
        contentType?.lowercase()?.trim()?.startsWith("image/") == true
}
