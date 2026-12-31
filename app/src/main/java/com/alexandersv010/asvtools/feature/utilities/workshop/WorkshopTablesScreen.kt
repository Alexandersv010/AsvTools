package com.alexandersv010.asvtools.feature.utilities.workshop

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.core.ui.components.AsvPanelCard
import com.alexandersv010.asvtools.core.ui.components.AsvTaskScaffold
import com.alexandersv010.asvtools.core.ui.components.hubToolKey
import com.alexandersv010.asvtools.core.ui.components.panelAccent
import java.util.Locale

/** Tablas de taller offline: roscas métricas y Whitworth, brocas y tacos. */
@Composable
fun WorkshopTablesScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = panelAccent(ToolId.UTILITIES)
    var query by rememberSaveable { mutableStateOf("") }
    val metric = WorkshopTablesMath.filterMetric(query)
    val whitworth = WorkshopTablesMath.filterWhitworth(query)
    val plugs = WorkshopTablesMath.filterPlugs(query)
    val total = metric.size + whitworth.size + plugs.size

    AsvTaskScaffold(
        toolId = ToolId.UTILITIES,
        title = stringResource(id = R.string.tool_workshop_title),
        onBack = onBack,
        modifier = modifier,
        favoriteKey = hubToolKey(ToolId.UTILITIES, R.string.tool_workshop_title),
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(horizontal = Spacing.lg, vertical = Spacing.xs),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Text(
                text = stringResource(id = R.string.workshop_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text(text = stringResource(id = R.string.workshop_search_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = stringResource(id = R.string.workshop_count, total),
                style = MaterialTheme.typography.labelMedium,
                color = accent,
            )
            if (total == 0) {
                Text(
                    text = stringResource(id = R.string.workshop_no_results),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                if (metric.isNotEmpty()) {
                    Text(
                        text = stringResource(id = R.string.workshop_section_metric),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    AsvPanelCard {
                        metric.forEach { thread ->
                            Text(
                                text = stringResource(
                                    id = R.string.workshop_metric_format,
                                    thread.label,
                                    format1(thread.diameterMm),
                                    format2(thread.pitchMm),
                                    format1(thread.tapDrillMm),
                                    format1(thread.clearanceDrillMm),
                                ),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                ),
                            )
                        }
                    }
                }
                if (whitworth.isNotEmpty()) {
                    Text(
                        text = stringResource(id = R.string.workshop_section_whitworth),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    AsvPanelCard {
                        whitworth.forEach { thread ->
                            Text(
                                text = stringResource(
                                    id = R.string.workshop_whitworth_format,
                                    thread.label,
                                    thread.tpi,
                                    format2(thread.majorMm),
                                    format2(thread.tapDrillMm),
                                ),
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                ),
                            )
                        }
                    }
                }
                if (plugs.isNotEmpty()) {
                    Text(
                        text = stringResource(id = R.string.workshop_section_plugs),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    AsvPanelCard {
                        plugs.forEach { plug ->
                            Text(
                                text = stringResource(
                                    id = R.string.workshop_plug_format,
                                    format1(plug.drillMm),
                                    plug.screwLabel,
                                    plug.guideKg,
                                    plug.use,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
            Text(
                text = stringResource(id = R.string.workshop_section_guide),
                style = MaterialTheme.typography.titleMedium,
            )
            AsvPanelCard {
                listOf(
                    R.string.workshop_guide_line1,
                    R.string.workshop_guide_line2,
                    R.string.workshop_guide_line3,
                    R.string.workshop_guide_line4,
                ).forEach { line ->
                    Text(
                        text = "• " + stringResource(id = line),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

private fun format1(value: Double): String =
    String.format(Locale.getDefault(), "%.1f", value).removeSuffix(".0")

private fun format2(value: Double): String =
    String.format(Locale.getDefault(), "%.2f", value).trimEnd('0').trimEnd('.')
