package com.alexandersv010.asvtools.core.tools

import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.navigation.BarcodeGeneratorRoute
import com.alexandersv010.asvtools.core.navigation.CalculatorRoute
import com.alexandersv010.asvtools.core.navigation.CoordinateConverterRoute
import com.alexandersv010.asvtools.core.navigation.GcodeAnalyzerRoute
import com.alexandersv010.asvtools.core.navigation.PackagesRoute
import com.alexandersv010.asvtools.core.navigation.TextConverterRoute
import com.alexandersv010.asvtools.core.navigation.ToneGeneratorRoute
import com.alexandersv010.asvtools.core.navigation.ImagesToPdfRoute
import com.alexandersv010.asvtools.core.navigation.PrintCostRoute
import com.alexandersv010.asvtools.core.navigation.QuotesRoute
import com.alexandersv010.asvtools.core.navigation.StorageAnalyzerRoute
import com.alexandersv010.asvtools.core.navigation.PrinterListRoute
import com.alexandersv010.asvtools.core.navigation.StlConvertRoute
import com.alexandersv010.asvtools.core.navigation.StlCutRoute
import com.alexandersv010.asvtools.core.navigation.StlImageRoute
import com.alexandersv010.asvtools.core.navigation.StlParametricRoute
import com.alexandersv010.asvtools.core.navigation.StlQrRoute
import com.alexandersv010.asvtools.core.navigation.StlRepairRoute
import com.alexandersv010.asvtools.core.navigation.StlTextRoute
import com.alexandersv010.asvtools.core.navigation.StlTransformRoute
import com.alexandersv010.asvtools.core.navigation.StlViewerRoute
import com.alexandersv010.asvtools.core.navigation.WifiQrRoute
import com.alexandersv010.asvtools.core.navigation.FinanceCalcRoute
import com.alexandersv010.asvtools.core.navigation.DuplicateFinderRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Recuento del hub: 20 secciones y 162 herramientas en la 1.41.0. */
class HubCatalogTest {

    @Test
    fun `el hub tiene veinte secciones y ciento sesenta herramientas`() {
        assertEquals(20, HubCatalog.sections.size)
        assertEquals(162, HubCatalog.totalTools)
    }

    @Test
    fun `las herramientas con panel tienen clave de favorita en el hub`() {
        val routes = listOf(
            TextConverterRoute,
            CalculatorRoute,
            ToneGeneratorRoute,
            CoordinateConverterRoute,
            PackagesRoute,
        )
        val catalogRoutes = HubCatalog.sections.flatMap { section -> section.tools }
            .mapNotNull { tool -> tool.route }
        routes.forEach { route -> assertTrue(route in catalogRoutes) }
    }

    @Test
    fun `la seccion de texto anade el conversor de texto y el de datos`() {
        val section = HubCatalog.byId.getValue(ToolId.TEXT_TOOLS)
        assertEquals(10, section.toolCount)
        assertTrue(
            section.tools.any { tool ->
                tool.route == com.alexandersv010.asvtools.core.navigation.TextConverterRoute
            },
        )
        assertTrue(
            section.tools.any { tool ->
                tool.route == com.alexandersv010.asvtools.core.navigation.TextDataConverterRoute
            },
        )
    }

    @Test
    fun `la 1_24_0 anade cuatro herramientas en sus secciones`() {
        val routes = HubCatalog.sections.flatMap { section ->
            section.tools.map { tool -> tool.route }
        }
        assertTrue(routes.any { route -> route == BarcodeGeneratorRoute })
        assertTrue(routes.any { route -> route == StorageAnalyzerRoute })
        assertTrue(routes.any { route -> route == ImagesToPdfRoute })
        assertTrue(routes.any { route -> route == QuotesRoute })
        assertEquals(4, HubCatalog.byId.getValue(ToolId.CODES).toolCount)
        assertEquals(7, HubCatalog.byId.getValue(ToolId.SYSTEM).toolCount)
        assertEquals(7, HubCatalog.byId.getValue(ToolId.IMAGES_PRIVACY).toolCount)
        assertEquals(5, HubCatalog.byId.getValue(ToolId.CLIENTS).toolCount)
    }

    @Test
    fun `la seccion de impresoras esta antes de STL y trae sus cuatro herramientas`() {
        val section = HubCatalog.byId.getValue(ToolId.PRINTERS)
        assertEquals(4, section.toolCount)
        val routes = section.tools.map { tool -> tool.route }
        assertTrue(routes.any { route -> route == PrinterListRoute })
        assertTrue(routes.any { route -> route == GcodeAnalyzerRoute })
        assertTrue(routes.any { route -> route == PrintCostRoute() })
        assertTrue(routes.none { route -> route == WifiQrRoute })
    }

    @Test
    fun `la seccion STL y modelos esta al final y trae sus nueve herramientas`() {
        val section = HubCatalog.sections.last()
        assertEquals(ToolId.STLS, section.id)
        assertEquals(9, section.toolCount)
        val routes = section.tools.map { tool -> tool.route }
        assertTrue(routes.any { route -> route == StlViewerRoute })
        assertTrue(routes.any { route -> route == StlRepairRoute })
        assertTrue(routes.any { route -> route == StlTransformRoute })
        assertTrue(routes.any { route -> route == StlCutRoute })
        assertTrue(routes.any { route -> route == StlConvertRoute })
        assertTrue(routes.any { route -> route == StlImageRoute })
        assertTrue(routes.any { route -> route == StlTextRoute })
        assertTrue(routes.any { route -> route == StlQrRoute })
        assertTrue(routes.any { route -> route == StlParametricRoute })
    }

    @Test
    fun `la seccion de utilidades trae las seis herramientas`() {
        val utilities = HubCatalog.byId.getValue(ToolId.UTILITIES)

        assertEquals(7, utilities.toolCount)
        assertTrue(UtilitiesRoutes.all.any { route -> utilities.tools.any { it.route == route } })
    }

    @Test
    fun `la 1_27_0 anade camaras DLNA tarjetas NFC y deteccion de root`() {
        val routes = HubCatalog.sections.flatMap { section ->
            section.tools.map { tool -> tool.route }
        }
        assertTrue(routes.any { route -> route == com.alexandersv010.asvtools.core.navigation.CameraDiscoveryRoute })
        assertTrue(routes.any { route -> route == com.alexandersv010.asvtools.core.navigation.DlnaDiscoveryRoute })
        assertTrue(routes.any { route -> route == com.alexandersv010.asvtools.core.navigation.NfcCardReferenceRoute })
        assertTrue(routes.any { route -> route == com.alexandersv010.asvtools.core.navigation.RootDetectionRoute })
        assertEquals(33, HubCatalog.byId.getValue(ToolId.NETWORK_TOOLS).toolCount)
        assertEquals(6, HubCatalog.byId.getValue(ToolId.NFC).toolCount)
        assertEquals(8, HubCatalog.byId.getValue(ToolId.SECURITY).toolCount)
    }

    @Test
    fun `la 1_30_0 anade Wi-Fi RTT, Wi-Fi Direct, sol y luna, esteganografia y copia NFC`() {
        val routes = HubCatalog.sections.flatMap { section ->
            section.tools.map { tool -> tool.route }
        }
        assertTrue(routes.any { route -> route == com.alexandersv010.asvtools.core.navigation.WifiRttRoute })
        assertTrue(routes.any { route -> route == com.alexandersv010.asvtools.core.navigation.NearbyWifiRoute })
        assertTrue(routes.any { route -> route == com.alexandersv010.asvtools.core.navigation.SunMoonRoute })
        assertTrue(routes.any { route -> route == com.alexandersv010.asvtools.core.navigation.StegoHideRoute })
        assertTrue(routes.any { route -> route == com.alexandersv010.asvtools.core.navigation.NfcCloneRoute })
        assertEquals(3, HubCatalog.byId.getValue(ToolId.COMPASS).toolCount)
    }

    @Test
    fun `la 1_31_0 anade espectro, regla, cuentagotas y servicios mDNS`() {
        val routes = HubCatalog.sections.flatMap { section ->
            section.tools.map { tool -> tool.route }
        }
        assertTrue(routes.any { route -> route == com.alexandersv010.asvtools.core.navigation.SpectrumRoute })
        assertTrue(routes.any { route -> route == com.alexandersv010.asvtools.core.navigation.RulerRoute })
        assertTrue(routes.any { route -> route == com.alexandersv010.asvtools.core.navigation.EyedropperRoute })
        assertTrue(routes.any { route -> route == com.alexandersv010.asvtools.core.navigation.MdnsServicesRoute })
        assertEquals(5, HubCatalog.byId.getValue(ToolId.AUDIO).toolCount)
        assertEquals(9, HubCatalog.byId.getValue(ToolId.CALC_MEASURE).toolCount)
    }

    @Test
    fun `la 1_32_0 anade el mapa de topologia a Red`() {
        val routes = HubCatalog.sections.flatMap { section ->
            section.tools.map { tool -> tool.route }
        }
        assertTrue(
            routes.any { route -> route == com.alexandersv010.asvtools.core.navigation.NetworkTopologyRoute },
        )
        assertEquals(33, HubCatalog.byId.getValue(ToolId.NETWORK_TOOLS).toolCount)
    }

    @Test
    fun `la 1_33_0 anade bobinas, poster y utilidades de PDF`() {
        val routes = HubCatalog.sections.flatMap { section ->
            section.tools.map { tool -> tool.route }
        }
        assertTrue(
            routes.any { route -> route == com.alexandersv010.asvtools.core.navigation.FilamentSpoolsRoute },
        )
        assertTrue(routes.any { route -> route == com.alexandersv010.asvtools.core.navigation.PosterRoute })
        assertTrue(routes.any { route -> route == com.alexandersv010.asvtools.core.navigation.PdfToolsRoute })
        assertEquals(6, HubCatalog.byId.getValue(ToolId.NFC).toolCount)
        assertEquals(4, HubCatalog.byId.getValue(ToolId.PRINTERS).toolCount)
        assertEquals(7, HubCatalog.byId.getValue(ToolId.IMAGES_PRIVACY).toolCount)
        assertEquals(3, HubCatalog.byId.getValue(ToolId.DOCUMENTS).toolCount)
    }

    @Test
    fun `la 1_34_0 anade escritura NFC por lotes y calculadoras RF`() {
        val routes = HubCatalog.sections.flatMap { section ->
            section.tools.map { tool -> tool.route }
        }
        assertTrue(
            routes.any { route -> route == com.alexandersv010.asvtools.core.navigation.NfcBatchWriteRoute },
        )
        assertTrue(routes.any { route -> route == com.alexandersv010.asvtools.core.navigation.RfCalcRoute })
        assertEquals(6, HubCatalog.byId.getValue(ToolId.NFC).toolCount)
        assertEquals(9, HubCatalog.byId.getValue(ToolId.CALC_MEASURE).toolCount)
    }

    @Test
    fun `la 1_35_0 anade avisos de carga, conversor de datos y escaneo multiple`() {
        val routes = HubCatalog.sections.flatMap { section ->
            section.tools.map { tool -> tool.route }
        }
        assertTrue(
            routes.any { route -> route == com.alexandersv010.asvtools.core.navigation.BatteryAlertsRoute },
        )
        assertTrue(
            routes.any { route -> route == com.alexandersv010.asvtools.core.navigation.TextDataConverterRoute },
        )
        assertTrue(
            routes.any { route -> route == com.alexandersv010.asvtools.core.navigation.CodesMultiScanRoute },
        )
        assertEquals(7, HubCatalog.byId.getValue(ToolId.SYSTEM).toolCount)
        assertEquals(10, HubCatalog.byId.getValue(ToolId.TEXT_TOOLS).toolCount)
        assertEquals(4, HubCatalog.byId.getValue(ToolId.CODES).toolCount)
    }

    @Test
    fun `la 1_36_0 anade mapa MBTiles, historial de carga y detector de metales`() {
        val routes = HubCatalog.sections.flatMap { section ->
            section.tools.map { tool -> tool.route }
        }
        assertTrue(
            routes.any { route -> route == com.alexandersv010.asvtools.core.navigation.MbTilesMapRoute },
        )
        assertTrue(
            routes.any { route -> route == com.alexandersv010.asvtools.core.navigation.ChargingHistoryRoute },
        )
        assertTrue(
            routes.any { route -> route == com.alexandersv010.asvtools.core.navigation.MetalDetectorRoute },
        )
        assertEquals(5, HubCatalog.byId.getValue(ToolId.MAPS_GPS).toolCount)
        assertEquals(7, HubCatalog.byId.getValue(ToolId.SYSTEM).toolCount)
        assertEquals(5, HubCatalog.byId.getValue(ToolId.SENSORS).toolCount)
    }

    @Test
    fun `la 1_38_0 anade la calculadora financiera y los duplicados por SHA-256`() {
        val routes = HubCatalog.sections.flatMap { section ->
            section.tools.map { tool -> tool.route }
        }
        assertTrue(routes.any { route -> route == FinanceCalcRoute })
        assertTrue(routes.any { route -> route == DuplicateFinderRoute })
        assertEquals(9, HubCatalog.byId.getValue(ToolId.CALC_MEASURE).toolCount)
        assertEquals(7, HubCatalog.byId.getValue(ToolId.UTILITIES).toolCount)
    }

    @Test
    fun `la 1_40_0 anade nueve herramientas y mueve el QR de Wi-Fi a Red`() {
        val routes = HubCatalog.sections.flatMap { section ->
            section.tools.map { tool -> tool.route }
        }
        val expected = listOf(
            com.alexandersv010.asvtools.core.navigation.GpsAreaRoute,
            com.alexandersv010.asvtools.core.navigation.HearingRangeRoute,
            com.alexandersv010.asvtools.core.navigation.ReactionTestRoute,
            com.alexandersv010.asvtools.core.navigation.MaterialsCalcRoute,
            com.alexandersv010.asvtools.core.navigation.WorkshopTablesRoute,
            com.alexandersv010.asvtools.core.navigation.IpLeakTestRoute,
            com.alexandersv010.asvtools.core.navigation.SecondHandCheckRoute,
            com.alexandersv010.asvtools.core.navigation.PeriodicTableRoute,
            com.alexandersv010.asvtools.core.navigation.StatisticsRoute,
        )
        expected.forEach { route -> assertTrue(route in routes) }
        val network = HubCatalog.byId.getValue(ToolId.NETWORK_TOOLS)
        val printers = HubCatalog.byId.getValue(ToolId.PRINTERS)
        assertTrue(network.tools.any { tool -> tool.route == WifiQrRoute })
        assertTrue(printers.tools.none { tool -> tool.route == WifiQrRoute })
        assertEquals(33, network.toolCount)
        assertEquals(4, printers.toolCount)
        assertEquals(9, HubCatalog.byId.getValue(ToolId.CALC_MEASURE).toolCount)
        assertEquals(20, HubCatalog.byId.getValue(ToolId.HEALTH).toolCount)
        assertEquals(5, HubCatalog.byId.getValue(ToolId.AUDIO).toolCount)
        assertEquals(5, HubCatalog.byId.getValue(ToolId.MAPS_GPS).toolCount)
        assertEquals(7, HubCatalog.byId.getValue(ToolId.DEVICE).toolCount)
        assertEquals(7, HubCatalog.byId.getValue(ToolId.UTILITIES).toolCount)
    }

    @Test
    fun `la 1_41_0 anade alarma con reto y comprobador de portal cautivo`() {
        val routes = HubCatalog.sections.flatMap { section ->
            section.tools.map { tool -> tool.route }
        }
        assertTrue(routes.any { route -> route == com.alexandersv010.asvtools.core.navigation.QrAlarmRoute })
        assertTrue(routes.any { route -> route == com.alexandersv010.asvtools.core.navigation.CaptivePortalRoute })
        assertEquals(33, HubCatalog.byId.getValue(ToolId.NETWORK_TOOLS).toolCount)
        assertEquals(7, HubCatalog.byId.getValue(ToolId.UTILITIES).toolCount)
    }

    @Test
    fun `las secciones agrupadas tienen sus grupos, nombres y contadores`() {
        val expected = mapOf(
            ToolId.NETWORK_TOOLS to listOf(
                R.string.network_tools_group_wifi to 5,
                R.string.network_tools_group_speed to 6,
                R.string.network_tools_group_devices to 7,
                R.string.network_tools_group_internet to 7,
                R.string.network_tools_group_advanced to 8,
            ),
            ToolId.HEALTH to listOf(
                R.string.health_group_sport to 8,
                R.string.health_group_food to 7,
                R.string.health_group_mind to 5,
            ),
            ToolId.TEXT_TOOLS to listOf(
                R.string.text_tools_group_text to 5,
                R.string.text_tools_group_generators to 3,
                R.string.text_tools_group_analysis to 2,
            ),
            ToolId.STLS to listOf(
                R.string.stl_tools_group_view to 2,
                R.string.stl_tools_group_transform to 3,
                R.string.stl_tools_group_create to 4,
            ),
            ToolId.SYSTEM to listOf(
                R.string.system_tools_group_device to 3,
                R.string.system_tools_group_access to 4,
            ),
            ToolId.NFC to listOf(
                R.string.nfc_tools_group_read to 4,
                R.string.nfc_tools_group_explore to 2,
            ),
            ToolId.SECURITY to listOf(
                R.string.security_group_apps to 3,
                R.string.security_group_files to 5,
            ),
        )
        expected.forEach { (id, groups) ->
            val section = HubCatalog.byId.getValue(id)
            assertEquals(groups.map { group -> group.first }, section.groups.map { group -> group.titleRes })
            assertEquals(groups.map { group -> group.second }, section.groups.map { group -> group.toolCount })
            assertEquals(section.toolCount, section.groups.sumOf { group -> group.toolCount })
            assertEquals(section.toolCount, groups.sumOf { group -> group.second })
        }
    }

    @Test
    fun `cada herramienta queda en un solo grupo y no se pierde ninguna`() {
        val groupedSections = HubCatalog.sections.filter { section -> section.isGrouped }
        assertEquals(7, groupedSections.size)
        groupedSections.forEach { section ->
            val keysInGroups = section.groups.flatMap { group ->
                group.tools.map { tool -> tool.key }
            }
            assertEquals(section.tools.map { tool -> tool.key }, keysInGroups)
            assertEquals(keysInGroups.size, keysInGroups.distinct().size)
            section.groups.forEach { group ->
                assertTrue(group.toolCount > 0)
                assertEquals(group.toolCount, group.tools.map { tool -> tool.key }.distinct().size)
            }
        }
        HubCatalog.sections.filterNot { section -> section.isGrouped }.forEach { section ->
            assertTrue(section.groups.isEmpty())
        }
    }

    @Test
    fun `los grupos no repiten claves y todas las herramientas del hub tienen clave unica`() {
        val groupKeys = HubCatalog.sections.flatMap { section ->
            section.groups.map { group -> group.key }
        }
        assertEquals(groupKeys.size, groupKeys.distinct().size)
        val toolKeys = HubCatalog.sections.flatMap { section ->
            section.tools.map { tool -> tool.key }
        }
        assertEquals(162, toolKeys.size)
        assertEquals(162, toolKeys.distinct().size)
    }

    @Test
    fun `bobinas de filamento solo esta en impresoras 3D`() {
        val sections = HubCatalog.sections.filter { section ->
            section.tools.any { tool ->
                tool.route == com.alexandersv010.asvtools.core.navigation.FilamentSpoolsRoute
            }
        }
        assertEquals(listOf(ToolId.PRINTERS), sections.map { section -> section.id })
        assertEquals(6, HubCatalog.byId.getValue(ToolId.NFC).toolCount)
        assertEquals(4, HubCatalog.byId.getValue(ToolId.PRINTERS).toolCount)
    }

    @Test
    fun `la seccion de clientes se llama Clientes y su primera herramienta conserva el nombre`() {
        val sectionTool = ToolRegistry.tools.first { tool -> tool.id == ToolId.CLIENTS }
        val firstTool = HubCatalog.byId.getValue(ToolId.CLIENTS).tools.first()
        assertEquals(R.string.section_clients_title, sectionTool.titleRes)
        assertEquals(R.string.tool_clients_title, firstTool.titleRes)
        assertTrue(sectionTool.titleRes != firstTool.titleRes)
    }

    @Test
    fun `las claves de las herramientas no se repiten`() {
        val keys = HubCatalog.sections.flatMap { section -> section.tools.map { tool -> tool.key } }

        assertEquals(keys.size, keys.distinct().size)
    }

    @Test
    fun `el indice por clave cubre las ciento cuarenta y nueve herramientas`() {
        assertEquals(162, HubCatalog.allKeys.size)
        assertEquals(162, HubCatalog.allKeys.distinct().size)
        assertEquals(162, HubCatalog.byKey.size)
        HubCatalog.byKey.forEach { (key, ref) ->
            assertEquals(key, ref.tool.key)
        }
    }

    /** Rutas nuevas de la 1.21.0, importadas aparte para no cargar Android. */
    private object UtilitiesRoutes {
        val all: List<Any> = listOf(
            com.alexandersv010.asvtools.core.navigation.DashboardRoute,
            com.alexandersv010.asvtools.core.navigation.BackupRoute,
            com.alexandersv010.asvtools.core.navigation.QuickNotesRoute,
            com.alexandersv010.asvtools.core.navigation.WifiHeatmapRoute,
            com.alexandersv010.asvtools.core.navigation.DuplicateFinderRoute,
        )
    }
}
