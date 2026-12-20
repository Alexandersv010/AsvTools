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

            0x2A37 -> heartRate(bytes)

            0x2A1C -> temperatureMeasurement(bytes)
            0x2A1E, 0x2A1F -> temperatureCelsius(bytes)
            0x2A20 -> temperatureFahrenheit(bytes)
            0x2A6E -> temperatureCelsius(bytes)

            0x2A6F -> humidity(bytes)
            0x2A6D -> pressure(bytes)

            else -> null
        }
    }

    private fun heartRate(bytes: ByteArray): GattInterpretation? {
        val flags = bytes[0].toInt() and 0xFF
        val wide = (flags and 0x01) != 0
        if (bytes.size < if (wide) 3 else 2) return null
        val bpm = if (wide) uint16Le(bytes, 1) else bytes[1].toInt() and 0xFF
        return GattInterpretation(GattInterpretationKind.HEART_RATE, bpm.toString())
    }

    private fun temperatureMeasurement(bytes: ByteArray): GattInterpretation? {
        if (bytes.size < 3) return null
        val flags = bytes[0].toInt() and 0xFF
        val raw = sint16Le(bytes, 1)
        val celsius = if ((flags and 0x01) != 0) {
            (raw / 100.0 - 32.0) * 5.0 / 9.0
        } else {
            raw / 100.0
        }
        return GattInterpretation(GattInterpretationKind.TEMPERATURE, formatDecimal(celsius))
    }

    private fun temperatureCelsius(bytes: ByteArray): GattInterpretation? {
        if (bytes.size < 2) return null
        val celsius = sint16Le(bytes, 0) / 100.0
        return GattInterpretation(GattInterpretationKind.TEMPERATURE, formatDecimal(celsius))
    }

    private fun temperatureFahrenheit(bytes: ByteArray): GattInterpretation? {
        if (bytes.size < 2) return null
        val fahrenheit = sint16Le(bytes, 0) / 100.0
        return GattInterpretation(
            GattInterpretationKind.TEMPERATURE,
            formatDecimal((fahrenheit - 32.0) * 5.0 / 9.0),
        )
    }

    private fun humidity(bytes: ByteArray): GattInterpretation? {
        if (bytes.size < 2) return null
        val percent = (uint16Le(bytes, 0) / 100.0).coerceIn(0.0, 100.0)
        return GattInterpretation(GattInterpretationKind.HUMIDITY, formatDecimal(percent))
    }

    private fun pressure(bytes: ByteArray): GattInterpretation? {
        if (bytes.size < 4) return null
        val hectopascals = uint32Le(bytes, 0) / 1000.0
        return GattInterpretation(GattInterpretationKind.PRESSURE, formatDecimal(hectopascals))
    }

    private fun uint16Le(bytes: ByteArray, offset: Int): Int =
        (bytes[offset].toInt() and 0xFF) or ((bytes[offset + 1].toInt() and 0xFF) shl 8)

    private fun sint16Le(bytes: ByteArray, offset: Int): Int =
        uint16Le(bytes, offset).toShort().toInt()

    private fun uint32Le(bytes: ByteArray, offset: Int): Long =
        (bytes[offset].toLong() and 0xFF) or
            ((bytes[offset + 1].toLong() and 0xFF) shl 8) or
            ((bytes[offset + 2].toLong() and 0xFF) shl 16) or
            ((bytes[offset + 3].toLong() and 0xFF) shl 24)

    private fun formatDecimal(value: Double): String =
        String.format(Locale.US, "%.1f", value).replace('.', ',')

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
