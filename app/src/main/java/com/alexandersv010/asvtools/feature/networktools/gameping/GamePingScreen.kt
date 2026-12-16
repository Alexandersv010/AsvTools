package com.alexandersv010.asvtools.feature.networktools.gameping

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.ui.findActivity

/**
 * Ping a servidores de juegos.
 *
 * Mide con TCP connect (sin root) varios intentos por servidor y muestra la
 * tabla ordenada con el mejor destacado. Se para al cancelar o al salir.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GamePingScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: GamePingViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val servers by viewModel.servers.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LifecycleEventEffect(event = Lifecycle.Event.ON_STOP) {
        val activity = context.findActivity()
        if (activity?.isChangingConfigurations != true) {
            viewModel.onScreenHidden()
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.game_ping_title)) },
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
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "game-hint") {
                Banner(
                    text = stringResource(id = R.string.game_ping_hint),
                    isError = false,
                )
            }

            item(key = "game-form") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = uiState.attemptsText,
                        onValueChange = viewModel::onAttemptsChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(text = stringResource(id = R.string.game_ping_attempts)) },
                        singleLine = true,
                        enabled = !uiState.isRunning,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done,
                        ),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = viewModel::start,
                            enabled = !uiState.isRunning,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(text = stringResource(id = R.string.game_ping_start))
                        }
                        OutlinedButton(
                            onClick = viewModel::cancel,
                            enabled = uiState.isRunning,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(text = stringResource(id = R.string.game_ping_cancel))
                        }
                    }
                    OutlinedButton(
                        onClick = viewModel::openAddDialog,
                        enabled = !uiState.isRunning,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(imageVector = Icons.Outlined.Add, contentDescription = null)
                        Text(
                            text = stringResource(id = R.string.game_ping_add),
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
            }

            if (uiState.isRunning) {
                item(key = "game-progress") {
                    Column {
                        LinearProgressIndicator(
                            progress = {
                                GamePingMath.progress(
                                    uiState.completedSamples,
                                    uiState.totalSamples,
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(
                                id = R.string.game_ping_progress,
                                uiState.completedSamples,
                                uiState.totalSamples,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (uiState.cancelled && !uiState.isRunning) {
                item(key = "game-cancelled") {
                    Banner(
                        text = stringResource(id = R.string.game_ping_cancelled),
                        isError = false,
                    )
                }
            }

            if (uiState.results.isEmpty()) {
                item(key = "game-servers-title") {
                    Text(
                        text = stringResource(id = R.string.game_ping_servers_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                items(items = servers, key = { server -> server.id }) { server ->
                    ServerRow(
                        server = server,
                        onRemove = { viewModel.removeCustomServer(server) },
                    )
                }
            } else {
                val bestId = GamePingMath.best(uiState.results)?.server?.id
                item(key = "game-results-title") {
                    Text(
                        text = stringResource(id = R.string.game_ping_results_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                items(items = uiState.results, key = { item -> item.server.id }) { item ->
                    ResultRow(result = item, isBest = item.server.id == bestId)
                }
            }
        }
    }

    if (uiState.showAddDialog) {
        AddServerDialog(
            error = uiState.formError,
            onDismiss = viewModel::dismissAddDialog,
            onSave = viewModel::addCustomServer,
        )
    }
}

@Composable
private fun ServerRow(server: GameServer, onRemove: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = server.name, style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = "${server.zone} · ${server.host}:${server.port}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontFamily = FontFamily.Monospace,
                )
            }
            if (server.isCustom) {
                IconButton(onClick = onRemove) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(id = R.string.game_ping_remove),
                    )
                }
            }
        }
    }
}

@Composable
private fun ResultRow(result: GamePingResult, isBest: Boolean) {
    val stats = result.stats
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isBest) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
        ),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = result.server.name,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                if (isBest) {
                    Icon(
                        imageVector = Icons.Outlined.EmojiEvents,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                Text(
                    text = GamePingMath.formatMs(stats?.medianMs),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
            Text(
                text = "${result.server.zone} · ${result.server.host}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontFamily = FontFamily.Monospace,
            )
            if (stats != null) {
                Text(
                    text = stringResource(
                        id = R.string.game_ping_stats,
                        stats.minMs,
                        stats.medianMs,
                        stats.meanMs,
                        stats.jitterMs,
                        GamePingMath.formatLoss(stats.lossPercent),
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    text = stringResource(id = R.string.game_ping_no_response),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun AddServerDialog(
    error: GamePingFormError?,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf("") }
    var host by rememberSaveable { mutableStateOf("") }
    var port by rememberSaveable { mutableStateOf(GamePingMath.DEFAULT_PORT.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(id = R.string.game_ping_add_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { value -> name = value },
                    label = { Text(text = stringResource(id = R.string.game_ping_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = host,
                    onValueChange = { value -> host = value },
                    label = { Text(text = stringResource(id = R.string.game_ping_host_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = port,
                    onValueChange = { value -> port = value.filter { char -> char.isDigit() } },
                    label = { Text(text = stringResource(id = R.string.game_ping_port_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (error != null) {
                    Text(
                        text = stringResource(
                            id = when (error) {
                                GamePingFormError.NAME -> R.string.game_ping_error_name
                                GamePingFormError.HOST -> R.string.game_ping_error_host
                                GamePingFormError.PORT -> R.string.game_ping_error_port
                                GamePingFormError.DUPLICATE -> R.string.game_ping_error_duplicate
                            },
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, host, port) }) {
                Text(text = stringResource(id = R.string.game_ping_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.game_ping_close))
            }
        },
    )
}

@Composable
private fun Banner(text: String, isError: Boolean, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isError) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.secondaryContainer
            },
        ),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(12.dp),
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
