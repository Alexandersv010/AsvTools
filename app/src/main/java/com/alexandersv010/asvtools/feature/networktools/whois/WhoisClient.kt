package com.alexandersv010.asvtools.feature.networktools.whois

import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Resultado de la consulta whois. */
sealed interface WhoisResult {

    data class Success(val record: RdapRecord) : WhoisResult

    data object NotFound : WhoisResult

    data object NetworkError : WhoisResult
}

/**
 * Consulta whois por RDAP con rdap.org.
 *
 * Es un servicio público y gratuito, sin clave: redirige a la base RDAP del
 * registro correspondiente (o de la región de la IP). Solo se envía el dominio
 * o la IP que escribe el dueño.
 */
@Singleton
class WhoisClient @Inject constructor() {

    suspend fun lookup(target: WhoisTarget): WhoisResult = withContext(Dispatchers.IO) {
        currentCoroutineContext().ensureActive()

        val url = when (target) {
            is WhoisTarget.Domain -> "$BASE_URL/domain/${target.value}"
            is WhoisTarget.Ip -> "$BASE_URL/ip/${target.value}"
        }

        var connection: HttpURLConnection? = null
        try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                useCaches = false
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("Accept", "application/rdap+json, application/json")
                setRequestProperty("User-Agent", "AsvTools")
            }

            when (connection.responseCode) {
                HttpURLConnection.HTTP_OK -> {
                    val body = connection.inputStream.use { input ->
                        input.readBytes().toString(Charsets.UTF_8)
                    }
                    val record = WhoisMath.parse(body)
                    if (record == null) WhoisResult.NetworkError else WhoisResult.Success(record)
                }

                HttpURLConnection.HTTP_NOT_FOUND -> WhoisResult.NotFound
                else -> WhoisResult.NetworkError
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            WhoisResult.NetworkError
        } finally {
            connection?.disconnect()
        }
    }

    private companion object {
        const val BASE_URL = "https://rdap.org"
        const val TIMEOUT_MS = 8_000
    }
}
