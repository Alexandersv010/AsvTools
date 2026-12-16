package com.alexandersv010.asvtools.feature.clients.reminders

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.ui.components.EmptyState
import com.alexandersv010.asvtools.core.ui.components.Notice

/** Pantalla con ViewModel de la lista de recordatorios. */
@Composable
fun RemindersRouteScreen(
    onBack: () -> Unit,
    onNew: () -> Unit,
    onOpen: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RemindersViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    RemindersScreen(
        uiState = uiState,
        onBack = onBack,
        onNew = onNew,
        onOpen = onOpen,
        onDelete = viewModel::delete,
        modifier = modifier,
    )
}

/**
 * Recordatorios sueltos: fecha y nota, con aviso local.
 *
 * Se listan del más próximo al más lejano, se abren para editarlos y se borran
 * con confirmación. Borrar aquí cancela también su aviso.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(
    uiState: RemindersUiState,
    onBack: () -> Unit,
    onNew: () -> Unit,
    onOpen: (Long) -> Unit,
    onDelete: (Reminder) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pendingDelete by remember { mutableStateOf<Reminder?>(null) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.reminders_title)) },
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
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            item(key = "reminders-intro") {
                Notice(text = stringResource(id = R.string.reminders_intro))
            }

            item(key = "reminders-new") {
                Button(
                    onClick = onNew,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(imageVector = Icons.Outlined.Add, contentDescription = null)
                    Text(
                        text = stringResource(id = R.string.reminders_new),
                        modifier = Modifier.padding(start = Spacing.sm),
                    )
                }
            }

            if (!uiState.isLoading && uiState.reminders.isEmpty()) {
                item(key = "reminders-empty") {
                    EmptyState(text = stringResource(id = R.string.reminders_empty))
                }
            }

            items(
                items = uiState.reminders,
                key = { reminder -> reminder.id },
            ) { reminder ->
                val past = ReminderMath.isPast(reminder.dueAt, System.currentTimeMillis())
                Card(
                    onClick = { onOpen(reminder.id) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = Spacing.md, top = Spacing.sm, bottom = Spacing.sm),
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = Spacing.xs),
                        ) {
                            Text(
                                text = reminder.note,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (past) {
                                    stringResource(
                                        id = R.string.reminders_past,
                                        ReminderMath.dueLabel(reminder.dueAt),
                                    )
                                } else {
                                    ReminderMath.dueLabel(reminder.dueAt)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (past) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                            )
                        }
                        IconButton(onClick = { pendingDelete = reminder }) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = stringResource(id = R.string.action_delete),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { reminder ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(text = stringResource(id = R.string.reminders_delete_title)) },
            text = {
                Text(
                    text = stringResource(
                        id = R.string.reminders_delete_body,
                        reminder.note,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(reminder)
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
