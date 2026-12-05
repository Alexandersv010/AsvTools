package com.alexandersv010.asvtools.core.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Wifi
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.navigation.NetworkScanRoute
import com.alexandersv010.asvtools.core.navigation.SpeedTestRoute
import com.alexandersv010.asvtools.core.navigation.WifiRoute

/**
 * Registro central de herramientas del hub.
 *
 * El hub pinta esta lista y navega con la ruta de cada entrada: añadir una
 * herramienta nueva es añadir un [Tool] aquí (más su pantalla y su destino en
 * la navegación), sin tocar la cuadrícula a mano.
 */
object ToolRegistry {

    val tools: List<Tool> = listOf(
        Tool(
            id = ToolId.NETWORK_SCAN,
            titleRes = R.string.tool_network_scan_title,
            descriptionRes = R.string.tool_network_scan_description,
            icon = Icons.Outlined.Router,
            route = NetworkScanRoute,
        ),
        Tool(
            id = ToolId.SPEED_TEST,
            titleRes = R.string.tool_speed_test_title,
            descriptionRes = R.string.tool_speed_test_description,
            icon = Icons.Outlined.Speed,
            route = SpeedTestRoute,
        ),
        Tool(
            id = ToolId.WIFI_INFO,
            titleRes = R.string.tool_wifi_title,
            descriptionRes = R.string.tool_wifi_description,
            icon = Icons.Outlined.Wifi,
            route = WifiRoute,
        ),
    )
}
