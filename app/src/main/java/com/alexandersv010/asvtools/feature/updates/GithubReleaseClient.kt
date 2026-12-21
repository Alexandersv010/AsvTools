package com.alexandersv010.asvtools.feature.updates

import com.alexandersv010.asvtools.BuildConfig
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Respuesta de la consulta de la última Release. */
data class ReleaseFetch(
    val release: GithubRelease?,
    val error: UpdateError?,
)

/**
 * Consulta la última Release pública de GitHub con la API anónima, sin token.
 *
 * No se guarda ningún secreto en el APK: solo se usa la URL pública del repo.
 * Un 404, 401 o 403 se convierte en un error legible; si el repo es privado,
 * la API anónima responde 404 y la app lo muestra como «no se pudo comprobar».
 */
@Singleton
class GithubReleaseClient @Inject constructor() {

    suspend fun fetchLatest(): ReleaseFetch = withContext(Dispatchers.IO) {
        currentCoroutineContext().ensureActive()
        var connection: HttpURLConnection? = null
        try {
            connection = (URL(LATEST_RELEASE_URL).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                useCaches = false
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                instanceFollowRedirects = true
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                setRequestProperty("User-Agent", "AsvTools/${BuildConfig.VERSION_NAME}")
            }

            val code = connection.responseCode
            val rateRemaining = connection.getHeaderField("X-RateLimit-Remaining")
                ?.trim()
                ?.toIntOrNull()
            val error = UpdateLogic.classifyHttpCode(code, rateRemaining)
            if (error != null) return@withContext ReleaseFetch(null, error)

            val body = connection.inputStream.use { input ->
                input.readBytes().toString(Charsets.UTF_8)
            }
            val release = UpdateLogic.parseGithubRelease(body)
            ReleaseFetch(
                release = release,
                error = if (release == null) UpdateError.BAD_RESPONSE else null,
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: IOException) {
            ReleaseFetch(null, UpdateError.NO_NETWORK)
        } catch (_: Exception) {
            ReleaseFetch(null, UpdateError.BAD_RESPONSE)
        } finally {
            connection?.disconnect()
        }
    }

    private companion object {
        const val TIMEOUT_MS = 8_000
        const val LATEST_RELEASE_URL =
            "https://api.github.com/repos/Alexandersv010/AsvTools/releases/latest"
    }
}
