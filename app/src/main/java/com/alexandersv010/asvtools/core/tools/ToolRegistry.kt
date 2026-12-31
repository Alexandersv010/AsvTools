package com.alexandersv010.asvtools.core.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.DocumentScanner
import androidx.compose.material.icons.outlined.Troubleshoot
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Nfc
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.SettingsEthernet
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.outlined.ViewInAr
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.navigation.AudioRoute
import com.alexandersv010.asvtools.core.navigation.BtToolsRoute
import com.alexandersv010.asvtools.core.navigation.CalcMeasureRoute
import com.alexandersv010.asvtools.core.navigation.ClientsRoute
import com.alexandersv010.asvtools.core.navigation.CodesRoute
import com.alexandersv010.asvtools.core.navigation.CompassToolsRoute
import com.alexandersv010.asvtools.core.navigation.DeviceToolsRoute
import com.alexandersv010.asvtools.core.navigation.HealthRoute
import com.alexandersv010.asvtools.core.navigation.DocumentsRoute
import com.alexandersv010.asvtools.core.navigation.ImagesToolsRoute
import com.alexandersv010.asvtools.core.navigation.MapsGpsRoute
import com.alexandersv010.asvtools.core.navigation.NfcToolsRoute
import com.alexandersv010.asvtools.core.navigation.NetworkToolsRoute
import com.alexandersv010.asvtools.core.navigation.SecurityRoute
import com.alexandersv010.asvtools.core.navigation.SensorsRoute
import com.alexandersv010.asvtools.core.navigation.SystemToolsRoute
import com.alexandersv010.asvtools.core.navigation.TextToolsRoute
import com.alexandersv010.asvtools.core.navigation.UtilitiesRoute
import com.alexandersv010.asvtools.core.navigation.PrintersRoute
import com.alexandersv010.asvtools.core.navigation.StlsRoute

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
            id = ToolId.NETWORK_TOOLS,
            titleRes = R.string.tool_network_tools_title,
            descriptionRes = R.string.tool_network_tools_description,
            icon = Icons.Outlined.SettingsEthernet,
            route = NetworkToolsRoute,
        ),
        Tool(
            id = ToolId.NFC,
            titleRes = R.string.tool_nfc_title,
            descriptionRes = R.string.tool_nfc_description,
            icon = Icons.Outlined.Nfc,
            route = NfcToolsRoute,
        ),
        Tool(
            id = ToolId.CODES,
            titleRes = R.string.tool_codes_title,
            descriptionRes = R.string.tool_codes_description,
            icon = Icons.Outlined.QrCodeScanner,
            route = CodesRoute,
        ),
        Tool(
            id = ToolId.TEXT_TOOLS,
            titleRes = R.string.tool_text_tools_title,
            descriptionRes = R.string.tool_text_tools_description,
            icon = Icons.Outlined.TextFields,
            route = TextToolsRoute,
        ),
        Tool(
            id = ToolId.BLUETOOTH,
            titleRes = R.string.tool_bluetooth_title,
            descriptionRes = R.string.tool_bluetooth_description,
            icon = Icons.Outlined.Bluetooth,
            route = BtToolsRoute,
        ),
        Tool(
            id = ToolId.COMPASS,
            titleRes = R.string.tool_compass_title,
            descriptionRes = R.string.tool_compass_description,
            icon = Icons.Outlined.Explore,
            route = CompassToolsRoute,
        ),
        Tool(
            id = ToolId.IMAGES_PRIVACY,
            titleRes = R.string.tool_images_title,
            descriptionRes = R.string.tool_images_description,
            icon = Icons.Outlined.PrivacyTip,
            route = ImagesToolsRoute,
        ),
        Tool(
            id = ToolId.CALC_MEASURE,
            titleRes = R.string.tool_calc_title,
            descriptionRes = R.string.tool_calc_description,
            icon = Icons.Outlined.Calculate,
            route = CalcMeasureRoute,
        ),
        Tool(
            id = ToolId.MAPS_GPS,
            titleRes = R.string.tool_maps_title,
            descriptionRes = R.string.tool_maps_description,
            icon = Icons.Outlined.Map,
            route = MapsGpsRoute,
        ),
        Tool(
            id = ToolId.SENSORS,
            titleRes = R.string.tool_sensors_title,
            descriptionRes = R.string.tool_sensors_description,
            icon = Icons.Outlined.Sensors,
            route = SensorsRoute,
        ),
        Tool(
            id = ToolId.AUDIO,
            titleRes = R.string.tool_audio_title,
            descriptionRes = R.string.tool_audio_description,
            icon = Icons.Outlined.GraphicEq,
            route = AudioRoute,
        ),
        Tool(
            id = ToolId.SYSTEM,
            titleRes = R.string.tool_system_title,
            descriptionRes = R.string.tool_system_description,
            icon = Icons.Outlined.BatteryChargingFull,
            route = SystemToolsRoute,
        ),
        Tool(
            id = ToolId.DOCUMENTS,
            titleRes = R.string.tool_documents_title,
            descriptionRes = R.string.tool_documents_description,
            icon = Icons.Outlined.DocumentScanner,
            route = DocumentsRoute,
        ),
        Tool(
            id = ToolId.DEVICE,
            titleRes = R.string.tool_device_title,
            descriptionRes = R.string.tool_device_description,
            icon = Icons.Outlined.Troubleshoot,
            route = DeviceToolsRoute,
        ),
        Tool(
            id = ToolId.CLIENTS,
            titleRes = R.string.section_clients_title,
            descriptionRes = R.string.tool_clients_description,
            icon = Icons.Outlined.ManageAccounts,
            route = ClientsRoute,
        ),
        Tool(
            id = ToolId.HEALTH,
            titleRes = R.string.tool_health_title,
            descriptionRes = R.string.tool_health_description,
            icon = Icons.Outlined.FavoriteBorder,
            route = HealthRoute,
        ),
        Tool(
            id = ToolId.SECURITY,
            titleRes = R.string.tool_security_title,
            descriptionRes = R.string.tool_security_description,
            icon = Icons.Outlined.Security,
            route = SecurityRoute,
        ),
        Tool(
            id = ToolId.UTILITIES,
            titleRes = R.string.tool_utilities_title,
            descriptionRes = R.string.tool_utilities_description,
            icon = Icons.Outlined.Widgets,
            route = UtilitiesRoute,
        ),
        Tool(
            id = ToolId.PRINTERS,
            titleRes = R.string.tool_printers_title,
            descriptionRes = R.string.tool_printers_description,
            icon = Icons.Outlined.Print,
            route = PrintersRoute,
        ),
        Tool(
            id = ToolId.STLS,
            titleRes = R.string.tool_stls_title,
            descriptionRes = R.string.tool_stls_description,
            icon = Icons.Outlined.ViewInAr,
            route = StlsRoute,
        ),
    )
}
