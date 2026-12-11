package com.alexandersv010.asvtools.feature.system.shortcuts

import android.content.Context
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.navigation.ToolLaunch
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.core.tools.ToolRegistry
import kotlinx.coroutines.flow.first
import com.alexandersv010.asvtools.settings.data.settingsDataStore

/**
 * Publica las favoritas como atajos dinámicos.
 *
 * Se publican como mucho cuatro, las primeras del hub. Si el lanzador no
 * admite atajos o la llamada falla, no se hace nada: la app sigue igual.
 */
fun updateToolShortcuts(context: Context, favorites: List<ToolId>) {
    runCatching {
        if (ShortcutManagerCompat.getMaxShortcutCountPerActivity(context) <= 0) return
        val shortcuts = shortcutFavorites(favorites).mapNotNull { id ->
            val tool = ToolRegistry.tools.firstOrNull { entry -> entry.id == id }
                ?: return@mapNotNull null
            val title = context.getString(tool.titleRes)
            ShortcutInfoCompat.Builder(context, id.name)
                .setShortLabel(title)
                .setLongLabel(title)
                .setIcon(IconCompat.createWithResource(context, R.drawable.ic_launcher_foreground))
                .setIntent(ToolLaunch.intentFor(context, id))
                .setRank(favorites.indexOf(id))
                .build()
        }
        ShortcutManagerCompat.setDynamicShortcuts(context, shortcuts)
    }
}

/** True si el lanzador admite atajos dinámicos. */
fun supportsDynamicShortcuts(context: Context): Boolean =
    runCatching {
        ShortcutManagerCompat.getMaxShortcutCountPerActivity(context) > 0
    }.getOrDefault(false)

/** Lee las favoritas guardadas desde fuera de Compose (widget, atajos). */
suspend fun readSavedFavorites(context: Context): List<ToolId> =
    context.settingsDataStore.data
        .first()
        .let { preferences ->
            parseFavoriteIds(preferences[FAVORITES_KEY] ?: emptySet())
        }

internal val FAVORITES_KEY =
    androidx.datastore.preferences.core.stringSetPreferencesKey("favorite_tool_ids")
