package com.alexandersv010.asvtools.feature.texttools.codec

import java.net.URLDecoder
import java.net.URLEncoder
import java.util.Base64

enum class CodecKind { BASE64, URL }

enum class CodecDirection { ENCODE, DECODE }

enum class Base64Variant { STANDARD, URL_SAFE }

enum class UrlScope { COMPONENT, QUERY }

/** Error de entrada con un mensaje ya listo para mostrar en pantalla. */
class TextCodecException(message: String) : Exception(message)

/**
 * Base64 estándar y URL-safe, y codificación de componentes y de query.
 *
 * Todo se hace en memoria y sin red. Al decodificar Base64 se aceptan ambas
 * variantes y el relleno opcional, para que pegar un valor recortado funcione.
 */
object TextCodec {

    fun base64Encode(text: String, variant: Base64Variant, padding: Boolean): String {
        val encoder = when (variant) {
            Base64Variant.STANDARD -> Base64.getEncoder()
            Base64Variant.URL_SAFE -> Base64.getUrlEncoder()
        }.let { if (padding) it else it.withoutPadding() }
        return encoder.encodeToString(text.toByteArray(Charsets.UTF_8))
    }

    fun base64Decode(text: String, variant: Base64Variant): String {
        val clean = text.filterNot { it.isWhitespace() }
        if (clean.isEmpty()) return ""

        val preferred = when (variant) {
            Base64Variant.STANDARD -> Base64.getDecoder()
            Base64Variant.URL_SAFE -> Base64.getUrlDecoder()
        }
        val fallback = when (variant) {
            Base64Variant.STANDARD -> Base64.getUrlDecoder()
            Base64Variant.URL_SAFE -> Base64.getDecoder()
        }

        var failure: Exception? = null
        for (decoder in listOf(preferred, fallback)) {
            try {
                return String(decoder.decode(clean), Charsets.UTF_8)
            } catch (error: IllegalArgumentException) {
                failure = error
            }
        }
        throw TextCodecException(
            "Entrada Base64 no válida: ${failure?.message ?: "revisa los caracteres"}.",
        )
    }

    fun urlEncode(text: String, scope: UrlScope): String = when (scope) {
        UrlScope.COMPONENT -> URLEncoder.encode(text, Charsets.UTF_8.name())
        UrlScope.QUERY -> encodeQuery(text)
    }

    fun urlDecode(text: String, scope: UrlScope): String = try {
        when (scope) {
            UrlScope.COMPONENT -> URLDecoder.decode(text, Charsets.UTF_8.name())
            UrlScope.QUERY -> decodeQuery(text)
        }
    } catch (error: IllegalArgumentException) {
        throw TextCodecException("Entrada URL no válida: porcentaje incompleto o mal formado.")
    }

    private fun encodeQuery(text: String): String = text.split('&').joinToString("&") { part ->
        val separator = part.indexOf('=')
        if (separator < 0) {
            URLEncoder.encode(part, Charsets.UTF_8.name())
        } else {
            URLEncoder.encode(part.substring(0, separator), Charsets.UTF_8.name()) +
                "=" +
                URLEncoder.encode(part.substring(separator + 1), Charsets.UTF_8.name())
        }
    }

    private fun decodeQuery(text: String): String = text.split('&').joinToString("&") { part ->
        val separator = part.indexOf('=')
        if (separator < 0) {
            URLDecoder.decode(part, Charsets.UTF_8.name())
        } else {
            URLDecoder.decode(part.substring(0, separator), Charsets.UTF_8.name()) +
                "=" +
                URLDecoder.decode(part.substring(separator + 1), Charsets.UTF_8.name())
        }
    }
}
