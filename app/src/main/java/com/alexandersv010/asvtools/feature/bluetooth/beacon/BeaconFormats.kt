package com.alexandersv010.asvtools.feature.bluetooth.beacon

import java.nio.ByteBuffer
import java.security.SecureRandom
import java.util.Locale
import java.util.UUID

/**
 * Construcción y validación de los anuncios que se pasan a
 * `BluetoothLeAdvertiser`.
 *
 * El paquete máximo de publicidad BLE es de 31 bytes. Los cálculos incluyen
 * los flags (3 bytes) porque `AdvertiseData` los añade automáticamente:
 *
 * - iBeacon: flags 3 + manufacturer data 27 = 30 bytes.
 * - Eddystone-UID: flags 3 + service data 22 = 25 bytes.
 * - Eddystone-URL: flags 3 + service data (7 + URL codificada) = 10 + URL.
 */
object BeaconCodec {

    const val MAX_ADVERTISE_BYTES = 31
    const val MAX_URL_BODY_BYTES = 21
    const val APPLE_COMPANY_ID = 0x004C
    const val EDDYSTONE_FRAME_UID = 0x00
    const val EDDYSTONE_FRAME_URL = 0x10

    val EDDYSTONE_SERVICE_UUID: UUID = UUID.fromString(
        "0000FEAA-0000-1000-8000-00805F9B34FB",
    )

    private const val MIN_TX_POWER = -100
    private const val MAX_TX_POWER = 20
    private const val UUID_PATTERN =
        "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$"

    private val random = SecureRandom()

    private val urlPrefixes = listOf(
        "http://www." to 0x00,
        "https://www." to 0x01,
        "http://" to 0x02,
        "https://" to 0x03,
    )

    private val urlSuffixes = listOf(
        ".com/" to 0x00,
        ".org/" to 0x01,
        ".edu/" to 0x02,
        ".net/" to 0x03,
        ".info/" to 0x04,
        ".biz/" to 0x05,
        ".gov/" to 0x06,
        ".com" to 0x07,
        ".org" to 0x08,
        ".edu" to 0x09,
        ".net" to 0x0A,
        ".info" to 0x0B,
        ".biz" to 0x0C,
        ".gov" to 0x0D,
    )

    data class BeaconPayload(
        val type: BeaconType,
        val manufacturerId: Int? = null,
        val manufacturerData: ByteArray? = null,
        val serviceUuid: UUID? = null,
        val serviceData: ByteArray? = null,
        val totalBytes: Int,
        val values: String,
        val copyText: String,
    )

    fun validate(draft: BeaconDraft): BeaconValidation? = when (draft.type) {
        BeaconType.IBEACON -> validateIBeacon(draft)
        BeaconType.EDDYSTONE_UID -> validateEddystoneUid(draft)
        BeaconType.EDDYSTONE_URL -> validateEddystoneUrl(draft)
    }

    fun build(draft: BeaconDraft): BeaconPayload? {
        if (validate(draft) != null) return null
        return when (draft.type) {
            BeaconType.IBEACON -> buildIBeacon(draft)
            BeaconType.EDDYSTONE_UID -> buildEddystoneUid(draft)
            BeaconType.EDDYSTONE_URL -> buildEddystoneUrl(draft)
        }
    }

    fun randomNamespace(): String = randomHex(10)

    fun randomInstance(): String = randomHex(6)

    private fun validateIBeacon(draft: BeaconDraft): BeaconValidation? {
        if (parseUuid(draft.uuid) == null) {
            return BeaconValidation(
                BeaconField.UUID,
                if (draft.uuid.isBlank()) {
                    BeaconFieldError.REQUIRED
                } else {
                    BeaconFieldError.INVALID_UUID
                },
            )
        }
        if (parseMajorMinor(draft.major) == null) {
            return numberValidation(BeaconField.MAJOR, draft.major)
        }
        if (parseMajorMinor(draft.minor) == null) {
            return numberValidation(BeaconField.MINOR, draft.minor)
        }
        if (parseTxPower(draft.ibeaconTxPower) == null) {
            return numberValidation(BeaconField.IBEACON_TX_POWER, draft.ibeaconTxPower)
        }
        return null
    }

    private fun validateEddystoneUid(draft: BeaconDraft): BeaconValidation? {
        if (parseFixedHex(draft.namespace, 10) == null) {
            return fixedHexValidation(BeaconField.NAMESPACE, draft.namespace)
        }
        if (parseFixedHex(draft.instance, 6) == null) {
            return fixedHexValidation(BeaconField.INSTANCE, draft.instance)
        }
        if (parseTxPower(draft.eddystoneTxPower) == null) {
            return numberValidation(BeaconField.EDDYSTONE_TX_POWER, draft.eddystoneTxPower)
        }
        return null
    }

    private fun validateEddystoneUrl(draft: BeaconDraft): BeaconValidation? {
        when (val result = encodeUrl(draft.url)) {
            is UrlResult.Error -> return BeaconValidation(BeaconField.URL, result.error)
            is UrlResult.Ok -> {
                if (result.body.size > MAX_URL_BODY_BYTES) {
                    return BeaconValidation(BeaconField.URL, BeaconFieldError.URL_TOO_LONG)
                }
            }
        }
        if (parseTxPower(draft.urlTxPower) == null) {
            return numberValidation(BeaconField.URL_TX_POWER, draft.urlTxPower)
        }
        return null
    }

    private fun buildIBeacon(draft: BeaconDraft): BeaconPayload? {
        val uuid = parseUuid(draft.uuid) ?: return null
        val major = parseMajorMinor(draft.major) ?: return null
        val minor = parseMajorMinor(draft.minor) ?: return null
        val txPower = parseTxPower(draft.ibeaconTxPower) ?: return null
        val uuidBytes = uuidToBytes(uuid)
        val manufacturerData = ByteArray(23)
        manufacturerData[0] = 0x02
        manufacturerData[1] = 0x15
        uuidBytes.copyInto(manufacturerData, destinationOffset = 2)
        manufacturerData[18] = (major shr 8).toByte()
        manufacturerData[19] = major.toByte()
        manufacturerData[20] = (minor shr 8).toByte()
        manufacturerData[21] = minor.toByte()
        manufacturerData[22] = txPower.toByte()

        val values = buildString {
            append("UUID: ").append(uuid.toString().uppercase(Locale.ROOT)).append('\n')
            append("Major: ").append(major).append(" · Minor: ").append(minor).append('\n')
            append("TX power: ").append(txPower).append(" dBm")
        }
        return BeaconPayload(
            type = BeaconType.IBEACON,
            manufacturerId = APPLE_COMPANY_ID,
            manufacturerData = manufacturerData,
            totalBytes = 30,
            values = values,
            copyText = copyText("iBeacon", values, 30),
        )
    }

    private fun buildEddystoneUid(draft: BeaconDraft): BeaconPayload? {
        val namespace = parseFixedHex(draft.namespace, 10) ?: return null
        val instance = parseFixedHex(draft.instance, 6) ?: return null
        val txPower = parseTxPower(draft.eddystoneTxPower) ?: return null
        val serviceData = ByteArray(18)
        serviceData[0] = EDDYSTONE_FRAME_UID.toByte()
        serviceData[1] = txPower.toByte()
        namespace.copyInto(serviceData, destinationOffset = 2)
        instance.copyInto(serviceData, destinationOffset = 12)

        val values = buildString {
            append("Namespace: ").append(hexCompact(namespace)).append('\n')
            append("Instance: ").append(hexCompact(instance)).append('\n')
            append("TX power: ").append(txPower).append(" dBm")
        }
        return BeaconPayload(
            type = BeaconType.EDDYSTONE_UID,
            serviceUuid = EDDYSTONE_SERVICE_UUID,
            serviceData = serviceData,
            totalBytes = 25,
            values = values,
            copyText = copyText("Eddystone-UID", values, 25),
        )
    }

    private fun buildEddystoneUrl(draft: BeaconDraft): BeaconPayload? {
        val encoded = encodeUrl(draft.url) as? UrlResult.Ok ?: return null
        val txPower = parseTxPower(draft.urlTxPower) ?: return null
        val serviceData = byteArrayOf(
            EDDYSTONE_FRAME_URL.toByte(),
            txPower.toByte(),
            encoded.scheme,
        ) + encoded.body
        val totalBytes = 10 + encoded.body.size
        if (totalBytes > MAX_ADVERTISE_BYTES) return null

        val values = buildString {
            append("URL: ").append(draft.url.trim()).append('\n')
            append("TX power: ").append(txPower).append(" dBm").append('\n')
            append("URL codificada: ").append(encoded.body.size).append(" bytes")
        }
        return BeaconPayload(
            type = BeaconType.EDDYSTONE_URL,
            serviceUuid = EDDYSTONE_SERVICE_UUID,
            serviceData = serviceData,
            totalBytes = totalBytes,
            values = values,
            copyText = copyText("Eddystone-URL", values, totalBytes),
        )
    }

    private fun encodeUrl(raw: String): UrlResult {
        val url = raw.trim()
        if (url.isEmpty()) {
            return UrlResult.Error(BeaconFieldError.REQUIRED)
        }
        if (url.any { it.isWhitespace() }) {
            return UrlResult.Error(BeaconFieldError.INVALID_URL)
        }
        val prefix = urlPrefixes.firstOrNull { (value, _) ->
            url.startsWith(value, ignoreCase = true)
        } ?: return UrlResult.Error(BeaconFieldError.INVALID_URL)

        var bodyText = url.substring(prefix.first.length)
        if (bodyText.isEmpty()) {
            return UrlResult.Error(BeaconFieldError.INVALID_URL)
        }
        val suffix = urlSuffixes.firstOrNull { (value, _) ->
            bodyText.endsWith(value, ignoreCase = true)
        }
        if (suffix != null) {
            bodyText = bodyText.dropLast(suffix.first.length)
        }
        if (bodyText.any { it.code !in 0x20..0x7E }) {
            return UrlResult.Error(BeaconFieldError.URL_NOT_ASCII)
        }
        val body = bodyText.toByteArray(Charsets.US_ASCII) + if (suffix != null) {
            byteArrayOf(suffix.second.toByte())
        } else {
            ByteArray(0)
        }
        if (body.size > MAX_URL_BODY_BYTES) {
            return UrlResult.Error(BeaconFieldError.URL_TOO_LONG)
        }
        return UrlResult.Ok(prefix.second.toByte(), body)
    }

    private fun fixedHexValidation(field: BeaconField, raw: String): BeaconValidation {
        val cleaned = cleanHex(raw)
        val error = when {
            cleaned.isEmpty() -> BeaconFieldError.REQUIRED
            cleaned.any { it !in "0123456789abcdefABCDEF" } -> BeaconFieldError.INVALID_HEX
            else -> BeaconFieldError.INVALID_LENGTH
        }
        return BeaconValidation(field, error)
    }

    private fun numberValidation(field: BeaconField, raw: String): BeaconValidation {
        val value = raw.trim().toIntOrNull()
        val error = when {
            raw.isBlank() -> BeaconFieldError.REQUIRED
            value == null -> BeaconFieldError.INVALID_NUMBER
            else -> BeaconFieldError.OUT_OF_RANGE
        }
        return BeaconValidation(field, error)
    }

    private fun parseUuid(raw: String): UUID? {
        val value = raw.trim()
        if (!value.matches(Regex(UUID_PATTERN))) return null
        return runCatching { UUID.fromString(value) }.getOrNull()
    }

    private fun parseMajorMinor(raw: String): Int? {
        val value = raw.trim().toIntOrNull() ?: return null
        return value.takeIf { it in 0..0xFFFF }
    }

    private fun parseTxPower(raw: String): Int? =
        raw.trim().toIntOrNull()?.takeIf { it in MIN_TX_POWER..MAX_TX_POWER }

    private fun parseFixedHex(raw: String, bytes: Int): ByteArray? {
        val cleaned = cleanHex(raw)
        if (cleaned.length != bytes * 2) return null
        return runCatching {
            cleaned.chunked(2).map { pair -> pair.toInt(16).toByte() }.toByteArray()
        }.getOrNull()
    }

    private fun cleanHex(raw: String): String = raw.trim()
        .removePrefix("0x")
        .removePrefix("0X")
        .replace(" ", "")
        .replace(":", "")
        .replace("-", "")
        .replace(",", "")

    private fun uuidToBytes(uuid: UUID): ByteArray = ByteBuffer.allocate(16)
        .putLong(uuid.mostSignificantBits)
        .putLong(uuid.leastSignificantBits)
        .array()

    private fun randomHex(bytes: Int): String {
        val data = ByteArray(bytes)
        random.nextBytes(data)
        return hexCompact(data)
    }

    private fun hexCompact(bytes: ByteArray): String = bytes.joinToString(separator = "") { byte ->
        (byte.toInt() and 0xFF).toString(16).uppercase(Locale.ROOT).padStart(2, '0')
    }

    private fun copyText(header: String, values: String, bytes: Int): String =
        "$header\n$values\nAnuncio: $bytes bytes"

    private sealed interface UrlResult {
        data class Ok(val scheme: Byte, val body: ByteArray) : UrlResult
        data class Error(val error: BeaconFieldError) : UrlResult
    }
}
