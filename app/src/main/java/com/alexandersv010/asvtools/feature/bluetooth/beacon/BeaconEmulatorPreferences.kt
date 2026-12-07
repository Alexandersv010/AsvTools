package com.alexandersv010.asvtools.feature.bluetooth.beacon

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.alexandersv010.asvtools.settings.data.settingsDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

/**
 * Recuerda el último formulario del emulador en el DataStore compartido.
 *
 * No se guarda nada en Room: son preferencias de UI (tipo, UUID, namespace,
 * instancia, URL y potencias) para que reaparezcan al volver a la pantalla.
 */
@Singleton
class BeaconEmulatorPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val lastDraft: Flow<BeaconDraft?> = context.settingsDataStore.data.map { preferences ->
        val raw = preferences[LAST_DRAFT_KEY] ?: return@map null
        runCatching { json.decodeFromString(BeaconDraft.serializer(), raw) }.getOrNull()
    }

    suspend fun save(draft: BeaconDraft) {
        runCatching {
            context.settingsDataStore.edit { preferences ->
                preferences[LAST_DRAFT_KEY] =
                    json.encodeToString(BeaconDraft.serializer(), draft)
            }
        }
    }

    private companion object {
        val LAST_DRAFT_KEY = stringPreferencesKey("beacon_emulator_last_draft")
    }
}
