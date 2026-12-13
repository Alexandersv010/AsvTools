package com.alexandersv010.asvtools.feature.security

import java.util.Base64
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/**
 * Reputación opcional: VirusTotal con la clave del usuario y URLhaus sin clave.
 *
 * Aquí vive lo que se puede probar sin red: el identificador del enlace, la
 * lectura de las respuestas y el control de los límites de la clave gratuita.
 * Nunca se sube un archivo; solo se consultan URL y huellas.
 */

/** Consultas permitidas por minuto con la clave gratuita. */
const val REPUTATION_PER_MINUTE = 4

/** Consultas permitidas al día con la clave gratuita. */
const val REPUTATION_PER_DAY = 500

/** Ventana del minuto, en milisegundos. */
const val MINUTE_MILLIS = 60_000L

/** Ventana del día, en milisegundos. */
const val DAY_MILLIS = 86_400_000L

/** Consumo local de la clave, para no pasarse de los límites. */
data class ReputationBudget(
    val minuteStart: Long = 0L,
    val minuteCount: Int = 0,
    val dayStart: Long = 0L,
    val dayCount: Int = 0,
)

/** Consultas hechas en el minuto actual, sin contar ventanas viejas. */
fun ReputationBudget.minuteCountAt(now: Long): Int =
    if (now - minuteStart >= MINUTE_MILLIS) 0 else minuteCount

/** Consultas hechas en el día actual, sin contar ventanas viejas. */
fun ReputationBudget.dayCountAt(now: Long): Int =
    if (now - dayStart >= DAY_MILLIS) 0 else dayCount

/** True si queda margen para una consulta más. */
fun ReputationBudget.allows(now: Long): Boolean =
    minuteCountAt(now) < REPUTATION_PER_MINUTE && dayCountAt(now) < REPUTATION_PER_DAY

/** Anota una consulta y abre ventana nueva si la anterior caducó. */
fun ReputationBudget.record(now: Long): ReputationBudget {
    val minuteExpired = now - minuteStart >= MINUTE_MILLIS
    val dayExpired = now - dayStart >= DAY_MILLIS
    return ReputationBudget(
        minuteStart = if (minuteExpired) now else minuteStart,
        minuteCount = (if (minuteExpired) 0 else minuteCount) + 1,
        dayStart = if (dayExpired) now else dayStart,
        dayCount = (if (dayExpired) 0 else dayCount) + 1,
    )
}

/** Consultas que quedan en el minuto y en el día. */
fun ReputationBudget.remaining(now: Long): Pair<Int, Int> =
    (REPUTATION_PER_MINUTE - minuteCountAt(now)).coerceAtLeast(0) to
        (REPUTATION_PER_DAY - dayCountAt(now)).coerceAtLeast(0)

/** Identificador de VirusTotal para una URL: base64 url sin relleno. */
fun virusTotalUrlId(url: String): String =
    Base64.getUrlEncoder().withoutPadding()
        .encodeToString(url.toByteArray(Charsets.UTF_8))

/** Resumen de los motores que marcan un enlace o un archivo. */
data class VirusTotalVerdict(
    val malicious: Int,
    val suspicious: Int,
    val harmless: Int,
    val undetected: Int,
    val analysedAt: Long?,
) {
    /** Motores que lo marcan como malicioso o sospechoso. */
    val flagged: Int get() = malicious + suspicious

    /** Motores que lo analizaron. */
    val total: Int get() = malicious + suspicious + harmless + undetected
}

/** Lee `last_analysis_stats` de una respuesta de VirusTotal; null si no está. */
fun parseVirusTotalVerdict(json: String): VirusTotalVerdict? {
    val root = runCatching { Json.parseToJsonElement(json).jsonObject }.getOrNull() ?: return null
    val attributes = root["data"]?.jsonObject?.get("attributes")?.jsonObject ?: return null
    val stats = attributes["last_analysis_stats"] ?: return null
    val statsObject = stats as? JsonObject ?: return null

    fun number(key: String): Int =
        statsObject[key]?.jsonPrimitive?.intOrNull ?: 0

    val analysedAt = attributes["last_analysis_date"]?.jsonPrimitive?.longOrNull
    return VirusTotalVerdict(
        malicious = number("malicious"),
        suspicious = number("suspicious"),
        harmless = number("harmless"),
        undetected = number("undetected"),
        analysedAt = analysedAt,
    )
}

/** Respuesta de URLhaus para una URL. */
data class UrlhausVerdict(
    val malicious: Boolean,
    val dateAdded: String?,
)

/** Lee la respuesta de URLhaus: `ok` si la URL está en su lista. */
fun parseUrlhausUrlReply(json: String): UrlhausVerdict {
    val root = runCatching { Json.parseToJsonElement(json).jsonObject }.getOrNull()
        ?: return UrlhausVerdict(malicious = false, dateAdded = null)
    val status = root["query_status"]?.jsonPrimitive?.content
    val date = root["date_added"]?.jsonPrimitive?.content
    return UrlhausVerdict(malicious = status == "ok", dateAdded = date)
}
