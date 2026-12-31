package com.alexandersv010.asvtools.core.tools

import androidx.annotation.StringRes
import com.alexandersv010.asvtools.R

/** Destino de un chip del inicio: una herramienta o una sección completa. */
sealed interface HubIntentTarget {
    data class Tool(val sectionId: ToolId, @StringRes val titleRes: Int) : HubIntentTarget
    data class Section(val sectionId: ToolId) : HubIntentTarget
}

/** Chip corto de un grupo por intención. */
data class HubIntentChip(
    @StringRes val labelRes: Int,
    val target: HubIntentTarget,
)

/** Grupo por intención del inicio («Comprobar y medir», «Escanear»…). */
data class HubIntentGroup(
    @StringRes val titleRes: Int,
    val chips: List<HubIntentChip>,
)

/**
 * Grupos por intención del inicio.
 *
 * Cada chip abre una herramienta concreta o una sección. Las claves se
 * resuelven contra [HubCatalog], así que si una herramienta cambia de nombre o
 * desaparece, las pruebas avisan.
 */
object HubIntentGroups {

    val groups: List<HubIntentGroup> = listOf(
        HubIntentGroup(
            titleRes = R.string.hub_intent_group_check,
            chips = listOf(
                chip(R.string.hub_intent_check_speed, ToolId.NETWORK_TOOLS, R.string.tool_speed_test_title),
                chip(R.string.hub_intent_check_wifi, ToolId.NETWORK_TOOLS, R.string.tool_wifi_title),
                chip(
                    R.string.hub_intent_check_ports,
                    ToolId.NETWORK_TOOLS,
                    R.string.network_tool_port_scan_title,
                ),
                chip(R.string.hub_intent_check_dns, ToolId.NETWORK_TOOLS, R.string.network_tool_dns_title),
            ),
        ),
        HubIntentGroup(
            titleRes = R.string.hub_intent_group_scan,
            chips = listOf(
                chip(R.string.hub_intent_scan_qr, ToolId.CODES, R.string.tool_codes_scanner_title),
                chip(R.string.hub_intent_scan_nfc, ToolId.NFC, R.string.tool_nfc_reader_title),
                chip(
                    R.string.hub_intent_scan_bluetooth,
                    ToolId.BLUETOOTH,
                    R.string.bluetooth_tool_scanner_title,
                ),
                chip(
                    R.string.hub_intent_scan_cameras,
                    ToolId.NETWORK_TOOLS,
                    R.string.network_tool_cameras_title,
                ),
            ),
        ),
        HubIntentGroup(
            titleRes = R.string.hub_intent_group_create,
            chips = listOf(
                HubIntentChip(
                    labelRes = R.string.hub_intent_create_stl,
                    target = HubIntentTarget.Section(ToolId.STLS),
                ),
                chip(R.string.hub_intent_create_pdf, ToolId.IMAGES_PRIVACY, R.string.images_tool_pdf_title),
                chip(
                    R.string.hub_intent_create_text,
                    ToolId.TEXT_TOOLS,
                    R.string.text_tools_converter_title,
                ),
                HubIntentChip(
                    labelRes = R.string.hub_intent_create_images,
                    target = HubIntentTarget.Section(ToolId.IMAGES_PRIVACY),
                ),
            ),
        ),
        HubIntentGroup(
            titleRes = R.string.hub_intent_group_health,
            chips = listOf(
                chip(R.string.hub_intent_health_sport, ToolId.HEALTH, R.string.health_interval_title),
                chip(R.string.hub_intent_health_food, ToolId.HEALTH, R.string.food_macros_title),
                chip(R.string.hub_intent_health_mind, ToolId.HEALTH, R.string.mind_breathing_title),
            ),
        ),
        HubIntentGroup(
            titleRes = R.string.hub_intent_group_system,
            chips = listOf(
                chip(R.string.hub_intent_system_battery, ToolId.DEVICE, R.string.device_tool_battery_title),
                chip(
                    R.string.hub_intent_system_storage,
                    ToolId.SYSTEM,
                    R.string.tool_system_storage_title,
                ),
                chip(
                    R.string.hub_intent_system_apps,
                    ToolId.DEVICE,
                    R.string.device_tool_packages_title,
                ),
            ),
        ),
    )

    /** Todas las entradas de herramienta resueltas; null si la clave no existe. */
    fun resolve(target: HubIntentTarget): HubCatalog.HubToolRef? = when (target) {
        is HubIntentTarget.Tool -> HubCatalog.byKey["${target.sectionId.name}:${target.titleRes}"]
        is HubIntentTarget.Section -> null
    }

    private fun chip(labelRes: Int, sectionId: ToolId, titleRes: Int) = HubIntentChip(
        labelRes = labelRes,
        target = HubIntentTarget.Tool(sectionId = sectionId, titleRes = titleRes),
    )
}
