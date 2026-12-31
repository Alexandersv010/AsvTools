package com.alexandersv010.asvtools.feature.printers

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Print
import androidx.compose.ui.graphics.vector.ImageVector
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.navigation.FilamentSpoolsRoute
import com.alexandersv010.asvtools.core.navigation.GcodeAnalyzerRoute
import com.alexandersv010.asvtools.core.navigation.PrintCostRoute
import com.alexandersv010.asvtools.core.navigation.PrinterListRoute
import com.alexandersv010.asvtools.core.tools.CatalogTool

/** Una herramienta de la sección «Impresoras 3D». */
data class PrinterTool(
    override val titleRes: Int,
    override val descriptionRes: Int,
    override val icon: ImageVector,
    override val route: Any,
) : CatalogTool

/**
 * Catálogo de «Impresoras 3D»: monitor local, analizador de G-code,
 * calculadora de coste y QR de WiFi de la placa.
 */
object PrintersCatalog {

    val tools: List<PrinterTool> = listOf(
        PrinterTool(
            titleRes = R.string.tool_printer_monitor_title,
            descriptionRes = R.string.tool_printer_monitor_description,
            icon = Icons.Outlined.Print,
            route = PrinterListRoute,
        ),
        PrinterTool(
            titleRes = R.string.tool_gcode_title,
            descriptionRes = R.string.tool_gcode_description,
            icon = Icons.Outlined.Description,
            route = GcodeAnalyzerRoute,
        ),
        PrinterTool(
            titleRes = R.string.tool_cost_title,
            descriptionRes = R.string.tool_cost_description,
            icon = Icons.Outlined.Calculate,
            route = PrintCostRoute(),
        ),
        PrinterTool(
            titleRes = R.string.tool_filament_spools_title,
            descriptionRes = R.string.tool_filament_spools_description,
            icon = Icons.Outlined.Inventory2,
            route = FilamentSpoolsRoute,
        ),
    )
}
