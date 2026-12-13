package com.alexandersv010.asvtools.feature.security

import java.net.URI

/**
 * Análisis local de un enlace, sin abrirlo y sin red.
 *
 * Cada regla suma puntos y se explica con una frase corta. La puntuación se
 * corta en 100 y se etiqueta con los mismos niveles que la auditoría de apps.
 */

/** Gravedad de un hallazgo. */
enum class LinkSeverity {
    INFO,
    WARNING,
    HIGH,
}

/** Regla del análisis con su peso. */
enum class LinkIssue(val points: Int, val severity: LinkSeverity) {
    NOT_WEB(40, LinkSeverity.HIGH),
    CREDENTIALS(40, LinkSeverity.HIGH),
    PUNYCODE(30, LinkSeverity.HIGH),
    EXECUTABLE(25, LinkSeverity.HIGH),
    IP_HOST(20, LinkSeverity.WARNING),
    SHORTENER(15, LinkSeverity.WARNING),
    PHISHING_WORDS(10, LinkSeverity.WARNING),
    MANY_SUBDOMAINS(10, LinkSeverity.INFO),
    UNUSUAL_PORT(10, LinkSeverity.INFO),
}

/** Un hallazgo con su texto claro. */
data class LinkFinding(
    val issue: LinkIssue,
    val text: String,
)

/** Resultado del análisis de un enlace. */
data class LinkReport(
    val raw: String,
    val host: String?,
    val port: Int?,
    val score: Int,
    val level: RiskLevel,
    val findings: List<LinkFinding>,
)

/** Partes de un enlace que interesan al análisis. */
data class LinkTarget(
    val scheme: String?,
    val host: String?,
    val port: Int?,
    val pathAndQuery: String,
)

/** Máximo de subdominios antes de avisar. */
const val MAX_SUBDOMAINS = 4

/** Acortadores conocidos; la lista vive en el código y es corta a propósito. */
val KNOWN_SHORTENERS: Set<String> = setOf(
    "bit.ly",
    "tinyurl.com",
    "t.co",
    "ow.ly",
    "shorturl.at",
    "goo.gl",
    "cutt.ly",
    "is.gd",
    "buff.ly",
    "rebrand.ly",
    "rb.gy",
    "tiny.cc",
    "s.id",
    "t.ly",
    "shorte.st",
)

/** Palabras típicas de engaño, en español e inglés. */
val PHISHING_WORDS: Set<String> = setOf(
    "login",
    "signin",
    "verify",
    "verificar",
    "secure",
    "seguridad",
    "account",
    "cuenta",
    "update",
    "actualizar",
    "free",
    "gratis",
    "gift",
    "regalo",
    "password",
    "contrasena",
    "banking",
    "banco",
    "wallet",
    "cartera",
    "confirm",
    "confirmar",
    "soporte",
    "support",
    "payment",
    "pago",
    "premio",
    "prize",
)

/** Finales de archivo que no se descargan sin querer. */
val EXECUTABLE_ENDINGS: Set<String> = setOf(
    "exe",
    "apk",
    "bat",
    "cmd",
    "scr",
    "msi",
    "jar",
    "vbs",
    "ps1",
    "sh",
    "dmg",
    "pkg",
    "deb",
)

/** Texto claro de una regla. */
fun linkIssueText(issue: LinkIssue): String = when (issue) {
    LinkIssue.NOT_WEB -> "No es un enlace web: solo se admiten http y https."
    LinkIssue.CREDENTIALS -> "Lleva un usuario o una contraseña dentro del enlace."
    LinkIssue.PUNYCODE ->
        "El dominio usa caracteres codificados (xn--) o poco habituales: puede imitar a otro."
    LinkIssue.EXECUTABLE -> "Termina en un archivo ejecutable o APK."
    LinkIssue.IP_HOST -> "Usa una dirección IP en lugar de un nombre de dominio."
    LinkIssue.SHORTENER -> "Es un acortador: no se ve el destino real."
    LinkIssue.PHISHING_WORDS -> "Usa palabras típicas de engaño (login, verify, cuenta…)."
    LinkIssue.MANY_SUBDOMAINS -> "Tiene más de cuatro subdominios."
    LinkIssue.UNUSUAL_PORT -> "Usa un puerto distinto del habitual (80 o 443)."
}

/** Separa esquema, dominio, puerto y ruta; null si no se puede leer. */
fun parseLinkTarget(raw: String): LinkTarget? {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return null
    val uri = runCatching { URI(trimmed) }.getOrNull() ?: return null
    val scheme = uri.scheme?.lowercase()
    val host = uri.host?.lowercase()?.trimEnd('.')
    val port = if (uri.port > 0) uri.port else defaultPort(scheme)
    val path = buildString {
        append(uri.rawPath.orEmpty())
        uri.rawQuery?.let { query -> append('?').append(query) }
    }
    return LinkTarget(scheme = scheme, host = host, port = port, pathAndQuery = path)
}

private fun defaultPort(scheme: String?): Int? = when (scheme) {
    "http" -> 80
    "https" -> 443
    else -> null
}

/** True si el dominio es una IPv4 o una IPv6 literal. */
fun isIpLiteral(host: String): Boolean {
    val bare = host.removePrefix("[").removeSuffix("]")
    if (bare.contains(':')) return true
    val parts = bare.split('.')
    if (parts.size != 4) return false
    return parts.all { part ->
        part.isNotEmpty() && part.all { character -> character.isDigit() } &&
            part.toIntOrNull()?.let { value -> value in 0..255 } == true
    }
}

/** True si el dominio usa punycode o caracteres fuera del ASCII. */
fun isPunycodeOrOdd(host: String): Boolean =
    host.any { character -> character.code > 127 } ||
        host.split('.').any { label -> label.startsWith("xn--") }

/** Subdominios del dominio, sin contar el dominio ni el TLD. */
fun subdomainCount(host: String): Int {
    if (isIpLiteral(host)) return 0
    return (host.split('.').count { label -> label.isNotEmpty() } - 2).coerceAtLeast(0)
}

/** True si el dominio es un acortador conocido. */
fun isShortener(host: String): Boolean {
    val clean = host.removePrefix("www.")
    return KNOWN_SHORTENERS.any { shortener -> clean == shortener || clean.endsWith(".$shortener") }
}

/** True si el dominio o la ruta usan palabras típicas de engaño. */
fun hasPhishingWords(host: String, pathAndQuery: String): Boolean {
    val tokens = securityNormalize("$host $pathAndQuery")
        .split(Regex("[^a-z0-9]+"))
        .filter { token -> token.isNotBlank() }
    return tokens.any { token -> token in PHISHING_WORDS }
}

/** True si la ruta termina en un archivo ejecutable o APK. */
fun hasExecutableEnding(pathAndQuery: String): Boolean {
    val path = pathAndQuery.substringBefore('?').substringBefore('#')
    val lastSegment = path.trimEnd('/').substringAfterLast('/')
    val extension = lastSegment.substringAfterLast('.', missingDelimiterValue = "")
    return extension.lowercase() in EXECUTABLE_ENDINGS
}

/** Analiza el enlace con las reglas locales. */
fun analyzeLink(raw: String): LinkReport {
    val target = parseLinkTarget(raw)
    val scheme = target?.scheme
    val host = target?.host
    val isWeb = (scheme == "http" || scheme == "https") && !host.isNullOrBlank()

    val issues = mutableListOf<LinkIssue>()
    if (!isWeb) {
        issues += LinkIssue.NOT_WEB
    } else {
        val uri = runCatching { URI(raw.trim()) }.getOrNull()
        if (!uri?.rawUserInfo.isNullOrBlank()) issues += LinkIssue.CREDENTIALS
        if (isIpLiteral(host!!)) issues += LinkIssue.IP_HOST
        if (isPunycodeOrOdd(host)) issues += LinkIssue.PUNYCODE
        if (subdomainCount(host) > MAX_SUBDOMAINS) issues += LinkIssue.MANY_SUBDOMAINS
        if (isShortener(host)) issues += LinkIssue.SHORTENER
        if (hasPhishingWords(host, target.pathAndQuery)) issues += LinkIssue.PHISHING_WORDS
        if (target.port != 80 && target.port != 443) issues += LinkIssue.UNUSUAL_PORT
        if (hasExecutableEnding(target.pathAndQuery)) issues += LinkIssue.EXECUTABLE
    }

    val findings = issues.map { issue -> LinkFinding(issue = issue, text = linkIssueText(issue)) }
    val score = findings.sumOf { finding -> finding.issue.points }.coerceAtMost(100)
    return LinkReport(
        raw = raw.trim(),
        host = host,
        port = target?.port,
        score = score,
        level = riskLevel(score),
        findings = findings,
    )
}
