package com.alexandersv010.asvtools.feature.calc.chemistry

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Radius
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.core.ui.components.AsvModeChips
import com.alexandersv010.asvtools.core.ui.components.AsvPanelCard
import com.alexandersv010.asvtools.core.ui.components.AsvQuickChips
import com.alexandersv010.asvtools.core.ui.components.AsvResultPanel
import com.alexandersv010.asvtools.core.ui.components.AsvTaskScaffold
import com.alexandersv010.asvtools.core.ui.components.Notice
import com.alexandersv010.asvtools.core.ui.components.hubToolKey
import com.alexandersv010.asvtools.core.ui.components.panelAccent
import java.util.Locale

private enum class ChemistryTab { TABLE, CALCULATOR }

private enum class ChemMode { MASS_MOLES, MOLARITY, SOLUTION, DILUTION }

/** Tabla periódica offline y calculadora de moles y disoluciones. */
@Composable
fun PeriodicTableScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = panelAccent(ToolId.CALC_MEASURE)
    var tab by rememberSaveable { mutableStateOf(ChemistryTab.TABLE) }
    var query by rememberSaveable { mutableStateOf("") }
    var selectedNumber by rememberSaveable { mutableStateOf(26) }
    var mode by rememberSaveable { mutableStateOf(ChemMode.MASS_MOLES) }
    var massText by rememberSaveable { mutableStateOf("18") }
    var molarMassText by rememberSaveable { mutableStateOf("18.015") }
    var molesText by rememberSaveable { mutableStateOf("0.5") }
    var volumeText by rememberSaveable { mutableStateOf("0.25") }
    var molarityText by rememberSaveable { mutableStateOf("0.1") }
    var c1Text by rememberSaveable { mutableStateOf("1") }
    var v1Text by rememberSaveable { mutableStateOf("0.1") }
    var c2Text by rememberSaveable { mutableStateOf("0.5") }

    fun parse(raw: String): Double? = raw.trim().replace(',', '.').toDoubleOrNull()?.takeIf { it.isFinite() }

    val mass = parse(massText)
    val molarMass = parse(molarMassText)
    val moles = parse(molesText)
    val volume = parse(volumeText)
    val molarityInput = parse(molarityText)
    val c1 = parse(c1Text)
    val v1 = parse(v1Text)
    val c2 = parse(c2Text)
    val molesResult = if (mode == ChemMode.MASS_MOLES && mass != null && molarMass != null) {
        ChemistryMath.molesFromMass(mass, molarMass)
    } else {
        null
    }
    val molarityResult = if (mode == ChemMode.MOLARITY && moles != null && volume != null) {
        ChemistryMath.molarity(moles, volume)
    } else {
        null
    }
    val solutionResult = if (mode == ChemMode.SOLUTION && molarityInput != null && volume != null && molarMass != null) {
        ChemistryMath.solutionForMolarity(molarityInput, volume, molarMass)
    } else {
        null
    }
    val dilutionResult = if (mode == ChemMode.DILUTION && c1 != null && v1 != null && c2 != null) {
        ChemistryMath.dilution(c1, v1, c2)
    } else {
        null
    }
    val invalid = when (mode) {
        ChemMode.MASS_MOLES -> molesResult == null
        ChemMode.MOLARITY -> molarityResult == null
        ChemMode.SOLUTION -> solutionResult == null
        ChemMode.DILUTION -> dilutionResult == null
    }
    val resultLabel = stringResource(
        id = when (mode) {
            ChemMode.MASS_MOLES -> R.string.periodic_result_mass_moles_label
            ChemMode.MOLARITY -> R.string.periodic_result_molarity_label
            ChemMode.SOLUTION -> R.string.periodic_result_solution_label
            ChemMode.DILUTION -> R.string.periodic_result_dilution_label
        },
    )
    val resultValue: String
    val resultUnit: String
    val resultSupport: String
    when (mode) {
        ChemMode.MASS_MOLES -> {
            resultValue = molesResult?.let(::format3).orEmpty()
            resultUnit = stringResource(id = R.string.periodic_unit_mol)
            resultSupport = if (molesResult != null && mass != null && molarMass != null) {
                stringResource(id = R.string.periodic_support_moles, format3(mass), format3(molarMass))
            } else {
                ""
            }
        }

        ChemMode.MOLARITY -> {
            resultValue = molarityResult?.let(::format3).orEmpty()
            resultUnit = stringResource(id = R.string.periodic_unit_M)
            resultSupport = if (molarityResult != null && moles != null && volume != null) {
                stringResource(id = R.string.periodic_support_molarity, format3(moles), format3(volume))
            } else {
                ""
            }
        }

        ChemMode.SOLUTION -> {
            resultValue = solutionResult?.massG?.let(::format3).orEmpty()
            resultUnit = stringResource(id = R.string.periodic_unit_g)
            resultSupport = if (solutionResult != null) {
                stringResource(
                    id = R.string.periodic_support_solution,
                    format3(solutionResult.volumeL),
                    format3(solutionResult.molarity),
                    format3(solutionResult.molarMass),
                )
            } else {
                ""
            }
        }

        ChemMode.DILUTION -> {
            resultValue = dilutionResult?.finalVolumeL?.let(::format3).orEmpty()
            resultUnit = stringResource(id = R.string.periodic_unit_L)
            resultSupport = if (dilutionResult != null) {
                stringResource(
                    id = R.string.periodic_support_dilution,
                    format3(dilutionResult.solventToAddL),
                )
            } else {
                ""
            }
        }
    }
    val copyText = if (invalid) "" else "$resultLabel: $resultValue $resultUnit\n$resultSupport"
    val filtered = ChemistryMath.search(query)
    val selected = ChemistryMath.byNumber(selectedNumber) ?: ChemistryMath.elements.first()

    AsvTaskScaffold(
        toolId = ToolId.CALC_MEASURE,
        title = stringResource(id = R.string.tool_periodic_title),
        onBack = onBack,
        modifier = modifier,
        favoriteKey = hubToolKey(ToolId.CALC_MEASURE, R.string.tool_periodic_title),
        bottomPanel = {
            if (tab == ChemistryTab.CALCULATOR) {
                AsvResultPanel(
                    label = resultLabel,
                    value = resultValue,
                    unit = resultUnit,
                    supporting = if (invalid) stringResource(id = R.string.periodic_invalid) else resultSupport,
                    accent = accent,
                    copyText = copyText,
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            AsvModeChips(
                labels = listOf(
                    stringResource(id = R.string.periodic_tab_table),
                    stringResource(id = R.string.periodic_tab_calculator),
                ),
                selectedIndex = tab.ordinal,
                accent = accent,
                onSelected = { index -> tab = ChemistryTab.entries[index] },
            )
            if (tab == ChemistryTab.TABLE) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text(text = stringResource(id = R.string.periodic_search_hint)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = stringResource(id = R.string.periodic_result_count, filtered.size),
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                    )
                    AsvPanelCard {
                        Text(
                            text = stringResource(
                                id = R.string.periodic_detail_title,
                                selected.name,
                                selected.symbol,
                            ),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = stringResource(
                                id = R.string.periodic_detail_body,
                                selected.number,
                                formatMass(selected.mass),
                                selected.group,
                                selected.period,
                                stringResource(id = categoryRes(selected.category)),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (filtered.isEmpty()) {
                        Text(
                            text = stringResource(id = R.string.periodic_no_results),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(4),
                            modifier = Modifier.fillMaxWidth().weight(1f),
                            contentPadding = PaddingValues(bottom = Spacing.xl),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                        ) {
                            items(items = filtered, key = { element -> element.number }) { element ->
                                Surface(
                                    onClick = { selectedNumber = element.number },
                                    shape = RoundedCornerShape(Radius.small),
                                    color = if (element.number == selected.number) {
                                        accent.copy(alpha = 0.22f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (element.number == selected.number) {
                                            accent
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                        },
                                    ),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            text = element.number.toString(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = element.symbol,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                        )
                                        Text(
                                            text = formatMass(element.mass),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = Spacing.lg, vertical = Spacing.xs),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                ) {
                    Text(
                        text = stringResource(id = R.string.periodic_calc_intro),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    AsvModeChips(
                        labels = listOf(
                            stringResource(id = R.string.periodic_mode_mass),
                            stringResource(id = R.string.periodic_mode_molarity),
                            stringResource(id = R.string.periodic_mode_solution),
                            stringResource(id = R.string.periodic_mode_dilution),
                        ),
                        selectedIndex = mode.ordinal,
                        accent = accent,
                        onSelected = { index -> mode = ChemMode.entries[index] },
                        edgePadding = 0.dp,
                    )
                    Notice(text = stringResource(id = R.string.periodic_use_element_hint))
                    AsvPanelCard {
                        when (mode) {
                            ChemMode.MASS_MOLES -> {
                                ChemField(massText, { massText = it }, stringResource(id = R.string.periodic_field_mass))
                                ChemField(molarMassText, { molarMassText = it }, stringResource(id = R.string.periodic_field_molar_mass))
                                ElementMassChips(
                                    selected = selected,
                                    onUseMass = { molarMassText = formatMass(selected.mass) },
                                )
                            }

                            ChemMode.MOLARITY -> {
                                ChemField(molesText, { molesText = it }, stringResource(id = R.string.periodic_field_moles))
                                ChemField(volumeText, { volumeText = it }, stringResource(id = R.string.periodic_field_volume))
                            }

                            ChemMode.SOLUTION -> {
                                ChemField(molarityText, { molarityText = it }, stringResource(id = R.string.periodic_field_molarity))
                                ChemField(volumeText, { volumeText = it }, stringResource(id = R.string.periodic_field_volume))
                                ChemField(molarMassText, { molarMassText = it }, stringResource(id = R.string.periodic_field_molar_mass))
                                ElementMassChips(
                                    selected = selected,
                                    onUseMass = { molarMassText = formatMass(selected.mass) },
                                )
                            }

                            ChemMode.DILUTION -> {
                                ChemField(c1Text, { c1Text = it }, stringResource(id = R.string.periodic_field_c1))
                                ChemField(v1Text, { v1Text = it }, stringResource(id = R.string.periodic_field_v1))
                                ChemField(c2Text, { c2Text = it }, stringResource(id = R.string.periodic_field_c2))
                            }
                        }
                    }
                    Text(
                        text = stringResource(id = R.string.periodic_explain),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun ElementMassChips(
    selected: Element,
    onUseMass: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
    ) {
        Text(
            text = stringResource(id = R.string.periodic_selected_element, selected.symbol, selected.name),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        AsvQuickChips(
            labels = listOf(stringResource(id = R.string.periodic_use_mass)),
            selectedIndex = -1,
            accent = MaterialTheme.colorScheme.primary,
            onSelected = { onUseMass() },
        )
    }
}

@Composable
private fun ChemField(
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

@StringRes
private fun categoryRes(category: ElementCategory): Int = when (category) {
    ElementCategory.ALKALI -> R.string.periodic_category_alkali
    ElementCategory.ALKALINE -> R.string.periodic_category_alkaline
    ElementCategory.TRANSITION -> R.string.periodic_category_transition
    ElementCategory.POST_TRANSITION -> R.string.periodic_category_post_transition
    ElementCategory.METALLOID -> R.string.periodic_category_metalloid
    ElementCategory.NONMETAL -> R.string.periodic_category_nonmetal
    ElementCategory.HALOGEN -> R.string.periodic_category_halogen
    ElementCategory.NOBLE -> R.string.periodic_category_noble
    ElementCategory.LANTHANIDE -> R.string.periodic_category_lanthanide
    ElementCategory.ACTINIDE -> R.string.periodic_category_actinide
}

private fun formatMass(value: Double): String =
    String.format(Locale.getDefault(), "%.3f", value).trimEnd('0').trimEnd('.')

private fun format3(value: Double): String =
    String.format(Locale.getDefault(), "%.3f", value)
