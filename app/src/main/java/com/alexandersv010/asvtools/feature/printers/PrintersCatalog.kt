package com.alexandersv010.asvtools.feature.printers

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Print
import androidx.compose.ui.graphics.vector.ImageVector
import com.alexandersv010.asvtools.R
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
 * Catálogo de «Impresoras 3D»: una entrada que abre la lista de impresoras, el
 * descubrimiento en la red local y el monitor de cada una.
 */
object PrintersCatalog {

    val tools: List<PrinterTool> = listOf(
        PrinterTool(
            titleRes = R.string.tool_printer_monitor_title,
            descriptionRes = R.string.tool_printer_monitor_description,
            icon = Icons.Outlined.Print,
            route = PrinterListRoute,
        ),
    )
}
