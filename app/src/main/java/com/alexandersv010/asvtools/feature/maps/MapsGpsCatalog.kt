package com.alexandersv010.asvtools.feature.maps

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CropSquare
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Public
import androidx.compose.ui.graphics.vector.ImageVector
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.tools.CatalogTool
import com.alexandersv010.asvtools.core.navigation.CoordinateConverterRoute
import com.alexandersv010.asvtools.core.navigation.GpsAreaRoute
import com.alexandersv010.asvtools.core.navigation.MbTilesMapRoute
import com.alexandersv010.asvtools.core.navigation.OfflineMapRoute
import com.alexandersv010.asvtools.core.navigation.WaypointsRoute

/** Identidad estable de cada herramienta de la sección. */
enum class MapsToolId {
    COORDINATES,
    OFFLINE_MAP,
    MBTILES,
    GPS_AREA,
    WAYPOINTS,
}

/**
 * Una herramienta de «Mapas y GPS».
 *
 * [route] es null mientras no exista: la tarjeta se pinta atenuada como
 * «Próximamente» y no navega a una pantalla vacía.
 */
data class MapsTool(
    val id: MapsToolId,
    @StringRes override val titleRes: Int,
    @StringRes override val descriptionRes: Int,
    override val icon: ImageVector,
    override val route: Any? = null,
) : CatalogTool {
    val isAvailable: Boolean get() = route != null
}

/** Grupo de herramientas con su título visible. */
data class MapsToolsGroup(
    @StringRes val titleRes: Int,
    val tools: List<MapsTool>,
)

/**
 * Catálogo de «Mapas y GPS».
 *
 * El conversor, los waypoints y el mapa sin conexión ya están disponibles.
 */
object MapsGpsCatalog {

    val groups: List<MapsToolsGroup> = listOf(
        MapsToolsGroup(
            titleRes = R.string.maps_tools_group_coordinates,
            tools = listOf(
                MapsTool(
                    id = MapsToolId.COORDINATES,
                    titleRes = R.string.maps_tool_coordinates_title,
                    descriptionRes = R.string.maps_tool_coordinates_description,
                    icon = Icons.Outlined.Public,
                    route = CoordinateConverterRoute,
                ),
            ),
        ),
        MapsToolsGroup(
            titleRes = R.string.maps_tools_group_maps,
            tools = listOf(
                MapsTool(
                    id = MapsToolId.OFFLINE_MAP,
                    titleRes = R.string.maps_tool_offline_title,
                    descriptionRes = R.string.maps_tool_offline_description,
                    icon = Icons.Outlined.Map,
                    route = OfflineMapRoute,
                ),
                MapsTool(
                    id = MapsToolId.MBTILES,
                    titleRes = R.string.tool_mbtiles_title,
                    descriptionRes = R.string.tool_mbtiles_description,
                    icon = Icons.Outlined.Layers,
                    route = MbTilesMapRoute,
                ),
                MapsTool(
                    id = MapsToolId.GPS_AREA,
                    titleRes = R.string.maps_tool_area_title,
                    descriptionRes = R.string.maps_tool_area_description,
                    icon = Icons.Outlined.CropSquare,
                    route = GpsAreaRoute,
                ),
            ),
        ),
        MapsToolsGroup(
            titleRes = R.string.maps_tools_group_navigation,
            tools = listOf(
                MapsTool(
                    id = MapsToolId.WAYPOINTS,
                    titleRes = R.string.maps_tool_waypoints_title,
                    descriptionRes = R.string.maps_tool_waypoints_description,
                    icon = Icons.Outlined.Place,
                    route = WaypointsRoute,
                ),
            ),
        ),
    )
}
