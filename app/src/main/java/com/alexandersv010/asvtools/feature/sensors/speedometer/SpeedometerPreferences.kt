package com.alexandersv010.asvtools.feature.sensors.speedometer

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.alexandersv010.asvtools.settings.data.settingsDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Ajustes guardados del velocímetro. */
data class SpeedometerSettings(
    val unit: SpeedUnit = SpeedUnit.KMH,
    val keepScreenOn: Boolean = true,
    val landscape: Boolean = false,
    val mirror: Boolean = false,
)

/**
 * Persistencia del velocímetro en el DataStore compartido.
 *
 * No se guardan velocidades ni distancias: solo la unidad y las tres opciones
 * de pantalla.
 */
@Singleton
class SpeedometerPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    val settings: Flow<SpeedometerSettings> = context.settingsDataStore.data.map { preferences ->
        SpeedometerSettings(
            unit = if (preferences[UNIT] == SpeedUnit.MPH.name) SpeedUnit.MPH else SpeedUnit.KMH,
            keepScreenOn = preferences[KEEP_SCREEN_ON] ?: true,
            landscape = preferences[LANDSCAPE] ?: false,
            mirror = preferences[MIRROR] ?: false,
        )
    }

    suspend fun setUnit(unit: SpeedUnit) {
        context.settingsDataStore.edit { preferences ->
            preferences[UNIT] = unit.name
        }
    }

    suspend fun setKeepScreenOn(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[KEEP_SCREEN_ON] = enabled
        }
    }

    suspend fun setLandscape(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[LANDSCAPE] = enabled
        }
    }

    suspend fun setMirror(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[MIRROR] = enabled
        }
    }

    private companion object {
        val UNIT = stringPreferencesKey("speedometer_unit")
        val KEEP_SCREEN_ON = booleanPreferencesKey("speedometer_keep_screen_on")
        val LANDSCAPE = booleanPreferencesKey("speedometer_landscape")
        val MIRROR = booleanPreferencesKey("speedometer_mirror")
    }
}
