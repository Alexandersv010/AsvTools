package com.alexandersv010.asvtools.feature.stl.generators

import com.alexandersv010.asvtools.feature.stl.MeshTransform
import com.alexandersv010.asvtools.feature.stl.TriangleMesh
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

enum class ParametricPiece {
    BOX,
    CYLINDER,
    WASHER,
    L_BRACKET,
    ORGANIZER,
    DIVIDER,
    KEYCHAIN,
    TOLERANCE,
}

enum class ParametricField {
    WIDTH,
    DEPTH,
    HEIGHT,
    WALL,
    FLOOR,
    CORNER_RADIUS,
    OUTER_DIAMETER,
    INNER_DIAMETER,
    THICKNESS,
    COLUMNS,
    ROWS,
    HOLE_DIAMETER,
    MARGIN,
    START_DIAMETER,
    STEP,
    COUNT,
    TOTAL,
}

enum class ParametricIssue {
    MUST_BE_POSITIVE,
    MUST_BE_NON_NEGATIVE,
    TOO_LARGE,
    TOO_SMALL,
    OUT_OF_RANGE,
}

data class ParametricError(
    val field: ParametricField,
    val issue: ParametricIssue,
)

data class ParametricInput(
    val piece: ParametricPiece = ParametricPiece.BOX,
    // Caja / contenedor.
    val boxWidthMm: Double = 60.0,
    val boxDepthMm: Double = 40.0,
    val boxHeightMm: Double = 30.0,
    val wallMm: Double = 2.0,
    val floorMm: Double = 2.0,
    val cornerRadiusMm: Double = 4.0,
    // Cilindro / tubo / arandela.
    val outerDiameterMm: Double = 30.0,
    val innerDiameterMm: Double = 0.0,
    val cylinderHeightMm: Double = 20.0,
    val washerOuterMm: Double = 20.0,
    val washerInnerMm: Double = 8.4,
    val washerThicknessMm: Double = 2.0,
    // Soporte en L.
    val bracketWidthMm: Double = 40.0,
    val bracketDepthMm: Double = 30.0,
    val bracketHeightMm: Double = 40.0,
    val bracketThicknessMm: Double = 4.0,
    // Organizador de cajones.
    val organizerWidthMm: Double = 120.0,
    val organizerDepthMm: Double = 80.0,
    val organizerHeightMm: Double = 50.0,
    val organizerWallMm: Double = 2.0,
    val organizerColumns: Int = 3,
    val organizerRows: Int = 2,
    // Separador.
    val dividerWidthMm: Double = 80.0,
    val dividerHeightMm: Double = 40.0,
    val dividerThicknessMm: Double = 2.0,
    // Llavero con agujero.
    val keychainWidthMm: Double = 30.0,
    val keychainHeightMm: Double = 50.0,
    val keychainThicknessMm: Double = 3.0,
    val keychainHoleMm: Double = 5.0,
    val keychainMarginMm: Double = 3.0,
    // Pieza de prueba de tolerancias.
    val toleranceLengthMm: Double = 80.0,
    val toleranceWidthMm: Double = 20.0,
    val toleranceThicknessMm: Double = 4.0,
    val toleranceStartMm: Double = 3.0,
    val toleranceStepMm: Double = 0.2,
    val toleranceCount: Int = 5,
    val toleranceMarginMm: Double = 3.0,
)

/** Validación pura de los parámetros de cada pieza paramétrica. */
object ParametricValidator {

    fun validate(input: ParametricInput): List<ParametricError> {
        val errors = ArrayList<ParametricError>()
        fun positive(field: ParametricField, value: Double) {
            if (!value.isFinite() || value <= 0.0) errors += ParametricError(field, ParametricIssue.MUST_BE_POSITIVE)
        }
        fun nonNegative(field: ParametricField, value: Double) {
            if (!value.isFinite() || value < 0.0) errors += ParametricError(field, ParametricIssue.MUST_BE_NON_NEGATIVE)
        }
        when (input.piece) {
            ParametricPiece.BOX -> {
                positive(ParametricField.WIDTH, input.boxWidthMm)
                positive(ParametricField.DEPTH, input.boxDepthMm)
                positive(ParametricField.HEIGHT, input.boxHeightMm)
                positive(ParametricField.WALL, input.wallMm)
                positive(ParametricField.FLOOR, input.floorMm)
                nonNegative(ParametricField.CORNER_RADIUS, input.cornerRadiusMm)
                val minSide = min(input.boxWidthMm, input.boxDepthMm)
                if (input.wallMm > 0.0 && input.wallMm * 2.0 >= minSide) {
                    errors += ParametricError(ParametricField.WALL, ParametricIssue.TOO_LARGE)
                }
                if (input.boxHeightMm > 0.0 && input.floorMm >= input.boxHeightMm) {
                    errors += ParametricError(ParametricField.FLOOR, ParametricIssue.TOO_LARGE)
                }
                if (input.cornerRadiusMm > 0.0 && input.cornerRadiusMm * 2.0 > minSide + 1e-9) {
                    errors += ParametricError(ParametricField.CORNER_RADIUS, ParametricIssue.TOO_LARGE)
                }
            }

            ParametricPiece.CYLINDER -> {
                positive(ParametricField.OUTER_DIAMETER, input.outerDiameterMm)
                positive(ParametricField.HEIGHT, input.cylinderHeightMm)
                nonNegative(ParametricField.INNER_DIAMETER, input.innerDiameterMm)
                if (input.innerDiameterMm > 0.0 && input.outerDiameterMm > 0.0 &&
                    input.innerDiameterMm > input.outerDiameterMm - 0.8 + 1e-9
                ) {
                    errors += ParametricError(ParametricField.INNER_DIAMETER, ParametricIssue.TOO_LARGE)
                }
            }

            ParametricPiece.WASHER -> {
                positive(ParametricField.OUTER_DIAMETER, input.washerOuterMm)
                positive(ParametricField.INNER_DIAMETER, input.washerInnerMm)
                positive(ParametricField.THICKNESS, input.washerThicknessMm)
                if (input.washerOuterMm > 0.0 && input.washerInnerMm > 0.0 &&
                    input.washerInnerMm > input.washerOuterMm - 0.8 + 1e-9
                ) {
                    errors += ParametricError(ParametricField.INNER_DIAMETER, ParametricIssue.TOO_LARGE)
                }
            }

            ParametricPiece.L_BRACKET -> {
                positive(ParametricField.WIDTH, input.bracketWidthMm)
                positive(ParametricField.DEPTH, input.bracketDepthMm)
                positive(ParametricField.HEIGHT, input.bracketHeightMm)
                positive(ParametricField.THICKNESS, input.bracketThicknessMm)
                val minSide = min(input.bracketDepthMm, input.bracketHeightMm)
                if (input.bracketThicknessMm > 0.0 && input.bracketThicknessMm >= minSide - 1e-9) {
                    errors += ParametricError(ParametricField.THICKNESS, ParametricIssue.TOO_LARGE)
                }
            }

            ParametricPiece.ORGANIZER -> {
                positive(ParametricField.WIDTH, input.organizerWidthMm)
                positive(ParametricField.DEPTH, input.organizerDepthMm)
                positive(ParametricField.HEIGHT, input.organizerHeightMm)
                positive(ParametricField.WALL, input.organizerWallMm)
                if (input.organizerColumns !in 1..12) {
                    errors += ParametricError(ParametricField.COLUMNS, ParametricIssue.OUT_OF_RANGE)
                }
                if (input.organizerRows !in 1..12) {
                    errors += ParametricError(ParametricField.ROWS, ParametricIssue.OUT_OF_RANGE)
                }
                if (input.organizerColumns in 1..12 && input.organizerWidthMm > 0.0 && input.organizerWallMm > 0.0) {
                    val needed = (input.organizerColumns + 1) * input.organizerWallMm
                    if (needed >= input.organizerWidthMm - 1e-9) {
                        errors += ParametricError(ParametricField.WIDTH, ParametricIssue.TOO_SMALL)
                    }
                }
                if (input.organizerRows in 1..12 && input.organizerDepthMm > 0.0 && input.organizerWallMm > 0.0) {
                    val needed = (input.organizerRows + 1) * input.organizerWallMm
                    if (needed >= input.organizerDepthMm - 1e-9) {
                        errors += ParametricError(ParametricField.DEPTH, ParametricIssue.TOO_SMALL)
                    }
                }
                if (input.organizerHeightMm > 0.0 && input.organizerWallMm > 0.0 &&
                    input.organizerHeightMm <= input.organizerWallMm + 1e-9
                ) {
                    errors += ParametricError(ParametricField.HEIGHT, ParametricIssue.TOO_SMALL)
                }
            }

            ParametricPiece.DIVIDER -> {
                positive(ParametricField.WIDTH, input.dividerWidthMm)
                positive(ParametricField.HEIGHT, input.dividerHeightMm)
                positive(ParametricField.THICKNESS, input.dividerThicknessMm)
            }

            ParametricPiece.KEYCHAIN -> {
                positive(ParametricField.WIDTH, input.keychainWidthMm)
                positive(ParametricField.HEIGHT, input.keychainHeightMm)
                positive(ParametricField.THICKNESS, input.keychainThicknessMm)
                positive(ParametricField.HOLE_DIAMETER, input.keychainHoleMm)
                positive(ParametricField.MARGIN, input.keychainMarginMm)
                val minSide = min(input.keychainWidthMm, input.keychainHeightMm)
                if (input.keychainHoleMm > 0.0 && input.keychainMarginMm > 0.0 &&
                    input.keychainHoleMm + 2.0 * input.keychainMarginMm > minSide + 1e-9
                ) {
                    errors += ParametricError(ParametricField.HOLE_DIAMETER, ParametricIssue.TOO_LARGE)
                }
            }

            ParametricPiece.TOLERANCE -> {
                positive(ParametricField.WIDTH, input.toleranceLengthMm)
                positive(ParametricField.DEPTH, input.toleranceWidthMm)
                positive(ParametricField.THICKNESS, input.toleranceThicknessMm)
                positive(ParametricField.START_DIAMETER, input.toleranceStartMm)
                nonNegative(ParametricField.STEP, input.toleranceStepMm)
                positive(ParametricField.MARGIN, input.toleranceMarginMm)
                if (input.toleranceCount !in 1..10) {
                    errors += ParametricError(ParametricField.COUNT, ParametricIssue.OUT_OF_RANGE)
                } else if (input.toleranceStartMm > 0.0 && input.toleranceStepMm >= 0.0 && input.toleranceMarginMm > 0.0) {
                    val count = input.toleranceCount
                    val maxDiameter = input.toleranceStartMm + (count - 1) * input.toleranceStepMm
                    val sumDiameters = count * input.toleranceStartMm +
                        input.toleranceStepMm * count * (count - 1) / 2.0
                    val totalX = sumDiameters + (count + 1) * input.toleranceMarginMm
                    if (totalX > input.toleranceLengthMm + 1e-9) {
                        errors += ParametricError(ParametricField.WIDTH, ParametricIssue.TOO_SMALL)
                    }
                    if (maxDiameter + 2.0 * input.toleranceMarginMm > input.toleranceWidthMm + 1e-9) {
                        errors += ParametricError(ParametricField.DEPTH, ParametricIssue.TOO_SMALL)
                    }
                }
            }
        }
        return errors
    }
}

/** Genera cada pieza paramétrica con medidas conocidas y malla cerrada. */
object ParametricStlGenerator {

    private const val CIRCLE_SEGMENTS = 48
    private const val CORNER_SEGMENTS = 4
    private const val MASK_BUDGET_CELLS = 6000

    fun generate(input: ParametricInput): TriangleMesh {
        require(ParametricValidator.validate(input).isEmpty()) { "Parámetros no válidos" }
        return when (input.piece) {
            ParametricPiece.BOX -> buildBox(input)
            ParametricPiece.CYLINDER -> buildCylinder(input)
            ParametricPiece.WASHER -> buildWasher(input)
            ParametricPiece.L_BRACKET -> buildBracket(input)
            ParametricPiece.ORGANIZER -> buildOrganizer(input)
            ParametricPiece.DIVIDER -> buildDivider(input)
            ParametricPiece.KEYCHAIN -> buildKeychain(input)
            ParametricPiece.TOLERANCE -> buildTolerance(input)
        }
    }

    private fun buildBox(input: ParametricInput): TriangleMesh {
        val outer = MeshBuilders.roundRect(input.boxWidthMm, input.boxDepthMm, input.cornerRadiusMm, CORNER_SEGMENTS)
        val innerRadius = kotlin.math.max(input.cornerRadiusMm - input.wallMm, 0.01)
        val inner = MeshBuilders.roundRect(
            input.boxWidthMm - 2.0 * input.wallMm,
            input.boxDepthMm - 2.0 * input.wallMm,
            innerRadius,
            CORNER_SEGMENTS,
        )
        return MeshBuilders.containerRing(outer, inner, input.boxHeightMm, input.floorMm)
    }

    private fun buildCylinder(input: ParametricInput): TriangleMesh {
        val outer = MeshBuilders.circlePolygon(input.outerDiameterMm / 2.0, CIRCLE_SEGMENTS)
        val inner = if (input.innerDiameterMm > 0.0) {
            MeshBuilders.circlePolygon(input.innerDiameterMm / 2.0, CIRCLE_SEGMENTS)
        } else {
            null
        }
        return MeshBuilders.tubeSolid(outer, inner, input.cylinderHeightMm)
    }

    private fun buildWasher(input: ParametricInput): TriangleMesh {
        val outer = MeshBuilders.circlePolygon(input.washerOuterMm / 2.0, CIRCLE_SEGMENTS)
        val inner = MeshBuilders.circlePolygon(input.washerInnerMm / 2.0, CIRCLE_SEGMENTS)
        return MeshBuilders.tubeSolid(outer, inner, input.washerThicknessMm)
    }

    private fun buildBracket(input: ParametricInput): TriangleMesh {
        val t = input.bracketThicknessMm
        val depth = input.bracketDepthMm
        val height = input.bracketHeightMm
        // Sección en L en el plano Y/Z: base horizontal y pared vertical al fondo.
        val section = listOf(
            Point2(0.0, 0.0),
            Point2(depth, 0.0),
            Point2(depth, t),
            Point2(t, t),
            Point2(t, height),
            Point2(0.0, height),
        )
        val mesh = MeshBuilders.extrudeYZ(section, -input.bracketWidthMm / 2.0, input.bracketWidthMm / 2.0)
        return MeshTransform.translate(mesh, 0.0, -depth / 2.0, 0.0)
    }

    private fun buildOrganizer(input: ParametricInput): TriangleMesh {
        val wall = input.organizerWallMm
        val columns = input.organizerColumns
        val rows = input.organizerRows
        val cavityW = (input.organizerWidthMm - (columns + 1) * wall) / columns
        val cavityD = (input.organizerDepthMm - (rows + 1) * wall) / rows
        val xs = lineCoordinates(input.organizerWidthMm, columns, wall, cavityW)
        val ys = lineCoordinates(input.organizerDepthMm, rows, wall, cavityD)
        val cellsX = xs.size - 1
        val cellsY = ys.size - 1
        val heights = FloatArray(cellsX * cellsY)
        val top = input.organizerHeightMm.toFloat()
        val floor = wall.toFloat()
        for (ix in 0 until cellsX) {
            for (iy in 0 until cellsY) {
                heights[ix * cellsY + iy] = if (ix % 2 == 0 || iy % 2 == 0) top else floor
            }
        }
        return MeshBuilders.steppedSolid(xs, ys, heights)
    }

    private fun lineCoordinates(total: Double, compartments: Int, wall: Double, cavity: Double): DoubleArray {
        val lines = DoubleArray(2 * compartments + 2)
        var position = 0.0
        lines[0] = -total / 2.0
        for (index in 0 until compartments) {
            position += wall
            lines[index * 2 + 1] = position - total / 2.0
            position += cavity
            lines[index * 2 + 2] = position - total / 2.0
        }
        lines[lines.size - 1] = total / 2.0
        return lines
    }

    private fun buildDivider(input: ParametricInput): TriangleMesh =
        MeshBuilders.box(input.dividerWidthMm, input.dividerThicknessMm, input.dividerHeightMm)

    private fun buildKeychain(input: ParametricInput): TriangleMesh {
        val width = input.keychainWidthMm
        val height = input.keychainHeightMm
        val radius = min(width, height) * 0.12
        val holeRadius = input.keychainHoleMm / 2.0
        val holeCenterY = height / 2.0 - input.keychainMarginMm - holeRadius
        val hx = width / 2.0
        val hy = height / 2.0
        val cornerX = hx - radius
        val cornerY = hy - radius
        val thickness = input.keychainThicknessMm.toFloat()
        return maskSolid(width, height, input.keychainThicknessMm) { x, y ->
            val insideRect = kotlin.math.abs(x) <= hx + 1e-9 && kotlin.math.abs(y) <= hy + 1e-9
            if (!insideRect) return@maskSolid false
            val ax = kotlin.math.abs(x)
            val ay = kotlin.math.abs(y)
            if (ax > cornerX && ay > cornerY) {
                val dx = ax - cornerX
                val dy = ay - cornerY
                if (dx * dx + dy * dy > radius * radius) return@maskSolid false
            }
            val dxHole = x
            val dyHole = y - holeCenterY
            if (dxHole * dxHole + dyHole * dyHole < holeRadius * holeRadius) return@maskSolid false
            thickness > 0f
        }
    }

    private fun buildTolerance(input: ParametricInput): TriangleMesh {
        val length = input.toleranceLengthMm
        val width = input.toleranceWidthMm
        val count = input.toleranceCount
        val holes = ArrayList<Pair<Double, Double>>(count)
        var cursor = -length / 2.0 + input.toleranceMarginMm
        for (index in 0 until count) {
            val diameter = input.toleranceStartMm + index * input.toleranceStepMm
            holes += (cursor + diameter / 2.0) to (diameter / 2.0)
            cursor += diameter + input.toleranceMarginMm
        }
        val thickness = input.toleranceThicknessMm.toFloat()
        val hx = length / 2.0
        val hy = width / 2.0
        return maskSolid(length, width, input.toleranceThicknessMm) { x, y ->
            if (kotlin.math.abs(x) > hx + 1e-9 || kotlin.math.abs(y) > hy + 1e-9) return@maskSolid false
            for ((centerX, radius) in holes) {
                val dx = x - centerX
                val dy = y
                if (dx * dx + dy * dy < radius * radius) return@maskSolid false
            }
            thickness > 0f
        }
    }

    /**
     * Sólido de altura constante a partir de una máscara 2D. La rejilla se
     * ajusta para no pasar de [MASK_BUDGET_CELLS] celdas.
     */
    private fun maskSolid(
        widthMm: Double,
        heightMm: Double,
        thicknessMm: Double,
        filled: (Double, Double) -> Boolean,
    ): TriangleMesh {
        val area = widthMm * heightMm
        val cell = sqrt(area / MASK_BUDGET_CELLS.coerceAtLeast(16))
        val cols = (widthMm / cell).roundToInt().coerceIn(4, 400)
        val rows = (heightMm / cell).roundToInt().coerceIn(4, 400)
        val xs = DoubleArray(cols + 1) { index -> -widthMm / 2.0 + widthMm * index / cols }
        val ys = DoubleArray(rows + 1) { index -> -heightMm / 2.0 + heightMm * index / rows }
        val heights = FloatArray(cols * rows)
        val h = thicknessMm.toFloat()
        var any = false
        for (ix in 0 until cols) {
            val x = -widthMm / 2.0 + (ix + 0.5) * widthMm / cols
            for (iy in 0 until rows) {
                val y = -heightMm / 2.0 + (iy + 0.5) * heightMm / rows
                if (filled(x, y)) {
                    heights[ix * rows + iy] = h
                    any = true
                }
            }
        }
        if (!any) return TriangleMesh(FloatArray(0))
        return MeshBuilders.steppedSolid(xs, ys, heights)
    }
}
