package com.alexandersv010.asvtools.feature.compass

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.tools.CatalogTool
import com.alexandersv010.asvtools.core.navigation.CompassRoute
import com.alexandersv010.asvtools.core.navigation.RouteTrackerRoute
import com.alexandersv010.asvtools.core.navigation.SunMoonRoute

/** Identidad estable de cada herramienta de la sección Brújula y ruta. */
enum class CompassToolId {
    COMPASS,
    SUN_MOON,
    ROUTE_TRACKER,
}

/**
 * Una herramienta de la sección.
 *
 * [route] es null mientras no exista: la tarjeta se pinta atenuada como
 * «Próximamente» y no navega a una pantalla vacía.
 */
data class CompassTool(
    val id: CompassToolId,
    @StringRes override val titleRes: Int,
    @StringRes override val descriptionRes: Int,
    override val icon: ImageVector,
    override val route: Any? = null,
) : CatalogTool {
    val isAvailable: Boolean get() = route != null
}

/** Grupo de herramientas con su título visible. */
data class CompassToolsGroup(
    @StringRes val titleRes: Int,
    val tools: List<CompassTool>,
)

/**
 * Catálogo de «Brújula y ruta».
 *
 * La brújula y el rastreador de ruta están disponibles en esta versión.
 */
object CompassToolsCatalog {

    val groups: List<CompassToolsGroup> = listOf(
        CompassToolsGroup(
            titleRes = R.string.compass_tools_group_orientation,
            tools = listOf(
                CompassTool(
                    id = CompassToolId.COMPASS,
                    titleRes = R.string.compass_tool_compass_title,
                    descriptionRes = R.string.compass_tool_compass_description,
                    icon = Icons.Outlined.Explore,
                    route = CompassRoute,
                ),
                CompassTool(
                    id = CompassToolId.SUN_MOON,
                    titleRes = R.string.compass_tool_sunmoon_title,
                    descriptionRes = R.string.compass_tool_sunmoon_description,
                    icon = Icons.Outlined.WbSunny,
                    route = SunMoonRoute,
                ),
            ),
        ),
        CompassToolsGroup(
            titleRes = R.string.compass_tools_group_routes,
            tools = listOf(
                CompassTool(
                    id = CompassToolId.ROUTE_TRACKER,
                    titleRes = R.string.compass_tool_route_title,
                    descriptionRes = R.string.compass_tool_route_description,
                    icon = Icons.Outlined.Route,
                    route = RouteTrackerRoute,
                ),
            ),
        ),
    )
}
