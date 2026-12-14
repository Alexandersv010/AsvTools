package com.alexandersv010.asvtools.feature.dashboard

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import com.alexandersv010.asvtools.settings.data.settingsDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Preferencia del cuadro de mando: si abre al arrancar. */
interface DashboardPreferencesRepository {

    val enabled: Flow<Boolean>

    suspend fun setEnabled(enabled: Boolean)
}

/**
 * Implementación con el DataStore compartido.
 *
 * Apagado, la app abre en la parrilla del hub como siempre. Encendido (por
 * defecto), abre el cuadro de mando.
 */
@Singleton
class DataStoreDashboardPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) : DashboardPreferencesRepository {

    override val enabled: Flow<Boolean> = context.settingsDataStore.data
        .map { preferences -> preferences[DASHBOARD_ENABLED] ?: true }
        .distinctUntilChanged()

    override suspend fun setEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[DASHBOARD_ENABLED] = enabled
        }
    }

    private companion object {
        val DASHBOARD_ENABLED = booleanPreferencesKey("dashboard_enabled")
    }
}
