package com.alexandersv010.asvtools.feature.codes.generator

import android.net.Uri
import com.alexandersv010.asvtools.core.content.VCard

/**
 * Reconstruye el formulario desde el contenido guardado de un QR.
 *
 * El historial solo guarda el valor exacto y el tipo; al reabrir se vuelve a
 * repartir en los campos con el mismo parser del lector (vCard, WiFi, geo…).
 */
object QrDraftParser {

    fun draftFrom(typeName: String, value: String): QrDraft {
        val type = runCatching { QrDraftType.valueOf(typeName) }.getOrDefault(QrDraftType.TEXT)
        return when (type) {
            QrDraftType.TEXT -> QrDraft(type = type, text = value)
            QrDraftType.URL -> QrDraft(type = type, url = value)
            QrDraftType.WIFI -> parseWifi(value)
            QrDraftType.VCARD -> parseVCard(value)
            QrDraftType.EMAIL -> parseEmail(value)
            QrDraftType.SMS -> parseSms(value)
            QrDraftType.PHONE -> QrDraft(
                type = type,
                phone = value.removePrefix("tel:"),
            )

            QrDraftType.LOCATION -> parseLocation(value)
        }
    }

    private fun parseWifi(value: String): QrDraft {
        val payload = value.removePrefix("WIFI:")
        val fields = splitEscaped(payload)
        val ssid = fields["S"].orEmpty()
        val password = fields["P"].orEmpty()
        val security = when (fields["T"]?.uppercase()) {
            "WEP" -> QrWifiSecurity.WEP
            "NOPASS", "OPEN", "" -> QrWifiSecurity.OPEN
            else -> QrWifiSecurity.WPA
        }
        return QrDraft(
            type = QrDraftType.WIFI,
            wifiSsid = ssid,
            wifiPassword = password,
            wifiSecurity = security,
            wifiHidden = fields["H"]?.equals("true", ignoreCase = true) == true,
        )
    }

    private fun parseVCard(value: String): QrDraft {
        val card = VCard.parse(value)
        return QrDraft(
            type = QrDraftType.VCARD,
            contactName = card.formattedName ?: card.organization.orEmpty(),
            contactTitle = card.title.orEmpty(),
            contactPhone = card.phones.firstOrNull().orEmpty(),
            contactEmail = card.emails.firstOrNull().orEmpty(),
            contactCompany = card.organization.orEmpty(),
            contactWebsite = card.website.orEmpty(),
        )
    }

    private fun parseEmail(value: String): QrDraft {
        val address = value.removePrefix("mailto:").substringBefore('?')
        val query = parseQuery(value.substringAfter('?', ""))
        return QrDraft(
            type = QrDraftType.EMAIL,
            emailTo = Uri.decode(address),
            emailSubject = query["subject"].orEmpty(),
            emailBody = query["body"].orEmpty(),
        )
    }

    private fun parseSms(value: String): QrDraft {
        val payload = value.removePrefix("smsto:").removePrefix("sms:")
        return QrDraft(
            type = QrDraftType.SMS,
            smsNumber = payload.substringBefore('?'),
            smsMessage = parseQuery(payload.substringAfter('?', ""))["body"].orEmpty(),
        )
    }

    private fun parseLocation(value: String): QrDraft {
        val coordinates = value.removePrefix("geo:").substringBefore('?').split(',')
        return QrDraft(
            type = QrDraftType.LOCATION,
            latitude = coordinates.getOrNull(0)?.trim().orEmpty(),
            longitude = coordinates.getOrNull(1)?.trim().orEmpty(),
        )
    }

    private fun splitEscaped(payload: String): Map<String, String> {
        val fields = mutableMapOf<String, String>()
        val current = StringBuilder()
        var escaped = false

        fun addField() {
            val field = current.toString()
            current.clear()
            val separator = field.indexOf('=')
            if (separator > 0) {
                fields[field.substring(0, separator).trim().uppercase()] =
                    field.substring(separator + 1)
            }
        }

        payload.forEach { character ->
            when {
                escaped -> {
                    current.append(character)
                    escaped = false
                }

                character == '\\' -> escaped = true
                character == ';' -> addField()
                else -> current.append(character)
            }
        }
        if (current.isNotEmpty()) addField()
        return fields
    }

    private fun parseQuery(query: String): Map<String, String> =
        query.split('&')
            .mapNotNull { pair ->
                val separator = pair.indexOf('=')
                if (separator <= 0) return@mapNotNull null
                Uri.decode(pair.substring(0, separator)) to
                    Uri.decode(pair.substring(separator + 1))
            }
            .toMap()
}
