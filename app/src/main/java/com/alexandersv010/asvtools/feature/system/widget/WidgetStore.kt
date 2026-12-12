package com.alexandersv010.asvtools.feature.system.widget

import android.content.Context
import android.content.SharedPreferences
import com.alexandersv010.asvtools.core.tools.ToolId

/** Ajustes de un widget colocado. */
data class WidgetConfig(
    val mode: WidgetMode = WidgetMode.LIST,
    val tools: List<ToolId> = emptyList(),
) {
    val isReady: Boolean
        get() = when (mode) {
            WidgetMode.SINGLE -> tools.isNotEmpty()
            WidgetMode.LIST -> tools.size >= MIN_WIDGET_TOOLS
        }
}

/**
 * Guarda la configuración de cada widget.
 *
 * Usa un fichero de preferencias propio (`asvtools_widget`) para no mezclar
 * sus claves con las del hub ni con los ajustes de la app. Un widget borrado
 * deja de ocupar espacio en cuanto el lanzador avisa con `onDeleted`.
 */
object WidgetStore {

    private const val FILE = "asvtools_widget"

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    private fun modeKey(widgetId: Int) = "mode_$widgetId"

    private fun toolsKey(widgetId: Int) = "tools_$widgetId"

    /** Configuración guardada; por defecto, modo lista sin herramientas. */
    fun read(context: Context, widgetId: Int): WidgetConfig {
        val prefs = prefs(context)
        return WidgetConfig(
            mode = WidgetMode.from(prefs.getString(modeKey(widgetId), null)),
            tools = parseWidgetToolIds(prefs.getString(toolsKey(widgetId), null)),
        )
    }

    /** Guarda la configuración y deja el widget listo para pintarse. */
    fun write(context: Context, widgetId: Int, config: WidgetConfig) {
        val tools = limitWidgetTools(config.mode, config.tools)
        prefs(context).edit()
            .putString(modeKey(widgetId), config.mode.name)
            .putString(toolsKey(widgetId), serializeWidgetToolIds(tools))
            .apply()
    }

    /** Borra los datos de un widget que ya no está en el escritorio. */
    fun delete(context: Context, widgetId: Int) {
        prefs(context).edit()
            .remove(modeKey(widgetId))
            .remove(toolsKey(widgetId))
            .apply()
    }

    /** True si este widget ya se configuró alguna vez. */
    fun hasConfig(context: Context, widgetId: Int): Boolean =
        prefs(context).contains(modeKey(widgetId))
}
