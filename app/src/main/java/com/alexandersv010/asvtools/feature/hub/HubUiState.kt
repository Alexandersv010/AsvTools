package com.alexandersv010.asvtools.feature.hub

import androidx.compose.ui.graphics.vector.ImageVector
import com.alexandersv010.asvtools.core.tools.HubSection
import com.alexandersv010.asvtools.core.tools.HubTool
import com.alexandersv010.asvtools.core.tools.Tool
import com.alexandersv010.asvtools.core.tools.ToolId

/**
 * Dato de estado real de una herramienta. La UI lo convierte en texto con
 * `strings.xml`; el ViewModel no conoce cadenas ni recursos.
 */
sealed interface HubToolStatus {
    /** Sin datos todavía (nunca se usó la herramienta). */
    data object Empty : HubToolStatus

    /** Último escaneo de red guardado. */
    data class LastScan(val timestamp: Long, val deviceCount: Int) : HubToolStatus

    /** Última etiqueta NFC guardada en el historial. */
    data class LastNfcTag(
        val type: String,
        val summary: String,
        val timestamp: Long,
    ) : HubToolStatus
}

/** Una sección pintada en el hub, con su estado de plegado. */
data class HubSectionUi(
    val section: HubSection,
    val tool: Tool,
    val expanded: Boolean,
)

/** Una herramienta reciente, leída de `tool_history`. */
data class HubRecent(
    val title: String,
    val icon: ImageVector,
    val route: Any?,
)

/** Estado de la pantalla del hub. */
data class HubUiState(
    val sections: List<HubSectionUi> = emptyList(),
    val statuses: Map<ToolId, HubToolStatus> = emptyMap(),
    /** Si al menos una herramienta tiene datos (para el pie discreto). */
    val hasAnyData: Boolean = false,
    /** Secciones marcadas con la estrella (reutiliza atajos y widget). */
    val favorites: List<Tool> = emptyList(),
    /** Las 5 últimas acciones guardadas en `tool_history`. */
    val recent: List<HubRecent> = emptyList(),
    /** Orden actual de las secciones, ya saneado. */
    val order: List<ToolId> = emptyList(),
    /** Secciones con herramientas para buscar, en orden por defecto. */
    val allTools: Map<ToolId, List<HubTool>> = emptyMap(),
    val totalTools: Int = 0,
)
