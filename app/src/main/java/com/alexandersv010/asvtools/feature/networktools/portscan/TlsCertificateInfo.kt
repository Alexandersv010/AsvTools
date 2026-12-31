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
    /** Versiones de TLS que aceptó el servidor, por ejemplo «TLS 1.2». */
    val tlsVersions: List<String> = emptyList(),
    /** La cadena encaja con las autoridades del sistema; null si no se comprobó. */
    val chainTrusted: Boolean? = null,
    /** El nombre del host coincide con el CN o los SAN del certificado. */
    val hostnameMatches: Boolean? = null,
    /** El servidor devolvió la cabecera Strict-Transport-Security. */
    val hsts: Boolean? = null,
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

/**
 * Líneas ampliadas de la ficha TLS: versiones aceptadas, confianza de la
 * cadena, coincidencia del nombre, días para caducar y HSTS.
 */
fun formatTlsDetails(
    info: TlsCertificateInfo,
    nowMs: Long = System.currentTimeMillis(),
): String {
    val versions = if (info.tlsVersions.isEmpty()) {
        "sin datos"
    } else {
        info.tlsVersions.joinToString(separator = ", ")
    }
    val chain = when (info.chainTrusted) {
        true -> "válida"
        false -> "no válida"
        null -> "sin datos"
    }
    val hostname = when (info.hostnameMatches) {
        true -> "coincide"
        false -> "no coincide"
        null -> "sin datos"
    }
    val hsts = when (info.hsts) {
        true -> "sí"
        false -> "no"
        null -> "sin datos"
    }
    return listOf(
        "Versiones TLS: $versions",
        "Cadena de confianza: $chain",
        "Nombre del certificado: $hostname",
        "Caducidad: ${tlsExpiryText(info.validToEpochMs, nowMs)}",
        "HSTS: $hsts",
    ).joinToString(separator = "\n")
}

/** Días completos que faltan para caducar; negativo si ya caducó. */
fun daysUntilExpiry(validToEpochMs: Long?, nowMs: Long): Long? {
    if (validToEpochMs == null) return null
    return Math.floorDiv(validToEpochMs - nowMs, DAY_MS)
}

/** Texto de caducidad en días, por ejemplo «caduca en 12 días». */
fun tlsExpiryText(validToEpochMs: Long?, nowMs: Long): String {
    val days = daysUntilExpiry(validToEpochMs, nowMs) ?: return "sin datos"
    return when {
        days > 1L -> "caduca en $days días"
        days == 1L -> "caduca en 1 día"
        days == 0L -> "caduca hoy"
        days == -1L -> "caducado ayer"
        else -> "caducado hace ${-days} días"
    }
}

/**
 * Comprueba el nombre del host contra los nombres del certificado (SAN o CN).
 * Admite un comodín de un solo nivel a la izquierda, como `*.ejemplo.com`.
 */
fun hostnameMatchesCertificate(host: String, certificateNames: List<String>): Boolean {
    val target = normalizeHostname(host)
    if (target.isBlank()) return false
    val patterns = certificateNames
        .map(::normalizeHostname)
        .filter { pattern -> pattern.isNotBlank() }
    if (patterns.isEmpty()) return false
    if (isIpLiteral(target)) return patterns.any { pattern -> pattern == target }
    return patterns.any { pattern -> matchesPattern(target, pattern) }
}

private fun matchesPattern(host: String, pattern: String): Boolean {
    if (pattern == host) return true
    if (!pattern.startsWith("*.")) return false
    val suffix = pattern.substring(1)
    if (!host.endsWith(suffix)) return false
    val prefix = host.removeSuffix(suffix)
    return prefix.isNotEmpty() && !prefix.contains('.')
}

private fun normalizeHostname(value: String): String =
    value.trim().trimEnd('.').lowercase(Locale.ROOT)

private fun isIpLiteral(value: String): Boolean =
    value.contains(':') || value.split('.').let { parts ->
        parts.size == 4 && parts.all { part ->
            part.isNotEmpty() && part.length <= 3 && part.all(Char::isDigit) &&
                (part.toIntOrNull() ?: 256) in 0..255
        }
    }

private const val DAY_MS = 86_400_000L
