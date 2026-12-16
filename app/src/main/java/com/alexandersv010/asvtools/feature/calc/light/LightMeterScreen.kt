package com.alexandersv010.asvtools.feature.calc.light

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.OutlinedCard
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.feature.calc.StatsSnapshot

/**
 * Medidor de luz con `TYPE_LIGHT`.
 *
 * No pide permisos. El sensor se registra solo mientras la pantalla está
 * visible; la gráfica muestra los últimos 30 segundos y la tabla de referencia
 * ayuda a interpretar el valor.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LightMeterScreen(
    uiState: LightMeterUiState,
    onBack: () -> Unit,
    onReset: () -> Unit,
    onScreenVisible: () -> Unit,
    onScreenHidden: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        onScreenVisible()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        onScreenHidden()
    }

    DisposableEffect(Unit) {
        onDispose { onScreenHidden() }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.light_title)) },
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
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "light-intro") {
                Text(
                    text = stringResource(id = R.string.light_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (!uiState.hasSensor) {
                item(key = "light-no-sensor") {
                    NoSensorCard()
                }
            } else {
                item(key = "light-reading") {
                    LightReadingCard(lux = uiState.lux)
                }

                item(key = "light-chart") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = stringResource(id = R.string.light_chart_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LightChart(samples = uiState.samples)
                            Text(
                                text = stringResource(id = R.string.light_chart_axis),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                item(key = "light-stats") {
                    LightStatsCard(stats = uiState.stats, onReset = onReset)
                }
            }

            item(key = "light-reference") {
                ReferenceTable()
            }

            item(key = "light-note") {
                Text(
                    text = stringResource(id = R.string.light_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun LightReadingCard(
    lux: Double?,
    modifier: Modifier = Modifier,
) {
    val band = lux?.let { value -> luxBand(value) }

    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(id = R.string.light_reading_label),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = lux?.let { value -> formatLux(value) } ?: "—",
                style = MaterialTheme.typography.displayLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (lux != null) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
            Text(
                text = "lux",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = if (band != null) {
                    stringResource(id = band.labelRes())
                } else {
                    stringResource(id = R.string.light_waiting)
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun LightChart(
    samples: List<LightSample>,
    modifier: Modifier = Modifier,
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(150.dp),
    ) {
        val top = 8.dp.toPx()
        val bottom = 8.dp.toPx()
        val chartHeight = size.height - top - bottom

        repeat(3) { index ->
            val y = top + chartHeight * (index + 1) / 4f
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx(),
            )
        }

        if (samples.isEmpty()) return@Canvas

        val newest = samples.last().elapsedMs
        val oldest = newest - LIGHT_WINDOW_MS
        val path = Path()

        samples.forEachIndexed { index, sample ->
            val fraction = ((sample.elapsedMs - oldest).toFloat() / LIGHT_WINDOW_MS)
                .coerceIn(0f, 1f)
            val x = fraction * size.width
            val y = top + chartHeight * (1f - luxChartFraction(sample.lux))
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }

        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
        )

        val last = samples.last()
        val lastX = (((last.elapsedMs - oldest).toFloat() / LIGHT_WINDOW_MS)
            .coerceIn(0f, 1f)) * size.width
        val lastY = top + chartHeight * (1f - luxChartFraction(last.lux))
        drawCircle(
            color = lineColor,
            radius = 4.dp.toPx(),
            center = Offset(lastX, lastY),
        )
    }
}

@Composable
private fun LightStatsCard(
    stats: StatsSnapshot,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.light_stats_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LuxStatTile(
                    label = stringResource(id = R.string.light_stat_min),
                    value = luxStatValue(stats.minimum),
                    modifier = Modifier.weight(1f),
                )
                LuxStatTile(
                    label = stringResource(id = R.string.light_stat_mean),
                    value = luxStatValue(stats.mean),
                    modifier = Modifier.weight(1f),
                )
                LuxStatTile(
                    label = stringResource(id = R.string.light_stat_max),
                    value = luxStatValue(stats.maximum),
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onReset,
                modifier = Modifier.fillMaxWidth(),
                enabled = !stats.isEmpty,
            ) {
                Text(text = stringResource(id = R.string.light_reset))
            }
        }
    }
}

@Composable
private fun LuxStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    OutlinedCard(modifier = modifier) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun luxStatValue(lux: Double?): String =
    lux?.let { value -> "${formatLux(value)} lx" } ?: "—"

@Composable
private fun ReferenceTable(modifier: Modifier = Modifier) {
    val rows = listOf(
        R.string.light_reference_night to R.string.light_reference_night_value,
        R.string.light_reference_indoor to R.string.light_reference_indoor_value,
        R.string.light_reference_office to R.string.light_reference_office_value,
        R.string.light_reference_overcast to R.string.light_reference_overcast_value,
        R.string.light_reference_sun to R.string.light_reference_sun_value,
    )

    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.light_reference_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(8.dp))
            rows.forEachIndexed { index, (labelRes, valueRes) ->
                if (index > 0) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(id = labelRes),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = stringResource(id = valueRes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun NoSensorCard(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.light_no_sensor_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(id = R.string.light_no_sensor_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}

@StringRes
private fun LuxBand.labelRes(): Int = when (this) {
    LuxBand.NIGHT -> R.string.light_band_night
    LuxBand.INDOOR -> R.string.light_band_indoor
    LuxBand.OFFICE -> R.string.light_band_office
    LuxBand.OVERCAST -> R.string.light_band_overcast
    LuxBand.DIRECT_SUN -> R.string.light_band_sun
}
