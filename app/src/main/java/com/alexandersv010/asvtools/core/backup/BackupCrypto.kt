package com.alexandersv010.asvtools.core.backup

import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** El archivo no tiene el formato de una copia de AsvTools. */
class BackupFormatException(message: String) : Exception(message)

/** La contraseña no abre el archivo, o el archivo está dañado. */
class BackupPasswordException : Exception("La contraseña no es correcta o el archivo está dañado.")

/**
 * Cifrado de la copia de seguridad completa.
 *
 * Un archivo `.asvtb` empieza por una cabecera fija (magia, versión, número de
 * iteraciones, sal y vector de inicialización) y sigue con el JSON cifrado con
 * AES-256-GCM. La clave sale de la contraseña con PBKDF2-HMAC-SHA256. Al
 * descifrar se comprueba la etiqueta GCM: si la contraseña es incorrecta o el
 * archivo se tocó, no se escribe nada en la base de datos.
 *
 * Usa solo APIs de Java (no Android) para poder probarlo en la JVM.
 */
object BackupCrypto {

    private val MAGIC = "ASVTBK01".toByteArray(Charsets.US_ASCII)
    private const val FORMAT_VERSION = 1
    private const val ITERATIONS = 120_000
    private const val KEY_BITS = 256
    private const val TAG_BITS = 128
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val BUFFER_BYTES = 64 * 1024

    /** Tamaño de la cabecera en claro: magia, versión, iteraciones, sal y IV. */
    const val HEADER_SIZE = 8 + 1 + 4 + SALT_BYTES + IV_BYTES

    /** Cifra [plain] en [target]. La cabecera va en claro delante del texto cifrado. */
    fun encrypt(plain: InputStream, target: OutputStream, password: CharArray) {
        val salt = ByteArray(SALT_BYTES).also { bytes -> SecureRandom().nextBytes(bytes) }
        val iv = ByteArray(IV_BYTES).also { bytes -> SecureRandom().nextBytes(bytes) }
        target.write(header(iterations = ITERATIONS, salt = salt, iv = iv))

        val cipher = Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(
                Cipher.ENCRYPT_MODE,
                deriveKey(password, salt, ITERATIONS),
                GCMParameterSpec(TAG_BITS, iv),
            )
        }
        copy(plain = plain, sink = { bytes, length -> target.write(bytes, 0, length) }, cipher = cipher)
        target.write(cipher.doFinal())
        target.flush()
    }

    /**
     * Descifra [source] en [plain].
     *
     * @throws BackupFormatException si la cabecera no es de AsvTools o la versión no se entiende.
     * @throws BackupPasswordException si la etiqueta GCM no cuadra.
     */
    fun decrypt(source: InputStream, plain: OutputStream, password: CharArray) {
        val headerBytes = readFully(source, HEADER_SIZE)
        val header = parseHeader(headerBytes)
        val cipher = try {
            Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(
                    Cipher.DECRYPT_MODE,
                    deriveKey(password, header.salt, header.iterations),
                    GCMParameterSpec(TAG_BITS, header.iv),
                )
            }
        } catch (error: GeneralSecurityException) {
            throw BackupFormatException(error.message ?: "No se pudo abrir el cifrado.")
        }
        try {
            copy(plain = source, sink = { bytes, length -> plain.write(bytes, 0, length) }, cipher = cipher)
            plain.write(cipher.doFinal())
            plain.flush()
        } catch (error: GeneralSecurityException) {
            throw BackupPasswordException()
        } catch (error: IOException) {
            if (hasBadTag(error)) throw BackupPasswordException() else throw error
        }
    }

    private fun header(iterations: Int, salt: ByteArray, iv: ByteArray): ByteArray =
        ByteBuffer.allocate(HEADER_SIZE)
            .put(MAGIC)
            .put(FORMAT_VERSION.toByte())
            .putInt(iterations)
            .put(salt)
            .put(iv)
            .array()

    private data class Header(val iterations: Int, val salt: ByteArray, val iv: ByteArray)

    private fun parseHeader(bytes: ByteArray): Header {
        val buffer = ByteBuffer.wrap(bytes)
        val magic = ByteArray(MAGIC.size).also { buffer.get(it) }
        if (!magic.contentEquals(MAGIC)) {
            throw BackupFormatException("El archivo no es una copia de AsvTools.")
        }
        val version = buffer.get().toInt() and 0xFF
        if (version != FORMAT_VERSION) {
            throw BackupFormatException("La copia usa un formato que esta versión no abre.")
        }
        val iterations = buffer.int
        if (iterations !in 10_000..2_000_000) {
            throw BackupFormatException("La cabecera del archivo no es válida.")
        }
        val salt = ByteArray(SALT_BYTES).also { buffer.get(it) }
        val iv = ByteArray(IV_BYTES).also { buffer.get(it) }
        return Header(iterations = iterations, salt = salt, iv = iv)
    }

    private fun deriveKey(password: CharArray, salt: ByteArray, iterations: Int): SecretKeySpec {
        val spec = PBEKeySpec(password, salt, iterations, KEY_BITS)
        return try {
            val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
            SecretKeySpec(bytes, "AES")
        } finally {
            spec.clearPassword()
        }
    }

    private fun copy(
        plain: InputStream,
        sink: (ByteArray, Int) -> Unit,
        cipher: Cipher,
    ) {
        val buffer = ByteArray(BUFFER_BYTES)
        while (true) {
            val read = plain.read(buffer)
            if (read < 0) break
            if (read == 0) continue
            val output = cipher.update(buffer, 0, read) ?: continue
            if (output.isNotEmpty()) sink(output, output.size)
        }
    }

    private fun readFully(source: InputStream, size: Int): ByteArray {
        val bytes = ByteArray(size)
        var offset = 0
        while (offset < size) {
            val read = source.read(bytes, offset, size - offset)
            if (read < 0) throw BackupFormatException("El archivo está incompleto.")
            offset += read
        }
        return bytes
    }

    private fun hasBadTag(error: Throwable?): Boolean {
        var current = error
        while (current != null) {
            if (current is javax.crypto.AEADBadTagException) return true
            val message = current.message.orEmpty().lowercase()
            if ("tag" in message && "mismatch" in message) return true
            current = current.cause
        }
        return false
    }
}
