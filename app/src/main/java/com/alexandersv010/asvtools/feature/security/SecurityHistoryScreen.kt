package com.alexandersv010.asvtools.feature.security

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.ui.components.SettingsHint
import com.alexandersv010.asvtools.data.local.entity.SecurityQueryEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Historial de análisis guardados.
 *
 * Las últimas 100 consultas con su fecha y su resumen. Se puede borrar una o
 * todas; la clave de VirusTotal y los archivos nunca están aquí.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecurityHistoryScreen(
    uiState: SecurityHistoryUiState,
    onBack: () -> Unit,
    onDelete: (Long) -> Unit,
    onClearAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.history_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onClearAll,
                        enabled = uiState.queries.isNotEmpty(),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(id = R.string.history_clear),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        if (uiState.queries.isEmpty()) {
            SettingsHint(
                text = stringResource(id = R.string.history_empty),
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(Spacing.lg),
            )
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = Spacing.lg,
                top = Spacing.sm,
                end = Spacing.lg,
                bottom = Spacing.xl,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            items(items = uiState.queries, key = { query -> query.id }) { query ->
                HistoryCard(query = query, onDelete = { onDelete(query.id) })
            }
        }
    }
}

@Composable
private fun HistoryCard(query: SecurityQueryEntity, onDelete: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = Spacing.md, top = Spacing.sm, bottom = Spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${typeText(query.tipo)} · ${dateText(query.creadoEn)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = query.objetivo,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = query.resumen,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (query.puntuacion > 0) {
                    Text(
                        text = stringResource(id = R.string.history_score, query.puntuacion),
                        style = MaterialTheme.typography.labelSmall,
                        color = riskColor(riskLevel(query.puntuacion)),
                    )
                }
            }
            Spacer(modifier = Modifier.width(Spacing.xs))
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = stringResource(id = R.string.history_delete),
                )
            }
        }
    }
}

@Composable
private fun typeText(tipo: String): String = when (tipo) {
    PackageAuditRepository.TIPO_LINK -> stringResource(id = R.string.history_type_link)
    PackageAuditRepository.TIPO_FILE -> stringResource(id = R.string.history_type_file)
    else -> stringResource(id = R.string.history_type_app)
}

private fun dateText(millis: Long): String =
    SimpleDateFormat("d MMM yyyy HH:mm", Locale("es", "ES")).format(Date(millis))
