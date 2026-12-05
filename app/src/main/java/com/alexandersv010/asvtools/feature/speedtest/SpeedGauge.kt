package com.alexandersv010.asvtools.feature.speedtest

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import java.util.Locale

/** El arco empieza abajo a la izquierda y da 240° (deja la apertura abajo). */
private const val START_ANGLE = 150f
private const val SWEEP_ANGLE = 240f

/**
 * Velocímetro dibujado con Canvas (sin imágenes).
 *
 * La escala se adapta a la velocidad para que el arco no se quede diminuto en
 * conexiones lentas ni se salga en las rápidas.
 */
@Composable
internal fun SpeedGauge(
    mbps: Double,
    phaseLabel: String,
    modifier: Modifier = Modifier,
) {
    val maxMbps = gaugeMaxMbps(mbps)
    val fraction = (mbps / maxMbps).coerceIn(0.0, 1.0).toFloat()
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val progressColor = MaterialTheme.colorScheme.primary
    val speedText = String.format(Locale.getDefault(), "%.1f", mbps)

    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.7f),
        ) {
            val strokeWidth = 20.dp.toPx()
            val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
            val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

            drawArc(
                color = trackColor,
                startAngle = START_ANGLE,
                sweepAngle = SWEEP_ANGLE,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
            drawArc(
                color = progressColor,
                startAngle = START_ANGLE,
                sweepAngle = SWEEP_ANGLE * fraction,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = speedText,
                style = MaterialTheme.typography.displayMedium,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Clip,
            )
            Text(
                text = stringResource(id = R.string.speed_test_unit_mbps),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = phaseLabel,
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

/** Escala del velocímetro: saltos "redondos" según la velocidad medida. */
private fun gaugeMaxMbps(value: Double): Double = when {
    value <= 100.0 -> 100.0
    value <= 250.0 -> 250.0
    value <= 500.0 -> 500.0
    value <= 1000.0 -> 1000.0
    value <= 2500.0 -> 2500.0
    else -> 5000.0
}
