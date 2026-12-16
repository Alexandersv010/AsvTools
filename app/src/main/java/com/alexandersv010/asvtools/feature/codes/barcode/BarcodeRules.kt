package com.alexandersv010.asvtools.feature.codes.barcode

import java.util.Locale

/** Formatos lineales que genera la herramienta. */
enum class BarcodeType {
    CODE_128,
    CODE_39,
    EAN_13,
    EAN_8,
    ITF,
    ;

    /** Consejo corto del formato, para el campo de texto. */
    val hint: String
        get() = when (this) {
            CODE_128 -> "Letras, números y signos ASCII (hasta 80)."
            CODE_39 -> "Mayúsculas, números y - . espacio $ / + %."
            EAN_13 -> "12 o 13 cifras. Se comprueba el dígito de control."
            EAN_8 -> "7 u 8 cifras. Se comprueba el dígito de control."
            ITF -> "Cifras en número par (de 2 a 14)."
        }
}

/** Error de validación concreto de cada formato. */
enum class BarcodeError {
    EMPTY,
    TOO_LONG,
    INVALID_CHARS,
    EAN13_LENGTH,
    EAN13_CHECK,
    EAN8_LENGTH,
    EAN8_CHECK,
    ITF_LENGTH,
}

/**
 * Validación pura de códigos de barras.
 *
 * Sin Android y sin ZXing: valida longitud, caracteres permitidos y el dígito
 * de control de EAN-13 y EAN-8. El contenido normalizado es el que se pasa al
 * generador (en EAN de 12 o 7 cifras se añade el dígito de control; en Code 39
 * se pasa a mayúsculas).
 */
object BarcodeRules {

    const val MAX_LENGTH = 80
    const val MIN_ITF_LENGTH = 2
    const val MAX_ITF_LENGTH = 14

    /** Texto listo para codificar: recorta espacios y pasa Code 39 a mayúsculas. */
    fun normalize(type: BarcodeType, raw: String): String {
        val trimmed = raw.trim()
        return if (type == BarcodeType.CODE_39) trimmed.uppercase(Locale.ROOT) else trimmed
    }

    /** Devuelve null si el texto es válido para el formato; si no, el motivo. */
    fun validate(type: BarcodeType, raw: String): BarcodeError? {
        val value = normalize(type, raw)
        if (value.isEmpty()) return BarcodeError.EMPTY
        if (value.length > MAX_LENGTH) return BarcodeError.TOO_LONG

        return when (type) {
            BarcodeType.CODE_128 -> {
                if (value.any { character -> character.code < 32 || character.code > 126 }) {
                    BarcodeError.INVALID_CHARS
                } else {
                    null
                }
            }

            BarcodeType.CODE_39 -> {
                if (value.all { character -> isCode39Char(character) }) {
                    null
                } else {
                    BarcodeError.INVALID_CHARS
                }
            }

            BarcodeType.EAN_13 -> validateEan(value, bodyLength = 12)
            BarcodeType.EAN_8 -> validateEan(value, bodyLength = 7)

            BarcodeType.ITF -> {
                when {
                    !value.all { character -> character.isDigit() } -> BarcodeError.INVALID_CHARS
                    value.length % 2 != 0 ||
                        value.length < MIN_ITF_LENGTH ||
                        value.length > MAX_ITF_LENGTH -> BarcodeError.ITF_LENGTH

                    else -> null
                }
            }
        }
    }

    /** Contenido exacto que se codifica; null si el texto no es válido. */
    fun content(type: BarcodeType, raw: String): String? {
        if (validate(type, raw) != null) return null
        val value = normalize(type, raw)
        return when {
            type == BarcodeType.EAN_13 && value.length == 12 ->
                value + checkDigit(value)

            type == BarcodeType.EAN_8 && value.length == 7 ->
                value + checkDigit(value)

            else -> value
        }
    }

    /**
     * Dígito de control EAN: se multiplican las cifras por 3 y por 1
     * alternando desde la derecha y se completa hasta la decena siguiente.
     */
    fun checkDigit(firstDigits: String): Int {
        var sum = 0
        firstDigits.reversed().forEachIndexed { index, character ->
            val digit = character.digitToInt()
            sum += if (index % 2 == 0) digit * 3 else digit
        }
        return (10 - (sum % 10)) % 10
    }

    private fun validateEan(value: String, bodyLength: Int): BarcodeError? {
        if (!value.all { character -> character.isDigit() }) return BarcodeError.INVALID_CHARS
        val fullLength = bodyLength + 1
        if (value.length != bodyLength && value.length != fullLength) {
            return if (bodyLength == 12) BarcodeError.EAN13_LENGTH else BarcodeError.EAN8_LENGTH
        }
        if (value.length == fullLength) {
            val expected = checkDigit(value.substring(0, bodyLength))
            if (value.last().digitToInt() != expected) {
                return if (bodyLength == 12) BarcodeError.EAN13_CHECK else BarcodeError.EAN8_CHECK
            }
        }
        return null
    }

    private fun isCode39Char(character: Char): Boolean =
        character in 'A'..'Z' ||
            character in '0'..'9' ||
            character == ' ' ||
            character == '-' ||
            character == '.' ||
            character == '$' ||
            character == '/' ||
            character == '+' ||
            character == '%'
}
