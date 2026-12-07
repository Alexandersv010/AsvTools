package com.alexandersv010.asvtools.feature.codes.generator

import android.net.Uri
import com.alexandersv010.asvtools.core.content.ContentFormats
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Convierte el formulario en el contenido exacto que se codifica.
 *
 * La vCard y la URL salen de [ContentFormats], el mismo módulo que usa el
 * escritor NFC, así que ambos producen formatos idénticos. El WiFi de un QR es
 * el formato textual `WIFI:` (no el binario WSC de NFC) y se construye aquí.
 */
object QrContentBuilder {

    fun payload(draft: QrDraft): String = when (draft.type) {
        QrDraftType.TEXT -> draft.text
        QrDraftType.URL -> ContentFormats.normalizeUrl(draft.url)
        QrDraftType.WIFI -> wifiPayload(draft)
        QrDraftType.VCARD -> ContentFormats.buildVCard(
            name = draft.contactName,
            title = draft.contactTitle,
            phone = draft.contactPhone,
            email = draft.contactEmail,
            company = draft.contactCompany,
            website = draft.contactWebsite,
        )

        QrDraftType.EMAIL -> buildString {
            append("mailto:")
            append(Uri.encode(draft.emailTo.trim()))
            val query = buildList {
                draft.emailSubject.takeIf { it.isNotBlank() }?.let {
                    add("subject=" + Uri.encode(it))
                }
                draft.emailBody.takeIf { it.isNotBlank() }?.let {
                    add("body=" + Uri.encode(it))
                }
            }
            if (query.isNotEmpty()) {
                append('?')
                append(query.joinToString(separator = "&"))
            }
        }

        QrDraftType.SMS -> buildString {
            append("smsto:")
            append(draft.smsNumber.trim())
            draft.smsMessage.takeIf { it.isNotBlank() }?.let { message ->
                append("?body=")
                append(Uri.encode(message))
            }
        }

        QrDraftType.PHONE -> "tel:${draft.phone.trim()}"
        QrDraftType.LOCATION -> "geo:${draft.latitude.trim()},${draft.longitude.trim()}"
    }

    /** Etiqueta legible; también es la base del nombre del PNG. */
    fun label(draft: QrDraft): String = when (draft.type) {
        QrDraftType.TEXT -> draft.text.trim().lineSequence().firstOrNull()
            ?.take(40)
            ?.ifBlank { null }
            ?: "Texto"

        QrDraftType.URL -> runCatching { Uri.parse(ContentFormats.normalizeUrl(draft.url)).host }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: ContentFormats.normalizeUrl(draft.url).take(40)

        QrDraftType.WIFI -> "WiFi ${draft.wifiSsid.trim()}".trim()
        QrDraftType.VCARD -> draft.contactName.trim().ifBlank { "Contacto" }
        QrDraftType.EMAIL -> draft.emailTo.trim().ifBlank { "Email" }
        QrDraftType.SMS -> draft.smsNumber.trim().ifBlank { "SMS" }
        QrDraftType.PHONE -> draft.phone.trim().ifBlank { "Teléfono" }
        QrDraftType.LOCATION -> "${draft.latitude.trim()},${draft.longitude.trim()}"
    }

    /** `qr-wifi-casa-20261006_183000.png`, sin caracteres problemáticos. */
    fun fileName(label: String, timestamp: Long = System.currentTimeMillis()): String {
        val slug = Normalizer.normalize(label, Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .take(48)
            .ifEmpty { "codigo" }
        val date = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date(timestamp))
        return "qr-$slug-$date.png"
    }

    private fun wifiPayload(draft: QrDraft): String {
        val security = when (draft.wifiSecurity) {
            QrWifiSecurity.WPA -> "WPA"
            QrWifiSecurity.WEP -> "WEP"
            QrWifiSecurity.OPEN -> "nopass"
        }
        return buildString {
            append("WIFI:T:")
            append(security)
            append(";S:")
            append(escapeWifi(draft.wifiSsid.trim()))
            if (draft.wifiSecurity != QrWifiSecurity.OPEN) {
                append(";P:")
                append(escapeWifi(draft.wifiPassword))
            }
            if (draft.wifiHidden) append(";H:true")
            append(";;")
        }
    }

    /** Escapa `\`, `;`, `,`, `:` y `"` como pide el formato `WIFI:`. */
    private fun escapeWifi(value: String): String = buildString {
        value.forEach { character ->
            if (character in "\\;,:\"") append('\\')
            append(character)
        }
    }
}
