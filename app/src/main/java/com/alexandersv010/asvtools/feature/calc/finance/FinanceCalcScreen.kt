package com.alexandersv010.asvtools.feature.calc.finance

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.core.ui.components.AsvModeChips
import com.alexandersv010.asvtools.core.ui.components.AsvPanelScaffold
import com.alexandersv010.asvtools.core.ui.components.AsvQuickChips
import com.alexandersv010.asvtools.core.ui.components.AsvSwitchRow
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.hubToolKey
import com.alexandersv010.asvtools.core.ui.components.panelAccent
import com.alexandersv010.asvtools.feature.calc.formatMoney
import com.alexandersv010.asvtools.feature.calc.formatNumber
import com.alexandersv010.asvtools.feature.calc.formatPercent

/**
 * Calculadora financiera: interés compuesto y simple, cuota de préstamo,
 * descuento e IVA, y margen y ROI. Los campos son texto libre y todo el
 * cálculo sale de [FinanceMath]; la gráfica es una línea sencilla sin ejes.
 */
@Composable
fun FinanceCalcScreen(
    uiState: FinanceUiState,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onModeSelected: (FinanceMode) -> Unit,
    onInterestKindSelected: (InterestKind) -> Unit,
    onFrequencySelected: (Int) -> Unit,
    onPriceIncludesVatChanged: (Boolean) -> Unit,
    onFieldChanged: (FinanceField, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = panelAccent(ToolId.CALC_MEASURE)
    AsvPanelScaffold(
        toolId = ToolId.CALC_MEASURE,
        title = stringResource(id = R.string.finance_calc_title),
        onBack = onBack,
        onOpenSettings = onOpenSettings,
        favoriteKey = hubToolKey(ToolId.CALC_MEASURE, R.string.tool_finance_title),
        modifier = modifier,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            AsvModeChips(
                labels = FinanceMode.entries.map { mode -> stringResource(id = mode.labelRes()) },
                selectedIndex = uiState.mode.ordinal,
                accent = accent,
                onSelected = { index -> onModeSelected(FinanceMode.entries[index]) },
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.finance_calc_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        when (uiState.mode) {
                            FinanceMode.INTEREST -> {
                                AsvQuickChips(
                                    labels = listOf(
                                        stringResource(id = R.string.finance_kind_compound),
                                        stringResource(id = R.string.finance_kind_simple),
                                    ),
                                    selectedIndex = uiState.interestKind.ordinal,
                                    accent = accent,
                                    onSelected = { index ->
                                        onInterestKindSelected(InterestKind.entries[index])
                                    },
                                )
                                FinanceInput(
                                    value = uiState.capital,
                                    onValueChange = { value ->
                                        onFieldChanged(FinanceField.CAPITAL, value)
                                    },
                                    label = stringResource(id = R.string.finance_field_capital),
                                )
                                FinanceInput(
                                    value = uiState.contribution,
                                    onValueChange = { value ->
                                        onFieldChanged(FinanceField.CONTRIBUTION, value)
                                    },
                                    label = stringResource(id = R.string.finance_field_contribution),
                                )
                                FinanceInput(
                                    value = uiState.annualRate,
                                    onValueChange = { value ->
                                        onFieldChanged(FinanceField.ANNUAL_RATE, value)
                                    },
                                    label = stringResource(id = R.string.finance_field_rate),
                                )
                                FinanceInput(
                                    value = uiState.years,
                                    onValueChange = { value ->
                                        onFieldChanged(FinanceField.YEARS, value)
                                    },
                                    label = stringResource(id = R.string.finance_field_years),
                                )
                                Text(
                                    text = stringResource(id = R.string.finance_frequency_label),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                AsvQuickChips(
                                    labels = FinanceMath.FREQUENCY_OPTIONS.map { frequency ->
                                        stringResource(id = frequency.labelRes())
                                    },
                                    selectedIndex = FinanceMath.FREQUENCY_OPTIONS.indexOf(
                                        uiState.frequency,
                                    ),
                                    accent = accent,
                                    onSelected = { index ->
                                        onFrequencySelected(FinanceMath.FREQUENCY_OPTIONS[index])
                                    },
                                )
                                Text(
                                    text = stringResource(id = R.string.finance_interest_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            FinanceMode.LOAN -> {
                                FinanceInput(
                                    value = uiState.loanAmount,
                                    onValueChange = { value ->
                                        onFieldChanged(FinanceField.LOAN_AMOUNT, value)
                                    },
                                    label = stringResource(id = R.string.finance_field_loan_amount),
                                )
                                FinanceInput(
                                    value = uiState.loanRate,
                                    onValueChange = { value ->
                                        onFieldChanged(FinanceField.LOAN_RATE, value)
                                    },
                                    label = stringResource(id = R.string.finance_field_rate),
                                )
                                FinanceInput(
                                    value = uiState.loanYears,
                                    onValueChange = { value ->
                                        onFieldChanged(FinanceField.LOAN_YEARS, value)
                                    },
                                    label = stringResource(id = R.string.finance_field_loan_years),
                                )
                            }

                            FinanceMode.DISCOUNT_VAT -> {
                                FinanceInput(
                                    value = uiState.price,
                                    onValueChange = { value ->
                                        onFieldChanged(FinanceField.PRICE, value)
                                    },
                                    label = stringResource(id = R.string.finance_field_price),
                                )
                                FinanceInput(
                                    value = uiState.discountPercent,
                                    onValueChange = { value ->
                                        onFieldChanged(FinanceField.DISCOUNT, value)
                                    },
                                    label = stringResource(id = R.string.finance_field_discount),
                                )
                                FinanceInput(
                                    value = uiState.vatPercent,
                                    onValueChange = { value ->
                                        onFieldChanged(FinanceField.VAT, value)
                                    },
                                    label = stringResource(id = R.string.finance_field_vat),
                                )
                                AsvSwitchRow(
                                    label = stringResource(id = R.string.finance_switch_vat_included),
                                    checked = uiState.priceIncludesVat,
                                    onCheckedChange = onPriceIncludesVatChanged,
                                    accent = accent,
                                )
                            }

                            FinanceMode.MARGIN_ROI -> {
                                FinanceInput(
                                    value = uiState.cost,
                                    onValueChange = { value ->
                                        onFieldChanged(FinanceField.COST, value)
                                    },
                                    label = stringResource(id = R.string.finance_field_cost),
                                )
                                FinanceInput(
                                    value = uiState.salePrice,
                                    onValueChange = { value ->
                                        onFieldChanged(FinanceField.SALE_PRICE, value)
                                    },
                                    label = stringResource(id = R.string.finance_field_sale),
                                )
                            }
                        }

                        if (uiState.invalid) {
                            Text(
                                text = stringResource(id = R.string.finance_invalid),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }

                uiState.interestResult?.let { result ->
                    ResultCard {
                        ResultRow(
                            label = stringResource(id = R.string.finance_result_total),
                            value = formatMoney(result.total),
                            bold = true,
                        )
                        ResultRow(
                            label = stringResource(id = R.string.finance_result_interest),
                            value = formatMoney(result.interest),
                        )
                        ResultRow(
                            label = stringResource(id = R.string.finance_result_contributed),
                            value = formatMoney(result.contributed),
                        )
                        Text(
                            text = stringResource(
                                id = R.string.finance_result_periods,
                                result.periods,
                                formatNumber(result.periodRate * 100.0, 4),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        EvolutionChart(points = result.evolution, accent = accent)
                    }
                }

                uiState.loanResult?.let { result ->
                    ResultCard {
                        ResultRow(
                            label = stringResource(id = R.string.finance_result_payment),
                            value = formatMoney(result.monthlyPayment),
                            bold = true,
                        )
                        ResultRow(
                            label = stringResource(id = R.string.finance_result_total_paid),
                            value = formatMoney(result.totalPaid),
                        )
                        ResultRow(
                            label = stringResource(id = R.string.finance_result_total_interest),
                            value = formatMoney(result.totalInterest),
                        )
                        Text(
                            text = stringResource(id = R.string.finance_result_months, result.months),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                uiState.discountResult?.let { result ->
                    ResultCard {
                        ResultRow(
                            label = stringResource(id = R.string.finance_result_final),
                            value = formatMoney(result.total),
                            bold = true,
                        )
                        ResultRow(
                            label = stringResource(id = R.string.finance_result_base),
                            value = formatMoney(result.baseAfterDiscount),
                        )
                        ResultRow(
                            label = stringResource(id = R.string.finance_result_discount_amount),
                            value = formatMoney(result.discountAmount),
                        )
                        ResultRow(
                            label = stringResource(
                                id = R.string.finance_result_vat_line,
                                formatNumber(result.vatPercent, 2),
                            ),
                            value = formatMoney(result.vatAmount),
                        )
                    }
                }

                uiState.marginResult?.let { result ->
                    ResultCard {
                        ResultRow(
                            label = stringResource(id = R.string.finance_result_profit),
                            value = formatMoney(result.profit),
                            bold = true,
                        )
                        ResultRow(
                            label = stringResource(id = R.string.finance_result_margin),
                            value = result.marginPercent?.let { value -> formatPercent(value) } ?: "—",
                        )
                        ResultRow(
                            label = stringResource(id = R.string.finance_result_roi),
                            value = formatPercent(result.roiPercent),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FinanceInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        label = { Text(text = label) },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Decimal,
            imeAction = ImeAction.Next,
        ),
    )
}

@Composable
private fun ResultCard(content: @Composable () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun ResultRow(
    label: String,
    value: String,
    bold: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
        )
    }
}

/** Gráfica sencilla de la evolución: una sola línea, sin ejes ni rejilla. */
@Composable
private fun EvolutionChart(
    points: List<Double>,
    accent: Color,
) {
    if (points.size < 2) return
    val maxValue = points.maxOrNull()?.takeIf { value -> value > 0.0 } ?: return
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(id = R.string.finance_result_chart),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp),
        ) {
            val strokeWidth = 2.dp.toPx()
            val left = strokeWidth
            val right = size.width - strokeWidth
            val top = strokeWidth
            val bottom = size.height - strokeWidth

            drawLine(
                color = gridColor,
                start = Offset(left, bottom),
                end = Offset(right, bottom),
                strokeWidth = 1.dp.toPx(),
            )

            val path = Path()
            points.forEachIndexed { index, value ->
                val x = left + (right - left) * index / (points.size - 1).toFloat()
                val fraction = (value / maxValue).toFloat().coerceIn(0f, 1f)
                val y = bottom - (bottom - top) * fraction
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path = path, color = accent, style = Stroke(width = strokeWidth))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(
                    id = R.string.finance_chart_start,
                    formatMoney(points.first()),
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(
                    id = R.string.finance_chart_end,
                    formatMoney(points.last()),
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun FinanceMode.labelRes(): Int = when (this) {
    FinanceMode.INTEREST -> R.string.finance_mode_interest
    FinanceMode.LOAN -> R.string.finance_mode_loan
    FinanceMode.DISCOUNT_VAT -> R.string.finance_mode_discount
    FinanceMode.MARGIN_ROI -> R.string.finance_mode_margin
}

private fun Int.labelRes(): Int = when (this) {
    1 -> R.string.finance_frequency_annual
    2 -> R.string.finance_frequency_semiannual
    4 -> R.string.finance_frequency_quarterly
    12 -> R.string.finance_frequency_monthly
    else -> R.string.finance_frequency_daily
}
