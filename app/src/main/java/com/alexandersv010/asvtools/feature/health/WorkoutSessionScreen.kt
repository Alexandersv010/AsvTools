package com.alexandersv010.asvtools.feature.health

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.ui.components.EmptyState

/**
 * Alta y edición de una sesión.
 *
 * Los ejercicios se añaden con sus series, peso y repeticiones, o con
 * distancia y tiempo para cardio. Guardar vuelve a la lista.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutSessionScreen(
    onBack: () -> Unit,
    onSaved: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WorkoutSessionViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.saved, uiState.deleted) {
        if (uiState.saved || uiState.deleted) onSaved()
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(
                            id = if (uiState.isEditing) {
                                R.string.health_session_edit_title
                            } else {
                                R.string.health_session_new_title
                            },
                        ),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    if (uiState.isEditing) {
                        IconButton(onClick = { viewModel.askDelete(true) }) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = stringResource(id = R.string.health_session_delete),
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        if (uiState.notFound) {
            EmptyState(
                text = stringResource(id = R.string.health_session_not_found),
                modifier = Modifier.padding(innerPadding),
                actionLabel = stringResource(id = R.string.action_back),
                onAction = onBack,
            )
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "session-date") {
                Text(
                    text = dateLabel(uiState.fecha),
                    style = MaterialTheme.typography.titleMedium,
                )
            }

            item(key = "session-type") {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    WorkoutType.entries.forEach { type ->
                        FilterChip(
                            selected = uiState.tipo == type,
                            onClick = { viewModel.setTipo(type) },
                            label = { Text(text = workoutTypeLabel(type)) },
                        )
                    }
                }
            }

            item(key = "session-duration") {
                OutlinedTextField(
                    value = uiState.duracionText,
                    onValueChange = viewModel::setDuration,
                    label = { Text(text = stringResource(id = R.string.health_session_duration)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item(key = "session-notes") {
                OutlinedTextField(
                    value = uiState.notas,
                    onValueChange = viewModel::setNotes,
                    label = { Text(text = stringResource(id = R.string.health_session_notes)) },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (uiState.entries.isNotEmpty()) {
                item(key = "session-entries-title") {
                    Text(
                        text = stringResource(id = R.string.health_session_exercises),
                        style = MaterialTheme.typography.titleSmall,
                    )
                }
                uiState.entries.forEachIndexed { index, entry ->
                    item(key = "session-entry-$index") {
                        EntryCard(entry = entry, onRemove = { viewModel.removeEntry(index) })
                    }
                }
            }

            item(key = "session-add-title") {
                Text(
                    text = stringResource(id = R.string.health_session_add_exercise),
                    style = MaterialTheme.typography.titleSmall,
                )
            }

            item(key = "session-draft-name") {
                OutlinedTextField(
                    value = uiState.draftName,
                    onValueChange = viewModel::setDraftName,
                    label = { Text(text = stringResource(id = R.string.health_session_exercise)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item(key = "session-draft-numbers") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField(
                        value = uiState.draftSeries,
                        label = stringResource(id = R.string.health_session_sets),
                        onValueChange = viewModel::setDraftSeries,
                        modifier = Modifier.weight(1f),
                    )
                    NumberField(
                        value = uiState.draftWeight,
                        label = stringResource(id = R.string.health_session_weight),
                        onValueChange = viewModel::setDraftWeight,
                        modifier = Modifier.weight(1f),
                    )
                    NumberField(
                        value = uiState.draftReps,
                        label = stringResource(id = R.string.health_session_reps),
                        onValueChange = viewModel::setDraftReps,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item(key = "session-draft-cardio") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField(
                        value = uiState.draftDistance,
                        label = stringResource(id = R.string.health_session_distance),
                        onValueChange = viewModel::setDraftDistance,
                        modifier = Modifier.weight(1f),
                    )
                    NumberField(
                        value = uiState.draftTime,
                        label = stringResource(id = R.string.health_session_time),
                        onValueChange = viewModel::setDraftTime,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            item(key = "session-add") {
                OutlinedButton(
                    onClick = viewModel::addEntry,
                    enabled = uiState.draftName.isNotBlank(),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(imageVector = Icons.Outlined.Add, contentDescription = null)
                    Text(
                        text = stringResource(id = R.string.health_session_add),
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }

            item(key = "session-save") {
                Button(
                    onClick = viewModel::save,
                    enabled = !uiState.isSaving,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.health_session_save))
                }
            }
        }
    }

    if (uiState.showDelete) {
        AlertDialog(
            onDismissRequest = { viewModel.askDelete(false) },
            title = { Text(text = stringResource(id = R.string.health_session_delete_title)) },
            text = { Text(text = stringResource(id = R.string.health_session_delete_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.askDelete(false)
                        viewModel.delete()
                    },
                ) {
                    Text(text = stringResource(id = R.string.health_session_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.askDelete(false) }) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun EntryCard(entry: WorkoutEntry, onRemove: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = entry.ejercicio, style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = buildString {
                        if (entry.series > 0) {
                            append(entry.series).append(" × ")
                        }
                        if (entry.repeticiones > 0) {
                            append(entry.repeticiones).append(" reps")
                        }
                        if (entry.pesoKg > 0) {
                            append(" · ").append(WorkoutMath.formatKg(entry.pesoKg)).append(" kg")
                        }
                        if (entry.distanciaKm > 0) {
                            append(" · ").append(WorkoutMath.formatKg(entry.distanciaKm)).append(" km")
                        }
                        if (entry.tiempoMin > 0) {
                            append(" · ").append(entry.tiempoMin).append(" min")
                        }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onRemove) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(id = R.string.health_session_remove),
                )
            }
        }
    }
}

@Composable
private fun NumberField(
    value: String,
    label: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(text = label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier,
    )
}
