package com.alexandersv010.asvtools.feature.speedtest.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.alexandersv010.asvtools.feature.speedtest.SpeedTestTargets
import com.alexandersv010.asvtools.settings.data.settingsDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Implementación de [SpeedTestTargetsRepository] sobre el DataStore de ajustes.
 *
 * Cada campo vacío o ausente cae en el valor por defecto de Cloudflare.
 */
@Singleton
class DataStoreSpeedTestTargetsRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) : SpeedTestTargetsRepository {

    override val targets: Flow<SpeedTestTargets> = context.settingsDataStore.data.map { preferences ->
        SpeedTestTargets(
            downloadUrl = preferences[DOWNLOAD_URL_KEY]
                ?: SpeedTestTargets.DEFAULT_DOWNLOAD_URL,
            uploadUrl = preferences[UPLOAD_URL_KEY]
                ?: SpeedTestTargets.DEFAULT_UPLOAD_URL,
            latencyHost = preferences[LATENCY_HOST_KEY]
                ?: SpeedTestTargets.DEFAULT_LATENCY_HOST,
            latencyPort = preferences[LATENCY_PORT_KEY]
                ?: SpeedTestTargets.DEFAULT_LATENCY_PORT,
        )
    }

    override suspend fun saveTargets(targets: SpeedTestTargets) {
        context.settingsDataStore.edit { preferences ->
            preferences[DOWNLOAD_URL_KEY] = targets.downloadUrl
            preferences[UPLOAD_URL_KEY] = targets.uploadUrl
            preferences[LATENCY_HOST_KEY] = targets.latencyHost
            preferences[LATENCY_PORT_KEY] = targets.latencyPort
        }
    }

    private companion object {
        val DOWNLOAD_URL_KEY = stringPreferencesKey("speed_test_download_url")
        val UPLOAD_URL_KEY = stringPreferencesKey("speed_test_upload_url")
        val LATENCY_HOST_KEY = stringPreferencesKey("speed_test_latency_host")
        val LATENCY_PORT_KEY = intPreferencesKey("speed_test_latency_port")
    }
}
