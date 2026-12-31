package com.alexandersv010.asvtools.core.navigation

import android.content.Context
import android.content.Intent
import com.alexandersv010.asvtools.MainActivity
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.feature.system.widget.WIDGET_URI_PREFIX
import com.alexandersv010.asvtools.feature.system.widget.parseWidgetToolTarget
import com.alexandersv010.asvtools.feature.system.widget.widgetToolUri
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Abre AsvTools en una herramienta concreta.
 *
 * Lo usan los atajos dinámicos y el widget: el intent lleva el nombre estable
 * de la herramienta (o el URI `asvtools://tool/<toolId>`), [MainActivity] lo
 * publica y [com.alexandersv010.asvtools.core.ui.AsvToolsApp] navega una sola
 * vez a su ruta normal. Un identificador desconocido vuelve al hub con un
 * aviso suave.
 */
object ToolLaunch {

    const val EXTRA_TOOL_ID = "com.alexandersv010.asvtools.extra.TOOL_ID"

    private val _pending = MutableStateFlow<ToolId?>(null)
    val pending: StateFlow<ToolId?> = _pending.asStateFlow()

    private val _pendingHome = MutableStateFlow(false)

    /** True cuando un toque pidió una herramienta que ya no existe. */
    val pendingHome: StateFlow<Boolean> = _pendingHome.asStateFlow()

    /**
     * Publica la herramienta pedida.
     *
     * Acepta el nombre (`COMPASS`) o el URI completo
     * (`asvtools://tool/COMPASS`). Devuelve true si el intent pedía una
     * herramienta y no existe: la app avisa y abre el hub.
     */
    fun publish(rawToolId: String?): Boolean {
        if (rawToolId.isNullOrBlank()) return false
        val id = parseWidgetToolTarget(rawToolId)
        if (id == null) {
            _pending.value = null
            _pendingHome.value = true
            return true
        }
        _pending.value = id
        return false
    }

    /** Extra del intent o su URI. Devuelve true si el id no existe. */
    fun publishFromIntent(intent: Intent?): Boolean {
        if (intent == null) return false
        val extra = intent.getStringExtra(EXTRA_TOOL_ID)
        // Solo los URI de herramienta cuentan: `asvtools://open` es otra cosa.
        val data = intent.dataString?.takeIf { value -> value.startsWith(WIDGET_URI_PREFIX) }
        return publish(extra ?: data)
    }

    /** La navegación ya abrió la herramienta. */
    fun consume() {
        _pending.value = null
    }

    /** La navegación ya volvió al hub. */
    fun consumeHome() {
        _pendingHome.value = false
    }

    /** Pide a la navegación que vuelva al inicio (para abrir el bloque de tareas). */
    fun requestHome() {
        _pendingHome.value = true
    }

    /** Intent que abre la app en una herramienta concreta. */
    fun intentFor(context: Context, id: ToolId): Intent =
        Intent(context, MainActivity::class.java)
            .setAction(Intent.ACTION_VIEW)
            .setData(android.net.Uri.parse(widgetToolUri(id)))
            .putExtra(EXTRA_TOOL_ID, id.name)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)

    /** Texto del enlace directo, para los atajos y las pruebas. */
    fun uriFor(id: ToolId): String = widgetToolUri(id)

    /** Prefijo público de los enlaces a herramientas. */
    fun uriPrefix(): String = WIDGET_URI_PREFIX
}
