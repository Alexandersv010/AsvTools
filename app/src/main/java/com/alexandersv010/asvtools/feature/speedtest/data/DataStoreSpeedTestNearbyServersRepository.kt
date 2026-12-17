package com.alexandersv010.asvtools.feature.speedtest.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.alexandersv010.asvtools.feature.speedtest.SpeedTestNearbyRefreshResult
import com.alexandersv010.asvtools.feature.speedtest.SpeedTestNearbyServer
import com.alexandersv010.asvtools.feature.speedtest.SpeedTestNearbyServersCore
import com.alexandersv010.asvtools.feature.speedtest.SpeedTestNearbyServersJson
import com.alexandersv010.asvtools.settings.data.settingsDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Guarda la lista cercana en el DataStore de ajustes y la descarga de la URL
 * fija del repositorio. El formato y la validación viven en
 * [SpeedTestNearbyServersJson]; aquí solo hay la descarga y la caché.
 */
@Singleton
class DataStoreSpeedTestNearbyServersRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) : SpeedTestNearbyServersRepository {

    private val core = SpeedTestNearbyServersCore(
        fetch = { fetchRemote() },
        readCache = { context.settingsDataStore.data.map { preferences -> preferences[CACHE_KEY] }.first() },
        writeCache = { text, updatedAt ->
            context.settingsDataStore.edit { preferences ->
                preferences[CACHE_KEY] = text
                preferences[UPDATED_AT_KEY] = updatedAt
            }
        },
        now = { System.currentTimeMillis() },
    )

    override val servers: Flow<List<SpeedTestNearbyServer>> =
        context.settingsDataStore.data.map { preferences ->
            SpeedTestNearbyServersJson.parse(preferences[CACHE_KEY].orEmpty()).orEmpty()
        }

    override val lastUpdatedAt: Flow<Long?> = context.settingsDataStore.data.map { preferences ->
        preferences[UPDATED_AT_KEY]
    }

    override suspend fun refresh(): SpeedTestNearbyRefreshResult = core.refresh()

    private suspend fun fetchRemote(): String? = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            val opened = URL(SpeedTestNearbyServersJson.REMOTE_URL).openConnection() as? HttpsURLConnection
                ?: return@withContext null
            connection = opened.apply {
                requestMethod = "GET"
                useCaches = false
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("Accept", "application/json")
                setRequestProperty("Cache-Control", "no-cache")
                setRequestProperty("User-Agent", USER_AGENT)
            }
            if (opened.responseCode !in 200..299) return@withContext null
            opened.inputStream.use { input -> readLimited(input) }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    /** Lee como mucho [MAX_BYTES]: una respuesta enorme no puede llenar la memoria. */
    private fun readLimited(input: InputStream): String {
        val buffer = ByteArray(4 * 1024)
        val output = ByteArrayOutputStream()
        while (output.size() < MAX_BYTES) {
            val read = input.read(buffer)
            if (read <= 0) break
            output.write(buffer, 0, minOf(read, MAX_BYTES - output.size()))
        }
        return output.toString(Charsets.UTF_8.name())
    }

    private companion object {
        val CACHE_KEY = stringPreferencesKey("speed_test_nearby_servers")
        val UPDATED_AT_KEY = longPreferencesKey("speed_test_nearby_updated_at")
        const val TIMEOUT_MS = 8_000
        const val MAX_BYTES = 256 * 1024
        const val USER_AGENT = "AsvTools/1.24.4"
    }
}
