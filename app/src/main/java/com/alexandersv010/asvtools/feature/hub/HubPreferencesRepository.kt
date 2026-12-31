package com.alexandersv010.asvtools.feature.hub

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.alexandersv010.asvtools.core.tools.HubCatalog
import com.alexandersv010.asvtools.core.tools.HubFavoritesMath
import com.alexandersv010.asvtools.core.tools.HubOrder
import com.alexandersv010.asvtools.core.tools.HubRecentToolsMath
import com.alexandersv010.asvtools.core.tools.RecentTool
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.settings.data.settingsDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/** Preferencias del hub: orden de secciones, favoritas y secciones plegadas. */
interface HubPreferencesRepository {

    val sectionOrder: Flow<List<ToolId>>

    val collapsedSections: Flow<Set<ToolId>>

    /** Claves de las herramientas favoritas, de la más antigua a la más nueva. */
    val favoriteTools: Flow<List<String>>

    /** Hasta tres últimas herramientas abiertas, de la más reciente a la más antigua. */
    val recentTools: Flow<List<RecentTool>>

    suspend fun saveOrder(order: List<ToolId>)

    suspend fun resetOrder()

    suspend fun setCollapsed(id: ToolId, collapsed: Boolean)

    suspend fun toggleFavoriteTool(key: String)

    suspend fun recordRecentTool(key: String)
}

/**
 * Implementación con el DataStore compartido de ajustes.
 *
 * Solo se guardan nombres de sección. Al leer se sanean con [HubOrder], así que
 * una sección nueva se añade al final sin perder el orden elegido.
 */
@Singleton
class DataStoreHubPreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) : HubPreferencesRepository {

    override val sectionOrder: Flow<List<ToolId>> = context.settingsDataStore.data
        .map { preferences -> HubOrder.parse(preferences[SECTION_ORDER]) }
        .distinctUntilChanged()

    override val collapsedSections: Flow<Set<ToolId>> = context.settingsDataStore.data
        .map { preferences -> parseCollapsed(preferences[COLLAPSED]) }
        .distinctUntilChanged()

    override suspend fun saveOrder(order: List<ToolId>) {
        val sanitized = HubOrder.sanitize(order.map { tool -> tool.name })
        context.settingsDataStore.edit { preferences ->
            preferences[SECTION_ORDER] = HubOrder.serialize(sanitized)
        }
    }

    override suspend fun resetOrder() {
        context.settingsDataStore.edit { preferences ->
            preferences.remove(SECTION_ORDER)
        }
    }

    override val favoriteTools: Flow<List<String>> = context.settingsDataStore.data
        .map { preferences ->
            HubFavoritesMath.parse(preferences[FAVORITE_TOOLS], HubCatalog.allKeys)
        }
        .distinctUntilChanged()

    override suspend fun setCollapsed(id: ToolId, collapsed: Boolean) {
        context.settingsDataStore.edit { preferences ->
            val current = parseCollapsed(preferences[COLLAPSED])
            val updated = if (collapsed) current + id else current - id
            preferences[COLLAPSED] = updated.map { tool -> tool.name }.toSet()
        }
    }

    override suspend fun toggleFavoriteTool(key: String) {
        context.settingsDataStore.edit { preferences ->
            val current = HubFavoritesMath.parse(preferences[FAVORITE_TOOLS], HubCatalog.allKeys)
            val updated = HubFavoritesMath.toggle(current, key)
            if (updated.isEmpty()) {
                preferences.remove(FAVORITE_TOOLS)
            } else {
                preferences[FAVORITE_TOOLS] = HubFavoritesMath.serialize(updated)
            }
        }
    }

    override val recentTools: Flow<List<RecentTool>> = context.settingsDataStore.data
        .map { preferences ->
            HubRecentToolsMath.parse(preferences[RECENT_TOOLS], HubCatalog.allKeys)
        }
        .distinctUntilChanged()

    override suspend fun recordRecentTool(key: String) {
        context.settingsDataStore.edit { preferences ->
            val current = HubRecentToolsMath.parse(preferences[RECENT_TOOLS], HubCatalog.allKeys)
            val updated = HubRecentToolsMath.record(
                current = current,
                key = key,
                openedAt = System.currentTimeMillis(),
                validKeys = HubCatalog.allKeys,
            )
            if (updated.isEmpty()) {
                preferences.remove(RECENT_TOOLS)
            } else {
                preferences[RECENT_TOOLS] = HubRecentToolsMath.serialize(updated)
            }
        }
    }

    private fun parseCollapsed(raw: Set<String>?): Set<ToolId> = raw
        .orEmpty()
        .mapNotNull { name -> ToolId.entries.firstOrNull { tool -> tool.name == name } }
        .toSet()

    private companion object {
        val SECTION_ORDER = stringPreferencesKey("hub_section_order")
        val COLLAPSED = stringSetPreferencesKey("hub_collapsed_sections")
        val FAVORITE_TOOLS = stringPreferencesKey("hub_favorite_tool_keys")
        val RECENT_TOOLS = stringPreferencesKey("hub_recent_tools")
    }
}
