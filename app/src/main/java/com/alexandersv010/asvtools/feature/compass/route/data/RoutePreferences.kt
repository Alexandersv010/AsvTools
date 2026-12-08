package com.alexandersv010.asvtools.feature.compass.route.data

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
import kotlinx.coroutines.flow.map

/**
 * Ajustes del rastreador de ruta en el DataStore compartido.
 *
 * - El id de la ruta activa permite recuperar una grabación interrumpida; los
 *   puntos y el resumen viven en Room.
 * - El filtro de Kalman está activado por defecto y se puede desactivar.
 * - El snap a vías está apagado por defecto: envía puntos a un servidor público
 *   (Valhalla) y requiere conexión, así que nunca se ejecuta solo. El endpoint
 *   y la clave son configurables y solo los usa [ValhallaSnapClient] cuando la
 *   pieza lo active.
 */
@Singleton
class RoutePreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    val activeRouteId: Flow<Long?> = context.settingsDataStore.data.map { preferences ->
        preferences[ACTIVE_ROUTE_ID]?.takeIf { id -> id > 0L }
    }

    /** Filtro de señal (Kalman) al grabar; activado por defecto. */
    val filterEnabled: Flow<Boolean> = context.settingsDataStore.data.map { preferences ->
        preferences[FILTER_ENABLED] ?: true
    }

    /** Snap a vías; apagado por defecto, no se ejecuta sin acción del usuario. */
    val snapToRoadsEnabled: Flow<Boolean> = context.settingsDataStore.data.map { preferences ->
        preferences[SNAP_TO_ROADS] ?: false
    }

    /** Endpoint de Valhalla (`trace_route`) configurable. */
    val valhallaEndpoint: Flow<String> = context.settingsDataStore.data.map { preferences ->
        preferences[VALHALLA_ENDPOINT]?.takeIf { it.isNotBlank() } ?: DEFAULT_VALHALLA_ENDPOINT
    }

    /** Clave propia del endpoint de Valhalla; vacía si el servidor no la pide. */
    val valhallaApiKey: Flow<String> = context.settingsDataStore.data.map { preferences ->
        preferences[VALHALLA_API_KEY].orEmpty()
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

    suspend fun setFilterEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[FILTER_ENABLED] = enabled
        }
    }

    suspend fun setSnapToRoadsEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { preferences ->
            preferences[SNAP_TO_ROADS] = enabled
        }
    }

    suspend fun setValhallaEndpoint(endpoint: String) {
        context.settingsDataStore.edit { preferences ->
            val trimmed = endpoint.trim()
            if (trimmed.isEmpty()) {
                preferences.remove(VALHALLA_ENDPOINT)
            } else {
                preferences[VALHALLA_ENDPOINT] = trimmed
            }
        }
    }

    suspend fun setValhallaApiKey(apiKey: String) {
        context.settingsDataStore.edit { preferences ->
            val trimmed = apiKey.trim()
            if (trimmed.isEmpty()) {
                preferences.remove(VALHALLA_API_KEY)
            } else {
                preferences[VALHALLA_API_KEY] = trimmed
            }
        }
    }

    companion object {
        /** Servidor público de demostración de Valhalla (`trace_route`). */
        const val DEFAULT_VALHALLA_ENDPOINT = "https://valhalla1.openstreetmap.de/trace_route"

        private val ACTIVE_ROUTE_ID = longPreferencesKey("route_active_id")
        private val FILTER_ENABLED = booleanPreferencesKey("route_filter_enabled")
        private val SNAP_TO_ROADS = booleanPreferencesKey("route_snap_to_roads")
        private val VALHALLA_ENDPOINT = stringPreferencesKey("route_valhalla_endpoint")
        private val VALHALLA_API_KEY = stringPreferencesKey("route_valhalla_api_key")
    }
}
