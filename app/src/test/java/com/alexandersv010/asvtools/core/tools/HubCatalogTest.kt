package com.alexandersv010.asvtools.core.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Recuento del hub: 18 secciones y 106 herramientas en la 1.21.0. */
class HubCatalogTest {

    @Test
    fun `el hub tiene dieciocho secciones y ciento seis herramientas`() {
        assertEquals(18, HubCatalog.sections.size)
        assertEquals(106, HubCatalog.totalTools)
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
