package com.alexandersv010.asvtools.feature.printers

import java.net.URLEncoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull

/** Archivo G-code disponible en una impresora guardada. */
data class PrinterGcodeFile(
    val path: String,
    val displayName: String,
    val sizeBytes: Long?,
)

/**
 * Parseo de las listas de archivos de OctoPrint (`/api/files`) y Moonraker
 * (`/server/files/list`), y construcción de las URLs de descarga.
 */
object PrinterFilesParser {

    private val gcodeExtensions = listOf(".gcode", ".gco", ".g")

    fun isGcodeName(name: String): Boolean =
        gcodeExtensions.any { extension -> name.lowercase().endsWith(extension) }

    /** Lee la lista de `/api/files/local?recursive=true` de OctoPrint. */
    fun parseOctoPrintFiles(body: String): List<PrinterGcodeFile> {
        val root = parseObject(body) ?: return emptyList()
        val files = root["files"] as? JsonArray ?: return emptyList()
        val result = mutableListOf<PrinterGcodeFile>()
        collectOctoPrint(files, parentPath = "", result = result)
        return result.sortedBy { it.path.lowercase() }
    }

    private fun collectOctoPrint(
        items: JsonArray,
        parentPath: String,
        result: MutableList<PrinterGcodeFile>,
    ) {
        items.forEach { element ->
            val item = element as? JsonObject ?: return@forEach
            val name = string(item["name"]) ?: return@forEach
            val type = string(item["type"]) ?: ""
            val path = string(item["path"]) ?: if (parentPath.isEmpty()) name else "$parentPath/$name"
            val children = item["children"] as? JsonArray
            if (type == "folder" || (children != null && children.isNotEmpty())) {
                if (children != null) collectOctoPrint(children, path, result)
                return@forEach
            }
            val looksGcode = type == "machinecode" || isGcodeName(name)
            if (!looksGcode) return@forEach
            val size = number(item["size"]).takeIf { it >= 0.0 }?.toLong()
            result += PrinterGcodeFile(path = path, displayName = name, sizeBytes = size)
        }
    }

    /** Lee la lista de `/server/files/list?root=gcodes` de Moonraker. */
    fun parseMoonrakerFiles(body: String): List<PrinterGcodeFile> {
        val root = parseObject(body) ?: return emptyList()
        val result = root["result"] as? JsonArray ?: return emptyList()
        return result.mapNotNull { element ->
            val item = element as? JsonObject ?: return@mapNotNull null
            val path = string(item["path"]) ?: return@mapNotNull null
            val name = path.substringAfterLast('/')
            if (!isGcodeName(name)) return@mapNotNull null
            val size = number(item["size"]).takeIf { it >= 0.0 }?.toLong()
            PrinterGcodeFile(path = path, displayName = name, sizeBytes = size)
        }.sortedBy { it.path.lowercase() }
    }

    fun octoPrintFileUrl(baseUrl: String, path: String): String =
        "$baseUrl/api/files/local/${encodePath(path)}"

    fun moonrakerFileUrl(baseUrl: String, path: String): String =
        "$baseUrl/server/files/gcodes/${encodePath(path)}"

    fun encodePath(path: String): String = path
        .split('/')
        .filter { segment -> segment.isNotEmpty() }
        .joinToString("/") { segment ->
            URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
        }

    fun displayNameFromPath(path: String): String = path.substringAfterLast('/')

    private fun parseObject(text: String): JsonObject? = try {
        Json.parseToJsonElement(text) as? JsonObject
    } catch (_: Exception) {
        null
    }

    private fun string(element: Any?): String? {
        val primitive = element as? JsonPrimitive ?: return null
        if (!primitive.isString) return null
        return primitive.content
    }

    private fun number(element: Any?): Double {
        val primitive = element as? JsonPrimitive ?: return -1.0
        if (primitive.isString) return primitive.content.toDoubleOrNull() ?: -1.0
        return primitive.doubleOrNull ?: primitive.longOrNull?.toDouble() ?: -1.0
    }
}
