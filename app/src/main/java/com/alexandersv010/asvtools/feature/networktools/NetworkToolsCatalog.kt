package com.alexandersv010.asvtools.feature.networktools

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ShowChart
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.DataUsage
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Power
import androidx.compose.material.icons.outlined.QrCode2
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.NetworkCheck
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.TravelExplore
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.SettingsEthernet
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material.icons.outlined.WifiTethering
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.WifiFind
import androidx.compose.ui.graphics.vector.ImageVector
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.tools.CatalogGroup
import com.alexandersv010.asvtools.core.tools.CatalogTool
import com.alexandersv010.asvtools.core.navigation.BufferbloatRoute
import com.alexandersv010.asvtools.core.navigation.CameraDiscoveryRoute
import com.alexandersv010.asvtools.core.navigation.DiscoveryRoute
import com.alexandersv010.asvtools.core.navigation.DlnaDiscoveryRoute
import com.alexandersv010.asvtools.core.navigation.CaptivePortalRoute
import com.alexandersv010.asvtools.core.navigation.DataUsageRoute
import com.alexandersv010.asvtools.core.navigation.CarrierQualityRoute
import com.alexandersv010.asvtools.core.navigation.DnsLookupRoute
import com.alexandersv010.asvtools.core.navigation.DnsTestRoute
import com.alexandersv010.asvtools.core.navigation.GamePingRoute
import com.alexandersv010.asvtools.core.navigation.IpLeakTestRoute
import com.alexandersv010.asvtools.core.navigation.NetworkAlertsRoute
import com.alexandersv010.asvtools.core.navigation.NetworkReportRoute
import com.alexandersv010.asvtools.core.navigation.NetworkScanRoute
import com.alexandersv010.asvtools.core.navigation.NetworkTopologyRoute
import com.alexandersv010.asvtools.core.navigation.PortScanRoute
import com.alexandersv010.asvtools.core.navigation.PublicIpRoute
import com.alexandersv010.asvtools.core.navigation.RouterDiagnosisRoute
import com.alexandersv010.asvtools.core.navigation.SpeedTestHistoryRoute
import com.alexandersv010.asvtools.core.navigation.SpeedTestRoute
import com.alexandersv010.asvtools.core.navigation.StabilityRoute
import com.alexandersv010.asvtools.core.navigation.SpeedMonitorRoute
import com.alexandersv010.asvtools.core.navigation.SubnetRoute
import com.alexandersv010.asvtools.core.navigation.TracerouteRoute
import com.alexandersv010.asvtools.core.navigation.SelfPortsRoute
import com.alexandersv010.asvtools.core.navigation.WhoisRoute
import com.alexandersv010.asvtools.core.navigation.WifiCoverageRoute
import com.alexandersv010.asvtools.core.navigation.MdnsServicesRoute
import com.alexandersv010.asvtools.core.navigation.NearbyWifiRoute
import com.alexandersv010.asvtools.core.navigation.WifiRttRoute
import com.alexandersv010.asvtools.core.navigation.WolRoute
import com.alexandersv010.asvtools.core.navigation.WifiQrRoute
import com.alexandersv010.asvtools.core.navigation.WifiRoute

/** Herramientas de la sección, con identidad estable para las claves de la UI. */
enum class NetworkToolId {
    WIFI,
    WIFI_RTT,
    NEARBY_WIFI,
    WIFI_QR,
    NETWORK_ALERTS,
    SPEED_TEST,
    SPEED_HISTORY,
    STABILITY,
    BUFFERBLOAT,
    NETWORK_SCAN,
    TOPOLOGY,
    NETWORK_REPORT,
    DATA_USAGE,
    MDNS_SSDP,
    MDNS_SERVICES,
    DNS,
    CAPTIVE_PORTAL,
    IP_LEAK,
    PUBLIC_IP,
    WHOIS,
    DNS_LOOKUP,
    PORT_SCAN,
    SUBNET,
    TRACEROUTE,
    WOL,
    GAME_PING,
    SPEED_MONITOR,
    CARRIER_QUALITY,
    WIFI_COVERAGE,
    SELF_PORTS,
    ROUTER_DIAGNOSIS,
    CAMERA_DISCOVERY,
    DLNA_DISCOVERY,
}

/**
 * Una herramienta de la sección.
 *
 * [route] es null mientras la herramienta no exista: la tarjeta se pinta como
 * «Próximamente» y no se puede abrir. Así el índice crece sin pantallas falsas.
 */
data class NetworkTool(
    val id: NetworkToolId,
    @StringRes override val titleRes: Int,
    @StringRes override val descriptionRes: Int,
    override val icon: ImageVector,
    override val route: Any? = null,
) : CatalogTool {
    val isAvailable: Boolean get() = route != null
}

/** Grupo de herramientas con su título visible. */
data class NetworkToolsGroup(
    @StringRes override val titleRes: Int,
    override val tools: List<NetworkTool>,
) : CatalogGroup

/**
 * Catálogo de la sección «Herramientas de Red».
 *
 * Aquí vive todo lo de red: WiFi y el test de velocidad ya no tienen tarjeta
 * propia en el hub. Los grupos siguen el orden pedido: WiFi, velocidad y
 * estabilidad, dispositivos y red local, Internet y DNS, y herramientas
 * avanzadas.
 */
object NetworkToolsCatalog {

    val groups: List<NetworkToolsGroup> = listOf(
        NetworkToolsGroup(
            titleRes = R.string.network_tools_group_wifi,
            tools = listOf(
                NetworkTool(
                    id = NetworkToolId.WIFI,
                    titleRes = R.string.tool_wifi_title,
                    descriptionRes = R.string.tool_wifi_description,
                    icon = Icons.Outlined.Wifi,
                    route = WifiRoute,
                ),
                NetworkTool(
                    id = NetworkToolId.WIFI_RTT,
                    titleRes = R.string.network_tool_rtt_title,
                    descriptionRes = R.string.network_tool_rtt_description,
                    icon = Icons.Outlined.Straighten,
                    route = WifiRttRoute,
                ),
                NetworkTool(
                    id = NetworkToolId.NEARBY_WIFI,
                    titleRes = R.string.network_tool_nearby_wifi_title,
                    descriptionRes = R.string.network_tool_nearby_wifi_description,
                    icon = Icons.Outlined.WifiTethering,
                    route = NearbyWifiRoute,
                ),
                NetworkTool(
                    id = NetworkToolId.WIFI_COVERAGE,
                    titleRes = R.string.network_tool_coverage_title,
                    descriptionRes = R.string.network_tool_coverage_description,
                    icon = Icons.Outlined.Home,
                    route = WifiCoverageRoute,
                ),
                NetworkTool(
                    id = NetworkToolId.WIFI_QR,
                    titleRes = R.string.tool_wifiqr_title,
                    descriptionRes = R.string.tool_wifiqr_description,
                    icon = Icons.Outlined.QrCode2,
                    route = WifiQrRoute,
                ),
            ),
        ),
        NetworkToolsGroup(
            titleRes = R.string.network_tools_group_speed,
            tools = listOf(
                NetworkTool(
                    id = NetworkToolId.SPEED_TEST,
                    titleRes = R.string.tool_speed_test_title,
                    descriptionRes = R.string.tool_speed_test_description,
                    icon = Icons.Outlined.Speed,
                    route = SpeedTestRoute,
                ),
                NetworkTool(
                    id = NetworkToolId.SPEED_HISTORY,
                    titleRes = R.string.network_tool_speed_history_title,
                    descriptionRes = R.string.network_tool_speed_history_description,
                    icon = Icons.Outlined.History,
                    route = SpeedTestHistoryRoute,
                ),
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
                NetworkTool(
                    id = NetworkToolId.GAME_PING,
                    titleRes = R.string.network_tool_game_ping_title,
                    descriptionRes = R.string.network_tool_game_ping_description,
                    icon = Icons.Outlined.SportsEsports,
                    route = GamePingRoute,
                ),
                NetworkTool(
                    id = NetworkToolId.SPEED_MONITOR,
                    titleRes = R.string.network_tool_speed_monitor_title,
                    descriptionRes = R.string.network_tool_speed_monitor_description,
                    icon = Icons.Outlined.Schedule,
                    route = SpeedMonitorRoute,
                ),
            ),
        ),
        NetworkToolsGroup(
            titleRes = R.string.network_tools_group_devices,
            tools = listOf(
                NetworkTool(
                    id = NetworkToolId.NETWORK_SCAN,
                    titleRes = R.string.tool_network_scan_title,
                    descriptionRes = R.string.tool_network_scan_description,
                    icon = Icons.Outlined.Router,
                    route = NetworkScanRoute,
                ),
                NetworkTool(
                    id = NetworkToolId.TOPOLOGY,
                    titleRes = R.string.network_tool_topology_title,
                    descriptionRes = R.string.network_tool_topology_description,
                    icon = Icons.Outlined.AccountTree,
                    route = NetworkTopologyRoute,
                ),
                NetworkTool(
                    id = NetworkToolId.MDNS_SSDP,
                    titleRes = R.string.network_tool_mdns_title,
                    descriptionRes = R.string.network_tool_mdns_description,
                    icon = Icons.Outlined.Sensors,
                    route = DiscoveryRoute,
                ),
                NetworkTool(
                    id = NetworkToolId.MDNS_SERVICES,
                    titleRes = R.string.network_tool_mdns_services_title,
                    descriptionRes = R.string.network_tool_mdns_services_description,
                    icon = Icons.Outlined.SettingsEthernet,
                    route = MdnsServicesRoute,
                ),
                NetworkTool(
                    id = NetworkToolId.CAMERA_DISCOVERY,
                    titleRes = R.string.network_tool_cameras_title,
                    descriptionRes = R.string.network_tool_cameras_description,
                    icon = Icons.Outlined.Videocam,
                    route = CameraDiscoveryRoute,
                ),
                NetworkTool(
                    id = NetworkToolId.DLNA_DISCOVERY,
                    titleRes = R.string.network_tool_dlna_title,
                    descriptionRes = R.string.network_tool_dlna_description,
                    icon = Icons.Outlined.Tv,
                    route = DlnaDiscoveryRoute,
                ),
                NetworkTool(
                    id = NetworkToolId.WOL,
                    titleRes = R.string.network_tool_wol_title,
                    descriptionRes = R.string.network_tool_wol_description,
                    icon = Icons.Outlined.Power,
                    route = WolRoute(),
                ),
            ),
        ),
        NetworkToolsGroup(
            titleRes = R.string.network_tools_group_internet,
            tools = listOf(
                NetworkTool(
                    id = NetworkToolId.DNS,
                    titleRes = R.string.network_tool_dns_title,
                    descriptionRes = R.string.network_tool_dns_description,
                    icon = Icons.Outlined.Dns,
                    route = DnsTestRoute,
                ),
                NetworkTool(
                    id = NetworkToolId.CAPTIVE_PORTAL,
                    titleRes = R.string.network_tool_captive_portal_title,
                    descriptionRes = R.string.network_tool_captive_portal_description,
                    icon = Icons.Outlined.Language,
                    route = CaptivePortalRoute,
                ),
                NetworkTool(
                    id = NetworkToolId.IP_LEAK,
                    titleRes = R.string.network_tool_ip_leak_title,
                    descriptionRes = R.string.network_tool_ip_leak_description,
                    icon = Icons.Outlined.Security,
                    route = IpLeakTestRoute,
                ),
                NetworkTool(
                    id = NetworkToolId.PUBLIC_IP,
                    titleRes = R.string.network_tool_public_ip_title,
                    descriptionRes = R.string.network_tool_public_ip_description,
                    icon = Icons.Outlined.Public,
                    route = PublicIpRoute,
                ),
                NetworkTool(
                    id = NetworkToolId.WHOIS,
                    titleRes = R.string.network_tool_whois_title,
                    descriptionRes = R.string.network_tool_whois_description,
                    icon = Icons.Outlined.TravelExplore,
                    route = WhoisRoute,
                ),
                NetworkTool(
                    id = NetworkToolId.DNS_LOOKUP,
                    titleRes = R.string.network_tool_dns_lookup_title,
                    descriptionRes = R.string.network_tool_dns_lookup_description,
                    icon = Icons.Outlined.Dns,
                    route = DnsLookupRoute,
                ),
                NetworkTool(
                    id = NetworkToolId.CARRIER_QUALITY,
                    titleRes = R.string.network_tool_carrier_title,
                    descriptionRes = R.string.network_tool_carrier_description,
                    icon = Icons.Outlined.SignalCellularAlt,
                    route = CarrierQualityRoute,
                ),
            ),
        ),
        NetworkToolsGroup(
            titleRes = R.string.network_tools_group_advanced,
            tools = listOf(
                NetworkTool(
                    id = NetworkToolId.NETWORK_REPORT,
                    titleRes = R.string.network_tool_report_title,
                    descriptionRes = R.string.network_tool_report_description,
                    icon = Icons.Outlined.PictureAsPdf,
                    route = NetworkReportRoute,
                ),
                NetworkTool(
                    id = NetworkToolId.NETWORK_ALERTS,
                    titleRes = R.string.network_tool_alerts_title,
                    descriptionRes = R.string.network_tool_alerts_description,
                    icon = Icons.Outlined.WifiFind,
                    route = NetworkAlertsRoute,
                ),
                NetworkTool(
                    id = NetworkToolId.DATA_USAGE,
                    titleRes = R.string.network_tool_data_usage_title,
                    descriptionRes = R.string.network_tool_data_usage_description,
                    icon = Icons.Outlined.DataUsage,
                    route = DataUsageRoute,
                ),
                NetworkTool(
                    id = NetworkToolId.PORT_SCAN,
                    titleRes = R.string.network_tool_port_scan_title,
                    descriptionRes = R.string.network_tool_port_scan_description,
                    icon = Icons.Outlined.SettingsEthernet,
                    route = PortScanRoute(),
                ),
                NetworkTool(
                    id = NetworkToolId.SELF_PORTS,
                    titleRes = R.string.network_tool_self_ports_title,
                    descriptionRes = R.string.network_tool_self_ports_description,
                    icon = Icons.Outlined.PhoneAndroid,
                    route = SelfPortsRoute,
                ),
                NetworkTool(
                    id = NetworkToolId.SUBNET,
                    titleRes = R.string.network_tool_subnet_title,
                    descriptionRes = R.string.network_tool_subnet_description,
                    icon = Icons.Outlined.AccountTree,
                    route = SubnetRoute,
                ),
                NetworkTool(
                    id = NetworkToolId.ROUTER_DIAGNOSIS,
                    titleRes = R.string.network_tool_router_diagnosis_title,
                    descriptionRes = R.string.network_tool_router_diagnosis_description,
                    icon = Icons.Outlined.NetworkCheck,
                    route = RouterDiagnosisRoute,
                ),
                NetworkTool(
                    id = NetworkToolId.TRACEROUTE,
                    titleRes = R.string.network_tool_traceroute_title,
                    descriptionRes = R.string.network_tool_traceroute_description,
                    icon = Icons.Outlined.Route,
                    route = TracerouteRoute,
                ),
            ),
        ),
    )
}
