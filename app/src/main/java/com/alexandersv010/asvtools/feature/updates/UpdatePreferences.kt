package com.alexandersv010.asvtools.feature.updates

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.alexandersv010.asvtools.settings.data.settingsDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Preferencias de actualizaciones en el DataStore compartido.
 *
 * Guarda si se comprueba al iniciar, si la descarga se limita a WiFi, el último
 * resultado, la fecha de la última comprobación y la versión ignorada.
 */
@Singleton
class UpdatePreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    val state: Flow<UpdatePrefs> = context.settingsDataStore.data
        .map(::read)
        .distinctUntilChanged()

    suspend fun current(): UpdatePrefs = state.first()

    suspend fun setCheckEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[CHECK_ENABLED] = enabled
        }
    }

    suspend fun setWifiOnly(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[WIFI_ONLY] = enabled
        }
    }

    suspend fun setIgnoredVersion(version: String?) {
        context.settingsDataStore.edit { preferences ->
            if (version.isNullOrBlank()) {
                preferences.remove(IGNORED_VERSION)
            } else {
                preferences[IGNORED_VERSION] = version
            }
        }
    }

    suspend fun saveCheckResult(at: Long, outcome: UpdateCheckOutcome) {
        context.settingsDataStore.edit { preferences ->
            preferences[LAST_CHECKED_AT] = at
            when (outcome) {
                is UpdateCheckOutcome.Available -> {
                    preferences[LAST_OUTCOME] = LastOutcomeKind.AVAILABLE.name
                    preferences.remove(LAST_ERROR)
                    preferences[LAST_VERSION] = outcome.release.versionName
                }
                is UpdateCheckOutcome.UpToDate -> {
                    preferences[LAST_OUTCOME] = LastOutcomeKind.UP_TO_DATE.name
                    preferences.remove(LAST_ERROR)
                    preferences[LAST_VERSION] = outcome.currentVersion
                }
                is UpdateCheckOutcome.Ignored -> {
                    preferences[LAST_OUTCOME] = LastOutcomeKind.IGNORED.name
                    preferences.remove(LAST_ERROR)
                    preferences[LAST_VERSION] = outcome.versionName
                }
                is UpdateCheckOutcome.Failed -> {
                    preferences[LAST_OUTCOME] = LastOutcomeKind.FAILED.name
                    preferences[LAST_ERROR] = outcome.error.name
                    preferences.remove(LAST_VERSION)
                }
            }
        }
    }

    private fun read(preferences: androidx.datastore.preferences.core.Preferences): UpdatePrefs =
        UpdatePrefs(
            checkEnabled = preferences[CHECK_ENABLED] ?: true,
            wifiOnly = preferences[WIFI_ONLY] ?: false,
            lastCheckedAt = preferences[LAST_CHECKED_AT]?.takeIf { value -> value > 0L },
            lastOutcome = preferences[LAST_OUTCOME]?.let { name ->
                LastOutcomeKind.entries.firstOrNull { kind -> kind.name == name }
            },
            lastError = preferences[LAST_ERROR]?.let { name ->
                UpdateError.entries.firstOrNull { error -> error.name == name }
            },
            lastVersion = preferences[LAST_VERSION]?.takeIf { value -> value.isNotBlank() },
            ignoredVersion = preferences[IGNORED_VERSION]?.takeIf { value -> value.isNotBlank() },
        )

    private companion object {
        val CHECK_ENABLED = booleanPreferencesKey("update_check_enabled")
        val WIFI_ONLY = booleanPreferencesKey("update_wifi_only")
        val LAST_CHECKED_AT = longPreferencesKey("update_last_checked_at")
        val LAST_OUTCOME = stringPreferencesKey("update_last_outcome")
        val LAST_ERROR = stringPreferencesKey("update_last_error")
        val LAST_VERSION = stringPreferencesKey("update_last_version")
        val IGNORED_VERSION = stringPreferencesKey("update_ignored_version")
    }
}
