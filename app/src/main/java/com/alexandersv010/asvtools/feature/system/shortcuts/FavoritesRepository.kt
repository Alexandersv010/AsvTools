package com.alexandersv010.asvtools.feature.system.shortcuts

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.settings.data.settingsDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Favoritas del hub, guardadas en el DataStore compartido. */
interface FavoritesRepository {

    val favorites: Flow<List<ToolId>>

    suspend fun toggle(id: ToolId)

    suspend fun setFavorites(ids: List<ToolId>)
}

/**
 * Implementación con DataStore.
 *
 * Al cambiar la lista se actualizan los atajos dinámicos y el widget. Si el
 * lanzador no admite alguno de los dos, la app sigue funcionando: los errores
 * se ignoran y la pantalla de accesos lo explica.
 */
@Singleton
class DataStoreFavoritesRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) : FavoritesRepository {

    override val favorites: Flow<List<ToolId>> = context.settingsDataStore.data
        .map { preferences -> parseFavoriteIds(preferences[FAVORITES] ?: emptySet()) }
        .distinctUntilChanged()

    override suspend fun toggle(id: ToolId) {
        var updated: List<ToolId> = emptyList()
        context.settingsDataStore.edit { preferences ->
            val current = parseFavoriteIds(preferences[FAVORITES] ?: emptySet())
            updated = toggledFavorites(current, id)
            preferences[FAVORITES] = updated.map { tool -> tool.name }.toSet()
        }
        publish(updated)
    }

    override suspend fun setFavorites(ids: List<ToolId>) {
        val updated = parseFavoriteIds(ids.map { tool -> tool.name })
        context.settingsDataStore.edit { preferences ->
            preferences[FAVORITES] = updated.map { tool -> tool.name }.toSet()
        }
        publish(updated)
    }

    private fun publish(favorites: List<ToolId>) {
        updateToolShortcuts(context, favorites)
        FavoritesWidgetProvider.updateWidgets(context, favorites)
    }

    private companion object {
        val FAVORITES = stringSetPreferencesKey("favorite_tool_ids")
    }
}
