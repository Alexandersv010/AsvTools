package com.alexandersv010.asvtools.feature.utilities

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.StickyNote2
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.WifiTethering
import androidx.compose.ui.graphics.vector.ImageVector
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.navigation.BackupRoute
import com.alexandersv010.asvtools.core.navigation.DashboardRoute
import com.alexandersv010.asvtools.core.navigation.DuplicateFinderRoute
import com.alexandersv010.asvtools.core.navigation.QrAlarmRoute
import com.alexandersv010.asvtools.core.navigation.QuickNotesRoute
import com.alexandersv010.asvtools.core.navigation.WorkshopTablesRoute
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
 * Catálogo de «Utilidades»: las cinco herramientas de esta versión.
 *
 * El cuadro de mando se abre desde el botón de la barra del hub, la copia de
 * seguridad cifra todo en un archivo local, las notas guardan texto con
 * etiquetas, el mapa de calor pinta la señal medida en una cuadrícula y los
 * duplicados comparan tamaño y SHA-256 en carpetas elegidas con el selector.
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
        UtilityTool(
            titleRes = R.string.tool_duplicates_title,
            descriptionRes = R.string.tool_duplicates_description,
            icon = Icons.Outlined.ContentCopy,
            route = DuplicateFinderRoute,
        ),
        UtilityTool(
            titleRes = R.string.tool_workshop_title,
            descriptionRes = R.string.tool_workshop_description,
            icon = Icons.Outlined.Build,
            route = WorkshopTablesRoute,
        ),
        UtilityTool(
            titleRes = R.string.tool_alarm_title,
            descriptionRes = R.string.tool_alarm_description,
            icon = Icons.Outlined.Alarm,
            route = QrAlarmRoute,
        ),
    )
}
