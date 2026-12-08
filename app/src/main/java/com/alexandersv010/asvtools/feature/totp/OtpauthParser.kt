package com.alexandersv010.asvtools.feature.totp

import java.net.URLDecoder
import java.util.Locale

/**
 * Parser de enlaces `otpauth://totp/...`.
 *
 * Admite la forma que exportan Google Authenticator, Authy y similares:
 * `otpauth://totp/Emisor:cuenta?secret=BASE32&issuer=Emisor&digits=6&period=30&algorithm=SHA1`.
 * Solo valida el contenido del enlace: el secreto se guarda cifrado después.
 */
object OtpauthParser {

    fun parse(raw: String): OtpauthResult {
        val text = raw.trim()
        if (!text.startsWith("otpauth://", ignoreCase = true)) {
            return OtpauthResult.Failure(OtpauthError.NOT_OTPAUTH)
        }

        val afterScheme = text.substringAfter("://")
        val typeEnd = afterScheme.indexOfFirst { character -> character == '/' || character == '?' }
        val type = if (typeEnd >= 0) afterScheme.substring(0, typeEnd) else afterScheme
        val remainder = if (typeEnd >= 0) afterScheme.substring(typeEnd) else ""

        when (type.trim().lowercase(Locale.US)) {
            "totp" -> Unit
            "hotp" -> return OtpauthResult.Failure(OtpauthError.NOT_TOTP)
            else -> return OtpauthResult.Failure(OtpauthError.NOT_OTPAUTH)
        }

        val queryIndex = remainder.indexOf('?')
        val labelRaw = if (queryIndex >= 0) {
            remainder.substring(0, queryIndex)
        } else {
            remainder
        }.trimStart('/')
        val query = if (queryIndex >= 0) remainder.substring(queryIndex + 1) else ""

        val label = decodeComponent(labelRaw).trim()
        val labelIssuer = if (':' in label) label.substringBefore(':').trim() else null
        val labelAccount = if (':' in label) label.substringAfter(':').trim() else label

        val params = parseQuery(query)
        val issuer = params["issuer"]?.trim()?.takeIf { value -> value.isNotEmpty() }
            ?: labelIssuer
            ?: ""
        val account = labelAccount.ifBlank { issuer }

        val rawSecret = params["secret"] ?: return OtpauthResult.Failure(OtpauthError.MISSING_SECRET)
        val normalizedSecret = Base32.normalize(rawSecret)
        val secretBytes = Base32.decode(normalizedSecret)
        if (secretBytes == null || secretBytes.isEmpty()) {
            return OtpauthResult.Failure(OtpauthError.INVALID_SECRET)
        }

        val digits = params["digits"]?.let { value ->
            value.toIntOrNull() ?: return OtpauthResult.Failure(OtpauthError.INVALID_DIGITS)
        } ?: TotpConfig.DEFAULT_DIGITS
        if (digits !in TotpConfig.allowedDigits) {
            return OtpauthResult.Failure(OtpauthError.INVALID_DIGITS)
        }

        val period = params["period"]?.let { value ->
            value.toIntOrNull() ?: return OtpauthResult.Failure(OtpauthError.INVALID_PERIOD)
        } ?: TotpConfig.DEFAULT_PERIOD
        if (period !in TotpConfig.allowedPeriods) {
            return OtpauthResult.Failure(OtpauthError.INVALID_PERIOD)
        }

        val algorithm = if (params.containsKey("algorithm")) {
            TotpAlgorithm.fromToken(params["algorithm"])
                ?: return OtpauthResult.Failure(OtpauthError.INVALID_ALGORITHM)
        } else {
            TotpAlgorithm.SHA1
        }

        return OtpauthResult.Success(
            TotpAccountDraft(
                issuer = issuer,
                account = account,
                secretBase32 = normalizedSecret,
                config = TotpConfig(
                    digits = digits,
                    period = period,
                    algorithm = algorithm,
                ),
            ),
        )
    }

    private fun parseQuery(query: String): Map<String, String> {
        val result = mutableMapOf<String, String>()
        query.substringBefore('#')
            .split('&')
            .filter { part -> part.isNotBlank() }
            .forEach { part ->
                val key = decodeComponent(part.substringBefore('=')).trim().lowercase(Locale.US)
                if (key.isEmpty()) return@forEach
                val value = decodeComponent(part.substringAfter('=', ""))
                result.putIfAbsent(key, value)
            }
        return result
    }

    private fun decodeComponent(value: String): String =
        runCatching { URLDecoder.decode(value, "UTF-8") }.getOrDefault(value)
}
