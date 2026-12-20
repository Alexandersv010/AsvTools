package com.alexandersv010.asvtools.core.tools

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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Recuento del hub: 20 secciones y 128 herramientas en la 1.27.0. */
class HubCatalogTest {

    @Test
    fun `el hub tiene veinte secciones y ciento veintiocho herramientas`() {
        assertEquals(20, HubCatalog.sections.size)
        assertEquals(128, HubCatalog.totalTools)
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
    fun `la seccion de texto anade el conversor de texto`() {
        val section = HubCatalog.byId.getValue(ToolId.TEXT_TOOLS)
        assertEquals(9, section.toolCount)
        assertTrue(
            section.tools.any { tool ->
                tool.route == com.alexandersv010.asvtools.core.navigation.TextConverterRoute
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
        assertEquals(3, HubCatalog.byId.getValue(ToolId.CODES).toolCount)
        assertEquals(5, HubCatalog.byId.getValue(ToolId.SYSTEM).toolCount)
        assertEquals(5, HubCatalog.byId.getValue(ToolId.IMAGES_PRIVACY).toolCount)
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
        assertTrue(routes.any { route -> route == WifiQrRoute })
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
    fun `la seccion de utilidades trae las cuatro herramientas nuevas`() {
        val utilities = HubCatalog.byId.getValue(ToolId.UTILITIES)

        assertEquals(4, utilities.toolCount)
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
        assertEquals(26, HubCatalog.byId.getValue(ToolId.NETWORK_TOOLS).toolCount)
        assertEquals(4, HubCatalog.byId.getValue(ToolId.NFC).toolCount)
        assertEquals(7, HubCatalog.byId.getValue(ToolId.SECURITY).toolCount)
    }

    @Test
    fun `las claves de las herramientas no se repiten`() {
        val keys = HubCatalog.sections.flatMap { section -> section.tools.map { tool -> tool.key } }

        assertEquals(keys.size, keys.distinct().size)
    }

    @Test
    fun `el indice por clave cubre las ciento veintiocho herramientas`() {
        assertEquals(128, HubCatalog.allKeys.size)
        assertEquals(128, HubCatalog.allKeys.distinct().size)
        assertEquals(128, HubCatalog.byKey.size)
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
        )
    }
}
