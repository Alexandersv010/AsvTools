package com.alexandersv010.asvtools.feature.texttools

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Article
import androidx.compose.material.icons.outlined.AutoFixHigh
import androidx.compose.material.icons.outlined.DataObject
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Numbers
import androidx.compose.material.icons.outlined.Password
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.ui.graphics.vector.ImageVector
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.tools.CatalogGroup
import com.alexandersv010.asvtools.core.tools.CatalogTool
import com.alexandersv010.asvtools.core.navigation.TextCodecRoute
import com.alexandersv010.asvtools.core.navigation.TextConverterRoute
import com.alexandersv010.asvtools.core.navigation.TextDataConverterRoute
import com.alexandersv010.asvtools.core.navigation.TextCounterRoute
import com.alexandersv010.asvtools.core.navigation.TextHashRoute
import com.alexandersv010.asvtools.core.navigation.TextJsonRoute
import com.alexandersv010.asvtools.core.navigation.TextJwtRoute
import com.alexandersv010.asvtools.core.navigation.TextLoremRoute
import com.alexandersv010.asvtools.core.navigation.TextPasswordRoute
import com.alexandersv010.asvtools.core.navigation.TextUuidRoute

enum class TextToolId {
    CODEC,
    HASH,
    JWT,
    JSON,
    PASSWORD,
    UUID,
    LOREM,
    COUNTER,
    CONVERTER,
    DATA_CONVERTER,
}

data class TextTool(
    val id: TextToolId,
    @StringRes override val titleRes: Int,
    @StringRes override val descriptionRes: Int,
    override val icon: ImageVector,
    override val route: Any,
) : CatalogTool

/** Grupo de herramientas de «Texto y datos». */
data class TextToolsGroup(
    @StringRes override val titleRes: Int,
    override val tools: List<TextTool>,
) : CatalogGroup

/** Catálogo de «Texto y datos»: diez utilidades locales, sin permisos. */
object TextToolsCatalog {

    val groups: List<TextToolsGroup> = listOf(
        TextToolsGroup(
            titleRes = R.string.text_tools_group_text,
            tools = listOf(
                TextTool(
                    id = TextToolId.CODEC,
                    titleRes = R.string.text_tools_codec_title,
                    descriptionRes = R.string.text_tools_codec_description,
                    icon = Icons.Outlined.SwapVert,
                    route = TextCodecRoute,
                ),
                TextTool(
                    id = TextToolId.HASH,
                    titleRes = R.string.text_tools_hash_title,
                    descriptionRes = R.string.text_tools_hash_description,
                    icon = Icons.Outlined.Tag,
                    route = TextHashRoute,
                ),
                TextTool(
                    id = TextToolId.JWT,
                    titleRes = R.string.text_tools_jwt_title,
                    descriptionRes = R.string.text_tools_jwt_description,
                    icon = Icons.Outlined.Key,
                    route = TextJwtRoute,
                ),
                TextTool(
                    id = TextToolId.JSON,
                    titleRes = R.string.text_tools_json_title,
                    descriptionRes = R.string.text_tools_json_description,
                    icon = Icons.Outlined.DataObject,
                    route = TextJsonRoute,
                ),
                TextTool(
                    id = TextToolId.CONVERTER,
                    titleRes = R.string.text_tools_converter_title,
                    descriptionRes = R.string.text_tools_converter_description,
                    icon = Icons.Outlined.AutoFixHigh,
                    route = TextConverterRoute,
                ),
            ),
        ),
        TextToolsGroup(
            titleRes = R.string.text_tools_group_generators,
            tools = listOf(
                TextTool(
                    id = TextToolId.PASSWORD,
                    titleRes = R.string.text_tools_password_title,
                    descriptionRes = R.string.text_tools_password_description,
                    icon = Icons.Outlined.Password,
                    route = TextPasswordRoute,
                ),
                TextTool(
                    id = TextToolId.UUID,
                    titleRes = R.string.text_tools_uuid_title,
                    descriptionRes = R.string.text_tools_uuid_description,
                    icon = Icons.Outlined.Fingerprint,
                    route = TextUuidRoute,
                ),
                TextTool(
                    id = TextToolId.LOREM,
                    titleRes = R.string.text_tools_lorem_title,
                    descriptionRes = R.string.text_tools_lorem_description,
                    icon = Icons.Outlined.Article,
                    route = TextLoremRoute,
                ),
            ),
        ),
        TextToolsGroup(
            titleRes = R.string.text_tools_group_analysis,
            tools = listOf(
                TextTool(
                    id = TextToolId.COUNTER,
                    titleRes = R.string.text_tools_counter_title,
                    descriptionRes = R.string.text_tools_counter_description,
                    icon = Icons.Outlined.Numbers,
                    route = TextCounterRoute,
                ),
                TextTool(
                    id = TextToolId.DATA_CONVERTER,
                    titleRes = R.string.tool_data_converter_title,
                    descriptionRes = R.string.tool_data_converter_description,
                    icon = Icons.Outlined.DataObject,
                    route = TextDataConverterRoute,
                ),
            ),
        ),
    )

    val tools: List<TextTool> = groups.flatMap { group -> group.tools }
}
