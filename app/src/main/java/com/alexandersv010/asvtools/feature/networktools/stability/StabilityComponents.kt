package com.alexandersv010.asvtools.feature.networktools.stability

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R

/** Etiqueta de calidad con color según la sesión. */
@Composable
internal fun StabilityQualityBadge(
    quality: StabilityQuality?,
    modifier: Modifier = Modifier,
) {
    val resolvedQuality = quality ?: StabilityQuality.BAD
    val containerColor = when (resolvedQuality) {
        StabilityQuality.EXCELLENT -> MaterialTheme.colorScheme.primaryContainer
        StabilityQuality.GOOD -> MaterialTheme.colorScheme.secondaryContainer
        StabilityQuality.FAIR -> MaterialTheme.colorScheme.tertiaryContainer
        StabilityQuality.BAD -> MaterialTheme.colorScheme.errorContainer
    }
    val contentColor = when (resolvedQuality) {
        StabilityQuality.EXCELLENT -> MaterialTheme.colorScheme.onPrimaryContainer
        StabilityQuality.GOOD -> MaterialTheme.colorScheme.onSecondaryContainer
        StabilityQuality.FAIR -> MaterialTheme.colorScheme.onTertiaryContainer
        StabilityQuality.BAD -> MaterialTheme.colorScheme.onErrorContainer
    }

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Text(
            text = stringResource(id = resolvedQuality.labelRes()),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

/** Aviso de error/sin permiso/sin red con el color de error de Material 3. */
@Composable
internal fun StabilityBanner(
    text: String,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        ),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(16.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/** Celda de una métrica: etiqueta pequeña y valor monoespaciado. */
@Composable
internal fun StabilityMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
        )
    }
}
