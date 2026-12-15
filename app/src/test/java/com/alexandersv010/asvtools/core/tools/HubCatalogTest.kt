package com.alexandersv010.asvtools.core.tools

import com.alexandersv010.asvtools.core.navigation.GcodeAnalyzerRoute
import com.alexandersv010.asvtools.core.navigation.PrintCostRoute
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

/** Recuento del hub: 20 secciones y 119 herramientas en la 1.23.0 (pieza 4). */
class HubCatalogTest {

    @Test
    fun `el hub tiene veinte secciones y ciento diecinueve herramientas`() {
        assertEquals(20, HubCatalog.sections.size)
        assertEquals(119, HubCatalog.totalTools)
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
    fun `las claves de las herramientas no se repiten`() {
        val keys = HubCatalog.sections.flatMap { section -> section.tools.map { tool -> tool.key } }

        assertEquals(keys.size, keys.distinct().size)
    }

    @Test
    fun `el indice por clave cubre las ciento diecinueve herramientas`() {
        assertEquals(119, HubCatalog.allKeys.size)
        assertEquals(119, HubCatalog.allKeys.distinct().size)
        assertEquals(119, HubCatalog.byKey.size)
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
