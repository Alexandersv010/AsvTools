package com.alexandersv010.asvtools.feature.networktools.speedhistory

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.feature.speedtest.formatMbps
import kotlin.math.max

/**
 * Gráfica sencilla de la bajada y la subida en el tiempo.
 *
 * Cada punto es un test. La escala vertical usa el mayor valor de los dos
 * conjuntos; si hay un solo test, se dibuja un punto. No hay ejes ni rejilla
 * porque la gráfica siempre va acompañada de las cifras exactas en la lista.
 */
@Composable
fun SpeedHistoryChart(
    points: List<SpeedChartPoint>,
    modifier: Modifier = Modifier,
) {
    val downloadColor = MaterialTheme.colorScheme.primary
    val uploadColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ChartLegend(
                color = downloadColor,
                label = stringResource(id = R.string.speed_history_chart_download),
            )
            ChartLegend(
                color = uploadColor,
                label = stringResource(id = R.string.speed_history_chart_upload),
            )
            Spacer(modifier = Modifier.weight(1f))
            val peak = points.maxOfOrNull { point ->
                max(point.downloadMbps, point.uploadMbps)
            } ?: 0.0
            Text(
                text = stringResource(
                    id = R.string.speed_history_chart_peak,
                    formatMbps(peak),
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp),
        ) {
            if (points.isEmpty()) return@Canvas

            val strokeWidth = 2.dp.toPx()
            // Deja un margen para que el punto del primer y último test se vea.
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

            val scale = points.maxOf { point -> max(point.downloadMbps, point.uploadMbps) }
                .takeIf { value -> value > 0.0 } ?: return@Canvas

            fun pointAt(index: Int, value: Double): Offset {
                val x = if (points.size == 1) {
                    (left + right) / 2f
                } else {
                    left + (right - left) * index / (points.size - 1).toFloat()
                }
                val y = bottom - (bottom - top) * (value / scale).toFloat()
                return Offset(x, y)
            }

            fun path(values: List<Double>): Path = Path().apply {
                values.forEachIndexed { index, value ->
                    val offset = pointAt(index, value)
                    if (index == 0) moveTo(offset.x, offset.y) else lineTo(offset.x, offset.y)
                }
            }

            if (points.size > 1) {
                drawPath(
                    path = path(points.map { point -> point.downloadMbps }),
                    color = downloadColor,
                    style = Stroke(width = strokeWidth),
                )
                drawPath(
                    path = path(points.map { point -> point.uploadMbps }),
                    color = uploadColor,
                    style = Stroke(width = strokeWidth),
                )
            }

            points.forEachIndexed { index, point ->
                drawCircle(
                    color = downloadColor,
                    radius = 3.dp.toPx(),
                    center = pointAt(index, point.downloadMbps),
                )
                if (point.uploadMbps > 0.0) {
                    drawCircle(
                        color = uploadColor,
                        radius = 3.dp.toPx(),
                        center = pointAt(index, point.uploadMbps),
                    )
                }
            }
        }
    }
}

@Composable
private fun ChartLegend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
