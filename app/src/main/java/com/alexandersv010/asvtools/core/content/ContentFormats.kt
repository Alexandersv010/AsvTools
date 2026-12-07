package com.alexandersv010.asvtools.core.content

import android.util.Patterns

/**
 * Formatos de contenido compartidos por el escritor NFC y el generador de QR.
 *
 * La vCard y la normalización de URL viven aquí para que las dos pantallas
 * produzcan exactamente el mismo contenido; así el lector interpreta igual lo
 * que se escribe en una etiqueta y lo que se genera en un QR.
 */
object ContentFormats {

    /** Longitud mínima de una contraseña WPA/WPA2 en una credencial WiFi. */
    const val WPA_MIN_PASSWORD = 8

    /** Longitud mínima de una contraseña WEP. */
    const val WEP_MIN_PASSWORD = 5

    /** Si falta esquema, añade https://; si lo trae, respeta lo escrito. */
    fun normalizeUrl(input: String): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return trimmed
        val hasScheme = Regex("^[a-zA-Z][a-zA-Z0-9+.\\-]*:").containsMatchIn(trimmed)
        return if (hasScheme) trimmed else "https://$trimmed"
    }

    fun isValidUrl(url: String): Boolean = Patterns.WEB_URL.matcher(url).matches()

    fun isValidEmail(email: String): Boolean = Patterns.EMAIL_ADDRESS.matcher(email).matches()

    /** Teléfono razonable: al menos 7 dígitos y solo signos habituales. */
    fun isValidPhone(phone: String): Boolean {
        val trimmed = phone.trim()
        if (trimmed.isEmpty()) return false
        val allowed = trimmed.all { it.isDigit() || it in "+-() ." }
        return allowed && trimmed.count { it.isDigit() } >= 7
    }

    /**
     * vCard 3.0 mínima con los campos que rellenan ambas pantallas.
     *
     * Se omiten los campos vacíos y se escapan los caracteres reservados para
     * que el parser del lector recupere exactamente lo introducido.
     */
    fun buildVCard(
        name: String,
        phone: String = "",
        email: String = "",
        company: String = "",
        website: String = "",
        title: String = "",
    ): String = VCard.build(
        name = name,
        phone = phone,
        email = email,
        company = company,
        website = normalizeUrl(website),
        title = title,
    )

    fun escapeVCard(value: String): String = VCard.escape(value)
}
