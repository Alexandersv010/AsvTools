package com.alexandersv010.asvtools.core.tools

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.vector.ImageVector

/**
 * Una herramienta del hub.
 *
 * Todo lo que el hub necesita para pintar su tarjeta está aquí: el identificador,
 * los textos (como recursos para traducirlos), el icono y la ruta de navegación.
 * Añadir una herramienta nueva empieza por una entrada más en [ToolRegistry].
 */
data class Tool(
    val id: ToolId,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val icon: ImageVector,
    val route: Any,
)

/** Identificadores estables de las herramientas (no dependen del texto visible). */
enum class ToolId {
    NETWORK_TOOLS,
    NFC,
    CODES,
    TEXT_TOOLS,
    BLUETOOTH,
    COMPASS,
    IMAGES_PRIVACY,
    CALC_MEASURE,
    MAPS_GPS,
    SENSORS,
    AUDIO,
    SYSTEM,
    DOCUMENTS,
    DEVICE,
    CLIENTS,
    HEALTH,
    SECURITY,
    UTILITIES,
    PRINTERS,
    STLS,
}
