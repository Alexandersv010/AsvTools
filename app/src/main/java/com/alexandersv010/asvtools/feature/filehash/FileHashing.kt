package com.alexandersv010.asvtools.feature.filehash

import java.io.InputStream
import java.security.MessageDigest

/**
 * Cálculo de hashes en streaming.
 *
 * Lee el archivo por bloques de 64 KiB y actualiza los tres `MessageDigest` a
 * la vez: un archivo de varios GB no se carga en memoria. La cancelación la
 * decide quien llama desde [onProgress] (el ViewModel comprueba que la
 * corrutina sigue viva en cada bloque).
 */
object FileHashing {

    const val BUFFER_SIZE = 64 * 1024

    /** Calcula MD5, SHA-1 y SHA-256 leyendo [input] hasta el final. */
    fun digests(
        input: InputStream,
        algorithms: List<HashAlgorithm> = HashAlgorithm.all,
        totalBytes: Long? = null,
        bufferSize: Int = BUFFER_SIZE,
        onProgress: ((Float) -> Unit)? = null,
    ): Map<HashAlgorithm, String> {
        val digests = algorithms.associateWith { algorithm ->
            MessageDigest.getInstance(algorithm.jcaName)
        }
        val buffer = ByteArray(bufferSize)
        var readTotal = 0L

        while (true) {
            val read = input.read(buffer)
            if (read < 0) break
            if (read == 0) continue

            digests.values.forEach { digest -> digest.update(buffer, 0, read) }
            readTotal += read

            if (totalBytes != null && totalBytes > 0) {
                onProgress?.invoke((readTotal.toDouble() / totalBytes).toFloat().coerceIn(0f, 1f))
            }
        }

        onProgress?.invoke(1f)
        return digests.mapValues { (_, digest) -> digest.digest().toHexString() }
    }

    /** Bytes a hexadecimal en minúsculas, dos dígitos por byte. */
    fun ByteArray.toHexString(): String = buildString(size * 2) {
        for (byte in this@toHexString) {
            append(HEX[(byte.toInt() shr 4) and 0x0F])
            append(HEX[byte.toInt() and 0x0F])
        }
    }

    private const val HEX = "0123456789abcdef"
}
