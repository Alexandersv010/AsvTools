package com.alexandersv010.asvtools.feature.networktools.publicip

import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Resultado de una consulta de IP pública. */
data class PublicIpLookup(
    val ipv4: String?,
    val ipv6: String?,
    val geo: IpGeo?,
    /** Si no se pudo obtener ni una IP. */
    val failed: Boolean,
    /** Si se obtuvo IP pero falló la geolocalización. */
    val geoFailed: Boolean,
)

/**
 * Consulta la IP pública y sus datos con servicios gratuitos sin clave.
 *
 * Usa ipify para la IPv4 y la IPv6 por separado, e ipapi.co para país, ciudad y
 * ASN. Si un servicio falla, se conserva lo que haya y la pantalla avisa; nunca
 * se queda esperando más de [TIMEOUT_MS] por petición.
 */
@Singleton
class PublicIpClient @Inject constructor() {

    suspend fun lookup(): PublicIpLookup = withContext(Dispatchers.IO) {
        currentCoroutineContext().ensureActive()

        val ipv4 = fetchIp(IPV4_ENDPOINT)
        val ipv6 = fetchIp(IPV6_ENDPOINT)

        val geoSource = ipv4 ?: ipv6
        val geoResponse = when {
            geoSource != null -> getText(GEO_ENDPOINT.format(geoSource))
            else -> getText(GEO_SELF_ENDPOINT)
        }
        val geo = PublicIpMath.parseGeo(geoResponse)

        val fallbackIp = PublicIpMath.ipFromJson(geoResponse)
        val resolvedV4 = ipv4 ?: fallbackIp?.takeIf { ip -> PublicIpMath.isIpv4(ip) }
        val resolvedV6 = ipv6 ?: fallbackIp?.takeIf { ip -> PublicIpMath.isIpv6(ip) }

        PublicIpLookup(
            ipv4 = resolvedV4,
            ipv6 = resolvedV6,
            geo = geo,
            failed = resolvedV4 == null && resolvedV6 == null,
            geoFailed = geo == null,
        )
    }

    private fun fetchIp(endpoint: String): String? =
        PublicIpMath.ipFromJson(getText(endpoint))

    private fun getText(url: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                useCaches = false
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "AsvTools")
            }

            if (connection.responseCode !in 200..299) return null
            connection.inputStream.use { input -> input.readBytes().toString(Charsets.UTF_8) }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private companion object {
        const val TIMEOUT_MS = 6_000
        const val IPV4_ENDPOINT = "https://api.ipify.org?format=json"
        const val IPV6_ENDPOINT = "https://api6.ipify.org?format=json"
        const val GEO_ENDPOINT = "https://ipapi.co/%s/json/"
        const val GEO_SELF_ENDPOINT = "https://ipapi.co/json/"
    }
}
