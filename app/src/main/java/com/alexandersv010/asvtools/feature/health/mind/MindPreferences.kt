package com.alexandersv010.asvtools.feature.health.mind

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import com.alexandersv010.asvtools.settings.data.settingsDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Ajustes de «Mente»: aviso de sueño y pausas activas.
 *
 * La franja de pausas va de 8:00 a 22:00 por defecto y se puede cambiar.
 */
@Singleton
class MindPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    val sleepReminder: Flow<Boolean> = context.settingsDataStore.data.map { preferences ->
        preferences[SLEEP_ENABLED] ?: false
    }

    val bedtimeMinute: Flow<Int> = context.settingsDataStore.data.map { preferences ->
        (preferences[BEDTIME] ?: 23 * 60).coerceIn(0, 1_439)
    }

    val breaksEnabled: Flow<Boolean> = context.settingsDataStore.data.map { preferences ->
        preferences[BREAKS_ENABLED] ?: false
    }

    val breakInterval: Flow<Int> = context.settingsDataStore.data.map { preferences ->
        (preferences[BREAK_INTERVAL] ?: 60).coerceIn(
            MindRules.MIN_BREAK_INTERVAL,
            MindRules.MAX_BREAK_INTERVAL,
        )
    }

    val breakWindow: Flow<Pair<Int, Int>> = context.settingsDataStore.data.map { preferences ->
        (preferences[BREAK_START] ?: 8) to (preferences[BREAK_END] ?: 22)
    }

    suspend fun setSleepReminder(enabled: Boolean) {
        context.settingsDataStore.edit { preferences -> preferences[SLEEP_ENABLED] = enabled }
    }

    suspend fun setBedtime(minute: Int) {
        context.settingsDataStore.edit { preferences ->
            preferences[BEDTIME] = minute.coerceIn(0, 1_439)
        }
    }

    suspend fun setBreaksEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { preferences -> preferences[BREAKS_ENABLED] = enabled }
    }

    suspend fun setBreakInterval(minutes: Int) {
        context.settingsDataStore.edit { preferences ->
            preferences[BREAK_INTERVAL] = minutes.coerceIn(
                MindRules.MIN_BREAK_INTERVAL,
                MindRules.MAX_BREAK_INTERVAL,
            )
        }
    }

    suspend fun setBreakWindow(startHour: Int, endHour: Int) {
        context.settingsDataStore.edit { preferences ->
            preferences[BREAK_START] = startHour.coerceIn(0, 23)
            preferences[BREAK_END] = endHour.coerceIn(0, 23)
        }
    }

    private companion object {
        val SLEEP_ENABLED = booleanPreferencesKey("mind_sleep_reminder")
        val BEDTIME = intPreferencesKey("mind_bedtime")
        val BREAKS_ENABLED = booleanPreferencesKey("mind_breaks_enabled")
        val BREAK_INTERVAL = intPreferencesKey("mind_breaks_interval")
        val BREAK_START = intPreferencesKey("mind_breaks_start")
        val BREAK_END = intPreferencesKey("mind_breaks_end")
    }
}
