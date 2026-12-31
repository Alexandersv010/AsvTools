package com.alexandersv010.asvtools.feature.calc.statistics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.core.ui.components.AsvModeChips
import com.alexandersv010.asvtools.core.ui.components.AsvPanelCard
import com.alexandersv010.asvtools.core.ui.components.AsvQuickChips
import com.alexandersv010.asvtools.core.ui.components.AsvResultPanel
import com.alexandersv010.asvtools.core.ui.components.AsvTaskScaffold
import com.alexandersv010.asvtools.core.ui.components.DataRow
import com.alexandersv010.asvtools.core.ui.components.Notice
import com.alexandersv010.asvtools.core.ui.components.hubToolKey
import com.alexandersv010.asvtools.core.ui.components.panelAccent
import java.util.Locale

private enum class StatisticsTab { SUMMARY, REGRESSION, HISTOGRAM }

/** Estadística: percentiles, regresión lineal y polinómica, e histograma. */
@Composable
fun StatisticsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = panelAccent(ToolId.CALC_MEASURE)
    var tab by rememberSaveable { mutableStateOf(StatisticsTab.SUMMARY) }
    var dataText by rememberSaveable { mutableStateOf("12 15 18 22 25 30 35 40") }
    var pairsText by rememberSaveable { mutableStateOf("1, 2\n2, 4\n3, 6\n4, 8") }
    var degree by rememberSaveable { mutableIntStateOf(1) }
    var bins by rememberSaveable { mutableIntStateOf(5) }

    val values = StatisticsMath.parseNumbers(dataText)
    val summary = StatisticsMath.summarize(values)
    val pairs = StatisticsMath.parsePairs(pairsText)
    val xs = pairs.map { pair -> pair.first }
    val ys = pairs.map { pair -> pair.second }
    val regression = StatisticsMath.polynomialRegression(xs, ys, degree)
    val histogram = StatisticsMath.histogram(values, bins)

    val summaryValue = summary?.let { format2(it.mean) }.orEmpty()
    val summarySupport = if (summary != null) {
        stringResource(
            id = R.string.stats_support_summary,
            format2(summary.median),
            summary.count,
        )
    } else {
        stringResource(id = R.string.stats_invalid)
    }
    val summaryCopy = if (summary != null) {
        buildString {
            appendLine(stringResource(id = R.string.stats_copy_header))
            appendLine("${stringResource(id = R.string.stats_result_mean)}: ${format2(summary.mean)}")
            appendLine("${stringResource(id = R.string.stats_result_median)}: ${format2(summary.median)}")
            appendLine("${stringResource(id = R.string.stats_result_sd)}: ${format2(summary.stdDev)}")
            appendLine("${stringResource(id = R.string.stats_result_p25)}: ${format2(summary.p25)}")
            appendLine("${stringResource(id = R.string.stats_result_p75)}: ${format2(summary.p75)}")
            appendLine("${stringResource(id = R.string.stats_result_p90)}: ${format2(summary.p90)}")
            appendLine("${stringResource(id = R.string.stats_result_min)}: ${format2(summary.min)}")
            appendLine("${stringResource(id = R.string.stats_result_max)}: ${format2(summary.max)}")
            appendLine(stringResource(id = R.string.stats_count_copy, summary.count))
        }.trim()
    } else {
        ""
    }

    val regressionValue = regression?.let { format4(it.rSquared) }.orEmpty()
    val regressionSupport = if (regression != null) {
        stringResource(
            id = R.string.stats_support_regression,
            equation(regression),
            format4(regression.rSquared),
        )
    } else {
        stringResource(id = R.string.stats_invalid)
    }
    val regressionCopy = if (regression != null) {
        buildString {
            appendLine(stringResource(id = R.string.stats_copy_regression))
            appendLine(equation(regression))
            appendLine("R² = ${format4(regression.rSquared)}")
            appendLine(stringResource(id = R.string.stats_count_copy, xs.size))
        }.trim()
    } else {
        ""
    }

    val histogramValue = histogram?.let { "${format1(it.min)} – ${format1(it.max)}" }.orEmpty()
    val histogramSupport = if (histogram != null) {
        stringResource(
            id = R.string.stats_support_histogram,
            values.size,
            histogram.bins.size,
            format1(histogram.min),
            format1(histogram.max),
        )
    } else {
        stringResource(id = R.string.stats_invalid)
    }
    val histogramCopy = if (histogram != null) {
        buildString {
            appendLine(stringResource(id = R.string.stats_copy_histogram))
            appendLine(histogramSupport)
            histogram.bins.forEach { bin ->
                appendLine("${format1(bin.start)} – ${format1(bin.end)}: ${bin.count}")
            }
        }.trim()
    } else {
        ""
    }

    AsvTaskScaffold(
        toolId = ToolId.CALC_MEASURE,
        title = stringResource(id = R.string.tool_statistics_title),
        onBack = onBack,
        modifier = modifier,
        favoriteKey = hubToolKey(ToolId.CALC_MEASURE, R.string.tool_statistics_title),
        bottomPanel = {
            when (tab) {
                StatisticsTab.SUMMARY -> AsvResultPanel(
                    label = stringResource(id = R.string.stats_result_mean),
                    value = summaryValue,
                    supporting = summarySupport,
                    accent = accent,
                    copyText = summaryCopy,
                )

                StatisticsTab.REGRESSION -> AsvResultPanel(
                    label = "R²",
                    value = regressionValue,
                    supporting = regressionSupport,
                    accent = accent,
                    copyText = regressionCopy,
                )

                StatisticsTab.HISTOGRAM -> AsvResultPanel(
                    label = stringResource(id = R.string.stats_result_range),
                    value = histogramValue,
                    supporting = histogramSupport,
                    accent = accent,
                    copyText = histogramCopy,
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
                    stringResource(id = R.string.stats_tab_summary),
                    stringResource(id = R.string.stats_tab_regression),
                    stringResource(id = R.string.stats_tab_histogram),
                ),
                selectedIndex = tab.ordinal,
                accent = accent,
                onSelected = { index -> tab = StatisticsTab.entries[index] },
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = Spacing.lg, vertical = Spacing.xs),
                verticalArrangement = Arrangement.spacedBy(Spacing.md),
            ) {
                Text(
                    text = stringResource(id = R.string.tool_statistics_description),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (tab == StatisticsTab.REGRESSION) {
                    OutlinedTextField(
                        value = pairsText,
                        onValueChange = { pairsText = it },
                        label = { Text(text = stringResource(id = R.string.stats_pairs)) },
                        placeholder = { Text(text = stringResource(id = R.string.stats_placeholder_pairs)) },
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = stringResource(id = R.string.stats_degree),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    AsvQuickChips(
                        labels = listOf("1", "2", "3"),
                        selectedIndex = degree - 1,
                        accent = accent,
                        onSelected = { index -> degree = index + 1 },
                    )
                    if (regression != null) {
                        AsvPanelCard {
                            Text(
                                text = equation(regression),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                ),
                            )
                            Text(
                                text = "R² = ${format4(regression.rSquared)} · n = ${xs.size}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        Notice(text = stringResource(id = R.string.stats_invalid))
                    }
                } else {
                    OutlinedTextField(
                        value = dataText,
                        onValueChange = { dataText = it },
                        label = { Text(text = stringResource(id = R.string.stats_data)) },
                        placeholder = { Text(text = stringResource(id = R.string.stats_placeholder_data)) },
                        minLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (tab == StatisticsTab.HISTOGRAM) {
                        Text(
                            text = stringResource(id = R.string.stats_bins, bins),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            OutlinedButton(
                                onClick = { bins = (bins - 1).coerceAtLeast(1) },
                                enabled = bins > 1,
                            ) {
                                Text(text = "−")
                            }
                            Text(
                                text = bins.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedButton(
                                onClick = { bins = (bins + 1).coerceAtMost(20) },
                                enabled = bins < 20,
                            ) {
                                Text(text = "+")
                            }
                        }
                    }
                    when {
                        tab == StatisticsTab.SUMMARY && summary != null -> {
                            AsvPanelCard {
                                DataRow(stringResource(id = R.string.stats_result_mean), format2(summary.mean))
                                DataRow(stringResource(id = R.string.stats_result_median), format2(summary.median))
                                DataRow(stringResource(id = R.string.stats_result_sd), format2(summary.stdDev))
                                DataRow(stringResource(id = R.string.stats_result_p25), format2(summary.p25))
                                DataRow(stringResource(id = R.string.stats_result_p75), format2(summary.p75))
                                DataRow(stringResource(id = R.string.stats_result_p90), format2(summary.p90))
                                DataRow(stringResource(id = R.string.stats_result_min), format2(summary.min))
                                DataRow(stringResource(id = R.string.stats_result_max), format2(summary.max))
                            }
                        }

                        tab == StatisticsTab.HISTOGRAM && histogram != null -> {
                            val maxCount = histogram.bins.maxOfOrNull { bin -> bin.count }?.coerceAtLeast(1) ?: 1
                            AsvPanelCard {
                                histogram.bins.forEach { bin ->
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = stringResource(
                                                id = R.string.stats_hist_bin,
                                                format1(bin.start),
                                                format1(bin.end),
                                                bin.count,
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(10.dp)
                                                .background(
                                                    MaterialTheme.colorScheme.surfaceContainerHighest,
                                                    RoundedCornerShape(5.dp),
                                                ),
                                        ) {
                                            val fraction = bin.count.toFloat() / maxCount
                                            if (fraction > 0f) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth(fraction)
                                                        .height(10.dp)
                                                        .background(accent, RoundedCornerShape(5.dp)),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        else -> Notice(text = stringResource(id = R.string.stats_invalid))
                    }
                }
                Text(
                    text = stringResource(id = R.string.stats_help),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun equation(regression: PolynomialRegressionResult): String {
    val labels = listOf("", "x", "x²", "x³")
    val terms = regression.coefficients.mapIndexedNotNull { index, coefficient ->
        if (index > 0 && kotlin.math.abs(coefficient) < 1e-9) {
            null
        } else {
            val sign = if (coefficient < 0) " - " else if (index == 0) "" else " + "
            val magnitude = format4(kotlin.math.abs(coefficient))
            "$sign$magnitude${labels.getOrElse(index) { "" }}"
        }
    }
    return "y = " + terms.joinToString("").ifEmpty { "0" }
}

private fun format1(value: Double): String = String.format(Locale.getDefault(), "%.1f", value)

private fun format2(value: Double): String = String.format(Locale.getDefault(), "%.2f", value)

private fun format4(value: Double): String = String.format(Locale.getDefault(), "%.4f", value)
