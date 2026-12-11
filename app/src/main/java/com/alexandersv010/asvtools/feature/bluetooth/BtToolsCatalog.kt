package com.alexandersv010.asvtools.feature.bluetooth

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.SettingsBluetooth
import androidx.compose.material.icons.outlined.SignalCellularAlt
import androidx.compose.ui.graphics.vector.ImageVector
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.tools.CatalogTool
import com.alexandersv010.asvtools.core.navigation.BtBeaconRoute
import com.alexandersv010.asvtools.core.navigation.BtFinderRoute
import com.alexandersv010.asvtools.core.navigation.BtGattRoute
import com.alexandersv010.asvtools.core.navigation.BtScannerRoute
import com.alexandersv010.asvtools.core.navigation.BtTrackerRoute

/** Identidad estable de cada herramienta de la sección Bluetooth. */
enum class BtToolId {
    SCANNER,
    TRACKER_DETECTOR,
    SIGNAL_METER,
    GATT_INSPECTOR,
    BEACON_EMULATOR,
}

/**
 * Una herramienta Bluetooth.
 *
 * [route] es null mientras no exista: la tarjeta se pinta atenuada como
 * «Próximamente» y no navega a una pantalla vacía.
 */
data class BtTool(
    val id: BtToolId,
    @StringRes override val titleRes: Int,
    @StringRes override val descriptionRes: Int,
    override val icon: ImageVector,
    override val route: Any? = null,
) : CatalogTool {
    val isAvailable: Boolean get() = route != null
}

/** Catálogo de «Bluetooth»: escáner, detector, buscador, GATT y emulador activos. */
object BtToolsCatalog {

    val tools: List<BtTool> = listOf(
        BtTool(
            id = BtToolId.SCANNER,
            titleRes = R.string.bluetooth_tool_scanner_title,
            descriptionRes = R.string.bluetooth_tool_scanner_description,
            icon = Icons.Outlined.Bluetooth,
            route = BtScannerRoute,
        ),
        BtTool(
            id = BtToolId.TRACKER_DETECTOR,
            titleRes = R.string.bluetooth_tool_tracker_title,
            descriptionRes = R.string.bluetooth_tool_tracker_description,
            icon = Icons.Outlined.Radar,
            route = BtTrackerRoute,
        ),
        BtTool(
            id = BtToolId.SIGNAL_METER,
            titleRes = R.string.bluetooth_tool_signal_title,
            descriptionRes = R.string.bluetooth_tool_signal_description,
            icon = Icons.Outlined.SignalCellularAlt,
            route = BtFinderRoute,
        ),
        BtTool(
            id = BtToolId.GATT_INSPECTOR,
            titleRes = R.string.bluetooth_tool_gatt_title,
            descriptionRes = R.string.bluetooth_tool_gatt_description,
            icon = Icons.Outlined.SettingsBluetooth,
            route = BtGattRoute,
        ),
        BtTool(
            id = BtToolId.BEACON_EMULATOR,
            titleRes = R.string.bluetooth_tool_beacon_title,
            descriptionRes = R.string.bluetooth_tool_beacon_description,
            icon = Icons.Outlined.Sensors,
            route = BtBeaconRoute,
        ),
    )
}
