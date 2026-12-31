package com.alexandersv010.asvtools.feature.stl

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.ContentCut
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.OpenWith
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.ui.graphics.vector.ImageVector
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.navigation.StlConvertRoute
import com.alexandersv010.asvtools.core.navigation.StlCutRoute
import com.alexandersv010.asvtools.core.navigation.StlImageRoute
import com.alexandersv010.asvtools.core.navigation.StlParametricRoute
import com.alexandersv010.asvtools.core.navigation.StlQrRoute
import com.alexandersv010.asvtools.core.navigation.StlRepairRoute
import com.alexandersv010.asvtools.core.navigation.StlTextRoute
import com.alexandersv010.asvtools.core.navigation.StlTransformRoute
import com.alexandersv010.asvtools.core.navigation.StlViewerRoute
import com.alexandersv010.asvtools.core.tools.CatalogGroup
import com.alexandersv010.asvtools.core.tools.CatalogTool

/** Herramientas de la sección «STL y modelos». */
enum class StlTool(
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    @StringRes val introRes: Int,
) {
    VIEWER(
        titleRes = R.string.tool_stl_viewer_title,
        descriptionRes = R.string.tool_stl_viewer_description,
        introRes = R.string.stl_intro_viewer,
    ),
    REPAIR(
        titleRes = R.string.tool_stl_repair_title,
        descriptionRes = R.string.tool_stl_repair_description,
        introRes = R.string.stl_intro_repair,
    ),
    TRANSFORM(
        titleRes = R.string.tool_stl_transform_title,
        descriptionRes = R.string.tool_stl_transform_description,
        introRes = R.string.stl_intro_transform,
    ),
    CUT(
        titleRes = R.string.tool_stl_cut_title,
        descriptionRes = R.string.tool_stl_cut_description,
        introRes = R.string.stl_intro_cut,
    ),
    CONVERT(
        titleRes = R.string.tool_stl_convert_title,
        descriptionRes = R.string.tool_stl_convert_description,
        introRes = R.string.stl_intro_convert,
    ),
}

data class StlToolEntry(
    @StringRes override val titleRes: Int,
    @StringRes override val descriptionRes: Int,
    override val icon: ImageVector,
    override val route: Any,
    val tool: StlTool? = null,
) : CatalogTool

/** Grupo de herramientas de «STL y modelos». */
data class StlToolsGroup(
    @StringRes override val titleRes: Int,
    override val tools: List<StlToolEntry>,
) : CatalogGroup

object StlToolsCatalog {

    private val viewer = StlToolEntry(
        titleRes = R.string.tool_stl_viewer_title,
        descriptionRes = R.string.tool_stl_viewer_description,
        icon = Icons.Outlined.ViewInAr,
        route = StlViewerRoute,
        tool = StlTool.VIEWER,
    )
    private val repair = StlToolEntry(
        titleRes = R.string.tool_stl_repair_title,
        descriptionRes = R.string.tool_stl_repair_description,
        icon = Icons.Outlined.Build,
        route = StlRepairRoute,
        tool = StlTool.REPAIR,
    )
    private val transform = StlToolEntry(
        titleRes = R.string.tool_stl_transform_title,
        descriptionRes = R.string.tool_stl_transform_description,
        icon = Icons.Outlined.OpenWith,
        route = StlTransformRoute,
        tool = StlTool.TRANSFORM,
    )
    private val cut = StlToolEntry(
        titleRes = R.string.tool_stl_cut_title,
        descriptionRes = R.string.tool_stl_cut_description,
        icon = Icons.Outlined.ContentCut,
        route = StlCutRoute,
        tool = StlTool.CUT,
    )
    private val convert = StlToolEntry(
        titleRes = R.string.tool_stl_convert_title,
        descriptionRes = R.string.tool_stl_convert_description,
        icon = Icons.Outlined.SwapHoriz,
        route = StlConvertRoute,
        tool = StlTool.CONVERT,
    )
    private val fromImage = StlToolEntry(
        titleRes = R.string.tool_stl_image_title,
        descriptionRes = R.string.tool_stl_image_description,
        icon = Icons.Outlined.Image,
        route = StlImageRoute,
    )
    private val fromText = StlToolEntry(
        titleRes = R.string.tool_stl_text_title,
        descriptionRes = R.string.tool_stl_text_description,
        icon = Icons.Outlined.TextFields,
        route = StlTextRoute,
    )
    private val fromQr = StlToolEntry(
        titleRes = R.string.tool_stl_qr_title,
        descriptionRes = R.string.tool_stl_qr_description,
        icon = Icons.Outlined.QrCode2,
        route = StlQrRoute,
    )
    private val parametric = StlToolEntry(
        titleRes = R.string.tool_stl_parametric_title,
        descriptionRes = R.string.tool_stl_parametric_description,
        icon = Icons.Outlined.Category,
        route = StlParametricRoute,
    )

    val groups: List<StlToolsGroup> = listOf(
        StlToolsGroup(
            titleRes = R.string.stl_tools_group_view,
            tools = listOf(viewer, repair),
        ),
        StlToolsGroup(
            titleRes = R.string.stl_tools_group_transform,
            tools = listOf(transform, cut, convert),
        ),
        StlToolsGroup(
            titleRes = R.string.stl_tools_group_create,
            tools = listOf(fromImage, fromText, fromQr, parametric),
        ),
    )

    val tools: List<StlToolEntry> = groups.flatMap { group -> group.tools }
}
