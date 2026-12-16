package com.alexandersv010.asvtools.feature.health

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.data.repository.WorkoutSession
import com.alexandersv010.asvtools.core.ui.components.EmptyState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Diario de entrenamiento.
 *
 * Sesiones por fecha con buscador, récords personales por ejercicio y una
 * gráfica sencilla con el peso máximo de cada día.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutDiaryScreen(
    onBack: () -> Unit,
    onNew: () -> Unit,
    onOpen: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WorkoutDiaryViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.health_diary_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "diary-search") {
                OutlinedTextField(
                    value = uiState.query,
                    onValueChange = viewModel::onQueryChanged,
                    label = { Text(text = stringResource(id = R.string.health_diary_search)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item(key = "diary-new") {
                Button(onClick = onNew, modifier = Modifier.fillMaxWidth()) {
                    Icon(imageVector = Icons.Outlined.Add, contentDescription = null)
                    Text(
                        text = stringResource(id = R.string.health_diary_new),
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }

            if (uiState.records.isNotEmpty()) {
                item(key = "diary-records-title") {
                    Text(
                        text = stringResource(id = R.string.health_diary_records),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                items(
                    items = uiState.records,
                    key = { record -> "record-${record.ejercicio}" },
                ) { record ->
                    RecordCard(record = record)
                }
            }

            if (!uiState.isLoading && uiState.sessions.isEmpty()) {
                item(key = "diary-empty") {
                    EmptyState(text = stringResource(id = R.string.health_diary_empty))
                }
            }

            if (uiState.sessions.isNotEmpty()) {
                item(key = "diary-sessions-title") {
                    Text(
                        text = stringResource(id = R.string.health_diary_sessions),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                items(
                    items = uiState.sessions,
                    key = { session -> session.id },
                ) { session ->
                    SessionCard(session = session, onClick = { onOpen(session.id) })
                }
            }
        }
    }
}

@Composable
private fun RecordCard(record: ExerciseRecord, modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = record.ejercicio, style = MaterialTheme.typography.titleSmall)
            Text(
                text = stringResource(
                    id = R.string.health_diary_record_values,
                    WorkoutMath.formatKg(record.maxWeightKg),
                    WorkoutMath.formatKg(record.volumeKg),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (record.history.size > 1) {
                Sparkline(
                    values = record.history.map { (_, weight) -> weight },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .padding(top = 6.dp),
                )
            }
        }
    }
}

/** Polilínea simple con el progreso del peso máximo. */
@Composable
private fun Sparkline(values: List<Double>, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.primary
    Canvas(modifier = modifier) {
        if (values.size < 2) return@Canvas
        val min = values.min()
        val max = values.max()
        val range = (max - min).takeIf { it > 0.0 } ?: 1.0
        val stepX = size.width / (values.size - 1)
        values.forEachIndexed { index, value ->
            val x = index * stepX
            val y = size.height - ((value - min) / range * size.height).toFloat()
            if (index > 0) {
                val previous = values[index - 1]
                val previousX = (index - 1) * stepX
                val previousY = size.height - ((previous - min) / range * size.height).toFloat()
                drawLine(
                    color = color,
                    start = Offset(previousX, previousY),
                    end = Offset(x, y),
                    strokeWidth = 3f,
                )
            }
        }
    }
}

@Composable
private fun SessionCard(
    session: WorkoutSession,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = dateLabel(session.fecha),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = workoutTypeLabel(session.tipo) + " · " +
                        stringResource(id = R.string.health_diary_minutes, session.duracionMin),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (session.notas.isNotBlank()) {
                    Text(
                        text = session.notas,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
internal fun workoutTypeLabel(type: WorkoutType): String = stringResource(
    id = when (type) {
        WorkoutType.STRENGTH -> R.string.health_type_strength
        WorkoutType.CARDIO -> R.string.health_type_cardio
        WorkoutType.BIKE -> R.string.health_type_bike
        WorkoutType.SWIM -> R.string.health_type_swim
        WorkoutType.OTHER -> R.string.health_type_other
    },
)

internal fun dateLabel(millis: Long): String =
    SimpleDateFormat("d MMM yyyy", Locale("es", "ES")).format(Date(millis))
