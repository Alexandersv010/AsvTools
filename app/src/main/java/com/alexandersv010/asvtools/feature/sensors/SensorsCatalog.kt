package com.alexandersv010.asvtools.feature.sensors

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.Height
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.ui.graphics.vector.ImageVector
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.tools.CatalogTool
import com.alexandersv010.asvtools.core.navigation.AltimeterRoute
import com.alexandersv010.asvtools.core.navigation.BubbleLevelRoute
import com.alexandersv010.asvtools.core.navigation.MetalDetectorRoute
import com.alexandersv010.asvtools.core.navigation.SpeedometerRoute
import com.alexandersv010.asvtools.core.navigation.TunerRoute

/** Identidad estable de cada herramienta de la sección. */
enum class SensorsToolId {
    BUBBLE_LEVEL,
    METAL_DETECTOR,
    ALTIMETER,
    SPEEDOMETER,
    TUNER,
}

/**
 * Una herramienta de «Sensores».
 *
 * [route] es null mientras no exista: la tarjeta se pinta atenuada como
 * «Próximamente» y no navega a una pantalla vacía.
 */
data class SensorsTool(
    val id: SensorsToolId,
    @StringRes override val titleRes: Int,
    @StringRes override val descriptionRes: Int,
    override val icon: ImageVector,
    override val route: Any? = null,
) : CatalogTool {
    val isAvailable: Boolean get() = route != null
}

/** Grupo de herramientas con su título visible. */
data class SensorsToolGroup(
    @StringRes val titleRes: Int,
    val tools: List<SensorsTool>,
)

/**
 * Catálogo de «Sensores».
 *
 * En esta pieza solo el nivel de burbuja está disponible; el altímetro, el
 * velocímetro y el afinador se añadirán en las siguientes piezas de la 1.9.0.
 */
object SensorsCatalog {

    val groups: List<SensorsToolGroup> = listOf(
        SensorsToolGroup(
            titleRes = R.string.sensors_tools_group_motion,
            tools = listOf(
                SensorsTool(
                    id = SensorsToolId.BUBBLE_LEVEL,
                    titleRes = R.string.sensors_tool_bubble_title,
                    descriptionRes = R.string.sensors_tool_bubble_description,
                    icon = Icons.Outlined.CenterFocusStrong,
                    route = BubbleLevelRoute,
                ),
                SensorsTool(
                    id = SensorsToolId.METAL_DETECTOR,
                    titleRes = R.string.tool_metal_detector_title,
                    descriptionRes = R.string.tool_metal_detector_description,
                    icon = Icons.Outlined.Sensors,
                    route = MetalDetectorRoute,
                ),
                SensorsTool(
                    id = SensorsToolId.ALTIMETER,
                    titleRes = R.string.sensors_tool_altimeter_title,
                    descriptionRes = R.string.sensors_tool_altimeter_description,
                    icon = Icons.Outlined.Height,
                    route = AltimeterRoute,
                ),
                SensorsTool(
                    id = SensorsToolId.SPEEDOMETER,
                    titleRes = R.string.sensors_tool_speedometer_title,
                    descriptionRes = R.string.sensors_tool_speedometer_description,
                    icon = Icons.Outlined.Speed,
                    route = SpeedometerRoute,
                ),
                SensorsTool(
                    id = SensorsToolId.TUNER,
                    titleRes = R.string.sensors_tool_tuner_title,
                    descriptionRes = R.string.sensors_tool_tuner_description,
                    icon = Icons.Outlined.MusicNote,
                    route = TunerRoute,
                ),
            ),
        ),
    )
}
