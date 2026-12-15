package com.alexandersv010.asvtools.core.tools

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.ui.graphics.vector.ImageVector
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.navigation.DocumentLibraryRoute
import com.alexandersv010.asvtools.core.navigation.DocumentScannerRoute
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

/** Una sección del hub con sus herramientas. */
data class HubSection(
    val id: ToolId,
    val tools: List<HubTool>,
) {
    val toolCount: Int get() = tools.size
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
        section(ToolId.NETWORK_TOOLS, NetworkToolsCatalog.groups.flatMap { group -> group.tools }),
        section(ToolId.NFC, NfcToolsCatalog.tools),
        section(ToolId.CODES, CodesToolsCatalog.tools),
        section(ToolId.TEXT_TOOLS, TextToolsCatalog.tools),
        section(ToolId.BLUETOOTH, BtToolsCatalog.tools),
        section(ToolId.COMPASS, CompassToolsCatalog.groups.flatMap { group -> group.tools }),
        section(ToolId.IMAGES_PRIVACY, PrivacyToolsCatalog.groups.flatMap { group -> group.tools }),
        section(ToolId.CALC_MEASURE, CalcToolsCatalog.groups.flatMap { group -> group.tools }),
        section(ToolId.MAPS_GPS, MapsGpsCatalog.groups.flatMap { group -> group.tools }),
        section(ToolId.SENSORS, SensorsCatalog.groups.flatMap { group -> group.tools }),
        section(ToolId.AUDIO, AudioCatalog.groups.flatMap { group -> group.tools }),
        section(ToolId.SYSTEM, SystemCatalog.groups.flatMap { group -> group.tools }),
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
            ),
        ),
        section(ToolId.DEVICE, DeviceCatalog.groups.flatMap { group -> group.tools }),
        section(ToolId.CLIENTS, ClientAccountsCatalog.tools),
        section(ToolId.HEALTH, HealthCatalog.tools),
        section(ToolId.SECURITY, SecurityCatalog.tools),
        section(ToolId.UTILITIES, UtilitiesCatalog.tools),
        section(ToolId.PRINTERS, PrintersCatalog.tools),
        section(ToolId.STLS, StlToolsCatalog.tools),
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
        tools = tools.map { tool ->
            HubTool(
                key = "${id.name}:${tool.titleRes}",
                titleRes = tool.titleRes,
                descriptionRes = tool.descriptionRes,
                icon = tool.icon,
                route = tool.route,
            )
        },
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
