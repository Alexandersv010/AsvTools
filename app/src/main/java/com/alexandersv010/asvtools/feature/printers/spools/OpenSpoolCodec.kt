package com.alexandersv010.asvtools.feature.printers.spools

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Datos OpenSpool de una bobina. */
data class OpenSpoolData(
    val material: String,
    val colorHex: String,
    val brand: String,
    val weightGrams: Double? = null,
    val diameterMm: Double? = null,
    val minTempC: Int? = null,
    val maxTempC: Int? = null,
    val bedMinTempC: Int? = null,
    val bedMaxTempC: Int? = null,
)

/**
 * Lectura y escritura del JSON de OpenSpool.
 *
 * Es el formato público de etiquetas NFC para filamento: un objeto JSON con
 * `protocol`, `version`, `type`, `color_hex`, `brand`, temperaturas y peso.
 * Las temperaturas se escriben como texto, tal como pide el formato, y al leer
 * se aceptan texto o número. Sin Android para poder probarlo en la JVM.
 */
object OpenSpoolCodec {

    const val MIME_TYPE = "application/json"
    const val PROTOCOL = "openspool"
    const val VERSION = "1.0"

    fun encode(data: OpenSpoolData): String = buildJsonObject {
        put("protocol", PROTOCOL)
        put("version", VERSION)
        put("type", data.material.trim().uppercase())
        put("color_hex", SpoolMath.normalizeColorHex(data.colorHex) ?: "FFFFFF")
        if (data.brand.isNotBlank()) put("brand", data.brand.trim())
        data.weightGrams?.let { grams -> put("weight", grams) }
        data.diameterMm?.let { diameter -> put("diameter", diameter) }
        data.minTempC?.let { value -> put("min_temp", value.toString()) }
        data.maxTempC?.let { value -> put("max_temp", value.toString()) }
        data.bedMinTempC?.let { value -> put("bed_min_temp", value.toString()) }
        data.bedMaxTempC?.let { value -> put("bed_max_temp", value.toString()) }
    }.toString()

    /** Interpreta el JSON; null si no es OpenSpool o no es JSON válido. */
    fun parse(json: String): OpenSpoolData? = runCatching {
        val element = Json.parseToJsonElement(json.trim())
        val obj = element as? JsonObject ?: return null
        val protocol = obj.text("protocol")?.trim()?.lowercase()
        if (protocol != PROTOCOL) return null

        val material = obj.text("type")?.trim()?.uppercase()?.takeIf { it.isNotEmpty() } ?: "PLA"
        val color = obj.text("color_hex")?.let { raw -> SpoolMath.normalizeColorHex(raw) } ?: "FFFFFF"
        val brand = obj.text("brand")?.trim().orEmpty()

        OpenSpoolData(
            material = material,
            colorHex = color,
            brand = brand,
            weightGrams = obj.number("weight") ?: obj.number("spool_weight"),
            diameterMm = obj.number("diameter"),
            minTempC = obj.integer("min_temp"),
            maxTempC = obj.integer("max_temp"),
            bedMinTempC = obj.integer("bed_min_temp"),
            bedMaxTempC = obj.integer("bed_max_temp"),
        )
    }.getOrNull()

    private fun JsonObject.text(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNullValue()

    private fun JsonObject.number(key: String): Double? =
        text(key)?.trim()?.replace(',', '.')?.toDoubleOrNull()

    private fun JsonObject.integer(key: String): Int? =
        number(key)?.toInt()

    private fun JsonPrimitive.contentOrNullValue(): String? {
        if (this is kotlinx.serialization.json.JsonNull) return null
        return content.takeIf { value -> value.isNotBlank() }
    }
}
