package com.alexandersv010.asvtools.feature.bluetooth.gatt

import java.util.Locale

/** Conversión y lectura de valores GATT sin depender de Android. */
object GattValueCodec {

    fun hex(bytes: ByteArray): String = bytes.joinToString(separator = " ") { byte ->
        (byte.toInt() and 0xFF).toString(16).uppercase(Locale.ROOT).padStart(2, '0')
    }

    /** ASCII imprimible; los bytes de control se muestran como punto. */
    fun ascii(bytes: ByteArray): String = buildString(bytes.size) {
        bytes.forEach { byte ->
            val value = byte.toInt() and 0xFF
            append(if (value in 0x20..0x7E) value.toChar() else '.')
        }
    }

    fun text(bytes: ByteArray): String? =
        runCatching { String(bytes, Charsets.UTF_8).trim() }
            .getOrNull()
            ?.takeIf { it.isNotEmpty() }

    /** Interpreta las características estándar que pide el inspector. */
    fun interpret(characteristicUuid: String, bytes: ByteArray): GattInterpretation? {
        if (bytes.isEmpty()) return null
        val number = shortUuid(characteristicUuid)?.removePrefix("0x")?.toIntOrNull(16)
        return when (number) {
            0x2A00 -> text(bytes)?.let {
                GattInterpretation(GattInterpretationKind.DEVICE_NAME, it)
            }

            0x2A19 -> {
                val level = (bytes[0].toInt() and 0xFF).coerceAtMost(100)
                GattInterpretation(GattInterpretationKind.BATTERY_LEVEL, level.toString())
            }

            0x2A24 -> text(bytes)?.let {
                GattInterpretation(GattInterpretationKind.MODEL_NUMBER, it)
            }

            0x2A25 -> text(bytes)?.let {
                GattInterpretation(GattInterpretationKind.SERIAL_NUMBER, it)
            }

            0x2A26 -> text(bytes)?.let {
                GattInterpretation(GattInterpretationKind.FIRMWARE_REVISION, it)
            }

            0x2A27 -> text(bytes)?.let {
                GattInterpretation(GattInterpretationKind.HARDWARE_REVISION, it)
            }

            0x2A29 -> text(bytes)?.let {
                GattInterpretation(GattInterpretationKind.MANUFACTURER_NAME, it)
            }

            else -> null
        }
    }

    /**
     * Acepta bytes separados por espacios, dos puntos, guiones o comas.
     * Devuelve null si hay un carácter no hexadecimal o una longitud impar.
     */
    fun parseHex(input: String): ByteArray? {
        val cleaned = input
            .replace(" ", "")
            .replace(":", "")
            .replace("-", "")
            .replace(",", "")
        if (cleaned.isEmpty() || cleaned.length % 2 != 0) return null
        if (cleaned.any { it !in "0123456789abcdefABCDEF" }) return null
        return cleaned.chunked(2).map { pair -> pair.toInt(16).toByte() }.toByteArray()
    }

    /**
     * Si hay hex, manda el hex; si no, se envía el texto en UTF-8.
     * Un texto vacío sin hex no produce una escritura.
     */
    fun payload(hexInput: String, textInput: String): ByteArray? =
        if (hexInput.isNotBlank()) {
            parseHex(hexInput)
        } else {
            textInput.toByteArray(Charsets.UTF_8).takeIf { it.isNotEmpty() }
        }
}
