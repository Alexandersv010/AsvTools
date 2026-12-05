package com.alexandersv010.asvtools.feature.networktools.stability

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Gráfica de latencia de las muestras.
 *
 * Une solo muestras consecutivas que respondieron; las pérdidas se marcan como
 * una raya roja en la base, sin inventar una latencia. El eje se adapta a la
 * latencia máxima de la ventana visible.
 */
@Composable
internal fun StabilityChart(
    samples: List<StabilitySample>,
    modifier: Modifier = Modifier,
    height: Dp = 160.dp,
) {
    val lineColor = MaterialTheme.colorScheme.primary
    val lossColor = MaterialTheme.colorScheme.error
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height),
    ) {
        if (samples.isEmpty()) return@Canvas

        val maxLatency = samples
            .mapNotNull { sample -> sample.latencyMs }
            .maxOrNull()
            ?.coerceAtLeast(1L)
            ?: 1L

        val topPadding = 8.dp.toPx()
        val bottomPadding = 10.dp.toPx()
        val chartHeight = size.height - topPadding - bottomPadding
        val chartWidth = size.width

        repeat(3) { index ->
            val y = topPadding + chartHeight * (index + 1) / 4f
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(chartWidth, y),
                strokeWidth = 1.dp.toPx(),
            )
        }

        val step = if (samples.size <= 1) {
            0f
        } else {
            chartWidth / (samples.size - 1).toFloat()
        }
        val dotRadius = 2.5.dp.toPx()

        samples.forEachIndexed { index, sample ->
            val x = if (samples.size <= 1) chartWidth / 2f else index * step
            val latency = sample.latencyMs

            if (latency == null) {
                drawLine(
                    color = lossColor,
                    start = Offset(x, size.height - 2.dp.toPx()),
                    end = Offset(x, size.height - bottomPadding),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            } else {
                val fraction = (latency.toFloat() / maxLatency.toFloat()).coerceIn(0f, 1f)
                val y = topPadding + chartHeight * (1f - fraction)
                drawCircle(
                    color = lineColor,
                    radius = dotRadius,
                    center = Offset(x, y),
                )
            }
        }

        val path = Path()
        var previousPoint: Offset? = null
        samples.forEachIndexed { index, sample ->
            val latency = sample.latencyMs
            if (latency == null) {
                previousPoint = null
                return@forEachIndexed
            }

            val x = if (samples.size <= 1) chartWidth / 2f else index * step
            val fraction = (latency.toFloat() / maxLatency.toFloat()).coerceIn(0f, 1f)
            val y = topPadding + chartHeight * (1f - fraction)
            val point = Offset(x, y)

            if (previousPoint == null) {
                path.moveTo(point.x, point.y)
            } else {
                path.lineTo(point.x, point.y)
            }
            previousPoint = point
        }

        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}
