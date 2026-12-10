package com.alexandersv010.asvtools.feature.audio.tonegen

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.alexandersv010.asvtools.settings.data.settingsDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Últimos ajustes del generador; no se guarda audio. */
data class TonePrefs(
    val frequency: Double = DEFAULT_FREQUENCY_HZ,
    val volume: Double = DEFAULT_VOLUME,
    val sweepStart: Double = MIN_FREQUENCY_HZ,
    val sweepEnd: Double = MAX_FREQUENCY_HZ,
    val sweepDuration: Int = 10,
    val sweepLogarithmic: Boolean = true,
    val sweepLoop: Boolean = false,
)

/** Preferencias del generador en el DataStore compartido. */
@Singleton
class TonePreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    val values: Flow<TonePrefs> = context.settingsDataStore.data.map { preferences ->
        TonePrefs(
            frequency = clampFrequency(preferences[FREQUENCY] ?: DEFAULT_FREQUENCY_HZ),
            volume = (preferences[VOLUME] ?: DEFAULT_VOLUME).coerceIn(0.0, 1.0),
            sweepStart = clampFrequency(preferences[SWEEP_START] ?: MIN_FREQUENCY_HZ),
            sweepEnd = clampFrequency(preferences[SWEEP_END] ?: MAX_FREQUENCY_HZ),
            sweepDuration = (preferences[SWEEP_DURATION] ?: 10)
                .coerceIn(MIN_SWEEP_SECONDS, MAX_SWEEP_SECONDS),
            sweepLogarithmic = preferences[SWEEP_LOGARITHMIC] ?: true,
            sweepLoop = preferences[SWEEP_LOOP] ?: false,
        )
    }

    suspend fun setFrequency(frequency: Double) {
        context.settingsDataStore.edit { preferences ->
            preferences[FREQUENCY] = clampFrequency(frequency)
        }
    }

    suspend fun setVolume(volume: Double) {
        context.settingsDataStore.edit { preferences ->
            preferences[VOLUME] = volume.coerceIn(0.0, 1.0)
        }
    }

    suspend fun setSweep(
        startHz: Double,
        endHz: Double,
        durationSeconds: Int,
        logarithmic: Boolean,
        loop: Boolean,
    ) {
        context.settingsDataStore.edit { preferences ->
            preferences[SWEEP_START] = clampFrequency(startHz)
            preferences[SWEEP_END] = clampFrequency(endHz)
            preferences[SWEEP_DURATION] = durationSeconds
                .coerceIn(MIN_SWEEP_SECONDS, MAX_SWEEP_SECONDS)
            preferences[SWEEP_LOGARITHMIC] = logarithmic
            preferences[SWEEP_LOOP] = loop
        }
    }

    private companion object {
        val FREQUENCY = doublePreferencesKey("tone_frequency_hz")
        val VOLUME = doublePreferencesKey("tone_volume")
        val SWEEP_START = doublePreferencesKey("tone_sweep_start_hz")
        val SWEEP_END = doublePreferencesKey("tone_sweep_end_hz")
        val SWEEP_DURATION = intPreferencesKey("tone_sweep_duration_s")
        val SWEEP_LOGARITHMIC = booleanPreferencesKey("tone_sweep_logarithmic")
        val SWEEP_LOOP = booleanPreferencesKey("tone_sweep_loop")
    }
}
