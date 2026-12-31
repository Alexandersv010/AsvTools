package com.alexandersv010.asvtools.feature.codes

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.ViewWeek
import androidx.compose.ui.graphics.vector.ImageVector
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.tools.CatalogTool
import com.alexandersv010.asvtools.core.navigation.BarcodeGeneratorRoute
import com.alexandersv010.asvtools.core.navigation.CodesGeneratorRoute
import com.alexandersv010.asvtools.core.navigation.CodesMultiScanRoute
import com.alexandersv010.asvtools.core.navigation.CodesScannerRoute

/** Identidad estable de cada herramienta de la sección Códigos. */
enum class CodesToolId {
    SCANNER,
    MULTI_SCANNER,
    GENERATOR,
    BARCODE_GENERATOR,
}

/**
 * Una herramienta de Códigos.
 *
 * [route] es null mientras no exista: la tarjeta se pinta atenuada como
 * «Próximamente» y no navega a una pantalla vacía.
 */
data class CodesTool(
    val id: CodesToolId,
    @StringRes override val titleRes: Int,
    @StringRes override val descriptionRes: Int,
    override val icon: ImageVector,
    override val route: Any? = null,
) : CatalogTool {
    val isAvailable: Boolean get() = route != null
}

/**
 * Catálogo de la sección «Códigos».
 *
 * El lector y el generador están disponibles.
 */
object CodesToolsCatalog {

    val tools: List<CodesTool> = listOf(
        CodesTool(
            id = CodesToolId.SCANNER,
            titleRes = R.string.tool_codes_scanner_title,
            descriptionRes = R.string.tool_codes_scanner_description,
            icon = Icons.Outlined.QrCodeScanner,
            route = CodesScannerRoute,
        ),
        CodesTool(
            id = CodesToolId.MULTI_SCANNER,
            titleRes = R.string.tool_codes_multi_title,
            descriptionRes = R.string.tool_codes_multi_description,
            icon = Icons.Outlined.QrCodeScanner,
            route = CodesMultiScanRoute,
        ),
        CodesTool(
            id = CodesToolId.GENERATOR,
            titleRes = R.string.tool_codes_generator_title,
            descriptionRes = R.string.tool_codes_generator_description,
            icon = Icons.Outlined.QrCode2,
            route = CodesGeneratorRoute(),
        ),
        CodesTool(
            id = CodesToolId.BARCODE_GENERATOR,
            titleRes = R.string.tool_codes_barcode_title,
            descriptionRes = R.string.tool_codes_barcode_description,
            icon = Icons.Outlined.ViewWeek,
            route = BarcodeGeneratorRoute,
        ),
    )
}
