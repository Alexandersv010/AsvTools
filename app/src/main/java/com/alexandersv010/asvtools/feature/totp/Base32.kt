package com.alexandersv010.asvtools.feature.totp

import java.io.ByteArrayOutputStream
import java.util.Locale

/**
 * Base32 RFC 4648, el formato en el que se escriben los secretos TOTP.
 *
 * Acepta minúsculas, espacios, guiones y el relleno `=` al final, porque los
 * enlaces `otpauth://` los incluyen de todas esas formas. Devuelve null si hay
 * un carácter fuera del alfabeto o una longitud imposible.
 */
object Base32 {

    private const val ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"

    /** Normaliza el secreto: sin espacios, guiones, relleno y en mayúsculas. */
    fun normalize(input: String): String = input
        .trim()
        .replace(" ", "")
        .replace("-", "")
        .trimEnd('=')
        .uppercase(Locale.US)

    /** Decodifica; null si el texto no es Base32 válido. */
    fun decode(input: String): ByteArray? {
        val clean = normalize(input)
        if (clean.isEmpty()) return null
        // Con 5 bits por carácter, estas longitudes no pueden salir de un
        // número entero de bytes: 5n deja 5, 7 o 6 bits sueltos.
        if (clean.length % 8 in setOf(1, 3, 6)) return null

        var buffer = 0
        var bits = 0
        val output = ByteArrayOutputStream()

        for (character in clean) {
            val index = ALPHABET.indexOf(character)
            if (index < 0) return null
            buffer = (buffer shl 5) or index
            bits += 5
            if (bits >= 8) {
                bits -= 8
                output.write((buffer shr bits) and 0xFF)
            }
        }

        return output.toByteArray()
    }
}
