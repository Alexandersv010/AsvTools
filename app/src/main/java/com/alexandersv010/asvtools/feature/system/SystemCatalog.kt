package com.alexandersv010.asvtools.feature.system

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.ui.graphics.vector.ImageVector
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.tools.CatalogGroup
import com.alexandersv010.asvtools.core.tools.CatalogTool
import com.alexandersv010.asvtools.core.navigation.BatteryAlertsRoute
import com.alexandersv010.asvtools.core.navigation.ChargingDiagnosticRoute
import com.alexandersv010.asvtools.core.navigation.ChargingHistoryRoute
import com.alexandersv010.asvtools.core.navigation.GlobalHistoryRoute
import com.alexandersv010.asvtools.core.navigation.ScreenTestRoute
import com.alexandersv010.asvtools.core.navigation.ShortcutsWidgetRoute
import com.alexandersv010.asvtools.core.navigation.StorageAnalyzerRoute

/** Identidad estable de cada herramienta de la sección. */
enum class SystemToolId {
    CHARGING,
    CHARGING_HISTORY,
    BATTERY_ALERTS,
    SCREEN_TEST,
    STORAGE,
    SHORTCUTS,
    HISTORY,
}

/** Una herramienta de «Batería y sistema». */
data class SystemTool(
    val id: SystemToolId,
    @StringRes override val titleRes: Int,
    @StringRes override val descriptionRes: Int,
    override val icon: ImageVector,
    override val route: Any? = null,
) : CatalogTool {
    val isAvailable: Boolean get() = route != null
}

/** Grupo de herramientas con su título visible. */
data class SystemToolGroup(
    @StringRes override val titleRes: Int,
    override val tools: List<SystemTool>,
) : CatalogGroup

/**
 * Catálogo de «Batería y sistema».
 *
 * Dos grupos: energía y pantalla, y acceso rápido con el historial global. Las
 * cuatro herramientas están disponibles sin permisos especiales.
 */
object SystemCatalog {

    val groups: List<SystemToolGroup> = listOf(
        SystemToolGroup(
            titleRes = R.string.system_tools_group_device,
            tools = listOf(
                SystemTool(
                    id = SystemToolId.CHARGING,
                    titleRes = R.string.system_tool_charging_title,
                    descriptionRes = R.string.system_tool_charging_description,
                    icon = Icons.Outlined.BatteryChargingFull,
                    route = ChargingDiagnosticRoute,
                ),
                SystemTool(
                    id = SystemToolId.CHARGING_HISTORY,
                    titleRes = R.string.tool_charging_history_title,
                    descriptionRes = R.string.tool_charging_history_description,
                    icon = Icons.Outlined.BarChart,
                    route = ChargingHistoryRoute,
                ),
                SystemTool(
                    id = SystemToolId.BATTERY_ALERTS,
                    titleRes = R.string.tool_battery_alerts_title,
                    descriptionRes = R.string.tool_battery_alerts_description,
                    icon = Icons.Outlined.BatteryAlert,
                    route = BatteryAlertsRoute,
                ),
            ),
        ),
        SystemToolGroup(
            titleRes = R.string.system_tools_group_access,
            tools = listOf(
                SystemTool(
                    id = SystemToolId.SCREEN_TEST,
                    titleRes = R.string.system_tool_screen_test_title,
                    descriptionRes = R.string.system_tool_screen_test_description,
                    icon = Icons.Outlined.PhoneAndroid,
                    route = ScreenTestRoute,
                ),
                SystemTool(
                    id = SystemToolId.STORAGE,
                    titleRes = R.string.tool_system_storage_title,
                    descriptionRes = R.string.tool_system_storage_description,
                    icon = Icons.Outlined.Storage,
                    route = StorageAnalyzerRoute,
                ),
                SystemTool(
                    id = SystemToolId.SHORTCUTS,
                    titleRes = R.string.system_tool_shortcuts_title,
                    descriptionRes = R.string.system_tool_shortcuts_description,
                    icon = Icons.Outlined.Star,
                    route = ShortcutsWidgetRoute,
                ),
                SystemTool(
                    id = SystemToolId.HISTORY,
                    titleRes = R.string.system_tool_history_title,
                    descriptionRes = R.string.system_tool_history_description,
                    icon = Icons.Outlined.History,
                    route = GlobalHistoryRoute,
                ),
            ),
        ),
    )
}
