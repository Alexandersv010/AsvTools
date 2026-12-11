package com.alexandersv010.asvtools.feature.system.shortcuts

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.view.View
import android.widget.RemoteViews
import com.alexandersv010.asvtools.MainActivity
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.navigation.ToolLaunch
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.core.tools.ToolRegistry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Widget pequeño con hasta cuatro favoritas.
 *
 * Usa `AppWidgetProvider` y `RemoteViews` clásicos. Cada fila abre AsvTools en
 * su herramienta con [ToolLaunch]. Sin favoritas, el widget abre el hub.
 */
class FavoritesWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val favorites = readSavedFavorites(context)
                appWidgetIds.forEach { widgetId ->
                    appWidgetManager.updateAppWidget(
                        widgetId,
                        buildViews(context, favorites),
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {

        private val SLOT_IDS = listOf(
            R.id.widget_slot_0,
            R.id.widget_slot_1,
            R.id.widget_slot_2,
            R.id.widget_slot_3,
        )

        /** Actualiza todos los widgets colocados; no falla si no hay ninguno. */
        fun updateWidgets(context: Context, favorites: List<ToolId>) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context) ?: return
                val ids = manager.getAppWidgetIds(
                    ComponentName(context, FavoritesWidgetProvider::class.java),
                )
                if (ids.isEmpty()) return
                val views = buildViews(context, favorites)
                ids.forEach { id -> manager.updateAppWidget(id, views) }
            }
        }

        /** Pinta el widget con las favoritas indicadas. */
        fun buildViews(context: Context, favorites: List<ToolId>): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_favorites)
            views.setTextViewText(R.id.widget_title, context.getString(R.string.widget_title))

            val visible = widgetFavorites(favorites)
            if (visible.isEmpty()) {
                views.setTextViewText(
                    R.id.widget_slot_0,
                    context.getString(R.string.widget_empty),
                )
                views.setOnClickPendingIntent(
                    R.id.widget_slot_0,
                    hubPendingIntent(context),
                )
                SLOT_IDS.drop(1).forEach { id -> views.setViewVisibility(id, View.GONE) }
                return views
            }

            SLOT_IDS.forEachIndexed { index, slotId ->
                val toolId = visible.getOrNull(index)
                if (toolId == null) {
                    views.setViewVisibility(slotId, View.GONE)
                } else {
                    val tool = ToolRegistry.tools.firstOrNull { entry -> entry.id == toolId }
                    views.setViewVisibility(slotId, View.VISIBLE)
                    views.setTextViewText(
                        slotId,
                        tool?.let { context.getString(it.titleRes) } ?: toolId.name,
                    )
                    views.setOnClickPendingIntent(
                        slotId,
                        toolPendingIntent(context, toolId, index),
                    )
                }
            }
            return views
        }

        private fun hubPendingIntent(context: Context): PendingIntent {
            val intent = android.content.Intent(context, MainActivity::class.java)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
            return PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        private fun toolPendingIntent(
            context: Context,
            toolId: ToolId,
            slot: Int,
        ): PendingIntent = PendingIntent.getActivity(
            context,
            100 + slot,
            ToolLaunch.intentFor(context, toolId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }
}
