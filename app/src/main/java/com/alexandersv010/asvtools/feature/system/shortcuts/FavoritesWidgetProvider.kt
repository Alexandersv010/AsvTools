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
import com.alexandersv010.asvtools.feature.system.widget.WidgetIconRenderer
import com.alexandersv010.asvtools.feature.system.widget.WidgetLayout
import com.alexandersv010.asvtools.feature.system.widget.WidgetMode
import com.alexandersv010.asvtools.feature.system.widget.WidgetStore
import com.alexandersv010.asvtools.feature.system.widget.fillWidgetTools
import com.alexandersv010.asvtools.feature.system.widget.widgetLayout
import com.alexandersv010.asvtools.feature.system.widget.widgetStripSlots
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Widget flexible del escritorio.
 *
 * Dos modos: una herramienta grande o una lista de hasta ocho accesos. La
 * forma la decide el hueco real: 1x1 enseña un solo icono, las franjas de una
 * celda solo iconos y los bloques cuadrados icono y nombre.
 *
 * Cada toque abre AsvTools en esa herramienta, también si la app ya estaba
 * abierta. La configuración de cada widget vive en [WidgetStore], con claves
 * propias; las favoritas del hub rellenan los huecos sin configurar.
 */
class FavoritesWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        renderAsync(context, appWidgetManager, appWidgetIds)
    }

    /** Al cambiar el tamaño se eligen de nuevo forma, accesos y textos. */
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

        private val STRIP_ROW_IDS = intArrayOf(
            R.id.widget_strip_row_0,
            R.id.widget_strip_row_1,
            R.id.widget_strip_row_2,
            R.id.widget_strip_row_3,
            R.id.widget_strip_row_4,
            R.id.widget_strip_row_5,
            R.id.widget_strip_row_6,
            R.id.widget_strip_row_7,
        )

        private val STRIP_COLUMN_IDS = intArrayOf(
            R.id.widget_strip_column_0,
            R.id.widget_strip_column_1,
            R.id.widget_strip_column_2,
            R.id.widget_strip_column_3,
            R.id.widget_strip_column_4,
            R.id.widget_strip_column_5,
            R.id.widget_strip_column_6,
            R.id.widget_strip_column_7,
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

        /** Pinta el widget con su configuración y el hueco actual. */
        fun buildViews(
            context: Context,
            widgetId: Int,
            options: Bundle?,
            favorites: List<ToolId>,
        ): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_favorites)
            val minWidth = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH) ?: 110
            val minHeight = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT) ?: 110
            val layout = widgetLayout(minWidth, minHeight)
            val config = WidgetStore.read(context, widgetId)

            // Sin configuración (widget antiguo o colocado sin pasar por la
            // pantalla), se usan las favoritas del hub.
            val mode = if (config.isReady) config.mode else WidgetMode.LIST
            val configured = if (config.isReady) config.tools else emptyList()

            views.setOnClickPendingIntent(R.id.widget_root, hubPendingIntent(context, widgetId))

            if (mode == WidgetMode.SINGLE) {
                showSingle(
                    context = context,
                    views = views,
                    widgetId = widgetId,
                    toolId = fillWidgetTools(configured, favorites, 1).firstOrNull(),
                    iconOnly = layout == WidgetLayout.ICON,
                )
                return views
            }

            val slots = widgetStripSlots(minWidth, minHeight, layout)
            val tools = fillWidgetTools(configured, favorites, slots)
            if (tools.isEmpty()) {
                showEmpty(context, views)
                return views
            }

            when (layout) {
                WidgetLayout.ICON -> showIconOnly(context, views, widgetId, tools.first())
                WidgetLayout.STRIP_ROW ->
                    showStrip(context, views, widgetId, tools, horizontal = true)
                WidgetLayout.STRIP_COLUMN ->
                    showStrip(context, views, widgetId, tools, horizontal = false)
                WidgetLayout.GRID -> showList(context, views, widgetId, tools, slots)
            }
            return views
        }

        /** Deja el widget sin contenedores visibles salvo el fondo. */
        private fun reset(views: RemoteViews) {
            views.setViewVisibility(R.id.widget_title, View.GONE)
            views.setViewVisibility(R.id.widget_single, View.GONE)
            views.setViewVisibility(R.id.widget_icon_only, View.GONE)
            views.setViewVisibility(R.id.widget_strip_row, View.GONE)
            views.setViewVisibility(R.id.widget_strip_column, View.GONE)
            views.setViewVisibility(R.id.widget_list, View.GONE)
            views.setViewVisibility(R.id.widget_empty, View.GONE)
        }

        private fun showEmpty(context: Context, views: RemoteViews) {
            reset(views)
            views.setViewVisibility(R.id.widget_empty, View.VISIBLE)
            views.setTextViewText(R.id.widget_empty, context.getString(R.string.widget_empty))
        }

        private fun showSingle(
            context: Context,
            views: RemoteViews,
            widgetId: Int,
            toolId: ToolId?,
            iconOnly: Boolean,
        ) {
            reset(views)
            if (toolId == null) {
                showEmpty(context, views)
                return
            }
            val tool = toolOf(toolId)
            val title = titleOf(context, toolId)
            if (iconOnly) {
                // 1x1: el icono solo, centrado y más grande, sin texto.
                views.setViewVisibility(R.id.widget_icon_only, View.VISIBLE)
                if (tool != null) {
                    views.setImageViewBitmap(
                        R.id.widget_icon_only_image,
                        WidgetIconRenderer.bitmap(
                            vector = tool.icon,
                            sizePx = dp(context, 56),
                            color = context.getColor(R.color.widget_accent),
                        ),
                    )
                }
                views.setContentDescription(R.id.widget_icon_only_image, title)
                val pending = toolPendingIntent(context, widgetId, SINGLE_REQUEST_CODE, toolId)
                views.setOnClickPendingIntent(R.id.widget_icon_only, pending)
                views.setOnClickPendingIntent(R.id.widget_icon_only_image, pending)
                return
            }
            views.setViewVisibility(R.id.widget_title, View.VISIBLE)
            views.setTextViewText(R.id.widget_title, context.getString(R.string.widget_title))
            views.setViewVisibility(R.id.widget_single, View.VISIBLE)
            views.setTextViewText(R.id.widget_single_label, title)
            if (tool != null) {
                views.setImageViewBitmap(
                    R.id.widget_single_icon,
                    WidgetIconRenderer.bitmap(
                        vector = tool.icon,
                        sizePx = dp(context, 40),
                        color = context.getColor(R.color.widget_accent),
                    ),
                )
            }
            views.setContentDescription(R.id.widget_single_icon, title)
            val pending = toolPendingIntent(context, widgetId, SINGLE_REQUEST_CODE, toolId)
            views.setOnClickPendingIntent(R.id.widget_single, pending)
            views.setOnClickPendingIntent(R.id.widget_single_icon, pending)
            views.setOnClickPendingIntent(R.id.widget_single_label, pending)
        }

        /** 1x1 en modo lista: un solo icono, sin título ni nombre. */
        private fun showIconOnly(
            context: Context,
            views: RemoteViews,
            widgetId: Int,
            toolId: ToolId,
        ) {
            reset(views)
            val tool = toolOf(toolId)
            views.setViewVisibility(R.id.widget_icon_only, View.VISIBLE)
            if (tool != null) {
                views.setImageViewBitmap(
                    R.id.widget_icon_only_image,
                    WidgetIconRenderer.bitmap(
                        vector = tool.icon,
                        sizePx = dp(context, 56),
                        color = context.getColor(R.color.widget_accent),
                    ),
                )
            }
            views.setContentDescription(R.id.widget_icon_only_image, titleOf(context, toolId))
            val pending = toolPendingIntent(context, widgetId, 0, toolId)
            views.setOnClickPendingIntent(R.id.widget_icon_only, pending)
            views.setOnClickPendingIntent(R.id.widget_icon_only_image, pending)
        }

        /** Franja de una celda: solo iconos, al menos cuatro. */
        private fun showStrip(
            context: Context,
            views: RemoteViews,
            widgetId: Int,
            tools: List<ToolId>,
            horizontal: Boolean,
        ) {
            reset(views)
            val container =
                if (horizontal) R.id.widget_strip_row else R.id.widget_strip_column
            val viewIds = if (horizontal) STRIP_ROW_IDS else STRIP_COLUMN_IDS
            STRIP_ROW_IDS.forEach { viewId -> views.setViewVisibility(viewId, View.GONE) }
            STRIP_COLUMN_IDS.forEach { viewId -> views.setViewVisibility(viewId, View.GONE) }
            views.setViewVisibility(container, View.VISIBLE)

            val iconSize = dp(context, 28)
            val accent = context.getColor(R.color.widget_accent)
            tools.forEachIndexed { index, toolId ->
                val viewId = viewIds.getOrNull(index) ?: return@forEachIndexed
                val tool = toolOf(toolId)
                if (tool != null) {
                    views.setImageViewBitmap(
                        viewId,
                        WidgetIconRenderer.bitmap(tool.icon, iconSize, accent),
                    )
                }
                views.setContentDescription(viewId, titleOf(context, toolId))
                views.setViewVisibility(viewId, View.VISIBLE)
                views.setOnClickPendingIntent(
                    viewId,
                    toolPendingIntent(context, widgetId, index, toolId),
                )
            }
        }

        /** Bloque cuadrado: icono y nombre en dos líneas como mucho. */
        private fun showList(
            context: Context,
            views: RemoteViews,
            widgetId: Int,
            tools: List<ToolId>,
            slots: Int,
        ) {
            reset(views)
            views.setViewVisibility(R.id.widget_title, View.VISIBLE)
            views.setTextViewText(R.id.widget_title, context.getString(R.string.widget_title))
            views.setViewVisibility(R.id.widget_list, View.VISIBLE)

            val contentColumns = if (slots >= 4) 2 else 1
            views.setViewVisibility(
                R.id.widget_column_b,
                if (contentColumns == 2) View.VISIBLE else View.GONE,
            )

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
                val tool = toolOf(toolId)
                val title = titleOf(context, toolId)
                views.setViewVisibility(ROW_IDS[rowIndex], View.VISIBLE)
                views.setTextViewText(SLOT_IDS[rowIndex], title)
                if (tool != null) {
                    views.setImageViewBitmap(
                        ICON_IDS[rowIndex],
                        WidgetIconRenderer.bitmap(tool.icon, iconSize, accent),
                    )
                }
                views.setContentDescription(ICON_IDS[rowIndex], title)
                val pending = toolPendingIntent(context, widgetId, rowIndex, toolId)
                views.setOnClickPendingIntent(ROW_IDS[rowIndex], pending)
                views.setOnClickPendingIntent(SLOT_IDS[rowIndex], pending)
                views.setOnClickPendingIntent(ICON_IDS[rowIndex], pending)
            }
        }

        private fun toolOf(toolId: ToolId) =
            ToolRegistry.tools.firstOrNull { entry -> entry.id == toolId }

        private fun titleOf(context: Context, toolId: ToolId): String =
            toolOf(toolId)?.let { tool -> context.getString(tool.titleRes) } ?: toolId.name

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
