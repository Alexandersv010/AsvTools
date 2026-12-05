package com.alexandersv010.asvtools.feature.networktools

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.SettingsEthernet
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.ui.graphics.vector.ImageVector
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.navigation.BufferbloatRoute
import com.alexandersv010.asvtools.core.navigation.DiscoveryRoute
import com.alexandersv010.asvtools.core.navigation.DnsTestRoute
import com.alexandersv010.asvtools.core.navigation.NetworkScanRoute
import com.alexandersv010.asvtools.core.navigation.PortScanRoute
import com.alexandersv010.asvtools.core.navigation.StabilityRoute

/** Herramientas de la sección, con identidad estable para las claves de la UI. */
enum class NetworkToolId {
    NETWORK_SCAN,
    PORT_SCAN,
    MDNS_SSDP,
    STABILITY,
    BUFFERBLOAT,
    DNS,
}

/**
 * Una herramienta de la sección.
 *
 * [route] es null mientras la herramienta no exista: la tarjeta se pinta como
 * «Próximamente» y no se puede abrir. Así el índice crece sin pantallas falsas.
 */
data class NetworkTool(
    val id: NetworkToolId,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int,
    val icon: ImageVector,
    val route: Any? = null,
) {
    val isAvailable: Boolean get() = route != null
}

/** Grupo de herramientas con su título visible. */
data class NetworkToolsGroup(
    @StringRes val titleRes: Int,
    val tools: List<NetworkTool>,
    @StringRes val emptyHintRes: Int? = null,
)

/**
 * Catálogo de la sección «Herramientas de Red».
 *
 * El analizador de red, el escáner de puertos, mDNS/SSDP, estabilidad,
 * bufferbloat y DNS ya están disponibles. Utilidades se muestra vacía a
 * propósito.
 */
object NetworkToolsCatalog {

    val groups: List<NetworkToolsGroup> = listOf(
        NetworkToolsGroup(
            titleRes = R.string.network_tools_group_discovery,
            tools = listOf(
                NetworkTool(
                    id = NetworkToolId.NETWORK_SCAN,
                    titleRes = R.string.tool_network_scan_title,
                    descriptionRes = R.string.tool_network_scan_description,
                    icon = Icons.Outlined.Router,
                    route = NetworkScanRoute,
                ),
                NetworkTool(
                    id = NetworkToolId.PORT_SCAN,
                    titleRes = R.string.network_tool_port_scan_title,
                    descriptionRes = R.string.network_tool_port_scan_description,
                    icon = Icons.Outlined.SettingsEthernet,
                    route = PortScanRoute,
                ),
                NetworkTool(
                    id = NetworkToolId.MDNS_SSDP,
                    titleRes = R.string.network_tool_mdns_title,
                    descriptionRes = R.string.network_tool_mdns_description,
                    icon = Icons.Outlined.Sensors,
                    route = DiscoveryRoute,
                ),
            ),
        ),
        NetworkToolsGroup(
            titleRes = R.string.network_tools_group_diagnostics,
            tools = listOf(
                NetworkTool(
                    id = NetworkToolId.STABILITY,
                    titleRes = R.string.network_tool_stability_title,
                    descriptionRes = R.string.network_tool_stability_description,
                    icon = Icons.AutoMirrored.Outlined.ShowChart,
                    route = StabilityRoute,
                ),
                NetworkTool(
                    id = NetworkToolId.BUFFERBLOAT,
                    titleRes = R.string.network_tool_bufferbloat_title,
                    descriptionRes = R.string.network_tool_bufferbloat_description,
                    icon = Icons.Outlined.Speed,
                    route = BufferbloatRoute,
                ),
            ),
        ),
        NetworkToolsGroup(
            titleRes = R.string.network_tools_group_privacy,
            tools = listOf(
                NetworkTool(
                    id = NetworkToolId.DNS,
                    titleRes = R.string.network_tool_dns_title,
                    descriptionRes = R.string.network_tool_dns_description,
                    icon = Icons.Outlined.Dns,
                    route = DnsTestRoute,
                ),
            ),
        ),
        NetworkToolsGroup(
            titleRes = R.string.network_tools_group_utilities,
            tools = emptyList(),
            emptyHintRes = R.string.network_tools_utilities_empty,
        ),
    )
}
