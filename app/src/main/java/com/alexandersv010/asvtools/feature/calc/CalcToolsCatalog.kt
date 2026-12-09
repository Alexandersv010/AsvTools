package com.alexandersv010.asvtools.feature.calc

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.ui.graphics.vector.ImageVector
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.navigation.CalculatorRoute
import com.alexandersv010.asvtools.core.navigation.LightMeterRoute
import com.alexandersv010.asvtools.core.navigation.SoundMeterRoute
import com.alexandersv010.asvtools.core.navigation.ToneGeneratorRoute

/** Identidad estable de cada herramienta de la sección. */
enum class CalcToolId {
    CALCULATOR,
    SOUND_LEVEL,
    LIGHT_METER,
    TONE_GENERATOR,
}

/**
 * Una herramienta de «Cálculo y medición».
 *
 * [route] es null mientras no exista: la tarjeta se pinta atenuada como
 * «Próximamente» y no navega a una pantalla vacía.
 */
data class CalcTool(
    val id: CalcToolId,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val icon: ImageVector,
    val route: Any? = null,
) {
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
 * Las cuatro herramientas están disponibles: calculadora, sonómetro, medidor
 * de luz y generador de tonos, ruido y barridos.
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
        CalcToolsGroup(
            titleRes = R.string.calc_tools_group_audio,
            tools = listOf(
                CalcTool(
                    id = CalcToolId.TONE_GENERATOR,
                    titleRes = R.string.calc_tool_tone_title,
                    descriptionRes = R.string.calc_tool_tone_description,
                    icon = Icons.Outlined.MusicNote,
                    route = ToneGeneratorRoute,
                ),
            ),
        ),
    )
}
