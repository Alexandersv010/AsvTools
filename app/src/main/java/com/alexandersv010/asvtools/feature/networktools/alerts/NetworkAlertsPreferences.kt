package com.alexandersv010.asvtools.feature.networktools.alerts

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.alexandersv010.asvtools.settings.data.settingsDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Ajustes de las alertas de red en el DataStore compartido.
 *
 * Solo hay un ajuste: si el dueño quiere avisos. La lista de dispositivos y su
 * historial viven en Room, no aquí.
 */
@Singleton
class NetworkAlertsPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    /** Avisos activados; por defecto no, el dueño los enciende a mano. */
    val alertsEnabled: Flow<Boolean> = context.settingsDataStore.data.map { preferences ->
        preferences[ALERTS_ENABLED] ?: false
    }

    suspend fun setAlertsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[ALERTS_ENABLED] = enabled
        }
    }

    private companion object {
        val ALERTS_ENABLED = booleanPreferencesKey("network_alerts_enabled")
    }
}
