package com.alexandersv010.asvtools.feature.networktools.portscan

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Resumen legible del certificado TLS de un servicio HTTPS. */
data class TlsCertificateInfo(
    val subject: String?,
    val issuer: String?,
    val validToEpochMs: Long?,
    val selfSigned: Boolean,
)

/** Saca el CN de un nombre distinguido X.500, si lo tiene. */
internal fun commonNameOf(distinguishedName: String?): String? {
    if (distinguishedName.isNullOrBlank()) return null
    val match = Regex("(?:^|,)\\s*CN=([^,]+)", RegexOption.IGNORE_CASE)
        .find(distinguishedName)
        ?: return null
    return match.groupValues[1].trim().takeIf { value -> value.isNotEmpty() }
}

/**
 * Texto corto para la tarjeta de un puerto HTTPS, por ejemplo
 * «Router · autofirmado · caduca 2027-01-01».
 */
fun formatTlsCertificate(
    info: TlsCertificateInfo,
    nowMs: Long = System.currentTimeMillis(),
): String {
    val parts = mutableListOf<String>()
    info.subject?.takeIf { value -> value.isNotBlank() }?.let { subject -> parts += subject }
    when {
        info.selfSigned -> parts += "autofirmado"
        !info.issuer.isNullOrBlank() -> parts += "emitido por ${info.issuer}"
    }
    info.validToEpochMs?.let { millis ->
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val date = formatter.format(Date(millis))
        parts += if (millis < nowMs) "caducado el $date" else "caduca $date"
    }
    return parts.joinToString(separator = " · ").ifBlank { "sin datos" }
}
