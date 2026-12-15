package com.alexandersv010.asvtools.feature.speedtest

import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

/**
 * Servidor propio aprobado para la lista cercana del test de velocidad.
 *
 * Todos los campos salen de `config/speedtest-servers.json` del repositorio.
 * Solo se usa si pasa [SpeedTestTargetsValidation.isValidNearbyServer]: las dos
 * URLs son HTTPS con host, y la latencia va por TCP a un host sin esquema con
 * un puerto de 1 a 65535. El certificado lo valida Android al conectar.
 */
data class SpeedTestNearbyServer(
    val id: String,
    val name: String,
    val country: String,
    val downloadUrl: String,
    val uploadUrl: String,
    val pingHost: String,
    val pingPort: Int,
) {

    /** Línea corta para listas: país y host de latencia. */
    val subtitle: String
        get() = if (country.isBlank()) "$pingHost:$pingPort" else "$country · $pingHost:$pingPort"

    /** Servidor con el mismo protocolo que el test: descarga, subida y latencia TCP. */
    fun toSpeedTestServer(): SpeedTestServer = SpeedTestServer(
        id = serverId(id),
        name = name,
        region = country,
        downloadUrl = downloadUrl,
        uploadUrl = uploadUrl,
        pingUrl = downloadUrl,
        latencyHost = pingHost,
        latencyPort = pingPort,
        isNearby = true,
    )

    companion object {
        /** Prefijo del id interno para no chocar con el catálogo fijo. */
        const val SERVER_ID_PREFIX = "nearby:"

        fun serverId(nearbyId: String): String = SERVER_ID_PREFIX + nearbyId
    }
}

/** Resultado de refrescar la lista de servidores cercanos. */
sealed interface SpeedTestNearbyRefreshResult {

    /** Lista descargada y guardada en la caché; [count] entradas válidas. */
    data class Updated(val count: Int) : SpeedTestNearbyRefreshResult

    /** La descarga falló; se conserva la caché con [cachedCount] servidores. */
    data class Failed(val cachedCount: Int) : SpeedTestNearbyRefreshResult
}

/**
 * Lectura y escritura del archivo `config/speedtest-servers.json`.
 *
 * Formato:
 * ```json
 * {
 *   "format": 1,
 *   "servers": [
 *     {
 *       "id": "mi-servidor",
 *       "name": "Mi servidor · Madrid",
 *       "country": "España",
 *       "downloadUrl": "https://speed.example.com/down",
 *       "uploadUrl": "https://speed.example.com/up",
 *       "pingHost": "speed.example.com",
 *       "pingPort": 443
 *     }
 *   ]
 * }
 * ```
 */
object SpeedTestNearbyServersJson {

    /** URL fija del repositorio: actualiza la lista sin publicar una versión. */
    const val REMOTE_URL =
        "https://raw.githubusercontent.com/Alexandersv010/AsvTools/main/config/speedtest-servers.json"

    private const val FORMAT_VERSION = 1

    /**
     * Lee las entradas válidas del JSON.
     *
     * Devuelve `null` si el texto no es un JSON con una lista `servers`: así una
     * descarga rota no borra la caché. Las entradas mal escritas se descartan
     * una a una y, si un id se repite, se queda la primera.
     */
    fun parse(text: String): List<SpeedTestNearbyServer>? {
        val root = runCatching { Json.parseToJsonElement(text) }.getOrNull() as? JsonObject
            ?: return null
        val array = root["servers"] as? JsonArray ?: return null
        val seen = mutableSetOf<String>()
        return array.mapNotNull { element ->
            val entry = parseEntry(element) ?: return@mapNotNull null
            if (!SpeedTestTargetsValidation.isValidNearbyServer(
                    id = entry.id,
                    name = entry.name,
                    downloadUrl = entry.downloadUrl,
                    uploadUrl = entry.uploadUrl,
                    pingHost = entry.pingHost,
                    pingPort = entry.pingPort,
                )
            ) {
                return@mapNotNull null
            }
            if (!seen.add(entry.id)) return@mapNotNull null
            entry
        }
    }

    /** Escribe la lista en el mismo formato que lee [parse]. */
    fun encode(servers: List<SpeedTestNearbyServer>): String = buildJsonObject {
        put("format", FORMAT_VERSION)
        putJsonArray("servers") {
            servers.forEach { server ->
                add(
                    buildJsonObject {
                        put("id", server.id)
                        put("name", server.name)
                        put("country", server.country)
                        put("downloadUrl", server.downloadUrl)
                        put("uploadUrl", server.uploadUrl)
                        put("pingHost", server.pingHost)
                        put("pingPort", server.pingPort)
                    },
                )
            }
        }
    }.toString()

    private fun parseEntry(element: JsonElement): SpeedTestNearbyServer? {
        val obj = element as? JsonObject ?: return null
        val id = obj.text("id") ?: return null
        val name = obj.text("name") ?: return null
        val downloadUrl = obj.text("downloadUrl") ?: return null
        val uploadUrl = obj.text("uploadUrl") ?: return null
        val pingHost = obj.text("pingHost") ?: return null
        val pingPort = (obj["pingPort"] as? JsonPrimitive)?.intOrNull ?: return null
        return SpeedTestNearbyServer(
            id = id,
            name = name,
            country = obj.text("country").orEmpty(),
            downloadUrl = downloadUrl,
            uploadUrl = uploadUrl,
            pingHost = pingHost,
            pingPort = pingPort,
        )
    }

    private fun JsonObject.text(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull?.trim()
}

/**
 * Refresco de la lista cercana: descarga, valida y guarda en la caché.
 *
 * Si la descarga falla (sin red, error HTTP, JSON roto), la caché anterior
 * queda intacta y el resultado dice cuántos servidores siguen disponibles para
 * el test.
 */
class SpeedTestNearbyServersCore(
    private val fetch: suspend () -> String?,
    private val readCache: suspend () -> String?,
    private val writeCache: suspend (text: String, updatedAt: Long) -> Unit,
    private val now: () -> Long,
) {

    suspend fun refresh(): SpeedTestNearbyRefreshResult {
        val downloaded = try {
            fetch()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        }
        if (downloaded == null) {
            return SpeedTestNearbyRefreshResult.Failed(cachedCount = cached().size)
        }
        val servers = SpeedTestNearbyServersJson.parse(downloaded)
            ?: return SpeedTestNearbyRefreshResult.Failed(cachedCount = cached().size)
        writeCache(SpeedTestNearbyServersJson.encode(servers), now())
        return SpeedTestNearbyRefreshResult.Updated(count = servers.size)
    }

    /** Servidores de la caché local, ya validados y sin ids repetidos. */
    suspend fun cached(): List<SpeedTestNearbyServer> =
        SpeedTestNearbyServersJson.parse(readCache().orEmpty()).orEmpty()
}
