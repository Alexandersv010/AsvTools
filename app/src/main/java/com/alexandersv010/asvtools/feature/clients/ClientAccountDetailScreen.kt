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
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.ui.components.DataRow
import com.alexandersv010.asvtools.core.ui.components.EmptyState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

/**
 * Detalle de una cuenta de cliente.
 *
 * Descifra la contraseña solo al pedirla, permite copiar correo y contraseña,
 * cambiar el estado, editar y borrar con confirmación.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientAccountDetailScreen(
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onDeleted: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ClientAccountDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val visitList by viewModel.visitList.collectAsStateWithLifecycle()
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val copiedText = stringResource(id = R.string.clients_copied)
    val passwordError = stringResource(id = R.string.clients_detail_password_error)

    var confirmDelete by remember { mutableStateOf(false) }
    var copyPasswordWhenReady by remember { mutableStateOf(false) }
    var showAddVisit by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.isDeleted) {
        if (uiState.isDeleted) onDeleted()
    }

    LifecycleEventEffect(event = Lifecycle.Event.ON_RESUME) {
        viewModel.refresh()
    }

    LaunchedEffect(uiState.passwordError) {
        if (uiState.passwordError) snackbarHostState.showSnackbar(passwordError)
    }

    val visitSavedText = stringResource(id = R.string.visits_saved)
    LaunchedEffect(uiState.visitSaved) {
        if (uiState.visitSaved) {
            snackbarHostState.showSnackbar(visitSavedText)
            viewModel.onVisitSavedShown()
        }
    }

    LaunchedEffect(uiState.password, copyPasswordWhenReady) {
        val password = uiState.password
        if (password == null || !copyPasswordWhenReady) return@LaunchedEffect
        clipboard.setText(AnnotatedString(password))
        copyPasswordWhenReady = false
        snackbarHostState.showSnackbar(copiedText)
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.clients_detail_title)) },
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
                        onClick = { uiState.account?.let { account -> onEdit(account.id) } },
                        enabled = uiState.account != null,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = stringResource(id = R.string.clients_detail_edit),
                        )
                    }
                    IconButton(
                        onClick = { confirmDelete = true },
                        enabled = uiState.account != null,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(id = R.string.clients_detail_delete),
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        val account = uiState.account
        if (!uiState.isLoading && account == null) {
            EmptyState(
                text = stringResource(id = R.string.clients_not_found),
                modifier = Modifier.padding(innerPadding),
                actionLabel = stringResource(id = R.string.action_back),
                onAction = onBack,
            )
            return@Scaffold
        }
        if (account == null) return@Scaffold

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "detail-header") {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text(
                        text = account.cliente,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.weight(1f),
                    )
                    AssistChip(
                        onClick = viewModel::cycleStatus,
                        label = { Text(text = statusLabel(account.estado)) },
                    )
                }
            }

            item(key = "detail-email") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DataRow(
                        label = stringResource(id = R.string.clients_field_email),
                        value = account.correo,
                    )
                    OutlinedButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(account.correo))
                            scope.launch { snackbarHostState.showSnackbar(copiedText) }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = stringResource(id = R.string.clients_copy_email))
                    }
                }
            }

            if (account.etiqueta.isNotBlank()) {
                item(key = "detail-label") {
                    DataRow(
                        label = stringResource(id = R.string.clients_detail_label),
                        value = account.etiqueta,
                    )
                }
            }

            if (account.notas.isNotBlank()) {
                item(key = "detail-notes") {
                    DataRow(
                        label = stringResource(id = R.string.clients_detail_notes),
                        value = account.notas,
                    )
                }
            }

            item(key = "detail-password") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(id = R.string.clients_field_password),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = uiState.password ?: MASKED_PASSWORD,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontFamily = FontFamily.Monospace,
                        ),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { viewModel.revealPassword() },
                            enabled = uiState.password == null,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(text = stringResource(id = R.string.clients_detail_reveal))
                        }
                        OutlinedButton(
                            onClick = {
                                if (uiState.password == null) {
                                    copyPasswordWhenReady = true
                                    viewModel.revealPassword()
                                } else {
                                    clipboard.setText(AnnotatedString(uiState.password.orEmpty()))
                                    scope.launch { snackbarHostState.showSnackbar(copiedText) }
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(text = stringResource(id = R.string.clients_copy_password))
                        }
                    }
                }
            }

            item(key = "detail-dates") {
                Column {
                    DataRow(
                        label = stringResource(id = R.string.clients_detail_created),
                        value = dateLabel(account.creadoEn),
                    )
                    DataRow(
                        label = stringResource(id = R.string.clients_detail_status_changed),
                        value = dateLabel(account.estadoCambiadoEn),
                    )
                }
            }

            item(key = "detail-visits-header") {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Text(
                        text = stringResource(id = R.string.visits_section),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(onClick = { showAddVisit = true }) {
                        Text(text = stringResource(id = R.string.visits_add))
                    }
                }
            }

            if (visitList.isEmpty()) {
                item(key = "detail-visits-empty") {
                    Text(
                        text = stringResource(id = R.string.visits_none),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            items(
                items = visitList,
                key = { visit -> visit.id },
            ) { visit ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(Spacing.md)) {
                        Text(
                            text = ClientVisitMath.dayLabel(visit.visitAt),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = ClientVisitMath.visitDetail(visit.work, visit.device),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
        }
    }

    if (showAddVisit) {
        AddVisitDialog(
            onSave = { visitAt, work, device ->
                viewModel.addVisit(visitAt, work, device)
                showAddVisit = false
            },
            onDismiss = { showAddVisit = false },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(text = stringResource(id = R.string.clients_detail_delete_title)) },
            text = {
                Text(
                    text = stringResource(
                        id = R.string.clients_detail_delete_body,
                        uiState.account?.cliente.orEmpty(),
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        viewModel.delete()
                    },
                ) {
                    Text(text = stringResource(id = R.string.clients_detail_delete_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun statusLabel(status: ClientAccountStatus): String = stringResource(
    id = when (status) {
        ClientAccountStatus.PENDING -> R.string.clients_status_pending
        ClientAccountStatus.CREATED -> R.string.clients_status_created
        ClientAccountStatus.DELIVERED -> R.string.clients_status_delivered
    },
)

private fun dateLabel(millis: Long): String =
    SimpleDateFormat("d MMM yyyy, HH:mm", Locale("es", "ES")).format(Date(millis))

private const val MASKED_PASSWORD = "••••••••"
