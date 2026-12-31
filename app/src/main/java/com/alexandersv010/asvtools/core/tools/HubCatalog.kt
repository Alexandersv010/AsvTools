package com.alexandersv010.asvtools.core.tools

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.ui.graphics.vector.ImageVector
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.navigation.DocumentLibraryRoute
import com.alexandersv010.asvtools.core.navigation.DocumentScannerRoute
import com.alexandersv010.asvtools.core.navigation.PdfToolsRoute
import com.alexandersv010.asvtools.feature.audio.AudioCatalog
import com.alexandersv010.asvtools.feature.bluetooth.BtToolsCatalog
import com.alexandersv010.asvtools.feature.calc.CalcToolsCatalog
import com.alexandersv010.asvtools.feature.codes.CodesToolsCatalog
import com.alexandersv010.asvtools.feature.compass.CompassToolsCatalog
import com.alexandersv010.asvtools.feature.device.DeviceCatalog
import com.alexandersv010.asvtools.feature.images.PrivacyToolsCatalog
import com.alexandersv010.asvtools.feature.maps.MapsGpsCatalog
import com.alexandersv010.asvtools.feature.networktools.NetworkToolsCatalog
import com.alexandersv010.asvtools.feature.clients.ClientAccountsCatalog
import com.alexandersv010.asvtools.feature.health.HealthCatalog
import com.alexandersv010.asvtools.feature.nfc.NfcToolsCatalog
import com.alexandersv010.asvtools.feature.security.SecurityCatalog
import com.alexandersv010.asvtools.feature.sensors.SensorsCatalog
import com.alexandersv010.asvtools.feature.system.SystemCatalog
import com.alexandersv010.asvtools.feature.texttools.TextToolsCatalog
import com.alexandersv010.asvtools.feature.printers.PrintersCatalog
import com.alexandersv010.asvtools.feature.stl.StlToolsCatalog
import com.alexandersv010.asvtools.feature.utilities.UtilitiesCatalog

/** Una herramienta dentro de una sección del hub. */
data class HubTool(
    /** Clave estable para listas: sección + título. */
    val key: String,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val icon: ImageVector,
    val route: Any?,
)

/** Un grupo plegable dentro de una sección con muchas herramientas. */
data class HubGroup(
    val key: String,
    @StringRes val titleRes: Int,
    val icon: ImageVector,
    val tools: List<HubTool>,
) {
    val toolCount: Int get() = tools.size
}

/** Una sección del hub con sus herramientas y, si aplica, sus grupos. */
data class HubSection(
    val id: ToolId,
    val tools: List<HubTool>,
    val groups: List<HubGroup> = emptyList(),
) {
    val toolCount: Int get() = tools.size
    val groupCount: Int get() = groups.size
    val isGrouped: Boolean get() = groups.isNotEmpty()
}

/**
 * Índice completo del hub: las 20 secciones y sus herramientas.
 *
 * Se construye desde los catálogos de cada sección, que son la única fuente de
 * verdad de títulos, descripciones, iconos y rutas. Así el buscador y los
 * contadores no se desincronizan al añadir una herramienta.
 */
object HubCatalog {

    val sections: List<HubSection> = listOf(
        groupedSection(ToolId.NETWORK_TOOLS, NetworkToolsCatalog.groups),
        groupedSection(ToolId.NFC, NfcToolsCatalog.groups),
        section(ToolId.CODES, CodesToolsCatalog.tools),
        groupedSection(ToolId.TEXT_TOOLS, TextToolsCatalog.groups),
        section(ToolId.BLUETOOTH, BtToolsCatalog.tools),
        section(ToolId.COMPASS, CompassToolsCatalog.groups.flatMap { group -> group.tools }),
        section(ToolId.IMAGES_PRIVACY, PrivacyToolsCatalog.groups.flatMap { group -> group.tools }),
        section(ToolId.CALC_MEASURE, CalcToolsCatalog.groups.flatMap { group -> group.tools }),
        section(ToolId.MAPS_GPS, MapsGpsCatalog.groups.flatMap { group -> group.tools }),
        section(ToolId.SENSORS, SensorsCatalog.groups.flatMap { group -> group.tools }),
        section(ToolId.AUDIO, AudioCatalog.groups.flatMap { group -> group.tools }),
        groupedSection(ToolId.SYSTEM, SystemCatalog.groups),
        section(
            ToolId.DOCUMENTS,
            listOf(
                DocsTool(
                    titleRes = R.string.docs_scan_title,
                    descriptionRes = R.string.docs_scan_description,
                    icon = Icons.Outlined.DocumentScanner,
                    route = DocumentScannerRoute,
                ),
                DocsTool(
                    titleRes = R.string.docs_library_title,
                    descriptionRes = R.string.docs_library_description,
                    icon = Icons.Outlined.FolderOpen,
                    route = DocumentLibraryRoute,
                ),
                DocsTool(
                    titleRes = R.string.pdf_tools_title,
                    descriptionRes = R.string.pdf_tools_description,
                    icon = Icons.Outlined.PictureAsPdf,
                    route = PdfToolsRoute,
                ),
            ),
        ),
        section(ToolId.DEVICE, DeviceCatalog.groups.flatMap { group -> group.tools }),
        section(ToolId.CLIENTS, ClientAccountsCatalog.tools),
        groupedSection(ToolId.HEALTH, HealthCatalog.groups),
        groupedSection(ToolId.SECURITY, SecurityCatalog.groups),
        section(ToolId.UTILITIES, UtilitiesCatalog.tools),
        section(ToolId.PRINTERS, PrintersCatalog.tools),
        groupedSection(ToolId.STLS, StlToolsCatalog.groups),
    )

    /** Número real de herramientas del hub. */
    val totalTools: Int = sections.sumOf { section -> section.toolCount }

    val byId: Map<ToolId, HubSection> = sections.associateBy { section -> section.id }

    /** Todas las claves estables, para sanear favoritas guardadas. */
    val allKeys: List<String> = sections.flatMap { section ->
        section.tools.map { tool -> tool.key }
    }

    /** Herramienta y sección por clave, para la fila de favoritas. */
    val byKey: Map<String, HubToolRef> = sections.flatMap { section ->
        section.tools.map { tool -> HubToolRef(section.id, tool) }
    }.associateBy { ref -> ref.tool.key }

    /** Herramienta por su nombre de sección y título, para las recientes. */
    fun tool(section: ToolId, titleRes: Int): HubTool? =
        byId[section]?.tools?.firstOrNull { tool -> tool.titleRes == titleRes }

    private fun section(id: ToolId, tools: List<CatalogTool>): HubSection = HubSection(
        id = id,
        tools = tools.map { tool -> hubTool(id, tool) },
    )

    private fun groupedSection(id: ToolId, groups: List<CatalogGroup>): HubSection {
        val hubGroups = groups.map { group ->
            val tools = group.tools.map { tool -> hubTool(id, tool) }
            HubGroup(
                key = "${id.name}:${group.titleRes}",
                titleRes = group.titleRes,
                icon = tools.first().icon,
                tools = tools,
            )
        }
        return HubSection(
            id = id,
            tools = hubGroups.flatMap { group -> group.tools },
            groups = hubGroups,
        )
    }

    private fun hubTool(id: ToolId, tool: CatalogTool): HubTool = HubTool(
        key = "${id.name}:${tool.titleRes}",
        titleRes = tool.titleRes,
        descriptionRes = tool.descriptionRes,
        icon = tool.icon,
        route = tool.route,
    )

    /** Sección a la que pertenece una herramienta. */
    data class HubToolRef(val sectionId: ToolId, val tool: HubTool)

    /** Solo lo usan los dos documentos, que no tienen catálogo propio. */
    private data class DocsTool(
        @StringRes override val titleRes: Int,
        @StringRes override val descriptionRes: Int,
        override val icon: ImageVector,
        override val route: Any?,
    ) : CatalogTool
}
