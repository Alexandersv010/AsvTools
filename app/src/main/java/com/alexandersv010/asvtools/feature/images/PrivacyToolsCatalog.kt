package com.alexandersv010.asvtools.feature.images

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material.icons.outlined.PhotoSizeSelectLarge
import androidx.compose.ui.graphics.vector.ImageVector
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.navigation.ImageCompressRoute
import com.alexandersv010.asvtools.core.navigation.ImageMetadataRoute

/** Identidad estable de cada herramienta de la sección. */
enum class PrivacyToolId {
    METADATA_CLEANER,
    COMPRESSOR,
}

/** Una herramienta de «Imágenes y privacidad». */
data class PrivacyTool(
    val id: PrivacyToolId,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val icon: ImageVector,
    val route: Any,
)

/** Grupo de herramientas con su título visible. */
data class PrivacyToolsGroup(
    @StringRes val titleRes: Int,
    val tools: List<PrivacyTool>,
)

/**
 * Catálogo de «Imágenes y privacidad».
 *
 * Las dos herramientas de esta pieza están activas: limpiar metadatos y
 * redimensionar/comprimir. Todo el trabajo ocurre en el dispositivo.
 */
object PrivacyToolsCatalog {

    val groups: List<PrivacyToolsGroup> = listOf(
        PrivacyToolsGroup(
            titleRes = R.string.images_tools_group_metadata,
            tools = listOf(
                PrivacyTool(
                    id = PrivacyToolId.METADATA_CLEANER,
                    titleRes = R.string.images_tool_metadata_title,
                    descriptionRes = R.string.images_tool_metadata_description,
                    icon = Icons.Outlined.LocationOff,
                    route = ImageMetadataRoute(),
                ),
            ),
        ),
        PrivacyToolsGroup(
            titleRes = R.string.images_tools_group_size,
            tools = listOf(
                PrivacyTool(
                    id = PrivacyToolId.COMPRESSOR,
                    titleRes = R.string.images_tool_compress_title,
                    descriptionRes = R.string.images_tool_compress_description,
                    icon = Icons.Outlined.PhotoSizeSelectLarge,
                    route = ImageCompressRoute(),
                ),
            ),
        ),
    )
}
