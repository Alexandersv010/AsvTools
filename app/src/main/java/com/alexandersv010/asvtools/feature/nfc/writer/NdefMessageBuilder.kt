package com.alexandersv010.asvtools.feature.nfc.writer

import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.util.Patterns
import com.alexandersv010.asvtools.feature.nfc.reader.NdefParser
import java.io.ByteArrayOutputStream
import java.nio.charset.Charset
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/**
 * Construye los mensajes NDEF del escritor.
 *
 * Es el espejo del [NdefParser]: la app construye el mensaje y lo vuelve a
 * parsear para la previsualización, de modo que lo que se enseña es lo que se
 * escribe. La tabla de prefijos de URI y el MIME WiFi propio se reutilizan del
 * lector en lugar de duplicarlos.
 */
object NdefMessageBuilder {

    /** URI que abre AsvTools al leer la etiqueta (hay un intent filter para ella). */
    const val APP_URI = "asvtools://open"

    private const val WSC_MIME = "application/vnd.wfa.wsc"
    private const val VCARD_MIME = "text/x-vcard"
    private const val TEXT_LANGUAGE = "es"
    private const val WPA_MIN_PASSWORD = 8

    private val URI_RTD = "U".toByteArray(Charsets.US_ASCII)
    private val TEXT_RTD = "T".toByteArray(Charsets.US_ASCII)

    /** Si falta esquema, añade https://; si lo trae, respeta lo escrito. */
    fun normalizeUrl(input: String): String {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return trimmed
        val hasScheme = Regex("^[a-zA-Z][a-zA-Z0-9+.\\-]*:").containsMatchIn(trimmed)
        return if (hasScheme) trimmed else "https://$trimmed"
    }

    /** Valida el borrador antes de construir nada; null si es correcto. */
    fun validate(draft: NfcWriteDraft): NfcWriteValidation? = when (draft.type) {
        NfcWriteType.URL -> {
            val url = normalizeUrl(draft.url)
            when {
                url.isEmpty() -> NfcWriteValidation.URL_EMPTY
                !Patterns.WEB_URL.matcher(url).matches() -> NfcWriteValidation.URL_INVALID
                else -> null
            }
        }

        NfcWriteType.WIFI -> {
            val password = draft.wifiPassword
            when {
                draft.wifiSsid.isBlank() -> NfcWriteValidation.WIFI_SSID_EMPTY
                draft.wifiSecurity == WifiSecurity.OPEN -> null
                password.isEmpty() -> NfcWriteValidation.WIFI_PASSWORD_EMPTY
                password.length < WPA_MIN_PASSWORD -> NfcWriteValidation.WIFI_PASSWORD_SHORT
                else -> null
            }
        }

        NfcWriteType.VCARD -> {
            val email = draft.contactEmail.trim()
            when {
                draft.contactName.isBlank() -> NfcWriteValidation.VCARD_NAME_EMPTY
                email.isNotEmpty() && !Patterns.EMAIL_ADDRESS.matcher(email).matches() ->
                    NfcWriteValidation.VCARD_EMAIL_INVALID
                else -> null
            }
        }

        NfcWriteType.TEXT -> if (draft.text.isBlank()) {
            NfcWriteValidation.TEXT_EMPTY
        } else {
            null
        }

        NfcWriteType.APP -> null
    }

    /** Construye el mensaje completo; el borrador debe haber pasado [validate]. */
    fun build(draft: NfcWriteDraft): NdefMessage = when (draft.type) {
        NfcWriteType.URL -> NdefMessage(arrayOf(uriRecord(normalizeUrl(draft.url))))
        NfcWriteType.WIFI -> NdefMessage(buildWifi(draft).toTypedArray())
        NfcWriteType.VCARD -> NdefMessage(arrayOf(vCardRecord(draft)))
        NfcWriteType.TEXT -> NdefMessage(arrayOf(textRecord(draft.text)))
        NfcWriteType.APP -> NdefMessage(arrayOf(uriRecord(APP_URI)))
    }

    // --- URI -----------------------------------------------------------------

    private fun uriRecord(uri: String): NdefRecord {
        // Se usa el prefijo abreviado más largo que encaje; 0x00 es "sin prefijo".
        val prefixIndex = NdefParser.URI_PREFIXES
            .withIndex()
            .filter { (_, prefix) -> prefix.isNotEmpty() && uri.startsWith(prefix, ignoreCase = true) }
            .maxByOrNull { (_, prefix) -> prefix.length }
            ?.index
            ?: 0
        val prefix = NdefParser.URI_PREFIXES[prefixIndex]
        val payload = byteArrayOf(prefixIndex.toByte()) +
            uri.substring(prefix.length).toByteArray(Charsets.UTF_8)

        return NdefRecord(NdefRecord.TNF_WELL_KNOWN, URI_RTD, null, payload)
    }

    // --- Texto ---------------------------------------------------------------

    private fun textRecord(text: String): NdefRecord {
        val status = TEXT_LANGUAGE.length.toByte()
        val payload = byteArrayOf(status) +
            TEXT_LANGUAGE.toByteArray(Charsets.US_ASCII) +
            text.toByteArray(Charsets.UTF_8)

        return NdefRecord(NdefRecord.TNF_WELL_KNOWN, TEXT_RTD, null, payload)
    }

    // --- vCard ---------------------------------------------------------------

    private fun vCardRecord(draft: NfcWriteDraft): NdefRecord {
        val name = draft.contactName.trim()
        val vCard = buildString {
            appendLine("BEGIN:VCARD")
            appendLine("VERSION:3.0")
            appendLine("FN:${escapeVCard(name)}")
            appendLine("N:${escapeVCard(name)};;;;")
            draft.contactPhone.trim().takeIf { it.isNotEmpty() }?.let { phone ->
                appendLine("TEL;TYPE=CELL:${escapeVCard(phone)}")
            }
            draft.contactEmail.trim().takeIf { it.isNotEmpty() }?.let { email ->
                appendLine("EMAIL:${escapeVCard(email)}")
            }
            draft.contactCompany.trim().takeIf { it.isNotEmpty() }?.let { company ->
                appendLine("ORG:${escapeVCard(company)}")
            }
            draft.contactWebsite.trim().takeIf { it.isNotEmpty() }?.let { website ->
                appendLine("URL:${escapeVCard(normalizeUrl(website))}")
            }
            append("END:VCARD")
        }

        return NdefRecord(
            NdefRecord.TNF_MIME_MEDIA,
            VCARD_MIME.toByteArray(Charsets.US_ASCII),
            null,
            vCard.toByteArray(Charsets.UTF_8),
        )
    }

    private fun escapeVCard(value: String): String = value
        .replace("\\", "\\\\")
        .replace(";", "\\;")
        .replace(",", "\\,")
        .replace("\r\n", "\\n")
        .replace("\n", "\\n")

    // --- WiFi ----------------------------------------------------------------

    /**
     * Credencial WiFi Simple Configuration.
     *
     * WSC no tiene un atributo de «red oculta», así que cuando el usuario lo
     * marca se añade un segundo registro propio de AsvTools con el SSID y el
     * aviso, sin repetir la contraseña. El registro WSC es el que conecta a los
     * dispositivos.
     */
    private fun buildWifi(draft: NfcWriteDraft): List<NdefRecord> {
        val records = mutableListOf<NdefRecord>()
        records += NdefRecord(
            NdefRecord.TNF_MIME_MEDIA,
            WSC_MIME.toByteArray(Charsets.US_ASCII),
            null,
            wscPayload(draft),
        )

        if (draft.wifiHidden) {
            val metadata = buildJsonObject {
                put("ssid", draft.wifiSsid)
                put("auth", securityName(draft.wifiSecurity))
                put("hidden", true)
            }.toString()
            records += NdefRecord(
                NdefRecord.TNF_MIME_MEDIA,
                NdefParser.ASVTOOLS_WIFI_MIME.toByteArray(Charsets.US_ASCII),
                null,
                metadata.toByteArray(Charsets.UTF_8),
            )
        }

        return records
    }

    private fun wscPayload(draft: NfcWriteDraft): ByteArray {
        val credential = TlvBuffer()
            .add(0x1026, byteArrayOf(0x01)) // Network Index
            .add(0x1045, draft.wifiSsid.toByteArray(Charsets.UTF_8)) // SSID
            .add(0x1003, u16(authenticationType(draft.wifiSecurity)))
            .add(0x100F, u16(encryptionType(draft.wifiSecurity)))

        if (draft.wifiSecurity != WifiSecurity.OPEN) {
            credential.add(0x1027, draft.wifiPassword.toByteArray(Charsets.UTF_8)) // Network Key
        }

        credential.add(0x1020, byteArrayOf(-1, -1, -1, -1, -1, -1)) // MAC broadcast

        return TlvBuffer().add(0x100E, credential.toByteArray()).toByteArray() // Credential
    }

    private fun authenticationType(security: WifiSecurity): Int = when (security) {
        // WSC 2.0 no define WPA3-SAE: se escribe la credencial WPA2/WPA3
        // compatible (Personal + AES), que es la que aceptan los móviles.
        WifiSecurity.WPA, WifiSecurity.WPA2, WifiSecurity.WPA3 -> 0x0020
        WifiSecurity.OPEN -> 0x0001
    }

    private fun encryptionType(security: WifiSecurity): Int = when (security) {
        WifiSecurity.WPA -> 0x0004 // TKIP
        WifiSecurity.WPA2, WifiSecurity.WPA3 -> 0x0008 // AES
        WifiSecurity.OPEN -> 0x0001 // sin cifrado
    }

    private fun securityName(security: WifiSecurity): String = when (security) {
        WifiSecurity.WPA -> "WPA"
        WifiSecurity.WPA2 -> "WPA2"
        WifiSecurity.WPA3 -> "WPA3"
        WifiSecurity.OPEN -> "OPEN"
    }

    private fun u16(value: Int): ByteArray = byteArrayOf(
        (value and 0xFF).toByte(),
        ((value shr 8) and 0xFF).toByte(),
    )

    /** Buffer de atributos WSC: tipo u16 LE + longitud u16 LE + valor. */
    private class TlvBuffer {
        private val out = ByteArrayOutputStream()

        fun add(type: Int, value: ByteArray): TlvBuffer {
            out.write(type and 0xFF)
            out.write((type shr 8) and 0xFF)
            out.write(value.size and 0xFF)
            out.write((value.size shr 8) and 0xFF)
            out.write(value)
            return this
        }

        fun toByteArray(): ByteArray = out.toByteArray()
    }
}
