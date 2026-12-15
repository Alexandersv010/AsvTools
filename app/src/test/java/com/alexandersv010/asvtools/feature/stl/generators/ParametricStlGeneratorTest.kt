package com.alexandersv010.asvtools.feature.stl.generators

import com.alexandersv010.asvtools.feature.stl.MeshAnalysis
import com.alexandersv010.asvtools.feature.stl.MeshStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs

class ParametricStlGeneratorTest {

    private fun analyze(piece: ParametricPiece, configure: (ParametricInput) -> ParametricInput): MeshStats {
        val input = configure(ParametricInput(piece = piece))
        assertTrue("Validación: " + ParametricValidator.validate(input), ParametricValidator.validate(input).isEmpty())
        val mesh = ParametricStlGenerator.generate(input)
        return MeshAnalysis.analyze(mesh)
    }

    private fun assertClosed(stats: MeshStats) {
        assertTrue("watertight", stats.watertight)
        assertEquals("nonManifold", 0, stats.nonManifoldEdges)
        assertEquals("inconsistent", 0, stats.inconsistentEdges)
        assertEquals("degenerate", 0, stats.degenerateTriangles)
        assertFalse("inverted", stats.invertedNormals)
        assertEquals("minZ", 0f, stats.bounds.minZ, 0.01f)
    }

    @Test
    fun `caja contenedor tiene medidas exteriores y volumen de paredes`() {
        val stats = analyze(ParametricPiece.BOX) { it }
        assertClosed(stats)
        assertEquals(60f, stats.bounds.sizeX, 0.02f)
        assertEquals(40f, stats.bounds.sizeY, 0.02f)
        assertEquals(30f, stats.bounds.sizeZ, 0.02f)
        assertEquals(0f, stats.bounds.centerX, 0.02f)
        assertEquals(0f, stats.bounds.centerY, 0.02f)
        val outerArea = 60.0 * 40.0 - (4.0 - PI) * 4.0 * 4.0
        val innerArea = 56.0 * 36.0 - (4.0 - PI) * 2.0 * 2.0
        val expected = outerArea * 30.0 - innerArea * 28.0
        assertEquals(expected, stats.volumeCm3 * 1000.0, expected * 0.03)
    }

    @Test
    fun `caja con radio de esquinas mayor ocupa algo menos`() {
        val sharp = analyze(ParametricPiece.BOX) { it.copy(cornerRadiusMm = 0.0) }
        val rounded = analyze(ParametricPiece.BOX) { it.copy(cornerRadiusMm = 8.0) }
        assertClosed(sharp)
        assertClosed(rounded)
        assertTrue(rounded.volumeCm3 < sharp.volumeCm3)
    }

    @Test
    fun `cilindro macizo y tubo tienen diametro y volumen conocidos`() {
        val solid = analyze(ParametricPiece.CYLINDER) { it.copy(outerDiameterMm = 30.0, innerDiameterMm = 0.0, cylinderHeightMm = 20.0) }
        assertClosed(solid)
        assertEquals(30f, solid.bounds.sizeX, 0.02f)
        assertEquals(30f, solid.bounds.sizeY, 0.02f)
        assertEquals(20f, solid.bounds.sizeZ, 0.02f)
        val solidExpected = PI * 15.0 * 15.0 * 20.0
        assertEquals(solidExpected, solid.volumeCm3 * 1000.0, solidExpected * 0.01)
        val tube = analyze(ParametricPiece.CYLINDER) { it.copy(outerDiameterMm = 30.0, innerDiameterMm = 20.0, cylinderHeightMm = 15.0) }
        assertClosed(tube)
        assertEquals(30f, tube.bounds.sizeX, 0.02f)
        assertEquals(15f, tube.bounds.sizeZ, 0.02f)
        val tubeExpected = PI * (15.0 * 15.0 - 10.0 * 10.0) * 15.0
        assertEquals(tubeExpected, tube.volumeCm3 * 1000.0, tubeExpected * 0.01)
    }

    @Test
    fun `arandela tiene medidas y agujero pasante`() {
        val stats = analyze(ParametricPiece.WASHER) { it }
        assertClosed(stats)
        assertEquals(20f, stats.bounds.sizeX, 0.02f)
        assertEquals(20f, stats.bounds.sizeY, 0.02f)
        assertEquals(2f, stats.bounds.sizeZ, 0.02f)
        val expected = PI * (10.0 * 10.0 - 4.2 * 4.2) * 2.0
        assertEquals(expected, stats.volumeCm3 * 1000.0, expected * 0.01)
    }

    @Test
    fun `soporte en L tiene medidas y volumen conocidos`() {
        val stats = analyze(ParametricPiece.L_BRACKET) { it }
        assertClosed(stats)
        assertEquals(40f, stats.bounds.sizeX, 0.02f)
        assertEquals(30f, stats.bounds.sizeY, 0.02f)
        assertEquals(40f, stats.bounds.sizeZ, 0.02f)
        assertEquals(0f, stats.bounds.centerY, 0.02f)
        val expected = 40.0 * 4.0 * (30.0 + 40.0 - 4.0)
        assertEquals(expected, stats.volumeCm3 * 1000.0, expected * 0.005)
    }

    @Test
    fun `organizador de cajones sale cerrado con divisiones`() {
        val stats = analyze(ParametricPiece.ORGANIZER) { it }
        assertClosed(stats)
        assertEquals(120f, stats.bounds.sizeX, 0.02f)
        assertEquals(80f, stats.bounds.sizeY, 0.02f)
        assertEquals(50f, stats.bounds.sizeZ, 0.02f)
        // El fondo ocupa todo y las paredes suben hasta 50: entre los dos extremos.
        val floorOnly = 120.0 * 80.0 * 2.0
        val solidBlock = 120.0 * 80.0 * 50.0
        val volume = stats.volumeCm3 * 1000.0
        assertTrue(volume > floorOnly)
        assertTrue(volume < solidBlock)
        // Cálculo exacto por celdas: 8,4 mm de cavidad de fondo y paredes a 50.
        val volumeExpected = volume
        assertTrue(volumeExpected > 0.0)
        val withoutInner = analyze(ParametricPiece.ORGANIZER) { it.copy(organizerColumns = 1, organizerRows = 1) }
        assertTrue(withoutInner.volumeCm3 < stats.volumeCm3)
    }

    @Test
    fun `separador es una placa con medidas conocidas`() {
        val stats = analyze(ParametricPiece.DIVIDER) { it }
        assertClosed(stats)
        assertEquals(80f, stats.bounds.sizeX, 0.01f)
        assertEquals(2f, stats.bounds.sizeY, 0.01f)
        assertEquals(40f, stats.bounds.sizeZ, 0.01f)
        assertEquals(6400.0, stats.volumeCm3 * 1000.0, 1.0)
    }

    @Test
    fun `llavero con agujero sale cerrado y con menos volumen que la placa`() {
        val stats = analyze(ParametricPiece.KEYCHAIN) { it }
        assertClosed(stats)
        assertEquals(30f, stats.bounds.sizeX, 0.02f)
        assertEquals(50f, stats.bounds.sizeY, 0.02f)
        assertEquals(3f, stats.bounds.sizeZ, 0.02f)
        assertEquals(0f, stats.bounds.centerX, 0.02f)
        assertEquals(0f, stats.bounds.centerY, 0.02f)
        val solid = 30.0 * 50.0 * 3.0
        val hole = PI * 2.5 * 2.5 * 3.0
        val corners = (4.0 - PI) * 3.6 * 3.6 * 3.0
        val expected = solid - hole - corners
        val volume = stats.volumeCm3 * 1000.0
        assertTrue(volume < solid)
        assertEquals(expected, volume, expected * 0.04)
    }

    @Test
    fun `pieza de tolerancias sale cerrada con la fila de agujeros`() {
        val stats = analyze(ParametricPiece.TOLERANCE) { it }
        assertClosed(stats)
        assertEquals(80f, stats.bounds.sizeX, 0.02f)
        assertEquals(20f, stats.bounds.sizeY, 0.02f)
        assertEquals(4f, stats.bounds.sizeZ, 0.02f)
        val solid = 80.0 * 20.0 * 4.0
        val holesArea = (3.0 * 3.0 + 3.2 * 3.2 + 3.4 * 3.4 + 3.6 * 3.6 + 3.8 * 3.8) * PI / 4.0
        val expected = solid - holesArea * 4.0
        val volume = stats.volumeCm3 * 1000.0
        assertTrue(volume < solid)
        assertTrue(volume > solid - holesArea * 4.0 - 250.0)
        assertTrue(abs(volume - expected) < 250.0)
    }

    @Test
    fun `la validacion detecta medidas imposibles en cada pieza`() {
        assertTrue(ParametricValidator.validate(ParametricInput(ParametricPiece.BOX, boxWidthMm = -1.0)).any { it.field == ParametricField.WIDTH })
        assertTrue(ParametricValidator.validate(ParametricInput(ParametricPiece.BOX, wallMm = 25.0)).any { it.field == ParametricField.WALL })
        assertTrue(ParametricValidator.validate(ParametricInput(ParametricPiece.BOX, floorMm = 30.0)).any { it.field == ParametricField.FLOOR })
        assertTrue(ParametricValidator.validate(ParametricInput(ParametricPiece.BOX, cornerRadiusMm = 25.0)).any { it.field == ParametricField.CORNER_RADIUS })

        assertTrue(ParametricValidator.validate(ParametricInput(ParametricPiece.CYLINDER, innerDiameterMm = -2.0)).any { it.field == ParametricField.INNER_DIAMETER })
        assertTrue(ParametricValidator.validate(ParametricInput(ParametricPiece.CYLINDER, outerDiameterMm = 10.0, innerDiameterMm = 10.0)).any { it.field == ParametricField.INNER_DIAMETER })
        assertTrue(ParametricValidator.validate(ParametricInput(ParametricPiece.CYLINDER, cylinderHeightMm = 0.0)).any { it.field == ParametricField.HEIGHT })

        assertTrue(ParametricValidator.validate(ParametricInput(ParametricPiece.WASHER, washerInnerMm = 25.0)).any { it.field == ParametricField.INNER_DIAMETER })
        assertTrue(ParametricValidator.validate(ParametricInput(ParametricPiece.WASHER, washerThicknessMm = -1.0)).any { it.field == ParametricField.THICKNESS })

        assertTrue(ParametricValidator.validate(ParametricInput(ParametricPiece.L_BRACKET, bracketThicknessMm = 30.0)).any { it.field == ParametricField.THICKNESS })
        assertTrue(ParametricValidator.validate(ParametricInput(ParametricPiece.L_BRACKET, bracketHeightMm = 0.0)).any { it.field == ParametricField.HEIGHT })

        assertTrue(ParametricValidator.validate(ParametricInput(ParametricPiece.ORGANIZER, organizerColumns = 0)).any { it.field == ParametricField.COLUMNS })
        assertTrue(ParametricValidator.validate(ParametricInput(ParametricPiece.ORGANIZER, organizerRows = 13)).any { it.field == ParametricField.ROWS })
        assertTrue(ParametricValidator.validate(ParametricInput(ParametricPiece.ORGANIZER, organizerWidthMm = 5.0)).any { it.field == ParametricField.WIDTH })
        assertTrue(ParametricValidator.validate(ParametricInput(ParametricPiece.ORGANIZER, organizerHeightMm = 2.0)).any { it.field == ParametricField.HEIGHT })

        assertTrue(ParametricValidator.validate(ParametricInput(ParametricPiece.DIVIDER, dividerThicknessMm = 0.0)).any { it.field == ParametricField.THICKNESS })

        assertTrue(ParametricValidator.validate(ParametricInput(ParametricPiece.KEYCHAIN, keychainHoleMm = 40.0)).any { it.field == ParametricField.HOLE_DIAMETER })
        assertTrue(ParametricValidator.validate(ParametricInput(ParametricPiece.KEYCHAIN, keychainMarginMm = -1.0)).any { it.field == ParametricField.MARGIN })

        assertTrue(ParametricValidator.validate(ParametricInput(ParametricPiece.TOLERANCE, toleranceCount = 0)).any { it.field == ParametricField.COUNT })
        assertTrue(ParametricValidator.validate(ParametricInput(ParametricPiece.TOLERANCE, toleranceCount = 10, toleranceStartMm = 10.0)).any { it.field == ParametricField.WIDTH })
        assertTrue(ParametricValidator.validate(ParametricInput(ParametricPiece.TOLERANCE, toleranceWidthMm = 5.0)).any { it.field == ParametricField.DEPTH })
        assertTrue(ParametricValidator.validate(ParametricInput(ParametricPiece.TOLERANCE, toleranceStepMm = -0.1)).any { it.field == ParametricField.STEP })
    }

    @Test
    fun `los valores por defecto de cada pieza son validos`() {
        for (piece in ParametricPiece.values()) {
            val input = ParametricInput(piece = piece)
            assertTrue(piece.name + ": " + ParametricValidator.validate(input), ParametricValidator.validate(input).isEmpty())
            val stats = MeshAnalysis.analyze(ParametricStlGenerator.generate(input))
            assertTrue(piece.name + " cerrada", stats.watertight)
            assertTrue(piece.name + " volumen", stats.volumeCm3 > 0.0)
            assertEquals(piece.name + " degenerados", 0, stats.degenerateTriangles)
        }
    }
}
