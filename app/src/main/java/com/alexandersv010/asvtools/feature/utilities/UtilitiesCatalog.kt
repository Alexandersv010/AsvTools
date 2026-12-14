package com.alexandersv010.asvtools.feature.utilities

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.StickyNote2
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.WifiTethering
import androidx.compose.ui.graphics.vector.ImageVector
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.navigation.BackupRoute
import com.alexandersv010.asvtools.core.navigation.DashboardRoute
import com.alexandersv010.asvtools.core.navigation.QuickNotesRoute
import com.alexandersv010.asvtools.core.navigation.WifiHeatmapRoute
import com.alexandersv010.asvtools.core.tools.CatalogTool

/** Una herramienta de la sección «Utilidades». */
data class UtilityTool(
    override val titleRes: Int,
    override val descriptionRes: Int,
    override val icon: ImageVector,
    override val route: Any,
) : CatalogTool

/**
 * Catálogo de «Utilidades»: las cuatro herramientas de esta versión.
 *
 * El cuadro de mando abre al arrancar (se puede apagar en Ajustes), la copia
 * de seguridad cifra todo en un archivo local, las notas guardan texto con
 * etiquetas y el mapa de calor pinta la señal medida en una cuadrícula.
 */
object UtilitiesCatalog {

    val tools: List<UtilityTool> = listOf(
        UtilityTool(
            titleRes = R.string.tool_dashboard_title,
            descriptionRes = R.string.tool_dashboard_description,
            icon = Icons.Outlined.Dashboard,
            route = DashboardRoute,
        ),
        UtilityTool(
            titleRes = R.string.tool_backup_title,
            descriptionRes = R.string.tool_backup_description,
            icon = Icons.Outlined.Backup,
            route = BackupRoute,
        ),
        UtilityTool(
            titleRes = R.string.tool_notes_title,
            descriptionRes = R.string.tool_notes_description,
            icon = Icons.AutoMirrored.Outlined.StickyNote2,
            route = QuickNotesRoute,
        ),
        UtilityTool(
            titleRes = R.string.tool_heatmap_title,
            descriptionRes = R.string.tool_heatmap_description,
            icon = Icons.Outlined.WifiTethering,
            route = WifiHeatmapRoute,
        ),
    )
}
