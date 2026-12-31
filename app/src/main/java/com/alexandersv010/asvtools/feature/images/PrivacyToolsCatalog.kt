package com.alexandersv010.asvtools.feature.images

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Colorize
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material.icons.outlined.PhotoSizeSelectLarge
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Security
import androidx.compose.ui.graphics.vector.ImageVector
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.tools.CatalogTool
import com.alexandersv010.asvtools.core.navigation.EyedropperRoute
import com.alexandersv010.asvtools.core.navigation.ImageCompressRoute
import com.alexandersv010.asvtools.core.navigation.ImageHashRoute
import com.alexandersv010.asvtools.core.navigation.ImageMetadataRoute
import com.alexandersv010.asvtools.core.navigation.ImagesToPdfRoute
import com.alexandersv010.asvtools.core.navigation.PosterRoute
import com.alexandersv010.asvtools.core.navigation.TotpRoute

/** Identidad estable de cada herramienta de la sección. */
enum class PrivacyToolId {
    METADATA_CLEANER,
    COMPRESSOR,
    IMAGES_TO_PDF,
    HASH_COMPARISON,
    TOTP,
    EYEDROPPER,
    POSTER,
}

/** Una herramienta de «Imágenes y privacidad». */
data class PrivacyTool(
    val id: PrivacyToolId,
    @StringRes override val titleRes: Int,
    @StringRes override val descriptionRes: Int,
    override val icon: ImageVector,
    override val route: Any,
) : CatalogTool

/** Grupo de herramientas con su título visible. */
data class PrivacyToolsGroup(
    @StringRes val titleRes: Int,
    val tools: List<PrivacyTool>,
)

/**
 * Catálogo de «Imágenes y privacidad».
 *
 * Las cuatro herramientas están activas: limpiar metadatos, redimensionar y
 * comprimir, comparar archivos por hash y códigos 2FA. Todo el trabajo ocurre
 * en el dispositivo.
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
                PrivacyTool(
                    id = PrivacyToolId.IMAGES_TO_PDF,
                    titleRes = R.string.images_tool_pdf_title,
                    descriptionRes = R.string.images_tool_pdf_description,
                    icon = Icons.Outlined.PictureAsPdf,
                    route = ImagesToPdfRoute,
                ),
                PrivacyTool(
                    id = PrivacyToolId.POSTER,
                    titleRes = R.string.images_tool_poster_title,
                    descriptionRes = R.string.images_tool_poster_description,
                    icon = Icons.Outlined.GridView,
                    route = PosterRoute,
                ),
            ),
        ),
        PrivacyToolsGroup(
            titleRes = R.string.images_tools_group_integrity,
            tools = listOf(
                PrivacyTool(
                    id = PrivacyToolId.HASH_COMPARISON,
                    titleRes = R.string.images_tool_hash_title,
                    descriptionRes = R.string.images_tool_hash_description,
                    icon = Icons.Outlined.Fingerprint,
                    route = ImageHashRoute(),
                ),
            ),
        ),
        PrivacyToolsGroup(
            titleRes = R.string.images_tools_group_security,
            tools = listOf(
                PrivacyTool(
                    id = PrivacyToolId.TOTP,
                    titleRes = R.string.images_tool_totp_title,
                    descriptionRes = R.string.images_tool_totp_description,
                    icon = Icons.Outlined.Security,
                    route = TotpRoute,
                ),
            ),
        ),
        PrivacyToolsGroup(
            titleRes = R.string.images_tools_group_color,
            tools = listOf(
                PrivacyTool(
                    id = PrivacyToolId.EYEDROPPER,
                    titleRes = R.string.images_tool_eyedropper_title,
                    descriptionRes = R.string.images_tool_eyedropper_description,
                    icon = Icons.Outlined.Colorize,
                    route = EyedropperRoute,
                ),
            ),
        ),
    )
}
