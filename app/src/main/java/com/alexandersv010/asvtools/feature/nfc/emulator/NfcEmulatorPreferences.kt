package com.alexandersv010.asvtools.feature.nfc.emulator

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.alexandersv010.asvtools.feature.nfc.writer.NfcWriteDraft
import com.alexandersv010.asvtools.settings.data.settingsDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

/**
 * Recuerda el último contenido emulado.
 *
 * Se guarda el borrador completo en el DataStore de ajustes para que al volver
 * a la pantalla aparezca el mismo tipo y los mismos campos ya rellenos.
 */
@Singleton
class NfcEmulatorPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val lastDraft: Flow<NfcWriteDraft?> = context.settingsDataStore.data.map { preferences ->
        val raw = preferences[LAST_DRAFT_KEY] ?: return@map null
        runCatching { json.decodeFromString(NfcWriteDraft.serializer(), raw) }.getOrNull()
    }

    suspend fun save(draft: NfcWriteDraft) {
        runCatching {
            context.settingsDataStore.edit { preferences ->
                preferences[LAST_DRAFT_KEY] = json.encodeToString(NfcWriteDraft.serializer(), draft)
            }
        }
    }

    private companion object {
        val LAST_DRAFT_KEY = stringPreferencesKey("nfc_emulator_last_draft")
    }
}
