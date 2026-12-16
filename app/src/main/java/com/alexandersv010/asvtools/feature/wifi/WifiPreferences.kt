package com.alexandersv010.asvtools.feature.wifi

import android.content.Context
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.alexandersv010.asvtools.settings.data.settingsDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Preferencias de la pantalla WiFi en el DataStore compartido.
 *
 * Solo guarda si la tarjeta de la red conectada está plegada. Por defecto se
 * muestra desplegada, como antes de la 1.24.2.
 */
@Singleton
class WifiPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    /** Estado guardado de la tarjeta: true si está plegada. */
    val connectedCollapsed: Flow<Boolean> = context.settingsDataStore.data
        .map(::readConnectedCollapsed)

    /** Guarda si la tarjeta de la red conectada debe quedar plegada. */
    suspend fun setConnectedCollapsed(collapsed: Boolean) {
        context.settingsDataStore.edit { preferences ->
            writeConnectedCollapsed(preferences, collapsed)
        }
    }

    companion object {
        /** Clave nueva, al estilo de las demás claves de DataStore. */
        val CONNECTED_COLLAPSED = booleanPreferencesKey("wifi_connected_collapsed")

        /** Lee el estado; sin valor guardado se muestra desplegada. */
        fun readConnectedCollapsed(preferences: Preferences): Boolean =
            preferences[CONNECTED_COLLAPSED] ?: false

        /** Escribe el estado en las preferencias mutables. */
        fun writeConnectedCollapsed(preferences: MutablePreferences, collapsed: Boolean) {
            preferences[CONNECTED_COLLAPSED] = collapsed
        }
    }
}
