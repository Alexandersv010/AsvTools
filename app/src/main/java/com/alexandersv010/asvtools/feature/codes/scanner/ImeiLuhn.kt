package com.alexandersv010.asvtools.feature.codes.scanner

/** Resultado de validar un IMEI de 15 dígitos. */
enum class ImeiStatus {
    VALID,
    INVALID,
}

/**
 * Validación de IMEI de 15 dígitos con el dígito de control Luhn.
 *
 * El último dígito es el de control; desde la derecha se duplican los dígitos
 * en posición par (empezando por el penúltimo) y se suman sus cifras. El total
 * debe ser múltiplo de 10.
 */
object ImeiLuhn {

    const val LENGTH = 15

    /** true si el texto es exactamente un IMEI de 15 dígitos. */
    fun isImeiCandidate(text: String): Boolean {
        val clean = text.trim()
        return clean.length == LENGTH && clean.all { it.isDigit() }
    }

    /** Comprueba el dígito de control; false si ni siquiera es de 15 dígitos. */
    fun isValid(text: String): Boolean {
        val clean = text.trim()
        if (!isImeiCandidate(clean)) return false
        var sum = 0
        for (index in clean.indices) {
            val digit = clean[index] - '0'
            val fromRight = clean.length - index
            val value = if (fromRight % 2 == 0) {
                val doubled = digit * 2
                if (doubled > 9) doubled - 9 else doubled
            } else {
                digit
            }
            sum += value
        }
        return sum % 10 == 0
    }

    /** VALID/INVALID si es un IMEI de 15 dígitos; null si no lo parece. */
    fun status(text: String): ImeiStatus? = when {
        !isImeiCandidate(text) -> null
        isValid(text) -> ImeiStatus.VALID
        else -> ImeiStatus.INVALID
    }
}
