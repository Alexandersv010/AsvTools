package com.alexandersv010.asvtools.feature.nfc.reader

import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NfcA
import android.nfc.tech.NfcF
import com.alexandersv010.asvtools.core.content.VCard
import com.alexandersv010.asvtools.feature.nfc.cards.NfcCardDatabase
import java.util.Locale
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive

/**
 * Lector de etiquetas NFC.
 *
 * Se llama desde el hilo del `ReaderCallback` (nunca desde el hilo principal):
 * conecta con la tecnología [Ndef] del Tag, lee su [NdefMessage] y traduce
 * cada registro a un [NfcRecord] propio. No escribe nada en la etiqueta.
 *
 * Formatos interpretados: URI (RTD URI con prefijo abreviado 0x00–0x23),
 * texto (RTD Text, UTF-8/UTF-16 con idioma), Smart Poster (NDEF anidado),
 * WiFi (`application/vnd.wfa.wsc` y el MIME propio de AsvTools), vCard
 * (`text/x-vcard`), MIME genérico, TNF_EMPTY y el resto como desconocidos.
 */
object NdefParser {

    /**
     * MIME propio de AsvTools para etiquetas WiFi.
     *
     * Su payload es el JSON UTF-8 `{"ssid":"…","password":"…","auth":"…"}`.
     * El escritor usa este mismo MIME para el aviso de red oculta.
     */
    const val ASVTOOLS_WIFI_MIME = "application/vnd.asvtools.wifi"

    private const val WSC_MIME = "application/vnd.wfa.wsc"
    private const val MAX_TEXT_CHARS = 4_000
    private const val MAX_PREVIEW_BYTES = 64
    private const val MAX_NESTED_DEPTH = 2

    /** Registros bien conocidos del NFC Forum. */
    private val URI_RTD = "U".toByteArray(Charsets.US_ASCII)
    private val TEXT_RTD = "T".toByteArray(Charsets.US_ASCII)

    /**
     * Prefijos abreviados del primer byte de un registro URI (NFC Forum).
     * El índice 0 es el prefijo vacío; del 0x01 al 0x0E están los clásicos.
     * El escritor reutiliza esta misma tabla para codificar sus URL.
     */
    internal val URI_PREFIXES = listOf(
        "",
        "http://www.",
        "https://www.",
        "http://",
        "https://",
        "tel:",
        "mailto:",
        "ftp://anonymous:anonymous@",
        "ftp://ftp.",
        "ftps://",
        "sftp://",
        "smb://",
        "nfs://",
        "ftp://",
        "dav://",
        "news:",
        "telnet://",
        "imap:",
        "rtsp://",
        "urn:",
        "pop:",
        "sip:",
        "sips:",
        "tftp:",
        "btspp://",
        "btl2cap://",
        "btgoep://",
        "tcpobex://",
        "irdaobex://",
        "file://",
        "urn:epc:id:",
        "urn:epc:tag:",
        "urn:epc:pat:",
        "urn:epc:raw:",
        "urn:epc:",
        "urn:nfc:",
    )

    /**
     * Lee la etiqueta completa.
     *
     * @throws NfcReadException si la etiqueta se movió antes de poder leer su
     *   NDEF; la UI lo muestra y pide acercarla otra vez.
     */
    fun read(tag: Tag): NfcTagScan {
        val technologies = tag.techList
            .map { name -> name.substringAfterLast('.') }
            .sorted()
        val uid = tag.id?.toHex() ?: ""
        val ndef = Ndef.get(tag)

        var capacityBytes = 0
        var isWritable: Boolean? = null
        var message: NdefMessage? = null

        if (ndef != null) {
            try {
                ndef.connect()
                capacityBytes = ndef.maxSize
                isWritable = ndef.isWritable
                message = ndef.ndefMessage
            } catch (error: Exception) {
                throw NfcReadException("No se pudo leer el NDEF de la etiqueta.", error)
            } finally {
                runCatching { ndef.close() }
            }
        }

        val content = message?.let { parsedMessage -> parseMessage(parsedMessage) }

        return NfcTagScan(
            uid = uid,
            technologies = technologies,
            capacityBytes = capacityBytes,
            isWritable = isWritable,
            hasNdef = ndef != null,
            records = content?.records.orEmpty(),
            kind = if (ndef == null) NfcTagKind.NOT_NDEF else (content?.kind ?: NfcTagKind.EMPTY),
            summary = content?.summary.orEmpty(),
            hardware = readHardware(tag, technologies),
        )
    }

    /**
     * Lee ATQA, SAK y System Code sin conectar con la etiqueta y busca la
     * familia probable en la base offline. Son propiedades pasivas del Tag.
     */
    private fun readHardware(tag: Tag, technologies: List<String>): NfcHardwareInfo {
        val nfcA = runCatching { NfcA.get(tag) }.getOrNull()
        val atqaBytes = runCatching { nfcA?.atqa }.getOrNull()
        val sakValue = runCatching { nfcA?.sak?.toInt()?.and(0xFF) }.getOrNull()
        val nfcF = runCatching { NfcF.get(tag) }.getOrNull()
        val systemCodeBytes = runCatching { nfcF?.systemCode }.getOrNull()
        val family = NfcCardDatabase.identify(atqaBytes, sakValue, technologies)

        return NfcHardwareInfo(
            atqa = atqaBytes?.toHexSpaced(),
            sak = sakValue?.let { value -> String.format(Locale.US, "0x%02X", value) },
            systemCode = systemCodeBytes?.toHexSpaced(),
            familyId = family?.id,
            familyName = family?.name,
        )
    }

    private fun ByteArray.toHexSpaced(): String =
        joinToString(separator = " ") { byte ->
            String.format(Locale.US, "%02X", byte.toInt() and 0xFF)
        }

    /**
     * Interpreta un [NdefMessage] ya construido.
     *
     * Lo usan la lectura de una etiqueta y la previsualización del escritor:
     * el escritor construye el mensaje y lo vuelve a parsear aquí, así lo que
     * se enseña es exactamente lo que se va a grabar.
     */
    fun parseMessage(message: NdefMessage): NfcMessageContent {
        val records = message.records.map { record -> parseRecord(record, depth = 0) }
        val kind = when {
            records.isEmpty() -> NfcTagKind.EMPTY
            else -> records.firstOrNull { record -> record !is NfcRecord.Empty }
                ?.let { record -> kindOf(record) }
                ?: NfcTagKind.EMPTY
        }

        return NfcMessageContent(
            records = records,
            kind = kind,
            summary = summaryOf(records),
        )
    }

    private fun parseRecord(record: NdefRecord, depth: Int): NfcRecord = when {
        record.tnf == NdefRecord.TNF_EMPTY -> NfcRecord.Empty

        record.tnf == NdefRecord.TNF_WELL_KNOWN &&
            record.type.contentEquals(URI_RTD) -> parseUri(record)

        record.tnf == NdefRecord.TNF_WELL_KNOWN &&
            record.type.contentEquals(TEXT_RTD) -> parseText(record)

        isSmartPoster(record) -> parseSmartPoster(record, depth)

        record.tnf == NdefRecord.TNF_MIME_MEDIA -> parseMime(record)

        record.tnf == NdefRecord.TNF_ABSOLUTE_URI -> NfcRecord.Uri(
            uri = record.type.decodeToString(),
            prefix = null,
        )

        else -> NfcRecord.Unknown(
            tnf = tnfName(record.tnf),
            typeName = recordTypeName(record),
            sizeBytes = record.payload.size,
            payloadPreview = preview(record.payload),
        )
    }

    // --- URI -----------------------------------------------------------------

    private fun parseUri(record: NdefRecord): NfcRecord.Uri {
        val payload = record.payload
        if (payload.isEmpty()) return NfcRecord.Uri(uri = "", prefix = null)

        val code = payload[0].toInt() and 0xFF
        val prefix = URI_PREFIXES.getOrNull(code)
        val rest = payload.copyOfRange(1, payload.size).decodeToString()
        return NfcRecord.Uri(
            uri = (prefix ?: "") + rest,
            prefix = prefix,
        )
    }

    // --- Texto ---------------------------------------------------------------

    private fun parseText(record: NdefRecord): NfcRecord.Text {
        val payload = record.payload
        if (payload.isEmpty()) return NfcRecord.Text(text = "", language = null, isUtf16 = false)

        val status = payload[0].toInt() and 0xFF
        val isUtf16 = (status and 0x80) != 0
        val languageLength = status and 0x3F
        val charset = if (isUtf16) Charsets.UTF_16 else Charsets.UTF_8

        val languageEnd = (1 + languageLength).coerceAtMost(payload.size)
        val language = payload.copyOfRange(1, languageEnd).toString(charset).trim()
        val text = payload.copyOfRange(languageEnd, payload.size).toString(charset)

        return NfcRecord.Text(
            text = text,
            language = language.ifBlank { null },
            isUtf16 = isUtf16,
        )
    }

    // --- Smart Poster --------------------------------------------------------

    private fun isSmartPoster(record: NdefRecord): Boolean {
        if (record.tnf != NdefRecord.TNF_WELL_KNOWN) return false
        val type = record.type.decodeToString().trim()
        return type.equals("Sp", ignoreCase = true) ||
            type.equals("urn:nfc:sn:sp", ignoreCase = true)
    }

    private fun parseSmartPoster(record: NdefRecord, depth: Int): NfcRecord.SmartPoster {
        if (depth >= MAX_NESTED_DEPTH) {
            return NfcRecord.SmartPoster(title = null, uri = null, iconCount = 0)
        }

        // Un Smart Poster lleva dentro un NdefMessage completo.
        val nested = runCatching { NdefMessage(record.payload) }.getOrNull()
        if (nested == null) {
            return NfcRecord.SmartPoster(title = null, uri = null, iconCount = 0)
        }

        val inner = nested.records.map { innerRecord -> parseRecord(innerRecord, depth + 1) }
        val title = inner.filterIsInstance<NfcRecord.Text>()
            .firstOrNull { text -> text.text.isNotBlank() }
            ?.text
        val uri = inner.filterIsInstance<NfcRecord.Uri>()
            .firstOrNull { uriRecord -> uriRecord.uri.isNotBlank() }
            ?.uri
        val icons = nested.records.count { innerRecord ->
            innerRecord.tnf == NdefRecord.TNF_MIME_MEDIA &&
                innerRecord.toMimeType()?.startsWith("image/", ignoreCase = true) == true
        }

        return NfcRecord.SmartPoster(title = title, uri = uri, iconCount = icons)
    }

    // --- MIME ----------------------------------------------------------------

    private fun parseMime(record: NdefRecord): NfcRecord {
        val mimeType = record.toMimeType() ?: record.type.decodeToString()
        val payload = record.payload

        return when {
            mimeType.equals("text/x-vcard", ignoreCase = true) ||
                mimeType.equals("text/vcard", ignoreCase = true) ->
                parseVCard(payload.decodeToString())

            mimeType.equals(WSC_MIME, ignoreCase = true) -> parseWifiWsc(payload)

            mimeType.equals(ASVTOOLS_WIFI_MIME, ignoreCase = true) ->
                parseAsvToolsWifi(payload) ?: NfcRecord.Mime(
                    mimeType = mimeType,
                    text = readableText(payload),
                    sizeBytes = payload.size,
                )

            else -> NfcRecord.Mime(
                mimeType = mimeType,
                text = readableText(payload),
                sizeBytes = payload.size,
            )
        }
    }

    // --- WiFi ----------------------------------------------------------------

    private class WifiFields {
        var ssid: String? = null
        var key: String? = null
        var authentication: String? = null
        var encryption: String? = null
    }

    private fun parseWifiWsc(payload: ByteArray): NfcRecord.Wifi {
        val fields = WifiFields()
        readWifiTlvs(payload, fields, depth = 0)

        return NfcRecord.Wifi(
            ssid = fields.ssid,
            networkKey = fields.key,
            authentication = fields.authentication,
            encryption = fields.encryption,
            asvToolsFormat = false,
        )
    }

    /**
     * Atributos WSC: tipo (u16 LE) + longitud (u16 LE) + valor. La credencial
     * (0x100E) contiene a su vez los atributos de la red.
     */
    private fun readWifiTlvs(bytes: ByteArray, fields: WifiFields, depth: Int) {
        if (depth > MAX_NESTED_DEPTH) return

        var index = 0
        while (index + 4 <= bytes.size) {
            val type = u16(bytes, index)
            val length = u16(bytes, index + 2)
            index += 4

            if (length > bytes.size - index) return
            val value = bytes.copyOfRange(index, index + length)
            index += length

            when (type) {
                0x1045 -> fields.ssid = value.decodeToString()
                0x1027 -> fields.key = value.decodeToString()
                0x100E -> readWifiTlvs(value, fields, depth + 1)
                0x1003 -> fields.authentication = wifiAuthentication(u16(value, 0))
                0x100F -> fields.encryption = wifiEncryption(u16(value, 0))
            }
        }
    }

    private fun u16(bytes: ByteArray, offset: Int): Int {
        if (offset + 1 >= bytes.size) return 0
        return (bytes[offset].toInt() and 0xFF) or ((bytes[offset + 1].toInt() and 0xFF) shl 8)
    }

    private fun wifiAuthentication(code: Int): String = when (code) {
        0x0001 -> "Abierta"
        0x0002 -> "WPA-Personal"
        0x0004 -> "Shared"
        0x0008 -> "WPA-Enterprise"
        0x0010 -> "WPA2-Enterprise"
        0x0020 -> "WPA2-Personal"
        0x0022 -> "WPA/WPA2-Personal"
        else -> "0x" + code.toString(16).uppercase(Locale.US)
    }

    private fun wifiEncryption(code: Int): String = when (code) {
        0x0001 -> "Sin cifrado"
        0x0002 -> "WEP"
        0x0004 -> "TKIP"
        0x0008 -> "AES"
        0x000C -> "AES/TKIP"
        else -> "0x" + code.toString(16).uppercase(Locale.US)
    }

    /** Formato propio de AsvTools: JSON con `ssid`, `password` y `auth`. */
    private fun parseAsvToolsWifi(payload: ByteArray): NfcRecord.Wifi? = runCatching {
        val json = Json.parseToJsonElement(payload.decodeToString()) as JsonObject
        NfcRecord.Wifi(
            ssid = json["ssid"]?.jsonPrimitive?.contentOrNull,
            networkKey = json["password"]?.jsonPrimitive?.contentOrNull,
            authentication = json["auth"]?.jsonPrimitive?.contentOrNull,
            encryption = json["encryption"]?.jsonPrimitive?.contentOrNull,
            asvToolsFormat = true,
            hidden = json["hidden"]?.jsonPrimitive?.booleanOrNull ?: false,
        )
    }.getOrNull()

    // --- vCard ---------------------------------------------------------------

    /**
     * Interpreta una vCard (también usada por el lector de códigos QR).
     */
    internal fun parseVCard(raw: String): NfcRecord.VCard {
        val card = VCard.parse(raw)
        return NfcRecord.VCard(
            formattedName = card.formattedName,
            phones = card.phones,
            emails = card.emails,
            organization = card.organization,
            title = card.title,
            website = card.website,
        )
    }

    // --- Utilidades ----------------------------------------------------------

    /** Texto legible o null si el payload parece binario. */
    private fun readableText(payload: ByteArray): String? {
        if (payload.isEmpty()) return ""

        val suspicious = payload.count { byte ->
            val value = byte.toInt() and 0xFF
            value == 0 || value < 0x09 || value in 0x0E..0x1F
        }
        if (suspicious > payload.size / 20) return null

        return payload.decodeToString().take(MAX_TEXT_CHARS)
    }

    private fun preview(payload: ByteArray): String {
        val head = payload.take(MAX_PREVIEW_BYTES)
            .joinToString(separator = " ") { byte -> String.format(Locale.US, "%02X", byte) }
        return if (payload.size > MAX_PREVIEW_BYTES) "$head …" else head
    }

    private fun recordTypeName(record: NdefRecord): String {
        val decoded = record.type.decodeToString().trim()
        return when {
            decoded.isNotEmpty() -> decoded
            record.tnf == NdefRecord.TNF_MIME_MEDIA -> record.toMimeType().orEmpty()
            else -> "—"
        }
    }

    private fun tnfName(tnf: Short): String = when (tnf) {
        NdefRecord.TNF_EMPTY -> "Vacío"
        NdefRecord.TNF_WELL_KNOWN -> "Bien conocido"
        NdefRecord.TNF_MIME_MEDIA -> "MIME"
        NdefRecord.TNF_ABSOLUTE_URI -> "URI absoluta"
        NdefRecord.TNF_EXTERNAL_TYPE -> "Externo"
        NdefRecord.TNF_UNKNOWN -> "Desconocido"
        NdefRecord.TNF_UNCHANGED -> "Sin cambios"
        else -> "TNF $tnf"
    }

    private fun kindOf(record: NfcRecord): NfcTagKind = when (record) {
        is NfcRecord.Uri -> NfcTagKind.URI
        is NfcRecord.Text -> NfcTagKind.TEXT
        is NfcRecord.SmartPoster -> NfcTagKind.SMART_POSTER
        is NfcRecord.Wifi -> NfcTagKind.WIFI
        is NfcRecord.VCard -> NfcTagKind.VCARD
        is NfcRecord.Mime -> NfcTagKind.MIME
        NfcRecord.Empty -> NfcTagKind.EMPTY
        is NfcRecord.Unknown -> NfcTagKind.UNKNOWN
    }

    /** Resumen corto del primer registro con contenido útil. */
    private fun summaryOf(records: List<NfcRecord>): String =
        records.firstNotNullOfOrNull { record -> summaryOfRecord(record) }.orEmpty()

    private fun summaryOfRecord(record: NfcRecord): String? {
        val raw = when (record) {
            is NfcRecord.Uri -> record.uri
            is NfcRecord.Text -> record.text
            is NfcRecord.SmartPoster -> record.title ?: record.uri
            is NfcRecord.Wifi -> record.ssid ?: "WiFi"
            is NfcRecord.VCard -> record.formattedName ?: "vCard"
            is NfcRecord.Mime -> record.mimeType
            NfcRecord.Empty -> null
            is NfcRecord.Unknown -> record.typeName.takeUnless { it == "—" }
        }

        val collapsed = raw?.replace(Regex("\\s+"), " ")?.trim()
        if (collapsed.isNullOrEmpty()) return null
        return if (collapsed.length > 120) collapsed.take(117) + "…" else collapsed
    }

    private fun ByteArray.toHex(): String =
        joinToString(separator = ":") { byte -> String.format(Locale.US, "%02X", byte) }
}
