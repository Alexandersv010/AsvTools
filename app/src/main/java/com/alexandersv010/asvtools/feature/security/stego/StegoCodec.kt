package com.alexandersv010.asvtools.feature.security.stego

import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.CodingErrorAction
import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Resultado de ocultar un mensaje en los píxeles. */
sealed interface StegoEncodeResult {
    data class Success(
        val pixels: IntArray,
        val payloadBytes: Int,
    ) : StegoEncodeResult

    data class TooLarge(
        val requiredBytes: Int,
        val availableBytes: Int,
    ) : StegoEncodeResult

    data object EmptyMessage : StegoEncodeResult
    data object MessageTooLong : StegoEncodeResult
    data object InvalidImage : StegoEncodeResult
}

/** Resultado de intentar leer un mensaje oculto. */
sealed interface StegoDecodeResult {
    data class Success(
        val message: String,
        val encrypted: Boolean,
    ) : StegoDecodeResult

    data object NoMessage : StegoDecodeResult
    data object UnsupportedVersion : StegoDecodeResult
    data object Corrupt : StegoDecodeResult
    data object EmptyPayload : StegoDecodeResult
    data object PasswordRequired : StegoDecodeResult
    data object WrongPassword : StegoDecodeResult
    data object InvalidImage : StegoDecodeResult
}

/**
 * Esteganografía LSB propia para mensajes cortos.
 *
 * Formato: cabecera de 10 bytes (`ASVS`, versión, banderas y longitud) y
 * después el mensaje en UTF-8 o, si se pide contraseña, un bloque cifrado con
 * PBKDF2-HMAC-SHA256 + AES-GCM (sal de 16, IV de 12 y etiqueta de 16 bytes).
 * Cada bit se guarda en el bit menos significativo de los canales rojo, verde
 * y azul; el alfa no se toca. Es Kotlin puro sobre píxeles ARGB: las pruebas
 * JVM cubren todo sin Android.
 */
object StegoCodec {

    const val MAGIC_TEXT = "ASVS"
    const val FORMAT_VERSION = 1
    const val HEADER_BYTES = 10
    const val MAX_MESSAGE_CHARS = 2_000

    const val SALT_BYTES = 16
    const val IV_BYTES = 12
    const val TAG_BYTES = 16
    const val ENCRYPT_OVERHEAD_BYTES = SALT_BYTES + IV_BYTES + TAG_BYTES
    const val PBKDF2_ITERATIONS = 100_000
    const val KEY_BITS = 256

    private const val FLAG_ENCRYPTED = 0x01
    private const val CHANNELS_PER_PIXEL = 3

    private val MAGIC = byteArrayOf('A'.code.toByte(), 'S'.code.toByte(), 'V'.code.toByte(), 'S'.code.toByte())

    /** Bytes totales que caben en los canales RGB de la imagen. */
    fun capacityBytes(width: Int, height: Int): Int {
        if (width <= 0 || height <= 0) return 0
        val pixels = width.toLong() * height.toLong()
        if (pixels > Int.MAX_VALUE / CHANNELS_PER_PIXEL) return Int.MAX_VALUE / 8
        return (pixels * CHANNELS_PER_PIXEL / 8).toInt()
    }

    /** Bytes de carga útil disponibles después de la cabecera. */
    fun maxPayloadBytes(width: Int, height: Int): Int =
        (capacityBytes(width, height) - HEADER_BYTES).coerceAtLeast(0)

    /** Tamaño máximo del mensaje en bytes UTF-8 según el cifrado elegido. */
    fun maxMessageBytes(width: Int, height: Int, encrypted: Boolean): Int {
        val overhead = if (encrypted) ENCRYPT_OVERHEAD_BYTES else 0
        return (maxPayloadBytes(width, height) - overhead).coerceAtLeast(0)
    }

    /** Bytes que ocupa un mensaje ya codificado en UTF-8 (sin contar cabecera). */
    fun payloadSizeFor(message: String, encrypted: Boolean): Int {
        val textBytes = message.toByteArray(Charsets.UTF_8).size
        return textBytes + if (encrypted) ENCRYPT_OVERHEAD_BYTES else 0
    }

    /**
     * Oculta [message] en una copia de [pixels].
     *
     * [password] null o vacía guarda el texto sin cifrar. La imagen de entrada
     * no se modifica.
     */
    fun encode(
        pixels: IntArray,
        width: Int,
        height: Int,
        message: String,
        password: String?,
        iterations: Int = PBKDF2_ITERATIONS,
    ): StegoEncodeResult {
        if (width <= 0 || height <= 0 || pixels.size < width * height) {
            return StegoEncodeResult.InvalidImage
        }
        if (message.isEmpty()) return StegoEncodeResult.EmptyMessage
        if (message.length > MAX_MESSAGE_CHARS) return StegoEncodeResult.MessageTooLong

        val encrypted = !password.isNullOrEmpty()
        val payload = if (encrypted) {
            encrypt(message, password!!, iterations)
        } else {
            message.toByteArray(Charsets.UTF_8)
        }

        val required = HEADER_BYTES + payload.size
        val capacity = capacityBytes(width, height)
        if (required > capacity) {
            return StegoEncodeResult.TooLarge(required, capacity)
        }

        val output = pixels.copyOf()
        val header = ByteArray(HEADER_BYTES)
        MAGIC.copyInto(header, destinationOffset = 0)
        header[4] = FORMAT_VERSION.toByte()
        header[5] = if (encrypted) FLAG_ENCRYPTED.toByte() else 0
        ByteBuffer.wrap(header, 6, 4).putInt(payload.size)

        var channel = 0
        for (byte in header) {
            channel = writeByte(output, channel, byte)
        }
        for (byte in payload) {
            channel = writeByte(output, channel, byte)
        }

        return StegoEncodeResult.Success(output, payload.size)
    }

    /** Lee el mensaje oculto en [pixels]. */
    fun decode(
        pixels: IntArray,
        width: Int,
        height: Int,
        password: String?,
        iterations: Int = PBKDF2_ITERATIONS,
    ): StegoDecodeResult {
        if (width <= 0 || height <= 0 || pixels.size < width * height) {
            return StegoDecodeResult.InvalidImage
        }
        val capacity = capacityBytes(width, height)
        if (capacity < HEADER_BYTES) return StegoDecodeResult.NoMessage

        val header = ByteArray(HEADER_BYTES)
        var channel = 0
        for (index in header.indices) {
            val read = readByte(pixels, channel)
            header[index] = read.first
            channel = read.second
        }

        for (index in MAGIC.indices) {
            if (header[index] != MAGIC[index]) return StegoDecodeResult.NoMessage
        }
        val version = header[4].toInt() and 0xFF
        if (version != FORMAT_VERSION) return StegoDecodeResult.UnsupportedVersion

        val flags = header[5].toInt() and 0xFF
        val encrypted = (flags and FLAG_ENCRYPTED) != 0
        val payloadLength = ByteBuffer.wrap(header, 6, 4).int
        if (payloadLength <= 0) return StegoDecodeResult.EmptyPayload
        if (payloadLength > capacity - HEADER_BYTES) return StegoDecodeResult.Corrupt

        val payload = ByteArray(payloadLength)
        for (index in payload.indices) {
            val read = readByte(pixels, channel)
            payload[index] = read.first
            channel = read.second
        }

        val textBytes = if (encrypted) {
            if (password.isNullOrEmpty()) return StegoDecodeResult.PasswordRequired
            if (payload.size <= ENCRYPT_OVERHEAD_BYTES) return StegoDecodeResult.Corrupt
            when (val decrypted = decrypt(payload, password, iterations)) {
                is DecryptOutcome.Success -> decrypted.bytes
                DecryptOutcome.WrongPassword -> return StegoDecodeResult.WrongPassword
                DecryptOutcome.Failed -> return StegoDecodeResult.Corrupt
            }
        } else {
            payload
        }

        val text = decodeUtf8Strict(textBytes) ?: return StegoDecodeResult.Corrupt
        return StegoDecodeResult.Success(text, encrypted)
    }

    private sealed interface DecryptOutcome {
        data class Success(val bytes: ByteArray) : DecryptOutcome
        data object WrongPassword : DecryptOutcome
        data object Failed : DecryptOutcome
    }

    private fun encrypt(message: String, password: String, iterations: Int): ByteArray {
        val salt = ByteArray(SALT_BYTES).also { bytes -> SecureRandom().nextBytes(bytes) }
        val iv = ByteArray(IV_BYTES).also { bytes -> SecureRandom().nextBytes(bytes) }
        val key = deriveKey(password, salt, iterations)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BYTES * 8, iv))
        val ciphertext = cipher.doFinal(message.toByteArray(Charsets.UTF_8))
        return salt + iv + ciphertext
    }

    private fun decrypt(payload: ByteArray, password: String, iterations: Int): DecryptOutcome {
        val salt = payload.copyOfRange(0, SALT_BYTES)
        val iv = payload.copyOfRange(SALT_BYTES, SALT_BYTES + IV_BYTES)
        val ciphertext = payload.copyOfRange(SALT_BYTES + IV_BYTES, payload.size)
        return try {
            val key = deriveKey(password, salt, iterations)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BYTES * 8, iv))
            DecryptOutcome.Success(cipher.doFinal(ciphertext))
        } catch (_: AEADBadTagException) {
            DecryptOutcome.WrongPassword
        } catch (_: GeneralSecurityException) {
            DecryptOutcome.Failed
        } catch (_: IllegalArgumentException) {
            DecryptOutcome.Failed
        }
    }

    private fun deriveKey(password: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, KEY_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return try {
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun decodeUtf8Strict(bytes: ByteArray): String? = try {
        Charsets.UTF_8.newDecoder()
            .onMalformedInput(CodingErrorAction.REPORT)
            .onUnmappableCharacter(CodingErrorAction.REPORT)
            .decode(ByteBuffer.wrap(bytes))
            .toString()
    } catch (_: CharacterCodingException) {
        null
    }

    private fun writeByte(pixels: IntArray, startChannel: Int, value: Byte): Int {
        var channel = startChannel
        for (bitIndex in 7 downTo 0) {
            val bit = (value.toInt() shr bitIndex) and 1
            writeBit(pixels, channel, bit)
            channel += 1
        }
        return channel
    }

    private fun readByte(pixels: IntArray, startChannel: Int): Pair<Byte, Int> {
        var channel = startChannel
        var value = 0
        repeat(8) {
            value = (value shl 1) or readBit(pixels, channel)
            channel += 1
        }
        return value.toByte() to channel
    }

    private fun writeBit(pixels: IntArray, channel: Int, bit: Int) {
        val pixelIndex = channel / CHANNELS_PER_PIXEL
        val channelIndex = channel % CHANNELS_PER_PIXEL
        val shift = 16 - channelIndex * 8
        val mask = 1 shl shift
        val pixel = pixels[pixelIndex]
        pixels[pixelIndex] = (pixel and mask.inv()) or (bit shl shift)
    }

    private fun readBit(pixels: IntArray, channel: Int): Int {
        val pixelIndex = channel / CHANNELS_PER_PIXEL
        val channelIndex = channel % CHANNELS_PER_PIXEL
        val shift = 16 - channelIndex * 8
        return (pixels[pixelIndex] shr shift) and 1
    }
}
