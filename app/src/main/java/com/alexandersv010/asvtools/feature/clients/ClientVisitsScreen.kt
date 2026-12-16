package com.alexandersv010.asvtools.feature.clients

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
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.material3.rememberDatePickerState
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

/** Pantalla con ViewModel de las visitas de todos los clientes. */
@Composable
fun ClientVisitsRouteScreen(
    onBack: () -> Unit,
    onOpenClients: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ClientVisitsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ClientVisitsScreen(
        uiState = uiState,
        onBack = onBack,
        onOpenClients = onOpenClients,
        onDelete = viewModel::delete,
        modifier = modifier,
    )
}

/**
 * Lista de todas las visitas, de la más reciente a la más antigua.
 *
 * Las visitas se apuntan desde la ficha de cada cliente; aquí se ven juntas y
 * se pueden borrar. Todo se queda en el móvil.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientVisitsScreen(
    uiState: ClientVisitsUiState,
    onBack: () -> Unit,
    onOpenClients: () -> Unit,
    onDelete: (ClientVisit) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pendingDelete by remember { mutableStateOf<ClientVisit?>(null) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.visits_title)) },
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
            item(key = "visits-intro") {
                Notice(text = stringResource(id = R.string.visits_intro))
            }

            item(key = "visits-open") {
                Button(
                    onClick = onOpenClients,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.visits_open_clients))
                }
            }

            if (!uiState.isLoading && uiState.visits.isEmpty()) {
                item(key = "visits-empty") {
                    EmptyState(text = stringResource(id = R.string.visits_empty))
                }
            }

            items(
                items = uiState.visits,
                key = { visit -> visit.id },
            ) { visit ->
                Card(modifier = Modifier.fillMaxWidth()) {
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
                                text = visit.clientName,
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = ClientVisitMath.dayLabel(visit.visitAt),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = ClientVisitMath.visitDetail(visit.work, visit.device),
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(top = Spacing.xs),
                            )
                        }
                        IconButton(onClick = { pendingDelete = visit }) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = stringResource(id = R.string.visits_delete),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { visit ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(text = stringResource(id = R.string.visits_delete_title)) },
            text = {
                Text(
                    text = stringResource(
                        id = R.string.visits_delete_body,
                        visit.clientName,
                        ClientVisitMath.dayLabel(visit.visitAt),
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDelete(visit)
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

/**
 * Dialogo para apuntar una visita: fecha, qué se hizo y qué aparato se dejó.
 *
 * La fecha arranca en hoy y se cambia con el calendario del sistema.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddVisitDialog(
    onSave: (visitAt: Long, work: String, device: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var work by remember { mutableStateOf("") }
    var device by remember { mutableStateOf("") }
    var dayMillis by remember { mutableStateOf(ClientVisitMath.todayMillis()) }
    var pickDate by remember { mutableStateOf(false) }
    val canSave = ClientVisitMath.isValidWork(work)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(id = R.string.visits_add)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                OutlinedButton(
                    onClick = { pickDate = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(
                            id = R.string.visits_date_value,
                            ClientVisitMath.dayLabel(dayMillis),
                        ),
                    )
                }
                OutlinedTextField(
                    value = work,
                    onValueChange = { value -> work = value },
                    label = { Text(text = stringResource(id = R.string.visits_work)) },
                    supportingText = {
                        Text(text = stringResource(id = R.string.visits_work_hint))
                    },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = device,
                    onValueChange = { value -> device = value },
                    label = { Text(text = stringResource(id = R.string.visits_device)) },
                    supportingText = {
                        Text(text = stringResource(id = R.string.visits_device_hint))
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(dayMillis, work.trim(), device.trim()) },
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

    if (pickDate) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = ClientVisitMath.dayToPicker(dayMillis),
        )
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { picked ->
                            dayMillis = ClientVisitMath.dayToMillis(
                                ClientVisitMath.pickerToDay(picked),
                            )
                        }
                        pickDate = false
                    },
                ) {
                    Text(text = stringResource(id = R.string.visits_date_ok))
                }
            },
            dismissButton = {
                TextButton(onClick = { pickDate = false }) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}
