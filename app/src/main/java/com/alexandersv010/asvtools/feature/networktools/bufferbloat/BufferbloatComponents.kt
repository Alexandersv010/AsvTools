package com.alexandersv010.asvtools.feature.networktools.bufferbloat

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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R

/** Etiqueta grande de la nota A–F, con color. */
@Composable
internal fun BufferbloatGradeBadge(
    grade: BufferbloatGrade,
    modifier: Modifier = Modifier,
) {
    val containerColor = when (grade) {
        BufferbloatGrade.A -> MaterialTheme.colorScheme.primaryContainer
        BufferbloatGrade.B -> MaterialTheme.colorScheme.secondaryContainer
        BufferbloatGrade.C -> MaterialTheme.colorScheme.tertiaryContainer
        BufferbloatGrade.D -> MaterialTheme.colorScheme.errorContainer
        BufferbloatGrade.E -> MaterialTheme.colorScheme.errorContainer
        BufferbloatGrade.F -> MaterialTheme.colorScheme.error
    }
    val contentColor = when (grade) {
        BufferbloatGrade.A -> MaterialTheme.colorScheme.onPrimaryContainer
        BufferbloatGrade.B -> MaterialTheme.colorScheme.onSecondaryContainer
        BufferbloatGrade.C -> MaterialTheme.colorScheme.onTertiaryContainer
        BufferbloatGrade.D -> MaterialTheme.colorScheme.onErrorContainer
        BufferbloatGrade.E -> MaterialTheme.colorScheme.onErrorContainer
        BufferbloatGrade.F -> MaterialTheme.colorScheme.onError
    }
    val letter = stringResource(id = grade.labelRes())
    val description = stringResource(id = R.string.bufferbloat_grade_a11y, letter)

    Surface(
        modifier = modifier.semantics { contentDescription = description },
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Text(
            text = letter,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
            style = MaterialTheme.typography.headlineSmall,
            fontFamily = FontFamily.Monospace,
        )
    }
}

/** Aviso de resultado poco fiable, error, cancelación o guardado fallido. */
@Composable
internal fun BufferbloatBanner(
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

/** Número grande con su etiqueta, para reposo, carga y aumento. */
@Composable
internal fun BufferbloatLargeMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
        )
    }
}
