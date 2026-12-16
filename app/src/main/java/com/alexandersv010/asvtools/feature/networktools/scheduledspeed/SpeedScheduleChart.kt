package com.alexandersv010.asvtools.feature.networktools.scheduledspeed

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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R

/**
 * Gráfica simple de descarga y subida en el tiempo.
 *
 * Dibuja las dos series normalizadas al máximo de las dos, con una línea por
 * serie. Sin ejes ni etiquetas: los valores exactos están en el historial.
 */
@Composable
fun SpeedScheduleChart(
    results: List<SpeedScheduleResult>,
    modifier: Modifier = Modifier,
) {
    val points = results.take(MAX_POINTS).reversed()
    if (points.isEmpty()) return

    val downloadColor = MaterialTheme.colorScheme.primary
    val uploadColor = MaterialTheme.colorScheme.tertiary
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    val maxValue = SpeedScheduleMath.chartMaximum(
        points.flatMap { result -> listOf(result.downloadMbps, result.uploadMbps) },
    ).toFloat()

    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = stringResource(id = R.string.speed_monitor_chart_title),
                style = MaterialTheme.typography.titleSmall,
            )
            Row(
                modifier = Modifier.padding(top = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Legend(color = downloadColor, text = stringResource(id = R.string.speed_monitor_download))
                Spacer(modifier = Modifier.width(12.dp))
                Legend(color = uploadColor, text = stringResource(id = R.string.speed_monitor_upload))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp),
            ) {
                // Tres líneas de referencia horizontales.
                repeat(3) { index ->
                    val y = size.height * index / 2f
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1f,
                    )
                }

                fun pathFor(values: List<Double>): Path {
                    val path = Path()
                    val step = if (values.size <= 1) {
                        0f
                    } else {
                        size.width / (values.size - 1).toFloat()
                    }
                    values.forEachIndexed { index, value ->
                        val x = index * step
                        val y = size.height - (value.toFloat() / maxValue) * size.height
                        if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    return path
                }

                if (points.size == 1) {
                    val value = points.first()
                    listOf(
                        value.downloadMbps to downloadColor,
                        value.uploadMbps to uploadColor,
                    ).forEach { (mbps, color) ->
                        drawCircle(
                            color = color,
                            radius = 4.dp.toPx(),
                            center = Offset(
                                size.width / 2f,
                                size.height - (mbps.toFloat() / maxValue) * size.height,
                            ),
                        )
                    }
                } else {
                    drawPath(
                        path = pathFor(points.map { result -> result.downloadMbps }),
                        color = downloadColor,
                        style = Stroke(width = 2.dp.toPx()),
                    )
                    drawPath(
                        path = pathFor(points.map { result -> result.uploadMbps }),
                        color = uploadColor,
                        style = Stroke(width = 2.dp.toPx()),
                    )
                }
            }
            Text(
                text = stringResource(id = R.string.speed_monitor_chart_scale, maxValue),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun Legend(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            modifier = Modifier.size(10.dp),
            shape = CircleShape,
            color = color,
        ) {}
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(start = 4.dp),
        )
    }
}

private const val MAX_POINTS = 16
