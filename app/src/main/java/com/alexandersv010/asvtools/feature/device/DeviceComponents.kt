package com.alexandersv010.asvtools.feature.device

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min

/** Tarjeta con título y contenido, patrón común de las seis herramientas. */
@Composable
fun DeviceSection(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            Column(modifier = Modifier.padding(top = 8.dp)) { content() }
        }
    }
}

/** Fila de dato con etiqueta a la izquierda y valor a la derecha. */
@Composable
fun DeviceInfoRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1.2f),
        )
    }
}

/** Barra de progreso con porcentaje opcional. */
@Composable
fun DeviceBar(
    fraction: Float,
    modifier: Modifier = Modifier,
    label: String? = null,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (label != null) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
        LinearProgressIndicator(
            progress = { fraction.coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp),
            strokeCap = androidx.compose.ui.graphics.StrokeCap.Round,
        )
    }
}

/** Aviso con el fondo tenue del tema. */
@Composable
fun DeviceNotice(text: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = androidx.compose.material3.CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
        ),
        shape = RoundedCornerShape(10.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(12.dp),
        )
    }
}

/**
 * Gráfica de líneas con tres series como máximo.
 *
 * [scale] fija la mitad del rango: los valores se dibujan entre -scale y
 * scale. La cuadrícula es fija (cuatro divisiones) para no depender de fuentes.
 */
@Composable
fun MultiLineChart(
    series: List<List<FloatArray>>,
    scale: Float,
    colors: List<Color>,
    modifier: Modifier = Modifier,
    centerLine: Boolean = false,
) {
    val grid = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        if (width <= 1f || height <= 1f) return@Canvas

        for (index in 0..4) {
            val y = height * index / 4f
            drawLine(color = grid, start = Offset(0f, y), end = Offset(width, y), strokeWidth = 1f)
        }

        if (centerLine) {
            drawLine(
                color = grid,
                start = Offset(0f, height / 2f),
                end = Offset(width, height / 2f),
                strokeWidth = 2f,
            )
        }

        val safeScale = max(0.0001f, scale)
        series.forEachIndexed { seriesIndex, samples ->
            if (samples.size < 2) return@forEachIndexed
            val color = colors.getOrElse(seriesIndex) { colors.firstOrNull() ?: Color.Gray }
            val stepX = width / (samples.size - 1).toFloat()
            val path = Path()
            samples.forEachIndexed { index, sample ->
                val value = sample.getOrElse(seriesIndex) { sample.firstOrNull() ?: 0f }
                val normalized = ((value / safeScale) + 1f) / 2f
                val x = index * stepX
                val y = height * (1f - normalized.coerceIn(0f, 1f))
                if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            drawPath(path = path, color = color, style = Stroke(width = 2.5f))
        }
    }
}

/**
 * Gráfica de una serie, con rango [min]..[max] fijo.
 * Si los valores no cambian, se dibuja una línea centrada.
 */
@Composable
fun SingleLineChart(
    values: List<Float>,
    min: Float,
    max: Float,
    color: Color,
    modifier: Modifier = Modifier,
) {
    val grid = MaterialTheme.colorScheme.outlineVariant
    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        if (width <= 1f || height <= 1f) return@Canvas

        for (index in 0..3) {
            val y = height * index / 3f
            drawLine(color = grid, start = Offset(0f, y), end = Offset(width, y), strokeWidth = 1f)
        }

        if (values.size < 2) return@Canvas
        val span = max(0.001f, max - min)
        val stepX = width / (values.size - 1).toFloat()
        val path = Path()
        values.forEachIndexed { index, value ->
            val normalized = ((value - min) / span).coerceIn(0f, 1f)
            val x = index * stepX
            val y = height * (1f - normalized)
            if (index == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path = path, color = color, style = Stroke(width = 2.5f))
    }
}

/** Altura estándar de las gráficas pequeñas. */
val CHART_HEIGHT = 140.dp

/** Contenedor simple para centrar un texto vacío. */
@Composable
fun EmptyState(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

/** Redondea para etiquetas de gráficas. */
fun chartLabel(value: Float): String =
    String.format(java.util.Locale("es", "ES"), "%.1f", value)

/** Minúsculas del rango seguro para el eje. */
fun chartRange(values: List<Float>): Pair<Float, Float> {
    if (values.isEmpty()) return 0f to 1f
    var low = values.first()
    var high = values.first()
    values.forEach { value ->
        low = min(low, value)
        high = max(high, value)
    }
    if (high - low < 0.5f) {
        return (low - 1f) to (high + 1f)
    }
    return low to high
}
