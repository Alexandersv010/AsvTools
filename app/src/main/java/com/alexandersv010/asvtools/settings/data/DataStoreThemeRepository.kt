package com.alexandersv010.asvtools.settings.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.alexandersv010.asvtools.core.theme.ThemeMode
import com.alexandersv010.asvtools.settings.SettingsMath
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Implementación de [ThemeRepository] sobre DataStore Preferences.
 *
 * Usa el DataStore compartido de los ajustes y es un singleton para que toda la
 * app comparta la misma instancia.
 */
@Singleton
class DataStoreThemeRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) : ThemeRepository {

    override val themeMode: Flow<ThemeMode> = context.settingsDataStore.data.map { preferences ->
        ThemeMode.fromStorageValue(preferences[THEME_MODE_KEY])
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { preferences ->
            preferences[THEME_MODE_KEY] = mode.storageValue
        }
    }

    override val fontScale: Flow<Float> = context.settingsDataStore.data.map { preferences ->
        SettingsMath.clampFontScale(preferences[FONT_SCALE])
    }

    override suspend fun setFontScale(scale: Float) {
        context.settingsDataStore.edit { preferences ->
            preferences[FONT_SCALE] = SettingsMath.clampFontScale(scale)
        }
    }

    private companion object {
        val THEME_MODE_KEY = stringPreferencesKey("theme_mode")
        val FONT_SCALE = floatPreferencesKey("app_font_scale")
    }
}
