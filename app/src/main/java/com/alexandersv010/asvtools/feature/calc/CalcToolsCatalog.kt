package com.alexandersv010.asvtools.feature.calc

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.ui.graphics.vector.ImageVector
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.tools.CatalogTool
import com.alexandersv010.asvtools.core.navigation.CalculatorRoute
import com.alexandersv010.asvtools.core.navigation.LightMeterRoute
import com.alexandersv010.asvtools.core.navigation.SoundMeterRoute

/** Identidad estable de cada herramienta de la sección. */
enum class CalcToolId {
    CALCULATOR,
    SOUND_LEVEL,
    LIGHT_METER,
}

/**
 * Una herramienta de «Cálculo y medición».
 *
 * [route] es null mientras no exista: la tarjeta se pinta atenuada como
 * «Próximamente» y no navega a una pantalla vacía.
 */
data class CalcTool(
    val id: CalcToolId,
    @StringRes override val titleRes: Int,
    @StringRes override val descriptionRes: Int,
    override val icon: ImageVector,
    override val route: Any? = null,
) : CatalogTool {
    val isAvailable: Boolean get() = route != null
}

/** Grupo de herramientas con su título visible. */
data class CalcToolsGroup(
    @StringRes val titleRes: Int,
    val tools: List<CalcTool>,
)

/**
 * Catálogo de «Cálculo y medición».
 *
 * Las tres herramientas están disponibles: calculadora, sonómetro y medidor
 * de luz. El generador de tonos vive ahora en la sección «Audio».
 */
object CalcToolsCatalog {

    val groups: List<CalcToolsGroup> = listOf(
        CalcToolsGroup(
            titleRes = R.string.calc_tools_group_calculators,
            tools = listOf(
                CalcTool(
                    id = CalcToolId.CALCULATOR,
                    titleRes = R.string.calc_tool_calculator_title,
                    descriptionRes = R.string.calc_tool_calculator_description,
                    icon = Icons.Outlined.Calculate,
                    route = CalculatorRoute,
                ),
            ),
        ),
        CalcToolsGroup(
            titleRes = R.string.calc_tools_group_sensors,
            tools = listOf(
                CalcTool(
                    id = CalcToolId.SOUND_LEVEL,
                    titleRes = R.string.calc_tool_sound_level_title,
                    descriptionRes = R.string.calc_tool_sound_level_description,
                    icon = Icons.Outlined.GraphicEq,
                    route = SoundMeterRoute,
                ),
                CalcTool(
                    id = CalcToolId.LIGHT_METER,
                    titleRes = R.string.calc_tool_light_meter_title,
                    descriptionRes = R.string.calc_tool_light_meter_description,
                    icon = Icons.Outlined.LightMode,
                    route = LightMeterRoute,
                ),
            ),
        ),
    )
}
