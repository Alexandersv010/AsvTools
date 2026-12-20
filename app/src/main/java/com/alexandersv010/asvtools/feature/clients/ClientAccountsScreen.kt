package com.alexandersv010.asvtools.feature.clients

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.FreeValueField
import com.alexandersv010.asvtools.core.ui.components.FreeValueRules
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.export.CsvExportEffects
import com.alexandersv010.asvtools.core.theme.Radius
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.ui.components.AsvPrimaryButton
import com.alexandersv010.asvtools.core.ui.components.AsvSettingsSheet
import com.alexandersv010.asvtools.core.ui.components.EmptyState
import com.alexandersv010.asvtools.core.ui.components.Notice
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupCard
import com.alexandersv010.asvtools.core.ui.components.SettingsSwitchRow

/**
 * Lista de altas de clientes.
 *
 * Muestra cuántas están pendientes y creadas, busca por cliente, correo o
 * etiqueta, cambia el estado con un toque y exporta a CSV las cuentas elegidas.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientAccountsScreen(
    onBack: () -> Unit,
    onNew: () -> Unit,
    onOpen: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ClientAccountsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val shareState by viewModel.shareState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    CsvExportEffects(
        exportState = shareState,
        snackbarHostState = snackbarHostState,
        onHandled = viewModel::onShareHandled,
    )

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.clients_title)) },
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
                        onClick = viewModel::openExport,
                        enabled = uiState.accounts.isNotEmpty(),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FileDownload,
                            contentDescription = stringResource(id = R.string.clients_export),
                        )
                    }
                    IconButton(onClick = { viewModel.onShowSettings(true) }) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(id = R.string.clients_settings),
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "clients-intro") {
                Text(
                    text = stringResource(id = R.string.clients_intro),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item(key = "clients-counter") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(
                            id = R.string.clients_counter,
                            uiState.pendingCount,
                            uiState.createdCount,
                        ),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    if (uiState.deliveredCount > 0) {
                        Text(
                            text = stringResource(
                                id = R.string.clients_counter_delivered,
                                uiState.deliveredCount,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item(key = "clients-search") {
                OutlinedTextField(
                    value = uiState.query,
                    onValueChange = viewModel::onQueryChanged,
                    label = { Text(text = stringResource(id = R.string.clients_search)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Search,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item(key = "clients-new") {
                Button(
                    onClick = onNew,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(imageVector = Icons.Outlined.Add, contentDescription = null)
                    Text(
                        text = stringResource(id = R.string.clients_new),
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }

            if (!uiState.isLoading && uiState.accounts.isEmpty()) {
                item(key = "clients-empty") {
                    EmptyState(
                        text = stringResource(
                            id = if (uiState.query.isBlank()) {
                                R.string.clients_empty
                            } else {
                                R.string.clients_empty_search
                            },
                        ),
                    )
                }
            }

            items(
                items = uiState.accounts,
                key = { account -> account.id },
            ) { account ->
                ClientAccountRow(
                    account = account,
                    onOpen = { onOpen(account.id) },
                    onCycleStatus = { viewModel.cycleStatus(account) },
                )
            }
        }
    }

    if (uiState.showSettings) {
        ClientAccountsSettingsSheet(
            settings = uiState.settings,
            onPrefix = viewModel::setPrefix,
            onWords = viewModel::setWords,
            onDigits = viewModel::setDigits,
            onDomain = viewModel::setDomain,
            onDismiss = { viewModel.onShowSettings(false) },
        )
    }

    if (exportState.visible) {
        ClientExportDialog(
            accounts = uiState.accounts,
            state = exportState,
            onToggle = viewModel::toggleSelected,
            onToggleAll = viewModel::toggleAllSelected,
            onPasswords = viewModel::setIncludePasswords,
            onExport = viewModel::exportSelected,
            onDismiss = viewModel::closeExport,
        )
    }
}

@Composable
private fun ClientAccountRow(
    account: ClientAccount,
    onOpen: () -> Unit,
    onCycleStatus: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onOpen,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = account.cliente,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                AssistChip(
                    onClick = onCycleStatus,
                    label = { Text(text = statusLabel(account.estado)) },
                )
            }
            Text(
                text = account.correo,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (account.etiqueta.isNotBlank()) {
                Text(
                    text = stringResource(id = R.string.clients_detail_label) +
                        ": " + account.etiqueta,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClientAccountsSettingsSheet(
    settings: ClientAccountsSettings,
    onPrefix: (String) -> Unit,
    onWords: (Int) -> Unit,
    onDigits: (Boolean) -> Unit,
    onDomain: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var wordsText by rememberSaveable(settings.words) {
        mutableStateOf(settings.words.toString())
    }
    AsvSettingsSheet(
        title = stringResource(id = R.string.clients_settings),
        onDismiss = onDismiss,
    ) {

            SettingsGroupCard {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                    verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    OutlinedTextField(
                        value = settings.prefix,
                        onValueChange = onPrefix,
                        label = { Text(text = stringResource(id = R.string.clients_settings_prefix)) },
                        supportingText = {
                            Text(text = stringResource(id = R.string.clients_settings_prefix_hint))
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(Radius.medium),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    OutlinedTextField(
                        value = settings.domain,
                        onValueChange = onDomain,
                        label = { Text(text = stringResource(id = R.string.clients_settings_domain)) },
                        singleLine = true,
                        shape = RoundedCornerShape(Radius.medium),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Text(
                        text = stringResource(id = R.string.clients_settings_words),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        listOf(2, 3, 4).forEach { count ->
                            FilterChip(
                                selected = settings.words == count,
                                onClick = {
                                    wordsText = count.toString()
                                    onWords(count)
                                },
                                label = { Text(text = count.toString()) },
                            )
                        }
                    }
                    FreeValueField(
                        value = wordsText,
                        onValueChange = { text ->
                            wordsText = text
                            FreeValueRules.parseInteger(
                                text,
                                ClientAccountMath.MIN_WORDS,
                                ClientAccountMath.MAX_WORDS,
                            )?.let(onWords)
                        },
                        label = stringResource(id = R.string.free_client_words_label),
                        errorText = if (
                            wordsText.isNotBlank() &&
                            FreeValueRules.parseInteger(
                                wordsText,
                                ClientAccountMath.MIN_WORDS,
                                ClientAccountMath.MAX_WORDS,
                            ) == null
                        ) {
                            stringResource(
                                id = R.string.free_value_integer_range,
                                ClientAccountMath.MIN_WORDS,
                                ClientAccountMath.MAX_WORDS,
                            )
                        } else {
                            null
                        },
                    )
                }

                SettingsSwitchRow(
                    title = stringResource(id = R.string.clients_settings_digits),
                    checked = settings.digits,
                    onCheckedChange = onDigits,
                )
            }

            AsvPrimaryButton(
                text = stringResource(id = R.string.clients_settings_done),
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
            )
    }
}

@Composable
private fun ClientExportDialog(
    accounts: List<ClientAccount>,
    state: ClientExportUiState,
    onToggle: (Long) -> Unit,
    onToggleAll: () -> Unit,
    onPasswords: (Boolean) -> Unit,
    onExport: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(id = R.string.clients_export_title)) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(id = R.string.clients_export_select),
                    style = MaterialTheme.typography.titleSmall,
                )
                TextButton(onClick = onToggleAll) {
                    Text(text = stringResource(id = R.string.clients_export_all))
                }
                accounts.forEach { account ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = account.id in state.selectedIds,
                            onCheckedChange = { onToggle(account.id) },
                        )
                        Text(
                            text = "${account.cliente} · ${account.correo}",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(id = R.string.clients_export_passwords),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(
                        checked = state.includePasswords,
                        onCheckedChange = onPasswords,
                    )
                }
                Notice(text = stringResource(id = R.string.clients_export_passwords_hint))
            }
        },
        confirmButton = {
            TextButton(
                onClick = onExport,
                enabled = state.selectedIds.isNotEmpty() && !state.isExporting,
            ) {
                Text(text = stringResource(id = R.string.clients_export_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.action_cancel))
            }
        },
    )
}
