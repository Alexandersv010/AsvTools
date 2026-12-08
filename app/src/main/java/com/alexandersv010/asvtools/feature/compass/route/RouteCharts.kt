package com.alexandersv010.asvtools.feature.compass.route

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.data.local.entity.RoutePointEntity
import com.alexandersv010.asvtools.feature.compass.route.processing.distanceBetweenMeters

/** Alto común de las gráficas del detalle. */
private val CHART_HEIGHT = 140.dp

/**
 * Perfil de altitud de la ruta, dibujado con Canvas de Compose.
 *
 * Usa la altitud ya filtrada que se guardó en cada punto; si la ruta no tiene
 * altitudes, la pantalla no llega a mostrar esta gráfica.
 */
@Composable
internal fun RouteAltitudeChart(
    points: List<RoutePointEntity>,
    modifier: Modifier = Modifier,
) {
    val values = remember(points) {
        points.mapNotNull { point -> point.altitude?.takeIf { it.isFinite() }?.toFloat() }
    }
    LineChart(
        values = values,
        lineColor = MaterialTheme.colorScheme.primary,
        modifier = modifier,
    )
}

/**
 * Velocidad a lo largo de la ruta en km/h.
 *
 * La velocidad de cada punto se calcula con la distancia y el tiempo desde el
 * punto anterior, nunca con el campo `speed` del GPS.
 */
@Composable
internal fun RouteSpeedChart(
    points: List<RoutePointEntity>,
    modifier: Modifier = Modifier,
) {
    val values = remember(points) {
        if (points.size < 2) return@remember emptyList()
        points.mapIndexed { index, point ->
            if (index == 0) {
                0f
            } else {
                val previous = points[index - 1]
                val deltaMs = point.timestamp - previous.timestamp
                if (deltaMs <= 0L) {
                    0f
                } else {
                    val meters = distanceBetweenMeters(
                        previous.latitude,
                        previous.longitude,
                        point.latitude,
                        point.longitude,
                    )
                    (meters * 1_000.0 / deltaMs * 3.6).toFloat()
                }
            }
        }
    }
    LineChart(
        values = values,
        lineColor = MaterialTheme.colorScheme.tertiary,
        modifier = modifier,
    )
}

/** Línea simple con rejilla horizontal; escala al mínimo y máximo reales. */
@Composable
private fun LineChart(
    values: List<Float>,
    lineColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(CHART_HEIGHT),
    ) {
        if (values.size < 2 || size.width <= 0f || size.height <= 0f) return@Canvas

        val minValue = values.minOrNull() ?: 0f
        val maxValue = values.maxOrNull() ?: 0f
        val range = (maxValue - minValue).takeIf { it > 0.001f } ?: 1f

        val gridSteps = 4
        repeat(gridSteps + 1) { step ->
            val y = size.height * step / gridSteps
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1f,
            )
        }

        val path = Path()
        values.forEachIndexed { index, value ->
            val x = size.width * index / (values.size - 1).toFloat()
            val y = size.height - ((value - minValue) / range) * size.height
            if (index == 0) {
                path.moveTo(x, y)
            } else {
                path.lineTo(x, y)
            }
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.5f),
        )
    }
}
