package com.alexandersv010.asvtools.core.tools

import com.alexandersv010.asvtools.core.navigation.BarcodeGeneratorRoute
import com.alexandersv010.asvtools.core.navigation.ClientAccountDetailRoute
import com.alexandersv010.asvtools.core.navigation.QuoteFormRoute
import com.alexandersv010.asvtools.core.navigation.ReminderFormRoute
import com.alexandersv010.asvtools.core.navigation.RouteTrackerRoute
import com.alexandersv010.asvtools.core.navigation.ScanHistoryRoute
import com.alexandersv010.asvtools.core.navigation.StlViewerRoute
import com.alexandersv010.asvtools.core.navigation.WaypointDetailRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** El armazón común debe reconocer la sección de cada ruta y de cada ayuda. */
class ToolSectionMapperTest {

    @Test
    fun `las 162 entradas del catalogo resuelven su seccion`() {
        val sectionsByRoute = mutableMapOf<String, MutableSet<ToolId>>()
        HubCatalog.sections.forEach { section ->
            section.tools.forEach { tool ->
                val route = tool.route ?: return@forEach
                val routeName = route::class.qualifiedName ?: return@forEach
                sectionsByRoute.getOrPut(routeName) { mutableSetOf() } += section.id
            }
        }
        var count = 0
        HubCatalog.sections.forEach { section ->
            section.tools.forEach { tool ->
                val route = tool.route ?: return@forEach
                val routeName = route::class.qualifiedName
                val resolved = ToolSectionMapper.sectionForRoute(routeName)
                assertTrue(
                    "Sección incorrecta para ${tool.key}",
                    resolved in sectionsByRoute[routeName].orEmpty(),
                )
                count += 1
            }
        }
        assertEquals(162, count)
        assertEquals(20, HubCatalog.sections.size)
    }

    @Test
    fun `las rutas con argumentos y las auxiliares tambien resuelven`() {
        assertEquals(
            ToolId.CLIENTS,
            ToolSectionMapper.sectionForRoute(
                "com.alexandersv010.asvtools.core.navigation.QuoteFormRoute/{quoteId}",
            ),
        )
        assertEquals(ToolId.CODES, ToolSectionMapper.sectionForRoute(BarcodeGeneratorRoute::class.qualifiedName))
        assertEquals(ToolId.CLIENTS, ToolSectionMapper.sectionForRoute(QuoteFormRoute().let { it::class.qualifiedName }))
        assertEquals(
            ToolId.CLIENTS,
            ToolSectionMapper.sectionForRoute(ClientAccountDetailRoute::class.qualifiedName),
        )
        assertEquals(
            ToolId.CLIENTS,
            ToolSectionMapper.sectionForRoute(ReminderFormRoute::class.qualifiedName),
        )
        assertEquals(
            ToolId.COMPASS,
            ToolSectionMapper.sectionForRoute(RouteTrackerRoute::class.qualifiedName),
        )
        assertEquals(
            ToolId.NETWORK_TOOLS,
            ToolSectionMapper.sectionForRoute(ScanHistoryRoute::class.qualifiedName),
        )
        assertEquals(
            ToolId.STLS,
            ToolSectionMapper.sectionForRoute(StlViewerRoute::class.qualifiedName),
        )
        assertEquals(
            ToolId.MAPS_GPS,
            ToolSectionMapper.sectionForRoute(WaypointDetailRoute::class.qualifiedName),
        )
    }

    @Test
    fun `cada seccion tiene su frase corta y las desconocidas no se inventan`() {
        ToolId.entries.forEach { id ->
            assertNotNull(HubCatalog.byId[id])
            assertTrue(sectionIntroRes(id) != 0)
        }
        assertNull(ToolSectionMapper.sectionForRoute(null))
        assertNull(ToolSectionMapper.sectionForRoute(""))
        assertNull(ToolSectionMapper.sectionForRoute("com.ejemplo.RutaQueNoExiste"))
    }
}
