package com.alexandersv010.asvtools.feature.codes.scanner

import androidx.annotation.StringRes
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.feature.nfc.reader.NdefParser

/** Tipo de contenido interpretado de un código leído. */
enum class QrContentType(@StringRes val labelRes: Int) {
    URL(R.string.codes_type_url),
    WIFI(R.string.codes_type_wifi),
    CONTACT(R.string.codes_type_contact),
    EMAIL(R.string.codes_type_email),
    PHONE(R.string.codes_type_phone),
    SMS(R.string.codes_type_sms),
    LOCATION(R.string.codes_type_location),
    TEXT(R.string.codes_type_text),
    ;

    companion object {
        /** Recupera el tipo desde el nombre guardado en Room; null si no existe. */
        fun fromName(name: String): QrContentType? = entries.firstOrNull { it.name == name }
    }
}

/**
 * Contenido ya interpretado de un código.
 *
 * Cada variante lleva solo los datos que su acción necesita. El valor crudo se
 * conserva aparte, en `QrScanResult`, para mostrarlo y compartirlo siempre.
 */
sealed interface QrContent {

    val type: QrContentType

    /** Enlace web (http/https). */
    data class Url(val url: String) : QrContent {
        override val type: QrContentType = QrContentType.URL
    }

    /** Red WiFi del formato `WIFI:S:…;T:…;P:…;H:…;;`. */
    data class Wifi(
        val ssid: String,
        val password: String?,
        val security: String?,
        val hidden: Boolean,
    ) : QrContent {
        override val type: QrContentType = QrContentType.WIFI
    }

    /** Tarjeta de contacto (vCard o MECARD). */
    data class Contact(
        val name: String?,
        val phone: String?,
        val email: String?,
    ) : QrContent {
        override val type: QrContentType = QrContentType.CONTACT
    }

    /** Dirección de correo (`mailto:`). */
    data class Email(
        val address: String,
        val subject: String?,
    ) : QrContent {
        override val type: QrContentType = QrContentType.EMAIL
    }

    /** Número de teléfono (`tel:`). */
    data class Phone(val number: String) : QrContent {
        override val type: QrContentType = QrContentType.PHONE
    }

    /** Mensaje SMS (`sms:` / `smsto:`). */
    data class Sms(
        val number: String,
        val body: String?,
    ) : QrContent {
        override val type: QrContentType = QrContentType.SMS
    }

    /** Coordenadas o lugar (`geo:`). */
    data class Location(
        val latitude: Double?,
        val longitude: Double?,
        val query: String?,
    ) : QrContent {
        override val type: QrContentType = QrContentType.LOCATION
    }

    /** Cualquier otro texto. */
    data class Text(val text: String) : QrContent {
        override val type: QrContentType = QrContentType.TEXT
    }
}

/**
 * Detecta qué hay dentro del valor crudo de un código.
 *
 * Es independiente de Android y del decodificador: recibe el texto y devuelve la
 * variante que corresponde. La vCard reutiliza el parser del lector NFC; el
 * WiFi de un QR usa el formato textual `WIFI:`, no el binario WSC de NFC, así
 * que se interpreta aquí.
 */
object QrContentDetector {

    fun detect(raw: String): QrContent {
        val text = raw.trim()
        val lower = text.lowercase()

        return when {
            lower.startsWith("http://") || lower.startsWith("https://") ->
                QrContent.Url(text)

            lower.startsWith("wifi:") -> parseWifi(text.substring(5))

            lower.startsWith("begin:vcard") -> parseVCard(text)

            lower.startsWith("mecard:") -> parseMeCard(text.substring(7))

            lower.startsWith("mailto:") -> parseEmail(text.substring(7))

            lower.startsWith("tel:") ->
                QrContent.Phone(text.substring(4).trim())

            lower.startsWith("smsto:") -> parseSms(text.substring(6))
            lower.startsWith("sms:") -> parseSms(text.substring(4))

            lower.startsWith("geo:") -> parseGeo(text.substring(4))

            else -> QrContent.Text(text)
        }
    }

    // --- WiFi ---------------------------------------------------------------

    private fun parseWifi(payload: String): QrContent.Wifi {
        var ssid: String? = null
        var password: String? = null
        var security: String? = null
        var hidden = false

        splitEscaped(payload, separator = ';').forEach { field ->
            val separator = field.indexOf('=')
            if (separator <= 0) return@forEach
            val key = field.substring(0, separator).trim().uppercase()
            val value = field.substring(separator + 1)
            when (key) {
                "S" -> ssid = value
                "P" -> password = value
                "T" -> security = value
                "H" -> hidden = value.equals("true", ignoreCase = true)
            }
        }

        return QrContent.Wifi(
            ssid = ssid.orEmpty(),
            password = password?.takeIf { it.isNotEmpty() },
            security = security?.takeIf { it.isNotEmpty() && !it.equals("nopass", true) },
            hidden = hidden,
        )
    }

    // --- Contactos ----------------------------------------------------------

    private fun parseVCard(raw: String): QrContent.Contact {
        val card = NdefParser.parseVCard(raw)
        return QrContent.Contact(
            name = card.formattedName ?: card.organization,
            phone = card.phones.firstOrNull(),
            email = card.emails.firstOrNull(),
        )
    }

    private fun parseMeCard(payload: String): QrContent.Contact {
        var name: String? = null
        var phone: String? = null
        var email: String? = null

        splitEscaped(payload.removeSuffix(";"), separator = ';').forEach { field ->
            val separator = field.indexOf(':')
            if (separator <= 0) return@forEach
            val key = field.substring(0, separator).trim().uppercase()
            val value = field.substring(separator + 1).trim().ifEmpty { null }
            when (key) {
                "N" -> name = value?.replace(',', ' ')?.trim()
                "TEL" -> if (phone == null) phone = value
                "EMAIL" -> if (email == null) email = value
            }
        }

        return QrContent.Contact(name = name, phone = phone, email = email)
    }

    // --- Email, SMS y ubicación ---------------------------------------------

    private fun parseEmail(payload: String): QrContent.Email {
        val address = payload.substringBefore('?').trim()
        val query = parseQuery(payload.substringAfter('?', missingDelimiterValue = ""))
        return QrContent.Email(
            address = address,
            subject = query["subject"]?.takeIf { it.isNotBlank() },
        )
    }

    private fun parseSms(payload: String): QrContent.Sms {
        val number = payload.substringBefore('?').trim()
        val query = parseQuery(payload.substringAfter('?', missingDelimiterValue = ""))
        return QrContent.Sms(
            number = number,
            body = query["body"]?.takeIf { it.isNotBlank() },
        )
    }

    private fun parseGeo(payload: String): QrContent.Location {
        val coordinates = payload.substringBefore('?')
        val query = parseQuery(payload.substringAfter('?', missingDelimiterValue = ""))["q"]
            ?.takeIf { it.isNotBlank() }

        val parts = coordinates.split(',')
        val latitude = parts.getOrNull(0)?.trim()?.toDoubleOrNull()
        val longitude = parts.getOrNull(1)?.trim()?.toDoubleOrNull()

        return QrContent.Location(
            latitude = latitude?.takeIf { it != 0.0 },
            longitude = longitude?.takeIf { it != 0.0 },
            query = query,
        )
    }

    private fun parseQuery(query: String): Map<String, String> =
        query.split('&')
            .mapNotNull { pair ->
                val separator = pair.indexOf('=')
                if (separator <= 0) return@mapNotNull null
                pair.substring(0, separator) to pair.substring(separator + 1)
            }
            .toMap()

    // --- Utilidades ---------------------------------------------------------

    /** Divide por [separator] respetando los escapes con barra invertida. */
    private fun splitEscaped(value: String, separator: Char): List<String> {
        val fields = mutableListOf<String>()
        val current = StringBuilder()
        var escaped = false

        value.forEach { character ->
            when {
                escaped -> {
                    current.append(character)
                    escaped = false
                }

                character == '\\' -> escaped = true
                character == separator -> {
                    fields += current.toString()
                    current.clear()
                }

                else -> current.append(character)
            }
        }
        if (escaped) current.append('\\')
        if (current.isNotEmpty()) fields += current.toString()
        return fields
    }
}
