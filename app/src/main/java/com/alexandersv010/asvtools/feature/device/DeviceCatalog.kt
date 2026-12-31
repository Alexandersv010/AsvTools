package com.alexandersv010.asvtools.feature.device

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.ui.graphics.vector.ImageVector
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.tools.CatalogTool
import com.alexandersv010.asvtools.core.navigation.AvTestRoute
import com.alexandersv010.asvtools.core.navigation.DeviceBatteryRoute
import com.alexandersv010.asvtools.core.navigation.DeviceHardwareRoute
import com.alexandersv010.asvtools.core.navigation.DeviceSensorsRoute
import com.alexandersv010.asvtools.core.navigation.DeviceBenchmarkRoute
import com.alexandersv010.asvtools.core.navigation.PackagesRoute
import com.alexandersv010.asvtools.core.navigation.SecondHandCheckRoute

/** Identidad estable de cada herramienta de diagnóstico. */
enum class DeviceToolId {
    SENSORS,
    BATTERY,
    HARDWARE,
    AV_TEST,
    BENCHMARK,
    SECOND_HAND,
    PACKAGES,
}

/** Una herramienta de «Diagnóstico del dispositivo». */
data class DeviceTool(
    val id: DeviceToolId,
    @StringRes override val titleRes: Int,
    @StringRes override val descriptionRes: Int,
    override val icon: ImageVector,
    override val route: Any,
) : CatalogTool

/** Grupo con su título visible. */
data class DeviceToolGroup(
    @StringRes val titleRes: Int,
    val tools: List<DeviceTool>,
)

/** Catálogo de la sección, en el orden de la pantalla índice. */
object DeviceCatalog {

    val groups: List<DeviceToolGroup> = listOf(
        DeviceToolGroup(
            titleRes = R.string.device_group_sensors,
            tools = listOf(
                DeviceTool(
                    id = DeviceToolId.SENSORS,
                    titleRes = R.string.device_tool_sensors_title,
                    descriptionRes = R.string.device_tool_sensors_description,
                    icon = Icons.Outlined.Sensors,
                    route = DeviceSensorsRoute,
                ),
                DeviceTool(
                    id = DeviceToolId.BATTERY,
                    titleRes = R.string.device_tool_battery_title,
                    descriptionRes = R.string.device_tool_battery_description,
                    icon = Icons.Outlined.Storage,
                    route = DeviceBatteryRoute,
                ),
            ),
        ),
        DeviceToolGroup(
            titleRes = R.string.device_group_hardware,
            tools = listOf(
                DeviceTool(
                    id = DeviceToolId.HARDWARE,
                    titleRes = R.string.device_tool_hardware_title,
                    descriptionRes = R.string.device_tool_hardware_description,
                    icon = Icons.Outlined.Memory,
                    route = DeviceHardwareRoute,
                ),
                DeviceTool(
                    id = DeviceToolId.AV_TEST,
                    titleRes = R.string.device_tool_av_title,
                    descriptionRes = R.string.device_tool_av_description,
                    icon = Icons.Outlined.GraphicEq,
                    route = AvTestRoute,
                ),
                DeviceTool(
                    id = DeviceToolId.BENCHMARK,
                    titleRes = R.string.device_tool_benchmark_title,
                    descriptionRes = R.string.device_tool_benchmark_description,
                    icon = Icons.Outlined.Speed,
                    route = DeviceBenchmarkRoute,
                ),
                DeviceTool(
                    id = DeviceToolId.SECOND_HAND,
                    titleRes = R.string.device_tool_second_hand_title,
                    descriptionRes = R.string.device_tool_second_hand_description,
                    icon = Icons.Outlined.FactCheck,
                    route = SecondHandCheckRoute,
                ),
            ),
        ),
        DeviceToolGroup(
            titleRes = R.string.device_group_apps,
            tools = listOf(
                DeviceTool(
                    id = DeviceToolId.PACKAGES,
                    titleRes = R.string.device_tool_packages_title,
                    descriptionRes = R.string.device_tool_packages_description,
                    icon = Icons.Outlined.Apps,
                    route = PackagesRoute,
                ),
            ),
        ),
    )
}
