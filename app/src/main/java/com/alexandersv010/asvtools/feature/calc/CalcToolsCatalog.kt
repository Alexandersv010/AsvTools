package com.alexandersv010.asvtools.feature.calc

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.ui.graphics.vector.ImageVector
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.tools.CatalogTool
import com.alexandersv010.asvtools.core.navigation.CalculatorRoute
import com.alexandersv010.asvtools.core.navigation.FinanceCalcRoute
import com.alexandersv010.asvtools.core.navigation.LightMeterRoute
import com.alexandersv010.asvtools.core.navigation.MaterialsCalcRoute
import com.alexandersv010.asvtools.core.navigation.PeriodicTableRoute
import com.alexandersv010.asvtools.core.navigation.RfCalcRoute
import com.alexandersv010.asvtools.core.navigation.RulerRoute
import com.alexandersv010.asvtools.core.navigation.SoundMeterRoute
import com.alexandersv010.asvtools.core.navigation.StatisticsRoute

/** Identidad estable de cada herramienta de la sección. */
enum class CalcToolId {
    CALCULATOR,
    FINANCE,
    RF_CALC,
    MATERIALS,
    PERIODIC_TABLE,
    STATISTICS,
    SOUND_LEVEL,
    LIGHT_METER,
    RULER,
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
                CalcTool(
                    id = CalcToolId.FINANCE,
                    titleRes = R.string.tool_finance_title,
                    descriptionRes = R.string.tool_finance_description,
                    icon = Icons.Outlined.Savings,
                    route = FinanceCalcRoute,
                ),
                CalcTool(
                    id = CalcToolId.RF_CALC,
                    titleRes = R.string.tool_rf_calc_title,
                    descriptionRes = R.string.tool_rf_calc_description,
                    icon = Icons.Outlined.Memory,
                    route = RfCalcRoute,
                ),
                CalcTool(
                    id = CalcToolId.MATERIALS,
                    titleRes = R.string.tool_materials_title,
                    descriptionRes = R.string.tool_materials_description,
                    icon = Icons.Outlined.Build,
                    route = MaterialsCalcRoute,
                ),
                CalcTool(
                    id = CalcToolId.PERIODIC_TABLE,
                    titleRes = R.string.tool_periodic_title,
                    descriptionRes = R.string.tool_periodic_description,
                    icon = Icons.Outlined.Science,
                    route = PeriodicTableRoute,
                ),
                CalcTool(
                    id = CalcToolId.STATISTICS,
                    titleRes = R.string.tool_statistics_title,
                    descriptionRes = R.string.tool_statistics_description,
                    icon = Icons.Outlined.BarChart,
                    route = StatisticsRoute,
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
                CalcTool(
                    id = CalcToolId.RULER,
                    titleRes = R.string.calc_tool_ruler_title,
                    descriptionRes = R.string.calc_tool_ruler_description,
                    icon = Icons.Outlined.Straighten,
                    route = RulerRoute,
                ),
            ),
        ),
    )
}
