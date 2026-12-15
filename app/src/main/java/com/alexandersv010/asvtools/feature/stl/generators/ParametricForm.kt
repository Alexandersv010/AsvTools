package com.alexandersv010.asvtools.feature.stl.generators

import androidx.annotation.StringRes
import com.alexandersv010.asvtools.R
import java.math.BigDecimal
import java.math.RoundingMode

/** Campo de texto de un formulario paramétrico. */
data class ParametricFieldSpec(
    val key: String,
    val field: ParametricField,
    @StringRes val labelRes: Int,
    val integer: Boolean = false,
)

data class ParametricFieldError(
    val key: String,
    val issue: ParametricIssue,
)

data class ParametricParseResult(
    val input: ParametricInput?,
    val errors: List<ParametricFieldError>,
)

/**
 * Formulario de texto de cada pieza paramétrica: define los campos, sus
 * valores por defecto y convierte los textos a [ParametricInput] validado.
 */
object ParametricForm {

    const val BOX_WIDTH = "boxWidth"
    const val BOX_DEPTH = "boxDepth"
    const val BOX_HEIGHT = "boxHeight"
    const val WALL = "wall"
    const val FLOOR = "floor"
    const val CORNER_RADIUS = "cornerRadius"
    const val CYL_OUTER = "cylinderOuter"
    const val CYL_INNER = "cylinderInner"
    const val CYL_HEIGHT = "cylinderHeight"
    const val WASHER_OUTER = "washerOuter"
    const val WASHER_INNER = "washerInner"
    const val WASHER_THICKNESS = "washerThickness"
    const val BRACKET_WIDTH = "bracketWidth"
    const val BRACKET_DEPTH = "bracketDepth"
    const val BRACKET_HEIGHT = "bracketHeight"
    const val BRACKET_THICKNESS = "bracketThickness"
    const val ORG_WIDTH = "organizerWidth"
    const val ORG_DEPTH = "organizerDepth"
    const val ORG_HEIGHT = "organizerHeight"
    const val ORG_WALL = "organizerWall"
    const val ORG_COLUMNS = "organizerColumns"
    const val ORG_ROWS = "organizerRows"
    const val DIV_WIDTH = "dividerWidth"
    const val DIV_HEIGHT = "dividerHeight"
    const val DIV_THICKNESS = "dividerThickness"
    const val KEY_WIDTH = "keychainWidth"
    const val KEY_HEIGHT = "keychainHeight"
    const val KEY_THICKNESS = "keychainThickness"
    const val KEY_HOLE = "keychainHole"
    const val KEY_MARGIN = "keychainMargin"
    const val TOL_LENGTH = "toleranceLength"
    const val TOL_WIDTH = "toleranceWidth"
    const val TOL_THICKNESS = "toleranceThickness"
    const val TOL_START = "toleranceStart"
    const val TOL_STEP = "toleranceStep"
    const val TOL_COUNT = "toleranceCount"
    const val TOL_MARGIN = "toleranceMargin"

    fun fields(piece: ParametricPiece): List<ParametricFieldSpec> = when (piece) {
        ParametricPiece.BOX -> listOf(
            ParametricFieldSpec(BOX_WIDTH, ParametricField.WIDTH, R.string.stl_param_box_width),
            ParametricFieldSpec(BOX_DEPTH, ParametricField.DEPTH, R.string.stl_param_box_depth),
            ParametricFieldSpec(BOX_HEIGHT, ParametricField.HEIGHT, R.string.stl_param_box_height),
            ParametricFieldSpec(WALL, ParametricField.WALL, R.string.stl_param_wall),
            ParametricFieldSpec(FLOOR, ParametricField.FLOOR, R.string.stl_param_floor),
            ParametricFieldSpec(CORNER_RADIUS, ParametricField.CORNER_RADIUS, R.string.stl_param_corner_radius),
        )

        ParametricPiece.CYLINDER -> listOf(
            ParametricFieldSpec(CYL_OUTER, ParametricField.OUTER_DIAMETER, R.string.stl_param_outer_diameter),
            ParametricFieldSpec(CYL_INNER, ParametricField.INNER_DIAMETER, R.string.stl_param_cylinder_inner),
            ParametricFieldSpec(CYL_HEIGHT, ParametricField.HEIGHT, R.string.stl_param_height),
        )

        ParametricPiece.WASHER -> listOf(
            ParametricFieldSpec(WASHER_OUTER, ParametricField.OUTER_DIAMETER, R.string.stl_param_outer_diameter),
            ParametricFieldSpec(WASHER_INNER, ParametricField.INNER_DIAMETER, R.string.stl_param_inner_diameter),
            ParametricFieldSpec(WASHER_THICKNESS, ParametricField.THICKNESS, R.string.stl_param_thickness),
        )

        ParametricPiece.L_BRACKET -> listOf(
            ParametricFieldSpec(BRACKET_WIDTH, ParametricField.WIDTH, R.string.stl_param_width),
            ParametricFieldSpec(BRACKET_DEPTH, ParametricField.DEPTH, R.string.stl_param_depth),
            ParametricFieldSpec(BRACKET_HEIGHT, ParametricField.HEIGHT, R.string.stl_param_height),
            ParametricFieldSpec(BRACKET_THICKNESS, ParametricField.THICKNESS, R.string.stl_param_thickness),
        )

        ParametricPiece.ORGANIZER -> listOf(
            ParametricFieldSpec(ORG_WIDTH, ParametricField.WIDTH, R.string.stl_param_width),
            ParametricFieldSpec(ORG_DEPTH, ParametricField.DEPTH, R.string.stl_param_depth),
            ParametricFieldSpec(ORG_HEIGHT, ParametricField.HEIGHT, R.string.stl_param_height),
            ParametricFieldSpec(ORG_WALL, ParametricField.WALL, R.string.stl_param_wall),
            ParametricFieldSpec(ORG_COLUMNS, ParametricField.COLUMNS, R.string.stl_param_columns, integer = true),
            ParametricFieldSpec(ORG_ROWS, ParametricField.ROWS, R.string.stl_param_rows, integer = true),
        )

        ParametricPiece.DIVIDER -> listOf(
            ParametricFieldSpec(DIV_WIDTH, ParametricField.WIDTH, R.string.stl_param_width),
            ParametricFieldSpec(DIV_HEIGHT, ParametricField.HEIGHT, R.string.stl_param_height),
            ParametricFieldSpec(DIV_THICKNESS, ParametricField.THICKNESS, R.string.stl_param_thickness),
        )

        ParametricPiece.KEYCHAIN -> listOf(
            ParametricFieldSpec(KEY_WIDTH, ParametricField.WIDTH, R.string.stl_param_width),
            ParametricFieldSpec(KEY_HEIGHT, ParametricField.HEIGHT, R.string.stl_param_keychain_height),
            ParametricFieldSpec(KEY_THICKNESS, ParametricField.THICKNESS, R.string.stl_param_thickness),
            ParametricFieldSpec(KEY_HOLE, ParametricField.HOLE_DIAMETER, R.string.stl_param_hole),
            ParametricFieldSpec(KEY_MARGIN, ParametricField.MARGIN, R.string.stl_param_margin),
        )

        ParametricPiece.TOLERANCE -> listOf(
            ParametricFieldSpec(TOL_LENGTH, ParametricField.WIDTH, R.string.stl_param_tolerance_length),
            ParametricFieldSpec(TOL_WIDTH, ParametricField.DEPTH, R.string.stl_param_width),
            ParametricFieldSpec(TOL_THICKNESS, ParametricField.THICKNESS, R.string.stl_param_thickness),
            ParametricFieldSpec(TOL_START, ParametricField.START_DIAMETER, R.string.stl_param_tolerance_start),
            ParametricFieldSpec(TOL_STEP, ParametricField.STEP, R.string.stl_param_tolerance_step),
            ParametricFieldSpec(TOL_COUNT, ParametricField.COUNT, R.string.stl_param_count, integer = true),
            ParametricFieldSpec(TOL_MARGIN, ParametricField.MARGIN, R.string.stl_param_margin),
        )
    }

    fun defaults(piece: ParametricPiece): Map<String, String> {
        val d = ParametricInput(piece = piece)
        fun n(value: Double): String =
            BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()
        return when (piece) {
            ParametricPiece.BOX -> linkedMapOf(
                BOX_WIDTH to n(d.boxWidthMm),
                BOX_DEPTH to n(d.boxDepthMm),
                BOX_HEIGHT to n(d.boxHeightMm),
                WALL to n(d.wallMm),
                FLOOR to n(d.floorMm),
                CORNER_RADIUS to n(d.cornerRadiusMm),
            )

            ParametricPiece.CYLINDER -> linkedMapOf(
                CYL_OUTER to n(d.outerDiameterMm),
                CYL_INNER to n(d.innerDiameterMm),
                CYL_HEIGHT to n(d.cylinderHeightMm),
            )

            ParametricPiece.WASHER -> linkedMapOf(
                WASHER_OUTER to n(d.washerOuterMm),
                WASHER_INNER to n(d.washerInnerMm),
                WASHER_THICKNESS to n(d.washerThicknessMm),
            )

            ParametricPiece.L_BRACKET -> linkedMapOf(
                BRACKET_WIDTH to n(d.bracketWidthMm),
                BRACKET_DEPTH to n(d.bracketDepthMm),
                BRACKET_HEIGHT to n(d.bracketHeightMm),
                BRACKET_THICKNESS to n(d.bracketThicknessMm),
            )

            ParametricPiece.ORGANIZER -> linkedMapOf(
                ORG_WIDTH to n(d.organizerWidthMm),
                ORG_DEPTH to n(d.organizerDepthMm),
                ORG_HEIGHT to n(d.organizerHeightMm),
                ORG_WALL to n(d.organizerWallMm),
                ORG_COLUMNS to d.organizerColumns.toString(),
                ORG_ROWS to d.organizerRows.toString(),
            )

            ParametricPiece.DIVIDER -> linkedMapOf(
                DIV_WIDTH to n(d.dividerWidthMm),
                DIV_HEIGHT to n(d.dividerHeightMm),
                DIV_THICKNESS to n(d.dividerThicknessMm),
            )

            ParametricPiece.KEYCHAIN -> linkedMapOf(
                KEY_WIDTH to n(d.keychainWidthMm),
                KEY_HEIGHT to n(d.keychainHeightMm),
                KEY_THICKNESS to n(d.keychainThicknessMm),
                KEY_HOLE to n(d.keychainHoleMm),
                KEY_MARGIN to n(d.keychainMarginMm),
            )

            ParametricPiece.TOLERANCE -> linkedMapOf(
                TOL_LENGTH to n(d.toleranceLengthMm),
                TOL_WIDTH to n(d.toleranceWidthMm),
                TOL_THICKNESS to n(d.toleranceThicknessMm),
                TOL_START to n(d.toleranceStartMm),
                TOL_STEP to n(d.toleranceStepMm),
                TOL_COUNT to d.toleranceCount.toString(),
                TOL_MARGIN to n(d.toleranceMarginMm),
            )
        }
    }

    fun parse(piece: ParametricPiece, values: Map<String, String>): ParametricParseResult {
        val errors = ArrayList<ParametricFieldError>()
        fun d(key: String): Double {
            val raw = values[key]?.trim()?.replace(',', '.')
            val value = raw?.toDoubleOrNull()
            if (value == null || !value.isFinite()) {
                errors += ParametricFieldError(key, ParametricIssue.MUST_BE_POSITIVE)
                return 0.0
            }
            return value
        }
        fun i(key: String): Int {
            val raw = values[key]?.trim()
            val value = raw?.toIntOrNull()
            if (value == null) {
                errors += ParametricFieldError(key, ParametricIssue.OUT_OF_RANGE)
                return 0
            }
            return value
        }
        var input = ParametricInput(piece = piece)
        when (piece) {
            ParametricPiece.BOX -> input = input.copy(
                boxWidthMm = d(BOX_WIDTH),
                boxDepthMm = d(BOX_DEPTH),
                boxHeightMm = d(BOX_HEIGHT),
                wallMm = d(WALL),
                floorMm = d(FLOOR),
                cornerRadiusMm = d(CORNER_RADIUS),
            )

            ParametricPiece.CYLINDER -> input = input.copy(
                outerDiameterMm = d(CYL_OUTER),
                innerDiameterMm = d(CYL_INNER),
                cylinderHeightMm = d(CYL_HEIGHT),
            )

            ParametricPiece.WASHER -> input = input.copy(
                washerOuterMm = d(WASHER_OUTER),
                washerInnerMm = d(WASHER_INNER),
                washerThicknessMm = d(WASHER_THICKNESS),
            )

            ParametricPiece.L_BRACKET -> input = input.copy(
                bracketWidthMm = d(BRACKET_WIDTH),
                bracketDepthMm = d(BRACKET_DEPTH),
                bracketHeightMm = d(BRACKET_HEIGHT),
                bracketThicknessMm = d(BRACKET_THICKNESS),
            )

            ParametricPiece.ORGANIZER -> input = input.copy(
                organizerWidthMm = d(ORG_WIDTH),
                organizerDepthMm = d(ORG_DEPTH),
                organizerHeightMm = d(ORG_HEIGHT),
                organizerWallMm = d(ORG_WALL),
                organizerColumns = i(ORG_COLUMNS),
                organizerRows = i(ORG_ROWS),
            )

            ParametricPiece.DIVIDER -> input = input.copy(
                dividerWidthMm = d(DIV_WIDTH),
                dividerHeightMm = d(DIV_HEIGHT),
                dividerThicknessMm = d(DIV_THICKNESS),
            )

            ParametricPiece.KEYCHAIN -> input = input.copy(
                keychainWidthMm = d(KEY_WIDTH),
                keychainHeightMm = d(KEY_HEIGHT),
                keychainThicknessMm = d(KEY_THICKNESS),
                keychainHoleMm = d(KEY_HOLE),
                keychainMarginMm = d(KEY_MARGIN),
            )

            ParametricPiece.TOLERANCE -> input = input.copy(
                toleranceLengthMm = d(TOL_LENGTH),
                toleranceWidthMm = d(TOL_WIDTH),
                toleranceThicknessMm = d(TOL_THICKNESS),
                toleranceStartMm = d(TOL_START),
                toleranceStepMm = d(TOL_STEP),
                toleranceCount = i(TOL_COUNT),
                toleranceMarginMm = d(TOL_MARGIN),
            )
        }
        if (errors.isNotEmpty()) return ParametricParseResult(null, errors)
        val validation = ParametricValidator.validate(input)
        if (validation.isEmpty()) return ParametricParseResult(input, emptyList())
        val specs = fields(piece)
        val mapped = validation.map { error ->
            val key = specs.firstOrNull { spec -> spec.field == error.field }?.key
                ?: specs.first().key
            ParametricFieldError(key, error.issue)
        }
        return ParametricParseResult(null, mapped)
    }

    fun displayName(piece: ParametricPiece): String = when (piece) {
        ParametricPiece.BOX -> "caja"
        ParametricPiece.CYLINDER -> "cilindro"
        ParametricPiece.WASHER -> "arandela"
        ParametricPiece.L_BRACKET -> "soporte_L"
        ParametricPiece.ORGANIZER -> "organizador"
        ParametricPiece.DIVIDER -> "separador"
        ParametricPiece.KEYCHAIN -> "llavero"
        ParametricPiece.TOLERANCE -> "tolerancias"
    }
}
