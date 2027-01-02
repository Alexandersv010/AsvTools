package com.alexandersv010.asvtools.core.tools

import androidx.annotation.StringRes
import com.alexandersv010.asvtools.R

/**
 * Relaciona la ruta visible de una pantalla con su sección del hub.
 *
 * El catálogo es la fuente de verdad para las 124 herramientas y las 20
 * secciones. Las pantallas auxiliares (detalles, formularios, historiales) se
 * asignan por el nombre de su ruta. Así el armazón común sabe qué color, icono
 * y frase de sección enseñar sin tocar la navegación de cada herramienta.
 */
object ToolSectionMapper {

    private val routeToSection: Map<String, ToolId> by lazy {
        buildMap {
            ToolRegistry.tools.forEach { tool ->
                tool.route::class.qualifiedName?.let { name -> put(name, tool.id) }
            }
            HubCatalog.sections.forEach { section ->
                section.tools.forEach { tool ->
                    tool.route?.let { route ->
                        route::class.qualifiedName?.let { name -> put(name, section.id) }
                    }
                }
            }
        }
    }

    private val exactSections: Map<String, ToolId> = mapOf(
        "RouteHistoryRoute" to ToolId.COMPASS,
        "RouteDetailRoute" to ToolId.COMPASS,
        "RouteTrackerRoute" to ToolId.COMPASS,
        "CodesHistoryRoute" to ToolId.CODES,
        "BarcodeGeneratorRoute" to ToolId.CODES,
        "QuoteDetailRoute" to ToolId.CLIENTS,
        "QuoteFormRoute" to ToolId.CLIENTS,
        "ReminderFormRoute" to ToolId.CLIENTS,
        "ClientAccountDetailRoute" to ToolId.CLIENTS,
        "ClientAccountFormRoute" to ToolId.CLIENTS,
        "ClientVisitsRoute" to ToolId.CLIENTS,
        "BtTrackerSettingsRoute" to ToolId.BLUETOOTH,
        "BtDeviceDetailRoute" to ToolId.BLUETOOTH,
        "WaypointDetailRoute" to ToolId.MAPS_GPS,
        "WaypointEditRoute" to ToolId.MAPS_GPS,
        "NfcDetailRoute" to ToolId.NFC,
        "ScanHistoryRoute" to ToolId.NETWORK_TOOLS,
        "ScanDetailRoute" to ToolId.NETWORK_TOOLS,
        "ScanComparisonRoute" to ToolId.NETWORK_TOOLS,
        "StabilityHistoryRoute" to ToolId.NETWORK_TOOLS,
        "StabilityDetailRoute" to ToolId.NETWORK_TOOLS,
        "BufferbloatHistoryRoute" to ToolId.NETWORK_TOOLS,
        "BufferbloatDetailRoute" to ToolId.NETWORK_TOOLS,
        "SpeedTestHistoryRoute" to ToolId.NETWORK_TOOLS,
    )

    private val prefixSections: List<Pair<String, ToolId>> = listOf(
        "AppDetail" to ToolId.DEVICE,
        "Packages" to ToolId.DEVICE,
        "AvTest" to ToolId.DEVICE,
        "Device" to ToolId.DEVICE,
        "Scan" to ToolId.NETWORK_TOOLS,
        "Speed" to ToolId.NETWORK_TOOLS,
        "Stability" to ToolId.NETWORK_TOOLS,
        "Bufferbloat" to ToolId.NETWORK_TOOLS,
        "PublicIp" to ToolId.NETWORK_TOOLS,
        "Whois" to ToolId.NETWORK_TOOLS,
        "Subnet" to ToolId.NETWORK_TOOLS,
        "Traceroute" to ToolId.NETWORK_TOOLS,
        "Wol" to ToolId.NETWORK_TOOLS,
        "WifiCoverage" to ToolId.NETWORK_TOOLS,
        "RouterDiagnosis" to ToolId.NETWORK_TOOLS,
        "Network" to ToolId.NETWORK_TOOLS,
        "Topology" to ToolId.NETWORK_TOOLS,
        "CarrierQuality" to ToolId.NETWORK_TOOLS,
        "DataUsage" to ToolId.NETWORK_TOOLS,
        "CaptivePortal" to ToolId.NETWORK_TOOLS,
        "Discovery" to ToolId.NETWORK_TOOLS,
        "MdnsServices" to ToolId.NETWORK_TOOLS,
        "Camera" to ToolId.NETWORK_TOOLS,
        "Dlna" to ToolId.NETWORK_TOOLS,
        "Dns" to ToolId.NETWORK_TOOLS,
        "GamePing" to ToolId.NETWORK_TOOLS,
        "PortScan" to ToolId.NETWORK_TOOLS,
        "SelfPorts" to ToolId.NETWORK_TOOLS,
        "Wifi" to ToolId.NETWORK_TOOLS,
        "Codes" to ToolId.CODES,
        "Quote" to ToolId.CLIENTS,
        "Client" to ToolId.CLIENTS,
        "Reminder" to ToolId.CLIENTS,
        "DeliveryMode" to ToolId.CLIENTS,
        "Bt" to ToolId.BLUETOOTH,
        "Ble" to ToolId.BLUETOOTH,
        "Waypoint" to ToolId.MAPS_GPS,
        "MapsGps" to ToolId.MAPS_GPS,
        "OfflineMap" to ToolId.MAPS_GPS,
        "MbTiles" to ToolId.MAPS_GPS,
        "Coordinate" to ToolId.MAPS_GPS,
        "Nfc" to ToolId.NFC,
        "Stego" to ToolId.SECURITY,
        "Image" to ToolId.IMAGES_PRIVACY,
        "Poster" to ToolId.IMAGES_PRIVACY,
        "Eyedropper" to ToolId.IMAGES_PRIVACY,
        "HashComparison" to ToolId.IMAGES_PRIVACY,
        "Totp" to ToolId.IMAGES_PRIVACY,
        "PrivacyTools" to ToolId.IMAGES_PRIVACY,
        "Text" to ToolId.TEXT_TOOLS,
        "FileHash" to ToolId.SECURITY,
        "LinkAnalysis" to ToolId.SECURITY,
        "Security" to ToolId.SECURITY,
        "RootDetection" to ToolId.SECURITY,
        "Signatures" to ToolId.SECURITY,
        "Document" to ToolId.DOCUMENTS,
        "PdfTools" to ToolId.DOCUMENTS,
        "Printer" to ToolId.PRINTERS,
        "Spool" to ToolId.PRINTERS,
        "Gcode" to ToolId.PRINTERS,
        "PrintCost" to ToolId.PRINTERS,
        "WifiQr" to ToolId.NETWORK_TOOLS,
        "IpLeak" to ToolId.NETWORK_TOOLS,
        "SecondHand" to ToolId.DEVICE,
        "GpsArea" to ToolId.MAPS_GPS,
        "Hearing" to ToolId.AUDIO,
        "Reaction" to ToolId.HEALTH,
        "Materials" to ToolId.CALC_MEASURE,
        "Workshop" to ToolId.UTILITIES,
        "QrAlarm" to ToolId.UTILITIES,
        "Periodic" to ToolId.CALC_MEASURE,
        "Statistics" to ToolId.CALC_MEASURE,
        "Stl" to ToolId.STLS,
        "Audio" to ToolId.AUDIO,
        "Morse" to ToolId.AUDIO,
        "Tone" to ToolId.AUDIO,
        "Spectrum" to ToolId.AUDIO,
        "Emergency" to ToolId.AUDIO,
        "System" to ToolId.SYSTEM,
        "Charging" to ToolId.SYSTEM,
        "Battery" to ToolId.SYSTEM,
        "GlobalHistory" to ToolId.SYSTEM,
        "ScreenTest" to ToolId.SYSTEM,
        "Shortcuts" to ToolId.SYSTEM,
        "Widget" to ToolId.SYSTEM,
        "Storage" to ToolId.SYSTEM,
        "Calc" to ToolId.CALC_MEASURE,
        "Calculator" to ToolId.CALC_MEASURE,
        "LightMeter" to ToolId.CALC_MEASURE,
        "SoundMeter" to ToolId.CALC_MEASURE,
        "Ruler" to ToolId.CALC_MEASURE,
        "RfCalc" to ToolId.CALC_MEASURE,
        "Finance" to ToolId.CALC_MEASURE,
        "Sensor" to ToolId.SENSORS,
        "Metal" to ToolId.SENSORS,
        "Altimeter" to ToolId.SENSORS,
        "Bubble" to ToolId.SENSORS,
        "Speedometer" to ToolId.SENSORS,
        "Tuner" to ToolId.SENSORS,
        "Compass" to ToolId.COMPASS,
        "SunMoon" to ToolId.COMPASS,
        "Route" to ToolId.COMPASS,
        "Health" to ToolId.HEALTH,
        "Workout" to ToolId.HEALTH,
        "Interval" to ToolId.HEALTH,
        "Metronome" to ToolId.HEALTH,
        "Strength" to ToolId.HEALTH,
        "Stretching" to ToolId.HEALTH,
        "Fitness" to ToolId.HEALTH,
        "Fasting" to ToolId.HEALTH,
        "Food" to ToolId.HEALTH,
        "Macros" to ToolId.HEALTH,
        "Meal" to ToolId.HEALTH,
        "Recipe" to ToolId.HEALTH,
        "Water" to ToolId.HEALTH,
        "ActiveBreaks" to ToolId.HEALTH,
        "Breathing" to ToolId.HEALTH,
        "Meditation" to ToolId.HEALTH,
        "Mood" to ToolId.HEALTH,
        "Sleep" to ToolId.HEALTH,
        "WhiteNoise" to ToolId.HEALTH,
        "Utilities" to ToolId.UTILITIES,
        "Dashboard" to ToolId.UTILITIES,
        "Backup" to ToolId.UTILITIES,
        "QuickNotes" to ToolId.UTILITIES,
        "WifiHeatmap" to ToolId.UTILITIES,
        "Duplicate" to ToolId.UTILITIES,
    )

    /** Sección a partir de la ruta de navegación, con o sin argumentos. */
    fun sectionForRoute(route: String?): ToolId? {
        val raw = route
            ?.substringBefore('?')
            ?.substringBefore('{')
            ?.trimEnd('/')
            ?.trim()
            .orEmpty()
        if (raw.isEmpty()) return null
        val qualified = raw.substringBeforeLast('/', raw)
        routeToSection[qualified]?.let { return it }
        routeToSection[raw]?.let { return it }
        val simpleName = raw.substringAfterLast('.')
        return exactSections[simpleName] ?: prefixSections
            .firstOrNull { (prefix, _) -> simpleName.startsWith(prefix) }
            ?.second
    }

    /** Icono y frase corta de cada sección, iguales que en el hub. */
    @StringRes
    fun sectionIntroRes(id: ToolId): Int = when (id) {
        ToolId.NETWORK_TOOLS -> R.string.hub_section_intro_network_tools
        ToolId.NFC -> R.string.hub_section_intro_nfc
        ToolId.CODES -> R.string.hub_section_intro_codes
        ToolId.TEXT_TOOLS -> R.string.hub_section_intro_text_tools
        ToolId.BLUETOOTH -> R.string.hub_section_intro_bluetooth
        ToolId.COMPASS -> R.string.hub_section_intro_compass
        ToolId.IMAGES_PRIVACY -> R.string.hub_section_intro_images_privacy
        ToolId.CALC_MEASURE -> R.string.hub_section_intro_calc_measure
        ToolId.MAPS_GPS -> R.string.hub_section_intro_maps_gps
        ToolId.SENSORS -> R.string.hub_section_intro_sensors
        ToolId.AUDIO -> R.string.hub_section_intro_audio
        ToolId.SYSTEM -> R.string.hub_section_intro_system
        ToolId.DOCUMENTS -> R.string.hub_section_intro_documents
        ToolId.DEVICE -> R.string.hub_section_intro_device
        ToolId.CLIENTS -> R.string.hub_section_intro_clients
        ToolId.HEALTH -> R.string.hub_section_intro_health
        ToolId.SECURITY -> R.string.hub_section_intro_security
        ToolId.UTILITIES -> R.string.hub_section_intro_utilities
        ToolId.PRINTERS -> R.string.hub_section_intro_printers
        ToolId.STLS -> R.string.hub_section_intro_stls
    }
}

/** Frase corta de la sección, compartida por el hub y las herramientas. */
@StringRes
fun sectionIntroRes(id: ToolId): Int = ToolSectionMapper.sectionIntroRes(id)
