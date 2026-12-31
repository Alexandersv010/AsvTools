package com.alexandersv010.asvtools.feature.calc.chemistry

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChemistryMathTest {

    @Test
    fun `la tabla tiene los ciento dieciocho elementos`() {
        assertEquals(118, ChemistryMath.elements.size)
        assertEquals((1..118).toList(), ChemistryMath.elements.map { it.number })
        assertTrue(ChemistryMath.elements.all { it.mass > 0.0 && it.symbol.isNotBlank() && it.name.isNotBlank() })
    }

    @Test
    fun `busca elementos por simbolo nombre o numero`() {
        val iron = ChemistryMath.byNumber(26)
        assertNotNull(iron)
        assertEquals("Fe", iron!!.symbol)
        assertEquals(55.845, iron.mass, 0.001)
        assertTrue(ChemistryMath.search("oro").any { element -> element.symbol == "Au" })
        assertEquals("Oro", ChemistryMath.findBySymbol("Au")!!.name)
        assertEquals("H", ChemistryMath.findBySymbol("h")!!.symbol)
        assertEquals(118, ChemistryMath.byNumber(118)!!.number)
        assertNull(ChemistryMath.byNumber(200))
    }

    @Test
    fun `masa y moles en los dos sentidos`() {
        assertEquals(1.0, ChemistryMath.molesFromMass(18.015, 18.015)!!, 1e-6)
        assertEquals(36.03, ChemistryMath.massFromMoles(2.0, 18.015)!!, 0.001)
        assertEquals(0.0, ChemistryMath.molesFromMass(0.0, 18.015)!!, 0.0)
        assertNull(ChemistryMath.molesFromMass(10.0, 0.0))
        assertNull(ChemistryMath.massFromMoles(-1.0, 18.0))
    }

    @Test
    fun `molaridad y masa de soluto`() {
        assertEquals(2.0, ChemistryMath.molarity(0.5, 0.25)!!, 1e-6)
        val solution = ChemistryMath.solutionForMolarity(0.1, 0.5, 58.44)
        assertNotNull(solution)
        assertEquals(2.922, solution!!.massG, 0.001)
        assertNull(ChemistryMath.molarity(1.0, 0.0))
        assertNull(ChemistryMath.solutionForMolarity(0.1, 0.5, 0.0))
    }

    @Test
    fun `dilucion conserva moles y calcula disolvente`() {
        val result = ChemistryMath.dilution(2.0, 0.1, 0.5)
        assertNotNull(result)
        assertEquals(0.4, result!!.finalVolumeL, 1e-6)
        assertEquals(0.3, result.solventToAddL, 1e-6)
        assertNull(ChemistryMath.dilution(0.5, 0.1, 2.0))
        assertNull(ChemistryMath.dilution(1.0, 0.1, 0.0))
    }
}
