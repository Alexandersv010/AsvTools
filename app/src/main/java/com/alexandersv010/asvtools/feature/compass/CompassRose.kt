package com.alexandersv010.asvtools.feature.compass

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Rosa de los vientos que gira bajo un índice fijo.
 *
 * El ángulo se recibe ya suavizado por la pantalla. Se dibuja con Canvas para
 * no depender de imágenes y para que los colores sigan el tema claro/oscuro.
 */
@Composable
internal fun CompassRose(
    headingDegrees: Float,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val cardinalTextSize = with(density) { 16.sp.toPx() }
    val intercardinalTextSize = with(density) { 12.sp.toPx() }

    val outlineColor = MaterialTheme.colorScheme.outlineVariant
    val tickColor = MaterialTheme.colorScheme.onSurfaceVariant
    val cardinalColor = MaterialTheme.colorScheme.onSurface
    val intercardinalColor = MaterialTheme.colorScheme.onSurfaceVariant
    val primaryColor = MaterialTheme.colorScheme.primary
    val roseFill = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.18f)

    val textPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = (size.minDimension / 2f) - 22.dp.toPx()
            if (radius <= 0f) return@Canvas

            drawCircle(
                color = roseFill,
                radius = radius,
                center = center,
            )
            drawCircle(
                color = outlineColor,
                radius = radius,
                center = center,
                style = Stroke(width = 1.5.dp.toPx()),
            )

            rotate(degrees = -headingDegrees, pivot = center) {
                for (angle in 0 until 360 step 5) {
                    val isMajor = angle % 30 == 0
                    val isMedium = angle % 10 == 0
                    val tickLength = when {
                        isMajor -> 13.dp.toPx()
                        isMedium -> 8.dp.toPx()
                        else -> 4.dp.toPx()
                    }
                    val outer = pointAt(center, angle.toFloat(), radius)
                    val inner = pointAt(center, angle.toFloat(), radius - tickLength)
                    drawLine(
                        color = if (isMajor) tickColor else outlineColor,
                        start = inner,
                        end = outer,
                        strokeWidth = if (isMajor) 2.dp.toPx() else 1.dp.toPx(),
                    )
                }

                val labelRadius = radius - 34.dp.toPx()
                for (index in 0 until 8) {
                    val angle = index * 45f
                    val label = CompassDirection.entries[index * 2].label
                    val isCardinal = index % 2 == 0
                    textPaint.textSize = if (isCardinal) {
                        cardinalTextSize
                    } else {
                        intercardinalTextSize
                    }
                    textPaint.color = if (isCardinal) {
                        cardinalColor.toArgb()
                    } else {
                        intercardinalColor.toArgb()
                    }
                    val position = pointAt(center, angle, labelRadius)
                    val metrics = textPaint.fontMetrics
                    val baseline = position.y - (metrics.ascent + metrics.descent) / 2f
                    drawIntoCanvas { canvas ->
                        canvas.nativeCanvas.drawText(
                            label,
                            position.x,
                            baseline,
                            textPaint,
                        )
                    }
                }
            }

            val indexHalfWidth = 7.dp.toPx()
            val indexTop = center.y - radius - 6.dp.toPx()
            val indexBottom = indexTop + 11.dp.toPx()
            val path = Path().apply {
                moveTo(center.x - indexHalfWidth, indexTop)
                lineTo(center.x + indexHalfWidth, indexTop)
                lineTo(center.x, indexBottom)
                close()
            }
            drawPath(path = path, color = primaryColor)
        }
    }
}

/** Punto de la circunferencia con 0° arriba y sentido horario. */
private fun pointAt(center: Offset, angleDegrees: Float, radius: Float): Offset {
    val radians = Math.toRadians(angleDegrees.toDouble())
    return Offset(
        x = center.x + (sin(radians) * radius).toFloat(),
        y = center.y - (cos(radians) * radius).toFloat(),
    )
}
