package com.alexandersv010.asvtools.feature.networktools.carrierquality

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R

/**
 * Puntos de latencia en el tiempo, un color por operador y roaming.
 *
 * Sin ejes: cada punto es una muestra de las últimas 40. El historial debajo
 * tiene los valores exactos.
 */
@Composable
fun CarrierLatencyChart(
    groups: List<CarrierGroup>,
    modifier: Modifier = Modifier,
) {
    if (groups.isEmpty()) return

    val samples = groups.flatMap { group -> group.samples }
        .sortedBy { sample -> sample.createdAt }
        .takeLast(MAX_POINTS)
    if (samples.isEmpty()) return

    val palette = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.error,
    )
    val colorByKey = groups.mapIndexed { index, group ->
        group.key to palette[index % palette.size]
    }.toMap()
    val maxLatency = samples.maxOf { sample -> sample.latencyMs }.coerceAtLeast(1L).toFloat()
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = stringResource(id = R.string.carrier_chart_title),
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp),
            ) {
                repeat(3) { index ->
                    val y = size.height * index / 2f
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f,
                    )
                }

                val step = if (samples.size <= 1) 0f else size.width / (samples.size - 1).toFloat()
                samples.forEachIndexed { index, sample ->
                    val x = index * step
                    val y = size.height - (sample.latencyMs.toFloat() / maxLatency) * size.height
                    drawCircle(
                        color = colorByKey[CarrierQualityMath.groupKey(
                            sample.operator,
                            sample.roaming,
                        )] ?: gridColor,
                        radius = 3.5.dp.toPx(),
                        center = Offset(x, y),
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            groups.take(4).forEach { group ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        modifier = Modifier.size(10.dp),
                        shape = CircleShape,
                        color = colorByKey[group.key] ?: gridColor,
                    ) {}
                    Text(
                        text = CarrierQualityMath.groupLabel(group.operator, group.roaming),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(start = 4.dp),
                    )
                }
            }
            Text(
                text = stringResource(id = R.string.carrier_chart_scale, maxLatency.toInt()),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private const val MAX_POINTS = 40
