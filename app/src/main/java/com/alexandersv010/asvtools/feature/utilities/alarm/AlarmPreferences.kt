package com.alexandersv010.asvtools.feature.utilities.alarm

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

/**
 * Alarma y temporizador guardados en el DataStore compartido.
 *
 * Solo hay una alarma configurada a la vez: etiqueta, tipo de reto, código,
 * frase, hora o minutos y estado de programada o sonando.
 */
@Singleton
class AlarmPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    val config: Flow<AlarmConfig> = context.settingsDataStore.data.map { preferences ->
        AlarmConfig(
            label = preferences[LABEL_KEY] ?: "Alarma",
            mode = enumOrDefault(preferences[MODE_KEY], AlarmMode.ALARM),
            challengeType = enumOrDefault(
                preferences[CHALLENGE_KEY],
                AlarmChallengeType.CODE,
            ),
            codeFormat = enumOrDefault(preferences[CODE_FORMAT_KEY], AlarmCodeFormat.QR),
            codeText = preferences[CODE_KEY].orEmpty(),
            phrase = preferences[PHRASE_KEY].orEmpty(),
            hour = (preferences[HOUR_KEY] ?: 7).coerceIn(0, 23),
            minute = (preferences[MINUTE_KEY] ?: 0).coerceIn(0, 59),
            timerMinutes = (preferences[TIMER_KEY] ?: 10).coerceIn(
                AlarmChallengeMath.MIN_TIMER_MINUTES,
                AlarmChallengeMath.MAX_TIMER_MINUTES,
            ),
            triggerAtMillis = preferences[TRIGGER_KEY]?.takeIf { value -> value > 0L },
            scheduled = preferences[SCHEDULED_KEY] ?: false,
            ringing = preferences[RINGING_KEY] ?: false,
        )
    }

    suspend fun saveConfig(config: AlarmConfig) {
        context.settingsDataStore.edit { preferences ->
            preferences[LABEL_KEY] = config.label
            preferences[MODE_KEY] = config.mode.name
            preferences[CHALLENGE_KEY] = config.challengeType.name
            preferences[CODE_FORMAT_KEY] = config.codeFormat.name
            preferences[CODE_KEY] = config.codeText
            preferences[PHRASE_KEY] = config.phrase
            preferences[HOUR_KEY] = config.hour
            preferences[MINUTE_KEY] = config.minute
            preferences[TIMER_KEY] = config.timerMinutes
            preferences[TRIGGER_KEY] = config.triggerAtMillis ?: 0L
            preferences[SCHEDULED_KEY] = config.scheduled
            preferences[RINGING_KEY] = config.ringing
        }
    }

    /** El receptor y el servicio marcan la alarma como sonando. */
    suspend fun markFired() {
        context.settingsDataStore.edit { preferences ->
            preferences[SCHEDULED_KEY] = false
            preferences[RINGING_KEY] = true
        }
    }

    /** La alarma ya se cumplió o se canceló: deja de sonar. */
    suspend fun markStopped() {
        context.settingsDataStore.edit { preferences ->
            preferences[RINGING_KEY] = false
        }
    }

    suspend fun markCancelled() {
        context.settingsDataStore.edit { preferences ->
            preferences[SCHEDULED_KEY] = false
            preferences[RINGING_KEY] = false
            preferences[TRIGGER_KEY] = 0L
        }
    }

    private inline fun <reified T : Enum<T>> enumOrDefault(raw: String?, default: T): T =
        raw?.let { value -> runCatching { enumValueOf<T>(value) }.getOrNull() } ?: default

    private companion object {
        val LABEL_KEY = stringPreferencesKey("alarm_label")
        val MODE_KEY = stringPreferencesKey("alarm_mode")
        val CHALLENGE_KEY = stringPreferencesKey("alarm_challenge")
        val CODE_FORMAT_KEY = stringPreferencesKey("alarm_code_format")
        val CODE_KEY = stringPreferencesKey("alarm_code")
        val PHRASE_KEY = stringPreferencesKey("alarm_phrase")
        val HOUR_KEY = intPreferencesKey("alarm_hour")
        val MINUTE_KEY = intPreferencesKey("alarm_minute")
        val TIMER_KEY = intPreferencesKey("alarm_timer_minutes")
        val TRIGGER_KEY = longPreferencesKey("alarm_trigger_at")
        val SCHEDULED_KEY = booleanPreferencesKey("alarm_scheduled")
        val RINGING_KEY = booleanPreferencesKey("alarm_ringing")
    }
}
