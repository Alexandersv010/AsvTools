package com.alexandersv010.asvtools.feature.compass.route.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import com.alexandersv010.asvtools.settings.data.settingsDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Recuerda el id de la ruta activa en el DataStore compartido.
 *
 * Los puntos y el resumen viven en Room; este id solo sirve para recuperar una
 * grabación que quedó abierta al cerrarse o matarse la app.
 */
@Singleton
class RoutePreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    val activeRouteId: Flow<Long?> = context.settingsDataStore.data.map { preferences ->
        preferences[ACTIVE_ROUTE_ID]?.takeIf { id -> id > 0L }
    }

    suspend fun setActiveRouteId(routeId: Long?) {
        context.settingsDataStore.edit { preferences ->
            if (routeId != null && routeId > 0L) {
                preferences[ACTIVE_ROUTE_ID] = routeId
            } else {
                preferences.remove(ACTIVE_ROUTE_ID)
            }
        }
    }

    private companion object {
        val ACTIVE_ROUTE_ID = longPreferencesKey("route_active_id")
    }
}
