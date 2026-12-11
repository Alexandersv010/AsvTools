package com.alexandersv010.asvtools.core.navigation

import android.content.Context
import android.content.Intent
import com.alexandersv010.asvtools.MainActivity
import com.alexandersv010.asvtools.core.tools.ToolId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Abre AsvTools en una herramienta concreta.
 *
 * Lo usan los atajos dinámicos y el widget: el intent lleva el nombre estable
 * de la herramienta, [MainActivity] lo publica y [com.alexandersv010.asvtools.core.ui.AsvToolsApp]
 * navega una sola vez a su ruta normal. Así también funcionan las
 * herramientas que necesitan argumentos, porque se abre su ruta de siempre.
 */
object ToolLaunch {

    const val EXTRA_TOOL_ID = "com.alexandersv010.asvtools.extra.TOOL_ID"

    private val _pending = MutableStateFlow<ToolId?>(null)
    val pending: StateFlow<ToolId?> = _pending.asStateFlow()

    /** Publica la herramienta pedida si el nombre es válido. */
    fun publish(rawToolId: String?) {
        val id = rawToolId?.let { name -> ToolId.entries.firstOrNull { it.name == name } }
        if (id != null) _pending.value = id
    }

    fun publishFromIntent(intent: Intent?) {
        publish(intent?.getStringExtra(EXTRA_TOOL_ID))
    }

    /** La navegación ya abrió la herramienta. */
    fun consume() {
        _pending.value = null
    }

    /** Intent que abre la app en una herramienta concreta. */
    fun intentFor(context: Context, id: ToolId): Intent =
        Intent(context, MainActivity::class.java)
            .setAction(Intent.ACTION_VIEW)
            .putExtra(EXTRA_TOOL_ID, id.name)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
}
