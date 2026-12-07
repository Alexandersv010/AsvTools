package com.alexandersv010.asvtools.feature.texttools.hash

import java.security.MessageDigest
import java.util.Base64
import java.util.Locale
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

enum class HashAlgorithm(val jcaName: String) {
    MD5("MD5"),
    SHA1("SHA-1"),
    SHA256("SHA-256"),
    SHA512("SHA-512"),
}

enum class HashFormat { HEX, BASE64 }

/**
 * Hashes sobre UTF-8 y HMAC-SHA256.
 *
 * No usa dependencias externas: [MessageDigest] y [Mac] de la JCA. La salida se
 * ofrece en hexadecimal minúscula o Base64, como pide la pantalla.
 */
object HashTools {

    fun digest(algorithm: HashAlgorithm, text: String, format: HashFormat): String =
        encode(MessageDigest.getInstance(algorithm.jcaName).digest(text.toByteArray(Charsets.UTF_8)), format)

    fun hmacSha256(key: String, text: String, format: HashFormat): String? {
        if (key.isEmpty()) return null
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        return encode(mac.doFinal(text.toByteArray(Charsets.UTF_8)), format)
    }

    internal fun encode(bytes: ByteArray, format: HashFormat): String = when (format) {
        HashFormat.HEX -> bytes.joinToString(separator = "") { byte ->
            String.format(Locale.US, "%02x", byte)
        }

        HashFormat.BASE64 -> Base64.getEncoder().encodeToString(bytes)
    }
}
