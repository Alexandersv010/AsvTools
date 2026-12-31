package com.alexandersv010.asvtools.feature.calc.materials

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.core.ui.components.AsvModeChips
import com.alexandersv010.asvtools.core.ui.components.AsvPanelCard
import com.alexandersv010.asvtools.core.ui.components.AsvResultPanel
import com.alexandersv010.asvtools.core.ui.components.AsvTaskScaffold
import com.alexandersv010.asvtools.core.ui.components.Notice
import com.alexandersv010.asvtools.core.ui.components.hubToolKey
import com.alexandersv010.asvtools.core.ui.components.panelAccent
import java.util.Locale

/** Calculadora de materiales de obra: pintura, baldosas, suelo y hormigón. */
@Composable
fun MaterialsCalcScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = panelAccent(ToolId.CALC_MEASURE)
    var mode by rememberSaveable { mutableStateOf(MaterialsMode.PAINT) }
    var area by rememberSaveable { mutableStateOf("50") }
    var coats by rememberSaveable { mutableStateOf("2") }
    var paintYield by rememberSaveable { mutableStateOf("10") }
    var canLiters by rememberSaveable { mutableStateOf("4") }
    var tileLength by rememberSaveable { mutableStateOf("40") }
    var tileWidth by rememberSaveable { mutableStateOf("40") }
    var waste by rememberSaveable { mutableStateOf("10") }
    var piecesPerBox by rememberSaveable { mutableStateOf("4") }
    var coverage by rememberSaveable { mutableStateOf("2.2") }
    var length by rememberSaveable { mutableStateOf("5") }
    var width by rememberSaveable { mutableStateOf("3") }
    var thickness by rememberSaveable { mutableStateOf("10") }
    var sackYield by rememberSaveable { mutableStateOf("12.5") }

    fun number(text: String): Double? = MaterialsMath.parseNumber(text)

    val paintResult = MaterialsMath.paint(
        areaM2 = number(area) ?: -1.0,
        coats = number(coats) ?: -1.0,
        yieldM2PerLiter = number(paintYield) ?: -1.0,
        canLiters = number(canLiters) ?: -1.0,
    )
    val tilesResult = MaterialsMath.tiles(
        areaM2 = number(area) ?: -1.0,
        tileLengthCm = number(tileLength) ?: -1.0,
        tileWidthCm = number(tileWidth) ?: -1.0,
        wastePercent = number(waste) ?: -1.0,
        piecesPerBox = number(piecesPerBox)?.toInt() ?: 0,
    )
    val floorResult = MaterialsMath.floor(
        areaM2 = number(area) ?: -1.0,
        coveragePerBoxM2 = number(coverage) ?: -1.0,
        wastePercent = number(waste) ?: -1.0,
    )
    val concreteResult = MaterialsMath.concrete(
        lengthM = number(length) ?: -1.0,
        widthM = number(width) ?: -1.0,
        thicknessCm = number(thickness) ?: -1.0,
        wastePercent = number(waste) ?: -1.0,
        sackYieldLiters = number(sackYield) ?: -1.0,
    )

    val invalid = when (mode) {
        MaterialsMode.PAINT -> paintResult == null
        MaterialsMode.TILES -> tilesResult == null
        MaterialsMode.FLOOR -> floorResult == null
        MaterialsMode.CONCRETE -> concreteResult == null
    }

    val resultLabel = stringResource(
        id = when (mode) {
            MaterialsMode.PAINT -> R.string.materials_result_paint_label
            MaterialsMode.TILES -> R.string.materials_result_tiles_label
            MaterialsMode.FLOOR -> R.string.materials_result_floor_label
            MaterialsMode.CONCRETE -> R.string.materials_result_concrete_label
        },
    )
    val resultValue: String
    val resultUnit: String
    val resultSupport: String
    when (mode) {
        MaterialsMode.PAINT -> {
            resultValue = if (paintResult != null) format2(paintResult.liters) else ""
            resultUnit = stringResource(id = R.string.materials_unit_l)
            resultSupport = paintResult?.let {
                stringResource(
                    id = R.string.materials_result_paint_supporting,
                    it.cans.toString(),
                    format2(it.canLiters),
                    format2(it.liters),
                )
            }.orEmpty()
        }

        MaterialsMode.TILES -> {
            resultValue = tilesResult?.tiles?.toString().orEmpty()
            resultUnit = stringResource(id = R.string.materials_unit_tiles)
            resultSupport = tilesResult?.let {
                stringResource(
                    id = R.string.materials_result_tiles_supporting,
                    it.boxes.toString(),
                    it.piecesPerBox,
                    format2(it.rawTiles),
                )
            }.orEmpty()
        }

        MaterialsMode.FLOOR -> {
            resultValue = floorResult?.boxes?.toString().orEmpty()
            resultUnit = stringResource(id = R.string.materials_unit_boxes)
            resultSupport = floorResult?.let {
                stringResource(
                    id = R.string.materials_result_floor_supporting,
                    format2(it.areaWithWasteM2),
                    format2(it.coveragePerBoxM2),
                )
            }.orEmpty()
        }

        MaterialsMode.CONCRETE -> {
            resultValue = concreteResult?.sacks?.toString().orEmpty()
            resultUnit = stringResource(id = R.string.materials_unit_sacks)
            resultSupport = concreteResult?.let {
                stringResource(
                    id = R.string.materials_result_concrete_supporting,
                    format2(it.volumeWithWasteM3),
                    it.sacks.toString(),
                    format2(it.sackYieldLiters),
                )
            }.orEmpty()
        }
    }
    val copyText = if (invalid) "" else "$resultLabel: $resultValue $resultUnit\n$resultSupport"

    AsvTaskScaffold(
        toolId = ToolId.CALC_MEASURE,
        title = stringResource(id = R.string.tool_materials_title),
        onBack = onBack,
        modifier = modifier,
        favoriteKey = hubToolKey(ToolId.CALC_MEASURE, R.string.tool_materials_title),
        bottomPanel = {
            AsvResultPanel(
                label = resultLabel,
                value = resultValue,
                unit = resultUnit,
                supporting = if (invalid) stringResource(id = R.string.materials_invalid) else resultSupport,
                accent = accent,
                copyText = copyText,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            AsvModeChips(
                labels = listOf(
                    stringResource(id = R.string.materials_mode_paint),
                    stringResource(id = R.string.materials_mode_tiles),
                    stringResource(id = R.string.materials_mode_floor),
                    stringResource(id = R.string.materials_mode_concrete),
                ),
                selectedIndex = mode.ordinal,
                accent = accent,
                onSelected = { index -> mode = MaterialsMode.entries[index] },
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Spacing.lg, vertical = Spacing.xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                Text(
                    text = stringResource(id = R.string.materials_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                AsvPanelCard {
                    when (mode) {
                        MaterialsMode.PAINT -> {
                            MaterialField(area, { area = it }, stringResource(id = R.string.materials_field_area))
                            MaterialField(coats, { coats = it }, stringResource(id = R.string.materials_field_coats))
                            MaterialField(paintYield, { paintYield = it }, stringResource(id = R.string.materials_field_yield))
                            MaterialField(canLiters, { canLiters = it }, stringResource(id = R.string.materials_field_can))
                        }

                        MaterialsMode.TILES -> {
                            MaterialField(area, { area = it }, stringResource(id = R.string.materials_field_area))
                            MaterialField(tileLength, { tileLength = it }, stringResource(id = R.string.materials_field_tile_length))
                            MaterialField(tileWidth, { tileWidth = it }, stringResource(id = R.string.materials_field_tile_width))
                            MaterialField(waste, { waste = it }, stringResource(id = R.string.materials_field_waste))
                            MaterialField(piecesPerBox, { piecesPerBox = it }, stringResource(id = R.string.materials_field_pieces))
                        }

                        MaterialsMode.FLOOR -> {
                            MaterialField(area, { area = it }, stringResource(id = R.string.materials_field_area))
                            MaterialField(coverage, { coverage = it }, stringResource(id = R.string.materials_field_coverage))
                            MaterialField(waste, { waste = it }, stringResource(id = R.string.materials_field_waste))
                        }

                        MaterialsMode.CONCRETE -> {
                            MaterialField(length, { length = it }, stringResource(id = R.string.materials_field_length))
                            MaterialField(width, { width = it }, stringResource(id = R.string.materials_field_width))
                            MaterialField(thickness, { thickness = it }, stringResource(id = R.string.materials_field_thickness))
                            MaterialField(waste, { waste = it }, stringResource(id = R.string.materials_field_waste))
                            MaterialField(sackYield, { sackYield = it }, stringResource(id = R.string.materials_field_sack_yield))
                        }
                    }
                }
                if (invalid) {
                    Notice(text = stringResource(id = R.string.materials_invalid))
                }
                Text(
                    text = stringResource(id = R.string.materials_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun MaterialField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(text = label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth(),
    )
}

private fun format2(value: Double): String =
    String.format(Locale.getDefault(), "%.2f", value)
