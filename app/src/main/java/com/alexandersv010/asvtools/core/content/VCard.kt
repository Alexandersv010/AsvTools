package com.alexandersv010.asvtools.core.content

import java.util.Locale

/** Datos de una vCard que usan el lector NFC y el generador de QR. */
data class VCardData(
    val formattedName: String?,
    val phones: List<String>,
    val emails: List<String>,
    val organization: String?,
    val title: String?,
    val website: String?,
)

/**
 * Parser y constructor de vCard 3.0 en Kotlin puro.
 *
 * No depende de Android para poder verificarlo en un arnés JVM. Reconoce FN, N
 * (como respaldo), ORG, TITLE, TEL, EMAIL y URL, y deshace el plegado de líneas
 * y los escapes de la especificación.
 */
object VCard {

    fun parse(raw: String): VCardData {
        // Las líneas largas se pliegan con un espacio o tabulador al principio.
        val unfolded = raw.replace(Regex("\\r?\\n[ \\t]"), "")

        var formattedName: String? = null
        var structuredName: String? = null
        var organization: String? = null
        var title: String? = null
        var website: String? = null
        val phones = mutableListOf<String>()
        val emails = mutableListOf<String>()

        unfolded.lineSequence().forEach { line ->
            val separator = line.indexOf(':')
            if (separator <= 0) return@forEach

            // Claves como "item1.TEL;type=CELL" se reducen a "TEL".
            val key = line.substring(0, separator)
                .substringAfterLast('.')
                .substringBefore(';')
                .trim()
                .uppercase(Locale.US)
            val value = unescape(line.substring(separator + 1).trim())

            when (key) {
                "FN" -> formattedName = value.ifBlank { null }
                "N" -> structuredName = value
                    .split(';')
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .joinToString(" ")
                    .ifBlank { null }

                "ORG" -> organization = value.ifBlank { null }
                "TITLE" -> title = value.ifBlank { null }
                "TEL" -> if (value.isNotBlank()) phones += value
                "EMAIL" -> if (value.isNotBlank()) emails += value
                "URL" -> if (value.isNotBlank() && website == null) website = value
            }
        }

        return VCardData(
            formattedName = formattedName ?: structuredName,
            phones = phones,
            emails = emails,
            organization = organization,
            title = title,
            website = website,
        )
    }

    /** vCard 3.0 mínima; omite los campos vacíos. */
    fun build(
        name: String,
        phone: String = "",
        email: String = "",
        company: String = "",
        website: String = "",
        title: String = "",
    ): String {
        val trimmedName = name.trim()
        return buildString {
            appendLine("BEGIN:VCARD")
            appendLine("VERSION:3.0")
            appendLine("FN:${escape(trimmedName)}")
            appendLine("N:${escape(trimmedName)};;;;")
            title.trim().takeIf { it.isNotEmpty() }?.let { value ->
                appendLine("TITLE:${escape(value)}")
            }
            phone.trim().takeIf { it.isNotEmpty() }?.let { value ->
                appendLine("TEL;TYPE=CELL:${escape(value)}")
            }
            email.trim().takeIf { it.isNotEmpty() }?.let { value ->
                appendLine("EMAIL:${escape(value)}")
            }
            company.trim().takeIf { it.isNotEmpty() }?.let { value ->
                appendLine("ORG:${escape(value)}")
            }
            website.trim().takeIf { it.isNotEmpty() }?.let { value ->
                appendLine("URL:${escape(value)}")
            }
            append("END:VCARD")
        }
    }

    fun escape(value: String): String = value
        .replace("\\", "\\\\")
        .replace(";", "\\;")
        .replace(",", "\\,")
        .replace("\r\n", "\\n")
        .replace("\n", "\\n")

    fun unescape(value: String): String = value
        .replace("\\n", " ")
        .replace("\\N", " ")
        .replace("\\,", ",")
        .replace("\\;", ";")
        .replace("\\\\", "\\")
}
