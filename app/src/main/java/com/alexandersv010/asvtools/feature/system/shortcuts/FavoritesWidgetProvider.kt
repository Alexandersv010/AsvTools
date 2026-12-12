package com.alexandersv010.asvtools.feature.system.shortcuts

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.alexandersv010.asvtools.MainActivity
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.navigation.ToolLaunch
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.core.tools.ToolRegistry
import com.alexandersv010.asvtools.feature.system.widget.WidgetMode
import com.alexandersv010.asvtools.feature.system.widget.WidgetIconRenderer
import com.alexandersv010.asvtools.feature.system.widget.WidgetStore
import com.alexandersv010.asvtools.feature.system.widget.widgetColumns
import com.alexandersv010.asvtools.feature.system.widget.widgetContentColumns
import com.alexandersv010.asvtools.feature.system.widget.widgetRows
import com.alexandersv010.asvtools.feature.system.widget.widgetSlotCount
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Widget flexible del escritorio.
 *
 * Dos modos: una herramienta grande o una lista de hasta ocho accesos. El
 * tamaño decide cuántos se ven (1x1 uno, 2x2 cuatro, 4x4 ocho). Cada toque
 * abre AsvTools en esa herramienta, también si la app ya estaba abierta.
 * La configuración de cada widget vive en [WidgetStore], con claves propias.
 */
class FavoritesWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        renderAsync(context, appWidgetManager, appWidgetIds)
    }

    /** Al cambiar el tamaño se eligen de nuevo filas, columnas y accesos. */
    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle,
    ) {
        renderAsync(context, appWidgetManager, intArrayOf(appWidgetId))
    }

    /** Un widget borrado olvida su configuración. */
    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        appWidgetIds.forEach { widgetId -> WidgetStore.delete(context, widgetId) }
    }

    companion object {

        private const val SINGLE_REQUEST_CODE = 50

        private const val HUB_REQUEST_CODE = 99

        private val ROW_IDS = intArrayOf(
            R.id.widget_row_0,
            R.id.widget_row_1,
            R.id.widget_row_2,
            R.id.widget_row_3,
            R.id.widget_row_4,
            R.id.widget_row_5,
            R.id.widget_row_6,
            R.id.widget_row_7,
        )

        private val ICON_IDS = intArrayOf(
            R.id.widget_icon_0,
            R.id.widget_icon_1,
            R.id.widget_icon_2,
            R.id.widget_icon_3,
            R.id.widget_icon_4,
            R.id.widget_icon_5,
            R.id.widget_icon_6,
            R.id.widget_icon_7,
        )

        private val SLOT_IDS = intArrayOf(
            R.id.widget_slot_0,
            R.id.widget_slot_1,
            R.id.widget_slot_2,
            R.id.widget_slot_3,
            R.id.widget_slot_4,
            R.id.widget_slot_5,
            R.id.widget_slot_6,
            R.id.widget_slot_7,
        )

        /** Repinta todos los widgets colocados; no falla si no hay ninguno. */
        fun refreshAll(context: Context) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context) ?: return
                val ids = manager.getAppWidgetIds(
                    ComponentName(context, FavoritesWidgetProvider::class.java),
                )
                if (ids.isEmpty()) return
                renderAsync(context, manager, ids)
            }
        }

        /** Repinta un widget después de guardar su configuración. */
        fun refresh(context: Context, widgetId: Int) {
            val manager = AppWidgetManager.getInstance(context) ?: return
            renderAsync(context, manager, intArrayOf(widgetId))
        }

        private fun renderAsync(
            context: Context,
            manager: AppWidgetManager,
            widgetIds: IntArray,
        ) {
            if (widgetIds.isEmpty()) return
            val appContext = context.applicationContext
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                runCatching {
                    val favorites = readSavedFavorites(appContext)
                    widgetIds.forEach { widgetId ->
                        val options = runCatching {
                            manager.getAppWidgetOptions(widgetId)
                        }.getOrNull()
                        manager.updateAppWidget(
                            widgetId,
                            buildViews(appContext, widgetId, options, favorites),
                        )
                    }
                }
            }
        }

        /** Pinta el widget con su configuración y el tamaño actual. */
        fun buildViews(
            context: Context,
            widgetId: Int,
            options: Bundle?,
            favorites: List<ToolId>,
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_favorites)
            val minWidth = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH) ?: 110
            val minHeight = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT) ?: 110
            val columns = widgetColumns(minWidth)
            val rows = widgetRows(minHeight)
            val config = WidgetStore.read(context, widgetId)

            // Sin configuración (widget antiguo o colocado sin pasar por la
            // pantalla), se usan las favoritas del hub.
            val mode = if (config.isReady) config.mode else WidgetMode.LIST
            val tools = if (config.isReady) config.tools else favorites

            views.setTextViewText(R.id.widget_title, context.getString(R.string.widget_title))
            views.setOnClickPendingIntent(R.id.widget_root, hubPendingIntent(context, widgetId))
            views.setViewVisibility(
                R.id.widget_title,
                if (rows == 1 && widgetContentColumns(columns) == 1) View.GONE else View.VISIBLE,
            )

            if (mode == WidgetMode.SINGLE) {
                val toolId = tools.firstOrNull()
                showSingle(context, views, widgetId, toolId)
                return views
            }

            val slots = widgetSlotCount(columns, rows)
            showList(context, views, widgetId, tools.take(slots), columns, slots)
            return views
        }

        private fun showSingle(
            context: Context,
            views: RemoteViews,
            widgetId: Int,
            toolId: ToolId?,
        ) {
            views.setViewVisibility(R.id.widget_list, View.GONE)
            views.setViewVisibility(R.id.widget_empty, View.GONE)
            if (toolId == null) {
                views.setViewVisibility(R.id.widget_single, View.GONE)
                views.setViewVisibility(R.id.widget_title, View.GONE)
                views.setViewVisibility(R.id.widget_empty, View.VISIBLE)
                views.setTextViewText(R.id.widget_empty, context.getString(R.string.widget_empty))
                return
            }
            val tool = ToolRegistry.tools.firstOrNull { entry -> entry.id == toolId }
            views.setViewVisibility(R.id.widget_single, View.VISIBLE)
            views.setTextViewText(
                R.id.widget_single_label,
                tool?.let { context.getString(it.titleRes) } ?: toolId.name,
            )
            if (tool != null) {
                val size = dp(context, 40)
                views.setImageViewBitmap(
                    R.id.widget_single_icon,
                    WidgetIconRenderer.bitmap(
                        vector = tool.icon,
                        sizePx = size,
                        color = context.getColor(R.color.widget_accent),
                    ),
                )
            }
            views.setOnClickPendingIntent(
                R.id.widget_single,
                toolPendingIntent(context, widgetId, SINGLE_REQUEST_CODE, toolId),
            )
            views.setOnClickPendingIntent(
                R.id.widget_single_icon,
                toolPendingIntent(context, widgetId, SINGLE_REQUEST_CODE, toolId),
            )
            views.setOnClickPendingIntent(
                R.id.widget_single_label,
                toolPendingIntent(context, widgetId, SINGLE_REQUEST_CODE, toolId),
            )
        }

        private fun showList(
            context: Context,
            views: RemoteViews,
            widgetId: Int,
            tools: List<ToolId>,
            columns: Int,
            slots: Int,
        ) {
            views.setViewVisibility(R.id.widget_single, View.GONE)
            val contentColumns = widgetContentColumns(columns)
            views.setViewVisibility(R.id.widget_list, View.VISIBLE)
            views.setViewVisibility(
                R.id.widget_column_b,
                if (contentColumns == 2) View.VISIBLE else View.GONE,
            )

            if (tools.isEmpty()) {
                views.setViewVisibility(R.id.widget_list, View.GONE)
                views.setViewVisibility(R.id.widget_title, View.GONE)
                views.setViewVisibility(R.id.widget_empty, View.VISIBLE)
                return
            }
            views.setViewVisibility(R.id.widget_empty, View.GONE)

            val rowsPerColumn = (slots / contentColumns).coerceIn(1, 4)
            val iconSize = dp(context, 18)
            val accent = context.getColor(R.color.widget_accent)

            ROW_IDS.forEach { rowId -> views.setViewVisibility(rowId, View.GONE) }

            tools.forEachIndexed { index, toolId ->
                val column = index / rowsPerColumn
                val row = index % rowsPerColumn
                if (column >= contentColumns) return@forEachIndexed
                // Las filas 0-3 son la columna A y las 4-7 la columna B.
                val rowIndex = column * 4 + row
                val tool = ToolRegistry.tools.firstOrNull { entry -> entry.id == toolId }
                views.setViewVisibility(ROW_IDS[rowIndex], View.VISIBLE)
                views.setTextViewText(
                    SLOT_IDS[rowIndex],
                    tool?.let { context.getString(it.titleRes) } ?: toolId.name,
                )
                if (tool != null) {
                    views.setImageViewBitmap(
                        ICON_IDS[rowIndex],
                        WidgetIconRenderer.bitmap(tool.icon, iconSize, accent),
                    )
                }
                val pending = toolPendingIntent(context, widgetId, rowIndex, toolId)
                views.setOnClickPendingIntent(ROW_IDS[rowIndex], pending)
                views.setOnClickPendingIntent(SLOT_IDS[rowIndex], pending)
            }
        }

        private fun hubPendingIntent(context: Context, widgetId: Int): PendingIntent {
            val intent = Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            return PendingIntent.getActivity(
                context,
                requestCode(widgetId, HUB_REQUEST_CODE),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        }

        private fun toolPendingIntent(
            context: Context,
            widgetId: Int,
            slot: Int,
            toolId: ToolId,
        ): PendingIntent = PendingIntent.getActivity(
            context,
            requestCode(widgetId, slot),
            ToolLaunch.intentFor(context, toolId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        /** Código propio por widget y hueco, para que no se pisen. */
        private fun requestCode(widgetId: Int, slot: Int): Int = (widgetId shl 8) or slot

        private fun dp(context: Context, value: Int): Int =
            (value * context.resources.displayMetrics.density).toInt().coerceAtLeast(1)
    }
}
