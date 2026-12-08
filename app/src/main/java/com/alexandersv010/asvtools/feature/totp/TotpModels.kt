package com.alexandersv010.asvtools.feature.totp

import java.util.Locale

/** Algoritmo HMAC admitido por TOTP, con su nombre JCA y su token `otpauth`. */
enum class TotpAlgorithm(val token: String, val macName: String) {
    SHA1("SHA1", "HmacSHA1"),
    SHA256("SHA256", "HmacSHA256"),
    SHA512("SHA512", "HmacSHA512"),
    ;

    companion object {
        /** Convierte el parámetro `algorithm`; null si no se admite. */
        fun fromToken(value: String?): TotpAlgorithm? {
            val token = value?.trim()?.uppercase(Locale.US) ?: return SHA1
            return entries.firstOrNull { algorithm -> algorithm.token == token }
        }
    }
}

/**
 * Parámetros del código.
 *
 * Los valores por defecto son los que usa la mayoría de servicios
 * (6 dígitos, 30 s y SHA-1); `otpauth://` puede cambiarlos.
 */
data class TotpConfig(
    val digits: Int = DEFAULT_DIGITS,
    val period: Int = DEFAULT_PERIOD,
    val algorithm: TotpAlgorithm = TotpAlgorithm.SHA1,
) {
    companion object {
        const val DEFAULT_DIGITS = 6
        const val DEFAULT_PERIOD = 30
        val allowedDigits: List<Int> = listOf(6, 8)
        val allowedPeriods: List<Int> = listOf(30, 60)
    }
}

/**
 * Cuenta verificada y lista para guardar.
 *
 * [secretBase32] es el secreto normalizado y solo se usa en memoria hasta que
 * el repositorio lo cifra; nunca se escribe en claro ni se muestra.
 */
data class TotpAccountDraft(
    val issuer: String,
    val account: String,
    val secretBase32: String,
    val config: TotpConfig,
) {
    /** Nombre visible: emisor y cuenta, sin repetir el mismo texto. */
    val label: String
        get() {
            val issuerName = issuer.trim()
            val accountName = account.trim()
            return when {
                issuerName.isEmpty() -> accountName
                accountName.isEmpty() || accountName == issuerName -> issuerName
                else -> "$issuerName · $accountName"
            }.ifEmpty { "Cuenta 2FA" }
        }
}

/** Motivos por los que un enlace no sirve. */
enum class OtpauthError {
    NOT_OTPAUTH,
    NOT_TOTP,
    MISSING_SECRET,
    INVALID_SECRET,
    INVALID_DIGITS,
    INVALID_PERIOD,
    INVALID_ALGORITHM,
}

/** Resultado del parseo de un enlace `otpauth://`. */
sealed interface OtpauthResult {
    data class Success(val account: TotpAccountDraft) : OtpauthResult
    data class Failure(val error: OtpauthError) : OtpauthResult
}
