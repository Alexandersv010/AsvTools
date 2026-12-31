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

/** Una sección del hub con su entrada en el registro. */
data class HubSectionUi(
    val section: HubSection,
    val tool: Tool,
)

/** Una herramienta abierta hace poco, guardada para «Sigue donde lo dejaste». */
data class HubRecent(
    val key: String,
    @androidx.annotation.StringRes val titleRes: Int,
    @androidx.annotation.StringRes val sectionTitleRes: Int,
    val icon: ImageVector,
    val route: Any?,
    val openedAt: Long,
)

/** Una herramienta marcada como favorita en el hub. */
data class HubFavoriteTool(
    val key: String,
    val tool: HubTool,
    val sectionId: ToolId,
)

/** Estado de la pantalla del hub. */
data class HubUiState(
    val sections: List<HubSectionUi> = emptyList(),
    val statuses: Map<ToolId, HubToolStatus> = emptyMap(),
    /** Si al menos una herramienta tiene datos (para el pie discreto). */
    val hasAnyData: Boolean = false,
    /** Herramientas favoritas, de la más antigua a la más nueva (máximo 4). */
    val favorites: List<HubFavoriteTool> = emptyList(),
    /** Las 3 últimas herramientas abiertas (persistente), de la más reciente a la más antigua. */
    val recent: List<HubRecent> = emptyList(),
    /** Orden actual de las secciones, ya saneado. */
    val order: List<ToolId> = emptyList(),
    /** Secciones con herramientas para buscar, en orden por defecto. */
    val allTools: Map<ToolId, List<HubTool>> = emptyMap(),
    val totalTools: Int = 0,
)
