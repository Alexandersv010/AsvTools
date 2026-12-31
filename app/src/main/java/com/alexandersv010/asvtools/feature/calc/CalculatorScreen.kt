package com.alexandersv010.asvtools.feature.calc

import android.content.Context
import android.content.Intent
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.core.ui.components.AsvModeChips
import com.alexandersv010.asvtools.core.ui.components.AsvOptionsCard
import com.alexandersv010.asvtools.core.ui.components.AsvPanelActions
import com.alexandersv010.asvtools.core.ui.components.AsvPanelCard
import com.alexandersv010.asvtools.core.ui.components.AsvPanelDivider
import com.alexandersv010.asvtools.core.ui.components.AsvPanelLabel
import com.alexandersv010.asvtools.core.ui.components.AsvPanelScaffold
import com.alexandersv010.asvtools.core.ui.components.AsvQuickChips
import com.alexandersv010.asvtools.core.ui.components.AsvResultPanel
import com.alexandersv010.asvtools.core.ui.components.AsvSwitchRow
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.hubToolKey
import com.alexandersv010.asvtools.core.ui.components.panelAccent
import kotlinx.coroutines.launch

/**
 * Calculadora multiuso: panel único con chips de modo para propina,
 * porcentajes, regla de tres, unidades y tallas.
 *
 * Los composables solo pintan el estado que calcula [CalculatorViewModel];
 * aquí no hay aritmética.
 */
@Composable
fun CalculatorScreen(
    uiState: CalculatorUiState,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit = {},
    onTabSelected: (CalculatorTab) -> Unit,
    onTipAmountChanged: (String) -> Unit,
    onTipPercentChanged: (String) -> Unit,
    onTipPeopleChanged: (String) -> Unit,
    onTipRoundUpChanged: (Boolean) -> Unit,
    onPercentModeChanged: (PercentMode) -> Unit,
    onPercentAChanged: (String) -> Unit,
    onPercentBChanged: (String) -> Unit,
    onVatEnabledChanged: (Boolean) -> Unit,
    onVatRateChanged: (String) -> Unit,
    onVatCustomChanged: (String) -> Unit,
    onRuleInverseChanged: (Boolean) -> Unit,
    onRuleAChanged: (String) -> Unit,
    onRuleBChanged: (String) -> Unit,
    onRuleCChanged: (String) -> Unit,
    onUnitCategoryChanged: (UnitCategory) -> Unit,
    onUnitFromChanged: (String) -> Unit,
    onUnitToChanged: (String) -> Unit,
    onUnitFromTextChanged: (String) -> Unit,
    onUnitToTextChanged: (String) -> Unit,
    onSizeKindChanged: (SizeKind) -> Unit,
    onSizeAudienceChanged: (SizeAudience) -> Unit,
    onSizeUnitChanged: (SizeUnit) -> Unit,
    onSizeValueChanged: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val copiedMessage = stringResource(id = R.string.calc_copied)
    val shareChooserTitle = stringResource(id = R.string.calc_share_chooser)
    val accent = panelAccent(ToolId.CALC_MEASURE)
    var roundToCents by rememberSaveable { mutableStateOf(true) }

    val copy: (String) -> Unit = { value ->
        clipboard.setText(AnnotatedString(value))
        scope.launch { snackbarHostState.showSnackbar(copiedMessage) }
    }

    val primaryCopy: String? = when (uiState.tab) {
        CalculatorTab.TIP -> uiState.tipResult?.let { result ->
            tipMoney(result.total, roundToCents)
        }

        CalculatorTab.PERCENT -> uiState.percentResult?.let { result ->
            percentPrimaryText(uiState.percentMode, result.primary, roundToCents)
        }

        CalculatorTab.RULE_OF_THREE -> uiState.ruleResult?.let { value -> formatNumber(value, 6) }

        CalculatorTab.UNITS -> uiState.unitToText.takeIf { text -> text.isNotBlank() }

        CalculatorTab.SIZES -> sizePrimaryRow(uiState.sizeComparison)?.let { row -> sizeRowCopy(row) }
    }

    val shareValue: String? = when (uiState.tab) {
        CalculatorTab.UNITS -> uiState.unitToText
            .takeIf { text -> text.isNotBlank() }
            ?.let { text -> "$text ${uiState.unitToDef.symbol}" }

        else -> primaryCopy
    }

    val clearCurrent: () -> Unit = {
        when (uiState.tab) {
            CalculatorTab.TIP -> {
                onTipAmountChanged("")
                onTipPercentChanged("10")
                onTipPeopleChanged("1")
                onTipRoundUpChanged(false)
            }

            CalculatorTab.PERCENT -> {
                onPercentAChanged("")
                onPercentBChanged("")
                onVatCustomChanged("")
                onVatEnabledChanged(false)
            }

            CalculatorTab.RULE_OF_THREE -> {
                onRuleAChanged("")
                onRuleBChanged("")
                onRuleCChanged("")
            }

            CalculatorTab.UNITS -> onUnitFromTextChanged("")
            CalculatorTab.SIZES -> onSizeValueChanged("")
        }
    }

    AsvPanelScaffold(
        toolId = ToolId.CALC_MEASURE,
        title = stringResource(id = R.string.calc_title),
        onBack = onBack,
        onOpenSettings = onOpenSettings,
        favoriteKey = hubToolKey(ToolId.CALC_MEASURE, R.string.calc_tool_calculator_title),
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomPanel = {
            AsvResultPanel(
                label = stringResource(id = R.string.panel_result),
                value = primaryCopy.orEmpty(),
                accent = accent,
                copyText = primaryCopy.orEmpty(),
                onClear = clearCurrent,
                onShare = shareValue?.let { value ->
                    { shareText(context, value, shareChooserTitle) }
                },
                copiedMessage = copiedMessage,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            AsvModeChips(
                labels = CalculatorTab.entries.map { tab -> stringResource(id = tab.labelRes()) },
                selectedIndex = uiState.tab.ordinal,
                accent = accent,
                onSelected = { index -> onTabSelected(CalculatorTab.entries[index]) },
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AsvPanelCard {
                    when (uiState.tab) {
                        CalculatorTab.TIP -> TipPanel(
                            uiState = uiState,
                            copy = copy,
                            roundToCents = roundToCents,
                            accent = accent,
                            onAmountChanged = onTipAmountChanged,
                            onPercentChanged = onTipPercentChanged,
                            onPeopleChanged = onTipPeopleChanged,
                        )

                        CalculatorTab.PERCENT -> PercentPanel(
                            uiState = uiState,
                            copy = copy,
                            roundToCents = roundToCents,
                            accent = accent,
                            onModeChanged = onPercentModeChanged,
                            onAChanged = onPercentAChanged,
                            onBChanged = onPercentBChanged,
                            onVatRateChanged = onVatRateChanged,
                            onVatCustomChanged = onVatCustomChanged,
                        )

                        CalculatorTab.RULE_OF_THREE -> RulePanel(
                            uiState = uiState,
                            accent = accent,
                            onAChanged = onRuleAChanged,
                            onBChanged = onRuleBChanged,
                            onCChanged = onRuleCChanged,
                        )

                        CalculatorTab.UNITS -> UnitsPanel(
                            uiState = uiState,
                            accent = accent,
                            onCategoryChanged = onUnitCategoryChanged,
                            onFromChanged = onUnitFromChanged,
                            onToChanged = onUnitToChanged,
                            onFromTextChanged = onUnitFromTextChanged,
                            onToTextChanged = onUnitToTextChanged,
                        )

                        CalculatorTab.SIZES -> SizesPanel(
                            uiState = uiState,
                            copy = copy,
                            accent = accent,
                            onKindChanged = onSizeKindChanged,
                            onAudienceChanged = onSizeAudienceChanged,
                            onUnitChanged = onSizeUnitChanged,
                            onValueChanged = onSizeValueChanged,
                        )
                    }

                }

                when (uiState.tab) {
                    CalculatorTab.TIP -> AsvOptionsCard {
                        AsvSwitchRow(
                            label = stringResource(id = R.string.calc_round_to_cents),
                            checked = roundToCents,
                            onCheckedChange = { checked -> roundToCents = checked },
                            accent = accent,
                        )
                        AsvSwitchRow(
                            label = stringResource(id = R.string.calc_tip_round_up),
                            checked = uiState.tipRoundUp,
                            onCheckedChange = onTipRoundUpChanged,
                            accent = accent,
                        )
                    }

                    CalculatorTab.PERCENT -> if (
                        uiState.percentMode == PercentMode.DISCOUNT ||
                        uiState.percentMode == PercentMode.INCREASE
                    ) {
                        AsvOptionsCard {
                            AsvSwitchRow(
                                label = stringResource(id = R.string.calc_round_to_cents),
                                checked = roundToCents,
                                onCheckedChange = { checked -> roundToCents = checked },
                                accent = accent,
                            )
                            AsvSwitchRow(
                                label = stringResource(id = R.string.calc_vat_enable),
                                checked = uiState.vatEnabled,
                                onCheckedChange = onVatEnabledChanged,
                                accent = accent,
                            )
                        }
                    }

                    CalculatorTab.RULE_OF_THREE -> AsvOptionsCard {
                        AsvSwitchRow(
                            label = stringResource(id = R.string.calc_rule_inverse_option),
                            checked = uiState.ruleInverse,
                            onCheckedChange = onRuleInverseChanged,
                            accent = accent,
                        )
                    }

                    CalculatorTab.UNITS, CalculatorTab.SIZES -> Unit
                }
            }
        }
    }
}

// --- Propina ----------------------------------------------------------------

@Composable
private fun TipPanel(
    uiState: CalculatorUiState,
    copy: (String) -> Unit,
    roundToCents: Boolean,
    accent: Color,
    onAmountChanged: (String) -> Unit,
    onPercentChanged: (String) -> Unit,
    onPeopleChanged: (String) -> Unit,
) {
    val amountFocus = remember { FocusRequester() }
    Row(verticalAlignment = Alignment.CenterVertically) {
        AsvPanelLabel(
            text = stringResource(id = R.string.panel_bill),
            modifier = Modifier.weight(1f),
        )
        IconButton(
            onClick = { amountFocus.requestFocus() },
            modifier = Modifier.size(36.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Edit,
                contentDescription = stringResource(id = R.string.panel_edit_input),
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
        }
    }

    OutlinedTextField(
        value = uiState.tipAmount,
        onValueChange = onAmountChanged,
        label = { Text(text = stringResource(id = R.string.calc_tip_amount)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        textStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
        modifier = Modifier
            .fillMaxWidth()
            .focusRequester(amountFocus),
    )

    val shortcuts = listOf("5", "10", "15", "20")
    AsvQuickChips(
        labels = shortcuts.map { shortcut -> "$shortcut %" },
        selectedIndex = shortcuts.indexOf(uiState.tipPercent),
        accent = accent,
        onSelected = { index -> onPercentChanged(shortcuts[index]) },
    )

    NumberField(
        label = stringResource(id = R.string.calc_tip_percent),
        value = uiState.tipPercent,
        onValueChange = onPercentChanged,
    )
    NumberField(
        label = stringResource(id = R.string.calc_tip_people),
        value = uiState.tipPeople,
        onValueChange = onPeopleChanged,
        keyboardType = KeyboardType.Number,
    )

    uiState.tipError?.let { error -> ErrorCard(message = errorMessage(error)) }

    AsvPanelDivider()
    AsvPanelLabel(
        text = stringResource(id = R.string.panel_total_to_pay),
        accent = accent,
    )

    val result = uiState.tipResult
    SelectionContainer {
        Text(
            text = result?.let { value -> tipMoney(value.total, roundToCents) } ?: "—",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = if (result != null) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }

    if (result != null) {
        Text(
            text = stringResource(
                id = R.string.calc_tip_summary,
                tipMoney(result.tip, roundToCents),
                tipMoney(result.perPerson, roundToCents),
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (result.roundedUp) {
            Text(
                text = stringResource(id = R.string.calc_tip_rounded_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        PanelResultLine(
            label = stringResource(id = R.string.calc_tip_tip),
            value = tipMoney(result.tip, roundToCents),
            copy = copy,
        )
        PanelResultLine(
            label = stringResource(id = R.string.calc_tip_per_person),
            value = tipMoney(result.perPerson, roundToCents),
            copy = copy,
        )
    }
}

// --- Porcentajes ------------------------------------------------------------

@Composable
private fun PercentPanel(
    uiState: CalculatorUiState,
    copy: (String) -> Unit,
    roundToCents: Boolean,
    accent: Color,
    onModeChanged: (PercentMode) -> Unit,
    onAChanged: (String) -> Unit,
    onBChanged: (String) -> Unit,
    onVatRateChanged: (String) -> Unit,
    onVatCustomChanged: (String) -> Unit,
) {
    AsvPanelLabel(text = stringResource(id = R.string.panel_input))

    val modes = PercentMode.entries
    AsvQuickChips(
        labels = modes.map { mode -> stringResource(id = mode.labelRes()) },
        selectedIndex = uiState.percentMode.ordinal,
        accent = accent,
        onSelected = { index -> onModeChanged(modes[index]) },
    )

    when (uiState.percentMode) {
        PercentMode.PERCENT_OF -> {
            NumberField(
                label = stringResource(id = R.string.calc_percent_field_percent),
                value = uiState.percentA,
                onValueChange = onAChanged,
            )
            NumberField(
                label = stringResource(id = R.string.calc_percent_field_value),
                value = uiState.percentB,
                onValueChange = onBChanged,
            )
        }

        PercentMode.WHAT_PERCENT -> {
            NumberField(
                label = stringResource(id = R.string.calc_percent_field_part),
                value = uiState.percentA,
                onValueChange = onAChanged,
            )
            NumberField(
                label = stringResource(id = R.string.calc_percent_field_whole),
                value = uiState.percentB,
                onValueChange = onBChanged,
            )
        }

        PercentMode.CHANGE -> {
            NumberField(
                label = stringResource(id = R.string.calc_percent_field_from),
                value = uiState.percentA,
                onValueChange = onAChanged,
            )
            NumberField(
                label = stringResource(id = R.string.calc_percent_field_to),
                value = uiState.percentB,
                onValueChange = onBChanged,
            )
        }

        PercentMode.DISCOUNT -> {
            NumberField(
                label = stringResource(id = R.string.calc_percent_field_price),
                value = uiState.percentA,
                onValueChange = onAChanged,
            )
            NumberField(
                label = stringResource(id = R.string.calc_percent_field_discount),
                value = uiState.percentB,
                onValueChange = onBChanged,
            )
        }

        PercentMode.INCREASE -> {
            NumberField(
                label = stringResource(id = R.string.calc_percent_field_price),
                value = uiState.percentA,
                onValueChange = onAChanged,
            )
            NumberField(
                label = stringResource(id = R.string.calc_percent_field_increase),
                value = uiState.percentB,
                onValueChange = onBChanged,
            )
        }
    }

    val money = uiState.percentMode == PercentMode.DISCOUNT ||
        uiState.percentMode == PercentMode.INCREASE
    if (money && uiState.vatEnabled) {
        val rates = listOf("21", "10", "4")
        val selectedRate = rates.indexOf(uiState.vatRate).let { index ->
            if (index >= 0) index else rates.size
        }
        AsvQuickChips(
            labels = rates.map { rate -> "$rate %" } + stringResource(
                id = R.string.calc_vat_custom_option,
            ),
            selectedIndex = selectedRate,
            accent = accent,
            onSelected = { index ->
                onVatRateChanged(if (index < rates.size) rates[index] else "")
            },
        )
        if (uiState.vatRate.isBlank()) {
            NumberField(
                label = stringResource(id = R.string.calc_vat_custom_amount),
                value = uiState.vatCustom,
                onValueChange = onVatCustomChanged,
            )
        }
    }

    uiState.percentError?.let { error -> ErrorCard(message = errorMessage(error)) }

    AsvPanelDivider()
    AsvPanelLabel(
        text = stringResource(id = primaryLabelRes(uiState.percentMode)),
        accent = accent,
    )

    val result = uiState.percentResult
    val primary = result?.let { value ->
        percentPrimaryText(uiState.percentMode, value.primary, roundToCents)
    } ?: "—"
    SelectionContainer {
        Text(
            text = primary,
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = if (result != null) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }

    if (result != null) {
        result.secondary?.let { secondary ->
            PanelResultLine(
                label = stringResource(id = secondaryLabelRes(uiState.percentMode)),
                value = percentSecondaryText(uiState.percentMode, secondary, roundToCents),
                copy = copy,
            )
        }
        result.tax?.let { tax ->
            PanelResultLine(
                label = stringResource(id = R.string.calc_vat_line),
                value = percentMoney(tax, roundToCents),
                copy = copy,
            )
        }
    }
}

// --- Regla de tres ----------------------------------------------------------

@Composable
private fun RulePanel(
    uiState: CalculatorUiState,
    accent: Color,
    onAChanged: (String) -> Unit,
    onBChanged: (String) -> Unit,
    onCChanged: (String) -> Unit,
) {
    AsvPanelLabel(text = stringResource(id = R.string.panel_input))
    Text(
        text = stringResource(
            id = if (uiState.ruleInverse) {
                R.string.calc_rule_formula_inverse
            } else {
                R.string.calc_rule_formula
            },
        ),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    NumberField(
        label = stringResource(id = R.string.calc_rule_field_a),
        value = uiState.ruleA,
        onValueChange = onAChanged,
    )
    NumberField(
        label = stringResource(id = R.string.calc_rule_field_b),
        value = uiState.ruleB,
        onValueChange = onBChanged,
    )
    NumberField(
        label = stringResource(id = R.string.calc_rule_field_c),
        value = uiState.ruleC,
        onValueChange = onCChanged,
    )

    uiState.ruleError?.let { error -> ErrorCard(message = errorMessage(error)) }

    AsvPanelDivider()
    AsvPanelLabel(
        text = stringResource(id = R.string.calc_rule_result),
        accent = accent,
    )

    val value = uiState.ruleResult
    SelectionContainer {
        Text(
            text = value?.let { result -> formatNumber(result, 6) } ?: "—",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = if (value != null) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

// --- Unidades ---------------------------------------------------------------

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnitsPanel(
    uiState: CalculatorUiState,
    accent: Color,
    onCategoryChanged: (UnitCategory) -> Unit,
    onFromChanged: (String) -> Unit,
    onToChanged: (String) -> Unit,
    onFromTextChanged: (String) -> Unit,
    onToTextChanged: (String) -> Unit,
) {
    AsvPanelLabel(text = stringResource(id = R.string.panel_input))

    DropdownField(
        label = stringResource(id = R.string.calc_units_category),
        selected = stringResource(id = uiState.unitCategory.labelRes()),
        options = UnitCategory.entries,
        optionLabel = { category -> stringResource(id = category.labelRes()) },
        onSelected = onCategoryChanged,
    )

    uiState.unitCategory.dataBase?.let { base ->
        Text(
            text = stringResource(id = R.string.calc_units_data_base, base),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    DropdownField(
        label = stringResource(id = R.string.calc_units_from),
        selected = uiState.unitFromDef.symbol,
        options = uiState.unitCategory.units,
        optionLabel = { unit -> unit.symbol },
        onSelected = { unit -> onFromChanged(unit.symbol) },
    )

    NumberField(
        label = stringResource(
            id = R.string.calc_units_value_in,
            uiState.unitFromDef.symbol,
        ),
        value = uiState.unitFromText,
        onValueChange = onFromTextChanged,
    )

    DropdownField(
        label = stringResource(id = R.string.calc_units_to),
        selected = uiState.unitToDef.symbol,
        options = uiState.unitCategory.units,
        optionLabel = { unit -> unit.symbol },
        onSelected = { unit -> onToChanged(unit.symbol) },
    )

    NumberField(
        label = stringResource(
            id = R.string.calc_units_value_in,
            uiState.unitToDef.symbol,
        ),
        value = uiState.unitToText,
        onValueChange = onToTextChanged,
    )

    Text(
        text = stringResource(id = R.string.calc_units_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    uiState.unitError?.let { error -> ErrorCard(message = errorMessage(error)) }

    AsvPanelDivider()
    AsvPanelLabel(
        text = stringResource(id = R.string.calc_units_result),
        accent = accent,
    )

    val hasResult = uiState.unitToText.isNotBlank()
    SelectionContainer {
        Text(
            text = if (hasResult) {
                "${uiState.unitToText} ${uiState.unitToDef.symbol}"
            } else {
                "—"
            },
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = if (hasResult) {
                MaterialTheme.colorScheme.onSurface
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}

// --- Tallas -----------------------------------------------------------------

@Composable
private fun SizesPanel(
    uiState: CalculatorUiState,
    copy: (String) -> Unit,
    accent: Color,
    onKindChanged: (SizeKind) -> Unit,
    onAudienceChanged: (SizeAudience) -> Unit,
    onUnitChanged: (SizeUnit) -> Unit,
    onValueChanged: (String) -> Unit,
) {
    AsvPanelLabel(text = stringResource(id = R.string.panel_input))

    Text(
        text = stringResource(id = R.string.calc_sizes_kind),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    AsvQuickChips(
        labels = listOf(
            stringResource(id = R.string.calc_sizes_kind_clothing),
            stringResource(id = R.string.calc_sizes_kind_shoes),
        ),
        selectedIndex = uiState.sizeKind.ordinal,
        accent = accent,
        onSelected = { index -> onKindChanged(SizeKind.entries[index]) },
    )

    Text(
        text = stringResource(id = R.string.calc_sizes_audience),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    AsvQuickChips(
        labels = SizeAudience.entries.map { audience ->
            stringResource(id = audience.labelRes())
        },
        selectedIndex = uiState.sizeAudience.ordinal,
        accent = accent,
        onSelected = { index -> onAudienceChanged(SizeAudience.entries[index]) },
    )

    Text(
        text = stringResource(id = R.string.calc_sizes_unit),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    AsvQuickChips(
        labels = SizeUnit.entries.map { unit -> unit.label() },
        selectedIndex = uiState.sizeUnit.ordinal,
        accent = accent,
        onSelected = { index -> onUnitChanged(SizeUnit.entries[index]) },
    )

    OutlinedTextField(
        value = uiState.sizeValue,
        onValueChange = onValueChanged,
        label = { Text(text = stringResource(id = R.string.calc_sizes_value)) },
        placeholder = { Text(text = stringResource(id = R.string.calc_sizes_placeholder)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
            keyboardType = if (uiState.sizeUnit == SizeUnit.EU || uiState.sizeUnit == SizeUnit.CM) {
                KeyboardType.Decimal
            } else {
                KeyboardType.Text
            },
        ),
        modifier = Modifier.fillMaxWidth(),
    )

    AsvPanelDivider()
    AsvPanelLabel(
        text = stringResource(id = R.string.panel_result),
        accent = accent,
    )

    when (val comparison = uiState.sizeComparison) {
        is SizeComparison.Exact -> {
            SizeRowCard(row = comparison.row, copy = copy)
            val missing = SizeCharts.missingUnits(comparison.row).map { unit -> unit.label() }
            if (missing.isNotEmpty()) {
                Text(
                    text = stringResource(
                        id = R.string.calc_sizes_missing_units,
                        missing.joinToString(separator = ", "),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }
        }

        is SizeComparison.Between -> {
            Text(
                text = stringResource(
                    id = R.string.calc_sizes_between,
                    uiState.sizeValue.trim(),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SizeRowCard(
                row = comparison.lower,
                heading = stringResource(id = R.string.calc_sizes_lower),
                supporting = differenceText(comparison.lowerDiff, comparison.unit),
                copy = copy,
            )
            SizeRowCard(
                row = comparison.upper,
                heading = stringResource(id = R.string.calc_sizes_upper),
                supporting = differenceText(comparison.upperDiff, comparison.unit),
                copy = copy,
            )
        }

        is SizeComparison.OutOfRange -> {
            Text(
                text = stringResource(
                    id = if (comparison.above) {
                        R.string.calc_sizes_above_range
                    } else {
                        R.string.calc_sizes_below_range
                    },
                    uiState.sizeValue.trim(),
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SizeRowCard(
                row = comparison.nearest,
                heading = stringResource(id = R.string.calc_sizes_nearest),
                supporting = differenceText(comparison.diff, comparison.unit),
                copy = copy,
            )
        }

        is SizeComparison.Invalid -> when (comparison.reason) {
            SizeInvalid.EMPTY -> Text(
                text = stringResource(id = R.string.calc_sizes_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            SizeInvalid.NOT_NUMBER -> ErrorCard(
                message = stringResource(id = R.string.calc_sizes_invalid),
            )
        }
    }

    Text(
        text = stringResource(id = R.string.calc_sizes_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun differenceText(diff: Double, unit: SizeUnit): String = stringResource(
    id = R.string.calc_sizes_diff,
    formatNumber(diff, 2),
    unit.label(),
)

@Composable
private fun SizeRowCard(
    row: SizeRow,
    copy: (String) -> Unit,
    heading: String? = null,
    supporting: String? = null,
) {
    val lines = SizeUnit.entries.map { unit ->
        unit.label() to (row.value(unit) ?: "—")
    }
    val joined = lines.joinToString(separator = " · ") { (label, value) -> "$label $value" }
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = heading ?: stringResource(id = R.string.calc_sizes_equivalences),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    if (supporting != null) {
                        Text(
                            text = supporting,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                IconButton(onClick = { copy(joined) }) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = stringResource(id = R.string.calc_copy),
                    )
                }
            }
            lines.forEach { (label, value) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    SelectionContainer {
                        Text(
                            text = value,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}

// --- Piezas comunes ---------------------------------------------------------

@Composable
private fun PanelResultLine(
    label: String,
    value: String,
    copy: (String) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SelectionContainer {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
        IconButton(onClick = { copy(value) }) {
            Icon(
                imageVector = Icons.Outlined.ContentCopy,
                contentDescription = stringResource(id = R.string.calc_copy),
            )
        }
    }
}

@Composable
private fun NumberField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Decimal,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(text = label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun ErrorCard(message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
        ),
    ) {
        Text(
            text = message,
            modifier = Modifier.padding(12.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> DropdownField(
    label: String,
    selected: String,
    options: List<T>,
    optionLabel: @Composable (T) -> String,
    onSelected: (T) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = Modifier.fillMaxWidth(),
    ) {
        OutlinedTextField(
            value = selected,
            onValueChange = {},
            readOnly = true,
            singleLine = true,
            label = { Text(text = label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(text = optionLabel(option)) },
                    onClick = {
                        onSelected(option)
                        expanded = false
                    },
                )
            }
        }
    }
}

private fun tipMoney(value: Double, roundToCents: Boolean): String =
    if (roundToCents) formatMoney(value) else formatNumber(value, 4)

private fun percentMoney(value: Double, roundToCents: Boolean): String =
    if (roundToCents) formatMoney(value) else formatNumber(value, 4)

private fun percentPrimaryText(
    mode: PercentMode,
    primary: Double,
    roundToCents: Boolean,
): String = when (mode) {
    PercentMode.CHANGE -> formatSignedPercent(primary)
    PercentMode.DISCOUNT, PercentMode.INCREASE -> percentMoney(primary, roundToCents)
    else -> formatNumber(primary, 4)
}

private fun percentSecondaryText(
    mode: PercentMode,
    secondary: Double,
    roundToCents: Boolean,
): String = when (mode) {
    PercentMode.CHANGE -> formatNumber(secondary, 4)
    else -> percentMoney(secondary, roundToCents)
}

private fun sizePrimaryRow(comparison: SizeComparison): SizeRow? = when (comparison) {
    is SizeComparison.Exact -> comparison.row
    is SizeComparison.Between -> comparison.lower
    is SizeComparison.OutOfRange -> comparison.nearest
    is SizeComparison.Invalid -> null
}

private fun sizeRowCopy(row: SizeRow): String = SizeUnit.entries.joinToString(separator = " · ") { unit ->
    "${unit.label()} ${row.value(unit) ?: "—"}"
}

private fun shareText(context: Context, text: String, chooserTitle: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
        context.startActivity(Intent.createChooser(send, chooserTitle))
    }
}

@Composable
private fun errorMessage(error: CalcError): String = stringResource(
    id = when (error) {
        CalcError.INVALID_NUMBER -> R.string.calc_error_number
        CalcError.MUST_BE_POSITIVE -> R.string.calc_error_positive
        CalcError.MUST_BE_NON_NEGATIVE -> R.string.calc_error_negative
        CalcError.DIVISOR_ZERO -> R.string.calc_error_divisor
        CalcError.INVALID_PEOPLE -> R.string.calc_error_people
        CalcError.PERCENT_OUT_OF_RANGE -> R.string.calc_error_percent
        CalcError.BELOW_ABSOLUTE_ZERO -> R.string.calc_error_temperature
    },
)

@StringRes
private fun CalculatorTab.labelRes(): Int = when (this) {
    CalculatorTab.TIP -> R.string.calc_tab_tip
    CalculatorTab.PERCENT -> R.string.calc_tab_percent
    CalculatorTab.RULE_OF_THREE -> R.string.calc_tab_rule
    CalculatorTab.UNITS -> R.string.calc_tab_units
    CalculatorTab.SIZES -> R.string.calc_tab_sizes
}

@StringRes
private fun PercentMode.labelRes(): Int = when (this) {
    PercentMode.PERCENT_OF -> R.string.calc_percent_mode_of
    PercentMode.WHAT_PERCENT -> R.string.calc_percent_mode_what
    PercentMode.CHANGE -> R.string.calc_percent_mode_change
    PercentMode.DISCOUNT -> R.string.calc_percent_mode_discount
    PercentMode.INCREASE -> R.string.calc_percent_mode_increase
}

@StringRes
private fun primaryLabelRes(mode: PercentMode): Int = when (mode) {
    PercentMode.PERCENT_OF -> R.string.calc_percent_result
    PercentMode.WHAT_PERCENT -> R.string.calc_percent_result_what
    PercentMode.CHANGE -> R.string.calc_percent_result_change
    PercentMode.DISCOUNT, PercentMode.INCREASE -> R.string.calc_percent_result_price
}

@StringRes
private fun secondaryLabelRes(mode: PercentMode): Int = when (mode) {
    PercentMode.PERCENT_OF -> R.string.calc_percent_result
    PercentMode.WHAT_PERCENT -> R.string.calc_percent_result
    PercentMode.CHANGE -> R.string.calc_percent_result_difference
    PercentMode.DISCOUNT -> R.string.calc_percent_result_savings
    PercentMode.INCREASE -> R.string.calc_percent_result_increase
}

@StringRes
private fun UnitCategory.labelRes(): Int = when (this) {
    UnitCategory.LENGTH -> R.string.calc_unit_length
    UnitCategory.MASS -> R.string.calc_unit_mass
    UnitCategory.TEMPERATURE -> R.string.calc_unit_temperature
    UnitCategory.DATA_1024 -> R.string.calc_unit_data_1024
    UnitCategory.DATA_1000 -> R.string.calc_unit_data_1000
    UnitCategory.AREA -> R.string.calc_unit_area
    UnitCategory.VOLUME -> R.string.calc_unit_volume
    UnitCategory.SPEED -> R.string.calc_unit_speed
    UnitCategory.TIME -> R.string.calc_unit_time
}

@StringRes
private fun SizeAudience.labelRes(): Int = when (this) {
    SizeAudience.MEN -> R.string.calc_sizes_men
    SizeAudience.WOMEN -> R.string.calc_sizes_women
    SizeAudience.CHILD -> R.string.calc_sizes_child
}

private fun SizeUnit.label(): String = when (this) {
    SizeUnit.EU -> "EU"
    SizeUnit.US -> "US"
    SizeUnit.UK -> "UK"
    SizeUnit.CM -> "cm"
}
