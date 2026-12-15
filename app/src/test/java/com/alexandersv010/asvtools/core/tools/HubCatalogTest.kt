package com.alexandersv010.asvtools.core.tools

import com.alexandersv010.asvtools.core.navigation.GcodeAnalyzerRoute
import com.alexandersv010.asvtools.core.navigation.PrintCostRoute
import com.alexandersv010.asvtools.core.navigation.PrinterListRoute
import com.alexandersv010.asvtools.core.navigation.WifiQrRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Recuento del hub: 19 secciones y 110 herramientas en la 1.23.0 (pieza 2). */
class HubCatalogTest {

    @Test
    fun `el hub tiene diecinueve secciones y ciento diez herramientas`() {
        assertEquals(19, HubCatalog.sections.size)
        assertEquals(110, HubCatalog.totalTools)
    }

    @Test
    fun `la seccion de impresoras esta al final y trae sus cuatro herramientas`() {
        val section = HubCatalog.sections.last()
        assertEquals(ToolId.PRINTERS, section.id)
        assertEquals(4, section.toolCount)
        val routes = section.tools.map { tool -> tool.route }
        assertTrue(routes.any { route -> route == PrinterListRoute })
        assertTrue(routes.any { route -> route == GcodeAnalyzerRoute })
        assertTrue(routes.any { route -> route == PrintCostRoute() })
        assertTrue(routes.any { route -> route == WifiQrRoute })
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
