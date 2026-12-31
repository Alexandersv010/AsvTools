package com.alexandersv010.asvtools.feature.system.charging

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.alexandersv010.asvtools.settings.data.settingsDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Cargadores guardados por etiqueta, en el DataStore compartido.
 *
 * Cada etiqueta es una línea `id|etiqueta|media_mA|media_W|pico_W|fecha`. Solo
 * se guardan medias y pico, no datos personales ni identificadores del
 * cargador.
 */
@Singleton
class ChargerPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    val records: Flow<List<ChargerRecord>> = context.settingsDataStore.data.map { preferences ->
        ChargerMath.decodeRecords(preferences[RECORDS_KEY].orEmpty())
    }

    suspend fun saveRecord(record: ChargerRecord) {
        context.settingsDataStore.edit { preferences ->
            val current = ChargerMath.decodeRecords(preferences[RECORDS_KEY].orEmpty())
            val updated = ChargerMath.upsert(current, record)
            preferences[RECORDS_KEY] = ChargerMath.encodeRecords(updated).toSet()
        }
    }

    suspend fun deleteRecord(recordId: Long) {
        context.settingsDataStore.edit { preferences ->
            val current = ChargerMath.decodeRecords(preferences[RECORDS_KEY].orEmpty())
            val updated = current.filterNot { record -> record.id == recordId }
            preferences[RECORDS_KEY] = ChargerMath.encodeRecords(updated).toSet()
        }
    }

    private companion object {
        val RECORDS_KEY = stringSetPreferencesKey("charger_records")
    }
}
