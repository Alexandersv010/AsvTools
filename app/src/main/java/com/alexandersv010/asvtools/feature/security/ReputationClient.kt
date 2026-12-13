package com.alexandersv010.asvtools.feature.security

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Resultado de una consulta de reputación, ya resumido. */
data class ReputationOutcome(
    val consulted: Boolean = false,
    val malicious: Boolean = false,
    val flagged: Int = 0,
    val total: Int = 0,
    val date: String? = null,
    val source: String? = null,
    /** True si el límite local de la clave no deja consultar. */
    val limited: Boolean = false,
    /** True si hubo un fallo de red o de la respuesta. */
    val failed: Boolean = false,
)

/**
 * Consultas de reputación por HTTPS.
 *
 * Sin clave se usa la lista pública de URLhaus. Con clave se consulta
 * VirusTotal, respetando los límites de la cuenta gratuita y avisando antes de
 * pasarse. Nunca se sube un archivo: solo viajan la URL o la huella.
 */
@Singleton
class ReputationClient @Inject constructor(
    @ApplicationContext private val context: Context,
    private val settings: SecuritySettingsStore,
) {

    /** URLhaus, sin clave. */
    suspend fun checkUrlhaus(url: String): ReputationOutcome = withContext(Dispatchers.IO) {
        runCatching {
            val body = "url=" + URLEncoder.encode(url, "UTF-8")
            val json = post(URLHAUS_URL, body) ?: return@runCatching ReputationOutcome(failed = true)
            val verdict = parseUrlhausUrlReply(json)
            ReputationOutcome(
                consulted = true,
                malicious = verdict.malicious,
                source = "URLhaus",
                date = verdict.dateAdded,
            )
        }.getOrElse { ReputationOutcome(failed = true) }
    }

    /** VirusTotal para una URL; exige clave. */
    suspend fun checkUrl(url: String): ReputationOutcome = withContext(Dispatchers.IO) {
        val key = settings.apiKey() ?: return@withContext ReputationOutcome()
        val budget = settings.budget()
        if (!budget.allows(System.currentTimeMillis())) {
            return@withContext ReputationOutcome(consulted = true, limited = true, source = "VirusTotal")
        }
        settings.recordQuery()
        val id = virusTotalUrlId(url)
        val json = get("$VIRUSTOTAL_URLS/$id", key)
            ?: return@withContext ReputationOutcome(consulted = true, failed = true, source = "VirusTotal")
        val verdict = parseVirusTotalVerdict(json)
            ?: return@withContext ReputationOutcome(consulted = true, failed = true, source = "VirusTotal")
        ReputationOutcome(
            consulted = true,
            malicious = verdict.malicious > 0,
            flagged = verdict.flagged,
            total = verdict.total,
            date = verdict.analysedAt?.let { millis -> dateText(millis * 1_000L) },
            source = "VirusTotal",
        )
    }

    /** VirusTotal para una huella; sin clave no se consulta. */
    suspend fun checkHash(sha256: String): ReputationOutcome = withContext(Dispatchers.IO) {
        val key = settings.apiKey() ?: return@withContext ReputationOutcome()
        val budget = settings.budget()
        if (!budget.allows(System.currentTimeMillis())) {
            return@withContext ReputationOutcome(consulted = true, limited = true, source = "VirusTotal")
        }
        settings.recordQuery()
        val json = get("$VIRUSTOTAL_FILES/$sha256", key)
            ?: return@withContext ReputationOutcome(consulted = true, failed = true, source = "VirusTotal")
        val verdict = parseVirusTotalVerdict(json)
            ?: return@withContext ReputationOutcome(consulted = true, failed = true, source = "VirusTotal")
        ReputationOutcome(
            consulted = true,
            malicious = verdict.malicious > 0,
            flagged = verdict.flagged,
            total = verdict.total,
            date = verdict.analysedAt?.let { millis -> dateText(millis * 1_000L) },
            source = "VirusTotal",
        )
    }

    private fun get(url: String, key: String): String? = runCatching {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MILLIS
            readTimeout = TIMEOUT_MILLIS
            setRequestProperty("x-apikey", key)
            setRequestProperty("accept", "application/json")
        }
        try {
            connection.inputStream.bufferedReader().use { reader -> reader.readText() }
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    private fun post(url: String, body: String): String? = runCatching {
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = TIMEOUT_MILLIS
            readTimeout = TIMEOUT_MILLIS
            doOutput = true
            setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
        }
        try {
            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(body)
            }
            connection.inputStream.bufferedReader().use { reader -> reader.readText() }
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    private fun dateText(millis: Long): String =
        SimpleDateFormat("d MMM yyyy", Locale("es", "ES")).format(Date(millis))

    private companion object {
        const val TIMEOUT_MILLIS = 8_000
        const val VIRUSTOTAL_URLS = "https://www.virustotal.com/api/v3/urls"
        const val VIRUSTOTAL_FILES = "https://www.virustotal.com/api/v3/files"
        const val URLHAUS_URL = "https://urlhaus-api.abuse.ch/v1/url/"
    }
}
