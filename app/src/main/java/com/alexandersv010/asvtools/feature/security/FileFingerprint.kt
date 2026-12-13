package com.alexandersv010.asvtools.feature.security

import java.io.InputStream
import java.security.MessageDigest

/**
 * Huella de un archivo: SHA-256 en streaming, sin cargarlo entero en memoria.
 *
 * El archivo nunca se sube a ningún sitio: se lee aquí y se enseña su hash.
 */

/** Tamaño del bloque de lectura. */
const val HASH_BUFFER_BYTES = 64 * 1024

/** Un SHA-256 válido: 64 caracteres hexadecimales. */
val HASH_REGEX = Regex("^[a-f0-9]{64}$")

/** Calcula el SHA-256 y avisa del progreso con los bytes ya leídos. */
fun sha256OfStream(
    input: InputStream,
    onProgress: (readBytes: Long) -> Unit = {},
): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(HASH_BUFFER_BYTES)
    var read = 0L
    while (true) {
        val count = input.read(buffer)
        if (count < 0) break
        if (count == 0) continue
        digest.update(buffer, 0, count)
        read += count
        onProgress(read)
    }
    return digest.digest().joinToString(separator = "") { byte -> "%02x".format(byte) }
}

/** Minúsculas, sin espacios y sin guiones, para comparar huellas. */
fun normalizeHash(raw: String): String =
    raw.trim().lowercase().replace(" ", "").replace("-", "")

/** True si los dos textos son la misma huella SHA-256 válida. */
fun hashesMatch(first: String, second: String): Boolean {
    val left = normalizeHash(first)
    val right = normalizeHash(second)
    if (!HASH_REGEX.matches(left)) return false
    return left == right
}
