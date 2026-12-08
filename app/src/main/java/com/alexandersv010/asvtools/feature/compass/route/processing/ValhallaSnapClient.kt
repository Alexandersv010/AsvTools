package com.alexandersv010.asvtools.feature.compass.route.processing

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.BufferedReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Cliente HTTP mínimo para el snap a vías con Valhalla (`trace_route`).
 *
 * Estructura preparada y aislada: **no se llama desde ningún flujo normal**, ni
 * desde la grabación ni desde el detalle. Cuando la pieza lo active, solo debe
 * usarse tras una acción explícita del usuario con el ajuste encendido, porque
 * envía los puntos a un servidor público y necesita conexión.
 *
 * El endpoint y la clave se leen de DataStore ([endpoint] y [apiKey]); la clave
 * se manda como `Authorization: Bearer` solo si no está vacía.
 */
class ValhallaSnapClient {

    /**
     * Envía [samples] a Valhalla y devuelve la polilínea corregida, o null si
     * no hay conexión, la respuesta no es válida o llega vacía.
     */
    suspend fun snapToRoads(
        samples: List<RouteSample>,
        endpoint: String,
        apiKey: String = "",
    ): List<RouteSample>? = withContext(Dispatchers.IO) {
        if (samples.size < 2 || endpoint.isBlank()) return@withContext null
        val body = buildRequestBody(samples)
        val response = runCatching { post(endpoint, apiKey, body) }.getOrNull()
            ?: return@withContext null
        runCatching { parseShape(response, samples) }.getOrNull()
    }

    /** Cuerpo JSON con la traza; se envían como máximo [MAX_POINTS] puntos. */
    internal fun buildRequestBody(samples: List<RouteSample>): String {
        val shape = samples.take(MAX_POINTS).joinToString(separator = ",") { sample ->
            "{\"lat\":${format(sample.latitude, 7)}," +
                "\"lon\":${format(sample.longitude, 7)},\"type\":\"via\"}"
        }
        return "{\"shape\":[$shape],\"costing\":\"pedestrian\",\"shape_format\":\"polyline6\"}"
    }

    private fun post(endpoint: String, apiKey: String, body: String): String {
        val connection = URL(endpoint).openConnection() as HttpURLConnection
        return try {
            connection.requestMethod = "POST"
            connection.connectTimeout = TIMEOUT_MILLIS
            connection.readTimeout = TIMEOUT_MILLIS
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json")
            connection.setRequestProperty("Accept", "application/json")
            if (apiKey.isNotBlank()) {
                connection.setRequestProperty("Authorization", "Bearer $apiKey")
            }
            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(body)
            }
            val stream = if (connection.responseCode in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }
            stream.bufferedReader().use(BufferedReader::readText)
        } finally {
            connection.disconnect()
        }
    }

    /**
     * Mapea `trip.legs[].shape` (polilínea6) a una lista de puntos.
     *
     * Se conservan la precisión y el tiempo del punto original más cercano; la
     * altitud se deja tal cual porque Valhalla no la devuelve por defecto.
     */
    private fun parseShape(response: String, samples: List<RouteSample>): List<RouteSample>? {
        val root = Json.parseToJsonElement(response).jsonObject
        val trip = root["trip"] as? JsonObject ?: return null
        val legs = trip["legs"] as? JsonArray ?: return null
        val points = mutableListOf<RouteSample>()
        legs.forEach { leg ->
            val shape = (leg as? JsonObject)
                ?.get("shape")
                ?.jsonPrimitive
                ?.content
                ?: return@forEach
            points += decodePolyline(shape, samples)
        }
        return points.takeIf { it.size >= 2 }
    }

    private fun decodePolyline(encoded: String, samples: List<RouteSample>): List<RouteSample> {
        val result = mutableListOf<RouteSample>()
        var index = 0
        var latitude = 0
        var longitude = 0
        val fallback = samples.last()
        while (index < encoded.length) {
            val latShift = decodeValue(encoded, index) ?: break
            index = latShift.second
            latitude += latShift.first
            val lonShift = decodeValue(encoded, index) ?: break
            index = lonShift.second
            longitude += lonShift.first
            result += RouteSample(
                latitude = latitude / POLYLINE_PRECISION,
                longitude = longitude / POLYLINE_PRECISION,
                altitude = null,
                accuracy = fallback.accuracy,
                timestamp = fallback.timestamp,
            )
        }
        return result
    }

    /** Devuelve (delta, nuevoÍndice) de un valor de polilínea codificada. */
    private fun decodeValue(encoded: String, start: Int): Pair<Int, Int>? {
        var index = start
        var result = 0
        var shift = 0
        var byte: Int
        do {
            if (index >= encoded.length) return null
            byte = encoded[index].code - 63
            index++
            result = result or ((byte and 0x1F) shl shift)
            shift += 5
        } while (byte >= 0x20)
        val delta = if (result and 1 != 0) (result shr 1).inv() else result shr 1
        return delta to index
    }

    private companion object {
        /** Valhalla limita la traza de `trace_route`; se recorta por seguridad. */
        const val MAX_POINTS = 500
        const val TIMEOUT_MILLIS = 15_000
        const val POLYLINE_PRECISION = 1_000_000.0
    }
}
