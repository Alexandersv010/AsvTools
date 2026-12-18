package com.alexandersv010.asvtools.feature.calc

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import kotlinx.coroutines.launch

/**
 * Calculadora multiuso: propina, porcentajes, regla de tres, unidades y tallas.
 *
 * Una sola pantalla con pestañas. Los composables solo pintan el estado que
 * calcula [CalculatorViewModel]; aquí no hay aritmética.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalculatorScreen(
    uiState: CalculatorUiState,
    onBack: () -> Unit,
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
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val copiedMessage = stringResource(id = R.string.calc_copied)

    val copy: (String) -> Unit = { value ->
        clipboard.setText(AnnotatedString(value))
        scope.launch { snackbarHostState.showSnackbar(copiedMessage) }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.calc_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            ScrollableTabRow(
                selectedTabIndex = uiState.tab.ordinal,
                edgePadding = 0.dp,
            ) {
                CalculatorTab.entries.forEach { tab ->
                    Tab(
                        selected = uiState.tab == tab,
                        onClick = { onTabSelected(tab) },
                        text = {
                            Text(
                                text = stringResource(id = tab.labelRes()),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.calc_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                when (uiState.tab) {
                    CalculatorTab.TIP -> TipTab(
                        uiState = uiState,
                        copy = copy,
                        onAmountChanged = onTipAmountChanged,
                        onPercentChanged = onTipPercentChanged,
                        onPeopleChanged = onTipPeopleChanged,
                        onRoundUpChanged = onTipRoundUpChanged,
                    )

                    CalculatorTab.PERCENT -> PercentTab(
                        uiState = uiState,
                        copy = copy,
                        onModeChanged = onPercentModeChanged,
                        onAChanged = onPercentAChanged,
                        onBChanged = onPercentBChanged,
                        onVatEnabledChanged = onVatEnabledChanged,
                        onVatRateChanged = onVatRateChanged,
                        onVatCustomChanged = onVatCustomChanged,
                    )

                    CalculatorTab.RULE_OF_THREE -> RuleTab(
                        uiState = uiState,
                        copy = copy,
                        onInverseChanged = onRuleInverseChanged,
                        onAChanged = onRuleAChanged,
                        onBChanged = onRuleBChanged,
                        onCChanged = onRuleCChanged,
                    )

                    CalculatorTab.UNITS -> UnitsTab(
                        uiState = uiState,
                        copy = copy,
                        onCategoryChanged = onUnitCategoryChanged,
                        onFromChanged = onUnitFromChanged,
                        onToChanged = onUnitToChanged,
                        onFromTextChanged = onUnitFromTextChanged,
                        onToTextChanged = onUnitToTextChanged,
                    )

                    CalculatorTab.SIZES -> SizesTab(
                        uiState = uiState,
                        copy = copy,
                        onKindChanged = onSizeKindChanged,
                        onAudienceChanged = onSizeAudienceChanged,
                        onUnitChanged = onSizeUnitChanged,
                        onValueChanged = onSizeValueChanged,
                    )
                }
            }
        }
    }
}

// --- Propina ----------------------------------------------------------------

@Composable
private fun TipTab(
    uiState: CalculatorUiState,
    copy: (String) -> Unit,
    onAmountChanged: (String) -> Unit,
    onPercentChanged: (String) -> Unit,
    onPeopleChanged: (String) -> Unit,
    onRoundUpChanged: (Boolean) -> Unit,
) {
    NumberField(
        label = stringResource(id = R.string.calc_tip_amount),
        value = uiState.tipAmount,
        onValueChange = onAmountChanged,
    )

    Text(
        text = stringResource(id = R.string.calc_tip_percent_shortcuts),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        listOf("5", "10", "15", "20").forEach { shortcut ->
            FilterChip(
                selected = uiState.tipPercent == shortcut,
                onClick = { onPercentChanged(shortcut) },
                label = { Text(text = "$shortcut %") },
            )
        }
    }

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

    SwitchRow(
        label = stringResource(id = R.string.calc_tip_round_up),
        checked = uiState.tipRoundUp,
        onCheckedChange = onRoundUpChanged,
    )

    uiState.tipError?.let { error -> ErrorCard(message = errorMessage(error)) }

    uiState.tipResult?.let { result ->
        ResultBlock(
            title = stringResource(id = R.string.calc_tip_tip),
            value = formatMoney(result.tip),
            onCopy = { copy(formatMoney(result.tip)) },
        )
        ResultBlock(
            title = stringResource(id = R.string.calc_tip_total),
            value = formatMoney(result.total),
            onCopy = { copy(formatMoney(result.total)) },
            supporting = stringResource(
                id = R.string.calc_tip_people_count,
                result.people,
            ),
        )
        ResultBlock(
            title = stringResource(id = R.string.calc_tip_per_person),
            value = formatMoney(result.perPerson),
            onCopy = { copy(formatMoney(result.perPerson)) },
            supporting = if (result.roundedUp) {
                stringResource(id = R.string.calc_tip_rounded_hint)
            } else {
                null
            },
        )
    }
}

// --- Porcentajes ------------------------------------------------------------

@Composable
private fun PercentTab(
    uiState: CalculatorUiState,
    copy: (String) -> Unit,
    onModeChanged: (PercentMode) -> Unit,
    onAChanged: (String) -> Unit,
    onBChanged: (String) -> Unit,
    onVatEnabledChanged: (Boolean) -> Unit,
    onVatRateChanged: (String) -> Unit,
    onVatCustomChanged: (String) -> Unit,
) {
    ChoiceChips(
        labels = PercentMode.entries.map { mode -> stringResource(id = mode.labelRes()) },
        selectedIndex = uiState.percentMode.ordinal,
        onSelected = { index -> onModeChanged(PercentMode.entries[index]) },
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

    if (uiState.percentMode == PercentMode.DISCOUNT ||
        uiState.percentMode == PercentMode.INCREASE
    ) {
        SwitchRow(
            label = stringResource(id = R.string.calc_vat_enable),
            checked = uiState.vatEnabled,
            onCheckedChange = onVatEnabledChanged,
        )
        if (uiState.vatEnabled) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("21", "10", "4").forEach { rate ->
                    FilterChip(
                        selected = uiState.vatRate == rate,
                        onClick = { onVatRateChanged(rate) },
                        label = { Text(text = "$rate %") },
                    )
                }
                FilterChip(
                    selected = uiState.vatRate.isBlank(),
                    onClick = { onVatRateChanged("") },
                    label = { Text(text = stringResource(id = R.string.calc_vat_custom_option)) },
                )
            }
            if (uiState.vatRate.isBlank()) {
                NumberField(
                    label = stringResource(id = R.string.calc_vat_custom_amount),
                    value = uiState.vatCustom,
                    onValueChange = onVatCustomChanged,
                )
            }
        }
    }

    uiState.percentError?.let { error -> ErrorCard(message = errorMessage(error)) }

    uiState.percentResult?.let { result ->
        val money = uiState.percentMode == PercentMode.DISCOUNT ||
            uiState.percentMode == PercentMode.INCREASE
        val primary = when {
            uiState.percentMode == PercentMode.CHANGE -> formatSignedPercent(result.primary)
            money -> formatMoney(result.primary)
            else -> formatNumber(result.primary, 4)
        }
        ResultBlock(
            title = stringResource(id = primaryLabelRes(uiState.percentMode)),
            value = primary,
            onCopy = { copy(primary) },
        )

        result.secondary?.let { secondary ->
            val secondaryValue = when (uiState.percentMode) {
                PercentMode.CHANGE -> formatNumber(secondary, 4)
                else -> formatMoney(secondary)
            }
            ResultBlock(
                title = stringResource(id = secondaryLabelRes(uiState.percentMode)),
                value = secondaryValue,
                onCopy = { copy(secondaryValue) },
            )
        }

        result.tax?.let { tax ->
            val taxValue = formatMoney(tax)
            ResultBlock(
                title = stringResource(id = R.string.calc_vat_line),
                value = taxValue,
                onCopy = { copy(taxValue) },
            )
        }
    }
}

// --- Regla de tres ----------------------------------------------------------

@Composable
private fun RuleTab(
    uiState: CalculatorUiState,
    copy: (String) -> Unit,
    onInverseChanged: (Boolean) -> Unit,
    onAChanged: (String) -> Unit,
    onBChanged: (String) -> Unit,
    onCChanged: (String) -> Unit,
) {
    ChoiceChips(
        labels = listOf(
            stringResource(id = R.string.calc_rule_direct),
            stringResource(id = R.string.calc_rule_inverse_option),
        ),
        selectedIndex = if (uiState.ruleInverse) 1 else 0,
        onSelected = { index -> onInverseChanged(index == 1) },
    )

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

    uiState.ruleResult?.let { result ->
        val value = formatNumber(result, 6)
        ResultBlock(
            title = stringResource(id = R.string.calc_rule_result),
            value = value,
            onCopy = { copy(value) },
        )
    }
}

// --- Unidades ---------------------------------------------------------------

@Composable
private fun UnitsTab(
    uiState: CalculatorUiState,
    copy: (String) -> Unit,
    onCategoryChanged: (UnitCategory) -> Unit,
    onFromChanged: (String) -> Unit,
    onToChanged: (String) -> Unit,
    onFromTextChanged: (String) -> Unit,
    onToTextChanged: (String) -> Unit,
) {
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

    if (uiState.unitToText.isNotBlank()) {
        val result = "${uiState.unitToText} ${uiState.unitToDef.symbol}"
        ResultBlock(
            title = stringResource(id = R.string.calc_units_result),
            value = result,
            onCopy = { copy(uiState.unitToText) },
        )
    }
}

// --- Tallas -----------------------------------------------------------------

@Composable
private fun SizesTab(
    uiState: CalculatorUiState,
    copy: (String) -> Unit,
    onKindChanged: (SizeKind) -> Unit,
    onAudienceChanged: (SizeAudience) -> Unit,
    onUnitChanged: (SizeUnit) -> Unit,
    onValueChanged: (String) -> Unit,
) {
    Text(
        text = stringResource(id = R.string.calc_sizes_kind),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    ChoiceChips(
        labels = listOf(
            stringResource(id = R.string.calc_sizes_kind_clothing),
            stringResource(id = R.string.calc_sizes_kind_shoes),
        ),
        selectedIndex = uiState.sizeKind.ordinal,
        onSelected = { index -> onKindChanged(SizeKind.entries[index]) },
    )

    Text(
        text = stringResource(id = R.string.calc_sizes_audience),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    ChoiceChips(
        labels = SizeAudience.entries.map { audience ->
            stringResource(id = audience.labelRes())
        },
        selectedIndex = uiState.sizeAudience.ordinal,
        onSelected = { index -> onAudienceChanged(SizeAudience.entries[index]) },
    )

    Text(
        text = stringResource(id = R.string.calc_sizes_unit),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    ChoiceChips(
        labels = SizeUnit.entries.map { unit -> unit.label() },
        selectedIndex = uiState.sizeUnit.ordinal,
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
private fun ResultBlock(
    title: String,
    value: String,
    onCopy: () -> Unit,
    supporting: String? = null,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                SelectionContainer(modifier = Modifier.weight(1f)) {
                    Text(
                        text = value,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                IconButton(onClick = onCopy) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = stringResource(id = R.string.calc_copy),
                    )
                }
            }
            if (supporting != null) {
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun ChoiceChips(
    labels: List<String>,
    selectedIndex: Int,
    onSelected: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        labels.forEachIndexed { index, label ->
            FilterChip(
                selected = index == selectedIndex,
                onClick = { onSelected(index) },
                label = { Text(text = label) },
            )
        }
    }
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
