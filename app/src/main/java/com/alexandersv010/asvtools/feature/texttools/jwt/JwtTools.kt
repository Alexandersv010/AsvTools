package com.alexandersv010.asvtools.feature.texttools.jwt

import com.alexandersv010.asvtools.feature.texttools.json.JsonTools
import java.text.SimpleDateFormat
import java.util.Base64
import java.util.Date
import java.util.Locale
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.longOrNull

data class JwtClaim(
    val name: String,
    val raw: Long,
    val readable: String,
)

data class JwtDecoded(
    val header: String,
    val payload: String,
    val claims: List<JwtClaim>,
    /** null si el token no incluye `exp`. */
    val expired: Boolean?,
)

/**
 * Decodifica un JWT sin comprobar la firma.
 *
 * La firma no se valida: no hay clave ni emisor conocidos y la pantalla lo
 * advierte. Solo se leen cabecera, payload y fechas habituales.
 */
object JwtTools {

    private val claimNames = listOf("exp", "iat", "nbf")

    fun decode(token: String): JwtDecoded {
        val trimmed = token.trim()
        if (trimmed.isEmpty()) throw IllegalArgumentException("Pega un JWT para decodificarlo.")

        val parts = trimmed.split('.')
        if (parts.size < 2) {
            throw IllegalArgumentException(
                "El token debe tener al menos dos partes separadas por puntos.",
            )
        }

        val headerText = decodeSegment(parts[0], "cabecera")
        val payloadText = decodeSegment(parts[1], "payload")

        val header = parseObject(headerText, "cabecera")
        val payload = parseObject(payloadText, "payload")

        val now = System.currentTimeMillis()
        val claims = claimNames.mapNotNull { name ->
            val value = (payload[name] as? JsonPrimitive)?.longOrNull ?: return@mapNotNull null
            JwtClaim(
                name = name,
                raw = value,
                readable = formatDate(value * 1000L),
            )
        }
        val expiration = (payload["exp"] as? JsonPrimitive)?.longOrNull

        return JwtDecoded(
            header = JsonTools.pretty(header.toString(), 2),
            payload = JsonTools.pretty(payload.toString(), 2),
            claims = claims,
            expired = expiration?.let { seconds -> seconds * 1000L < now },
        )
    }

    private fun decodeSegment(segment: String, label: String): String {
        val normalized = segment.trim().trimEnd('=')
        val padded = normalized + "=".repeat((4 - normalized.length % 4) % 4)
        return try {
            String(Base64.getUrlDecoder().decode(padded), Charsets.UTF_8)
        } catch (error: IllegalArgumentException) {
            throw IllegalArgumentException("El segmento «$label» no es Base64URL válido.")
        }
    }

    private fun parseObject(text: String, label: String): JsonObject = try {
        Json.parseToJsonElement(text) as? JsonObject
            ?: throw IllegalArgumentException("El segmento «$label» no es un objeto JSON.")
    } catch (error: SerializationException) {
        throw IllegalArgumentException("El segmento «$label» no contiene JSON válido.")
    }

    private fun formatDate(millis: Long): String =
        SimpleDateFormat("dd MMM yyyy HH:mm:ss z", Locale.getDefault()).format(Date(millis))
}
