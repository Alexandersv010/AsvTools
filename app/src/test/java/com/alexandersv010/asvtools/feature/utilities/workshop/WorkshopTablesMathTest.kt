package com.alexandersv010.asvtools.feature.utilities.workshop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkshopTablesMathTest {

    @Test
    fun `tabla metrica completa con brocas crecientes`() {
        assertTrue(WorkshopTablesMath.metricThreads.size >= 12)
        val m6 = WorkshopTablesMath.metricThreads.first { it.label == "M6" }
        assertEquals(6.0, m6.diameterMm, 0.0)
        assertEquals(1.0, m6.pitchMm, 0.0)
        assertEquals(5.0, m6.tapDrillMm, 0.0)
        assertEquals(6.6, m6.clearanceDrillMm, 0.0)
        assertTrue(WorkshopTablesMath.metricThreads.zipWithNext().all { (a, b) -> a.diameterMm < b.diameterMm })
    }

    @Test
    fun `tabla whitworth con broca en milimetros`() {
        val quarter = WorkshopTablesMath.whitworthThreads.first { it.label.startsWith("1/4") }
        assertEquals(20, quarter.tpi)
        assertEquals(6.35, quarter.majorMm, 0.01)
        assertEquals(5.10, quarter.tapDrillMm, 0.01)
        assertTrue(WorkshopTablesMath.whitworthThreads.size >= 10)
    }

    @Test
    fun `busca taco por broca o por tornillo`() {
        val plug8 = WorkshopTablesMath.plugForDrill(8.0)
        assertNotNull(plug8)
        assertEquals("5–6 mm", plug8!!.screwLabel)
        assertEquals(plug8, WorkshopTablesMath.plugForScrew(5.0))
        assertEquals(plug8, WorkshopTablesMath.plugForScrew(6.0))
        assertNull(WorkshopTablesMath.plugForDrill(7.0))
        assertNull(WorkshopTablesMath.plugForScrew(0.0))
    }

    @Test
    fun `filtra las tablas por texto`() {
        val metric = WorkshopTablesMath.filterMetric("m10")
        assertEquals(listOf("M10"), metric.map { it.label })
        assertTrue(WorkshopTablesMath.filterMetric("zzz").isEmpty())
        assertEquals(WorkshopTablesMath.metricThreads, WorkshopTablesMath.filterMetric(""))
        assertEquals(WorkshopTablesMath.whitworthThreads, WorkshopTablesMath.filterWhitworth(""))
        assertEquals(WorkshopTablesMath.wallPlugs, WorkshopTablesMath.filterPlugs(""))
        assertFalse(WorkshopTablesMath.filterPlugs("hormigón").isEmpty())
    }

    @Test
    fun `tacos ordenados por diametro y carga creciente`() {
        val plugs = WorkshopTablesMath.wallPlugs
        assertTrue(plugs.zipWithNext().all { (a, b) -> a.drillMm < b.drillMm && a.guideKg < b.guideKg })
    }
}
