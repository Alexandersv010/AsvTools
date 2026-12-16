package com.alexandersv010.asvtools.feature.utilities.notes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Radius
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.ui.components.EmptyState
import com.alexandersv010.asvtools.core.ui.components.Notice

/** Pantalla con ViewModel de las notas rápidas. */
@Composable
fun QuickNotesRouteScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: QuickNotesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    QuickNotesScreen(
        uiState = uiState,
        onBack = onBack,
        onQueryChange = viewModel::setQuery,
        onTagChange = viewModel::setTag,
        onSave = viewModel::save,
        onTogglePin = viewModel::togglePinned,
        onDelete = viewModel::delete,
        modifier = modifier,
    )
}

/**
 * Notas rápidas: buscador, filtro por etiqueta, fijadas arriba y editor.
 *
 * No hay sincronización ni cuentas: las notas solo viven en este móvil.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickNotesScreen(
    uiState: QuickNotesUiState,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onTagChange: (String?) -> Unit,
    onSave: (Long?, String, String, String, Boolean) -> Unit,
    onTogglePin: (QuickNote) -> Unit,
    onDelete: (QuickNote) -> Unit,
    modifier: Modifier = Modifier,
) {
    var editing by remember { mutableStateOf<QuickNote?>(null) }
    var creating by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<QuickNote?>(null) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.notes_title)) },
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
        floatingActionButton = {
            FloatingActionButton(onClick = { creating = true }) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(id = R.string.notes_add),
                )
            }
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = Spacing.lg,
                top = Spacing.sm,
                end = Spacing.lg,
                bottom = 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            item(key = "notes-intro") {
                Notice(text = stringResource(id = R.string.notes_intro))
            }
            item(key = "notes-search") {
                OutlinedTextField(
                    value = uiState.query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    shape = RoundedCornerShape(Radius.medium),
                    placeholder = { Text(text = stringResource(id = R.string.notes_search_hint)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (uiState.tags.isNotEmpty()) {
                item(key = "notes-tags") {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        FilterChip(
                            selected = uiState.tag == null,
                            onClick = { onTagChange(null) },
                            label = { Text(text = stringResource(id = R.string.notes_all_tags)) },
                        )
                        uiState.tags.forEach { tag ->
                            FilterChip(
                                selected = uiState.tag == tag,
                                onClick = {
                                    onTagChange(if (uiState.tag == tag) null else tag)
                                },
                                label = { Text(text = tag) },
                            )
                        }
                    }
                }
            }
            if (!uiState.loading && uiState.visible.isEmpty()) {
                item(key = "notes-empty") {
                    EmptyState(
                        text = stringResource(
                            id = if (uiState.notes.isEmpty()) {
                                R.string.notes_empty
                            } else {
                                R.string.notes_no_results
                            },
                        ),
                    )
                }
            }
            items(items = uiState.visible, key = { note -> note.id }) { note ->
                NoteCard(
                    note = note,
                    onOpen = { editing = note },
                    onTogglePin = { onTogglePin(note) },
                    onDelete = { pendingDelete = note },
                )
            }
        }
    }

    if (creating || editing != null) {
        val note = editing
        NoteEditorDialog(
            note = note,
            onDismiss = {
                creating = false
                editing = null
            },
            onSave = { title, body, tags, pinned ->
                onSave(note?.id, title, body, tags, pinned)
                creating = false
                editing = null
            },
        )
    }

    pendingDelete?.let { note ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(text = stringResource(id = R.string.notes_delete_title)) },
            text = {
                Text(
                    text = stringResource(
                        id = R.string.notes_delete_body,
                        QuickNoteMath.displayTitle(note),
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(note)
                        pendingDelete = null
                    },
                ) {
                    Text(text = stringResource(id = R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            },
        )
    }
}

/** Una nota en la lista, con fijar y borrar. */
@Composable
private fun NoteCard(
    note: QuickNote,
    onOpen: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(Radius.group),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = Spacing.md, top = Spacing.sm, bottom = Spacing.sm),
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = QuickNoteMath.displayTitle(note),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (note.body.isNotBlank()) {
                    Text(
                        text = note.body,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = Spacing.xs),
                    )
                }
                if (note.tags.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .padding(top = Spacing.xs)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                    ) {
                        note.tags.forEach { tag ->
                            AssistChip(
                                onClick = onOpen,
                                label = { Text(text = tag) },
                            )
                        }
                    }
                }
            }
            IconButton(onClick = onTogglePin) {
                Icon(
                    imageVector = if (note.pinned) {
                        Icons.Filled.PushPin
                    } else {
                        Icons.Outlined.PushPin
                    },
                    contentDescription = stringResource(
                        id = if (note.pinned) R.string.notes_unpin else R.string.notes_pin,
                    ),
                    tint = if (note.pinned) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = stringResource(id = R.string.action_delete),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Editor de una nota nueva o existente. */
@Composable
private fun NoteEditorDialog(
    note: QuickNote?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Boolean) -> Unit,
) {
    var title by remember { mutableStateOf(note?.title.orEmpty()) }
    var body by remember { mutableStateOf(note?.body.orEmpty()) }
    var tags by remember { mutableStateOf(note?.tags?.joinToString(", ").orEmpty()) }
    var pinned by remember { mutableStateOf(note?.pinned == true) }
    val canSave = title.isNotBlank() || body.isNotBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(
                    id = if (note == null) R.string.notes_new else R.string.notes_edit,
                ),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { value -> title = value.take(QuickNoteMath.MAX_TITLE) },
                    label = { Text(text = stringResource(id = R.string.notes_field_title)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { value -> body = value },
                    label = { Text(text = stringResource(id = R.string.notes_field_body)) },
                    minLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = tags,
                    onValueChange = { value -> tags = value },
                    label = { Text(text = stringResource(id = R.string.notes_field_tags)) },
                    supportingText = {
                        Text(text = stringResource(id = R.string.notes_field_tags_hint))
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(id = R.string.notes_pin_action),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(checked = pinned, onCheckedChange = { value -> pinned = value })
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(title.trim(), body.trim(), tags, pinned) },
                enabled = canSave,
            ) {
                Text(text = stringResource(id = R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.action_cancel))
            }
        },
    )
}
