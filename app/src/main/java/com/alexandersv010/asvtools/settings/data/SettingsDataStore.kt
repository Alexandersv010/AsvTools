package com.alexandersv010.asvtools.settings.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

/**
 * Instancia única de DataStore para los ajustes de la app.
 *
 * El nombre del fichero debe coincidir con las reglas de copia de seguridad del
 * manifiesto (`asv_tools_settings.preferences_pb`).
 */
internal val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "asv_tools_settings",
)
