package com.alexandersv010.asvtools.feature.health

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.alexandersv010.asvtools.settings.data.settingsDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Ajustes del temporizador de intervalos. */
data class IntervalPrefs(
    val lastProfileId: String = IntervalMath.HIIT.id,
    val custom: IntervalProfile = DEFAULT_CUSTOM,
) {
    companion object {
        val DEFAULT_CUSTOM = IntervalProfile(
            id = IntervalMath.CUSTOM_ID,
            label = "Personalizado",
            workSeconds = 60,
            restSeconds = 30,
            rounds = 6,
            extraRounds = 0,
        )
    }
}

/** Ajustes del metrónomo. */
data class MetronomePrefs(
    val bpm: Int = 170,
    val vibration: Boolean = true,
)

/** Modo de la prueba de forma física. */
enum class FitnessMode { WALK, HARVARD }

/** Última prueba guardada de cada modo. */
data class FitnessResult(
    val mode: FitnessMode,
    val date: Long,
    /** Metros recorridos en la marcha, o índice de Harvard. */
    val value: Double,
    /** VO2 máx de la marcha, o duración en segundos del escalón. */
    val secondary: Double,
)

/**
 * Preferencias de «Salud» en el DataStore compartido.
 *
 * Guarda el último perfil de intervalos, el personalizado, el metrónomo y la
 * última prueba de forma física. Nada de datos médicos ni de red.
 */
@Singleton
class HealthPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    val interval: Flow<IntervalPrefs> = context.settingsDataStore.data.map { preferences ->
        IntervalPrefs(
            lastProfileId = preferences[INTERVAL_PROFILE].orEmpty()
                .ifEmpty { IntervalMath.HIIT.id },
            custom = IntervalMath.sanitize(
                IntervalProfile(
                    id = IntervalMath.CUSTOM_ID,
                    label = "Personalizado",
                    workSeconds = preferences[CUSTOM_WORK] ?: 60,
                    restSeconds = preferences[CUSTOM_REST] ?: 30,
                    rounds = preferences[CUSTOM_ROUNDS] ?: 6,
                    extraRounds = preferences[CUSTOM_EXTRA] ?: 0,
                ),
            ),
        )
    }

    val metronome: Flow<MetronomePrefs> = context.settingsDataStore.data.map { preferences ->
        MetronomePrefs(
            bpm = (preferences[METRONOME_BPM] ?: 170).coerceIn(30, 220),
            vibration = preferences[METRONOME_VIBRATION] ?: true,
        )
    }

    val lastWalk: Flow<FitnessResult?> = context.settingsDataStore.data.map { preferences ->
        decodeResult(preferences[LAST_WALK], FitnessMode.WALK)
    }

    val lastHarvard: Flow<FitnessResult?> = context.settingsDataStore.data.map { preferences ->
        decodeResult(preferences[LAST_HARVARD], FitnessMode.HARVARD)
    }

    suspend fun setLastProfile(profileId: String) {
        context.settingsDataStore.edit { preferences ->
            preferences[INTERVAL_PROFILE] = profileId
        }
    }

    suspend fun setCustomProfile(profile: IntervalProfile) {
        val clean = IntervalMath.sanitize(profile)
        context.settingsDataStore.edit { preferences ->
            preferences[CUSTOM_WORK] = clean.workSeconds
            preferences[CUSTOM_REST] = clean.restSeconds
            preferences[CUSTOM_ROUNDS] = clean.rounds
            preferences[CUSTOM_EXTRA] = clean.extraRounds
        }
    }

    suspend fun setMetronome(bpm: Int, vibration: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[METRONOME_BPM] = bpm.coerceIn(30, 220)
            preferences[METRONOME_VIBRATION] = vibration
        }
    }

    suspend fun saveWalk(distanceMeters: Double, vo2Max: Double) {
        context.settingsDataStore.edit { preferences ->
            preferences[LAST_WALK] = encodeResult(
                FitnessResult(
                    mode = FitnessMode.WALK,
                    date = System.currentTimeMillis(),
                    value = distanceMeters,
                    secondary = vo2Max,
                ),
            )
        }
    }

    suspend fun saveHarvard(durationSeconds: Int, index: Double) {
        context.settingsDataStore.edit { preferences ->
            preferences[LAST_HARVARD] = encodeResult(
                FitnessResult(
                    mode = FitnessMode.HARVARD,
                    date = System.currentTimeMillis(),
                    value = durationSeconds.toDouble(),
                    secondary = index,
                ),
            )
        }
    }

    private fun encodeResult(result: FitnessResult): String =
        "${result.mode.name}|${result.date}|${result.value}|${result.secondary}"

    private fun decodeResult(text: String?, expected: FitnessMode): FitnessResult? {
        val parts = text?.split("|").orEmpty()
        if (parts.size != 4) return null
        if (parts[0] != expected.name) return null
        val date = parts[1].toLongOrNull() ?: return null
        val value = parts[2].toDoubleOrNull() ?: return null
        val secondary = parts[3].toDoubleOrNull() ?: return null
        return FitnessResult(mode = expected, date = date, value = value, secondary = secondary)
    }

    private companion object {
        val INTERVAL_PROFILE = stringPreferencesKey("health_interval_profile")
        val CUSTOM_WORK = intPreferencesKey("health_interval_work")
        val CUSTOM_REST = intPreferencesKey("health_interval_rest")
        val CUSTOM_ROUNDS = intPreferencesKey("health_interval_rounds")
        val CUSTOM_EXTRA = intPreferencesKey("health_interval_extra")
        val METRONOME_BPM = intPreferencesKey("health_metronome_bpm")
        val METRONOME_VIBRATION = booleanPreferencesKey("health_metronome_vibration")
        val LAST_WALK = stringPreferencesKey("health_last_walk")
        val LAST_HARVARD = stringPreferencesKey("health_last_harvard")
    }
}
