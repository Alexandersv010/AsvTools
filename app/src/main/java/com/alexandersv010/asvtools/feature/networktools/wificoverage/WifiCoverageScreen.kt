package com.alexandersv010.asvtools.feature.networktools.wificoverage

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R

/**
 * Mapa de cobertura WiFi por habitaciones.
 *
 * Crea habitaciones, mide en cada una y muestra la señal media por red y
 * habitación con tres colores, además del canal menos saturado en 2,4 y 5 GHz.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WifiCoverageScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WifiCoverageViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleEventEffect(event = Lifecycle.Event.ON_START) {
        viewModel.refreshEnvironment()
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.coverage_title)) },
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
            item(key = "coverage-hint") {
                Banner(text = stringResource(id = R.string.coverage_hint), isError = false)
            }

            uiState.error?.let { error ->
                item(key = "coverage-error") {
                    Banner(
                        text = stringResource(
                            id = when (error) {
                                CoverageError.PERMISSION -> R.string.coverage_error_permission
                                CoverageError.LOCATION -> R.string.coverage_error_location
                                CoverageError.THROTTLED -> R.string.coverage_error_throttled
                                CoverageError.NO_RESULTS -> R.string.coverage_error_no_results
                            },
                        ),
                        isError = true,
                    )
                }
            }

            uiState.notice?.let { notice ->
                item(key = "coverage-notice") {
                    Banner(
                        text = stringResource(
                            id = when (notice) {
                                CoverageNotice.ADDED -> R.string.coverage_added
                                CoverageNotice.DELETED -> R.string.coverage_deleted
                                CoverageNotice.MEASURED -> R.string.coverage_measured
                            },
                        ),
                        isError = false,
                    )
                }
            }

            item(key = "coverage-add") {
                Button(onClick = viewModel::openAddDialog, modifier = Modifier.fillMaxWidth()) {
                    Icon(imageVector = Icons.Outlined.Add, contentDescription = null)
                    Text(
                        text = stringResource(id = R.string.coverage_add_room),
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }

            if (uiState.rooms.isEmpty()) {
                item(key = "coverage-empty") {
                    Text(
                        text = stringResource(id = R.string.coverage_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            items(items = uiState.rooms, key = { room -> room.id }) { room ->
                RoomCard(
                    room = room,
                    isMeasuring = uiState.measuringRoomId == room.id,
                    onMeasure = { viewModel.measureRoom(room) },
                    onDelete = { viewModel.requestDeleteRoom(room) },
                )
            }

            uiState.recommendation?.let { recommendation ->
                item(key = "coverage-channel") {
                    RecommendationCard(recommendation = recommendation, ownSsid = uiState.ownSsid)
                }
            }

            if (uiState.coverage.isNotEmpty()) {
                item(key = "coverage-networks-title") {
                    Text(
                        text = stringResource(id = R.string.coverage_networks_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                items(items = uiState.coverage, key = { network -> network.ssid }) { network ->
                    NetworkCard(network = network)
                }
            }
        }
    }

    if (uiState.showAddDialog) {
        AddRoomDialog(
            onDismiss = viewModel::dismissAddDialog,
            onSave = viewModel::addRoom,
        )
    }

    uiState.deletingRoom?.let { room ->
        AlertDialog(
            onDismissRequest = viewModel::cancelDeleteRoom,
            title = { Text(text = stringResource(id = R.string.coverage_delete_title)) },
            text = { Text(text = stringResource(id = R.string.coverage_delete_text, room.name)) },
            confirmButton = {
                TextButton(onClick = viewModel::confirmDeleteRoom) {
                    Text(text = stringResource(id = R.string.coverage_delete_action))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelDeleteRoom) {
                    Text(text = stringResource(id = R.string.coverage_cancel))
                }
            },
        )
    }
}

@Composable
private fun RoomCard(
    room: CoverageRoom,
    isMeasuring: Boolean,
    onMeasure: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = room.name,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
            OutlinedButton(onClick = onMeasure, enabled = !isMeasuring) {
                Text(
                    text = stringResource(
                        id = if (isMeasuring) R.string.coverage_measuring else R.string.coverage_measure,
                    ),
                )
            }
            TextButton(onClick = onDelete) {
                Text(text = stringResource(id = R.string.coverage_delete_action))
            }
        }
    }
}

@Composable
private fun RecommendationCard(recommendation: ChannelRecommendation, ownSsid: String?) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = stringResource(id = R.string.coverage_channel_title),
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = stringResource(
                    id = R.string.coverage_channel_own,
                    ownSsid ?: stringResource(id = R.string.coverage_channel_own_unknown),
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(
                    id = R.string.coverage_channel_best_24,
                    recommendation.band24Best ?: 0,
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = recommendation.band24Counts.joinToString("  ") { item ->
                    "${item.channel}: ${item.count}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(
                    id = R.string.coverage_channel_best_5,
                    recommendation.band5Best ?: 0,
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = recommendation.band5Counts.joinToString("  ") { item ->
                    "${item.channel}: ${item.count}"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(id = R.string.coverage_channel_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun NetworkCard(network: NetworkCoverage) {
    Card(modifier = Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceVariant,
    )) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(colorFor(network.signalClass), CircleShape),
                )
                Text(
                    text = network.ssid,
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(start = 8.dp).weight(1f),
                )
                Text(
                    text = "${network.averageRssiDbm} dBm",
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            network.bestRoom?.let { best ->
                Text(
                    text = stringResource(
                        id = R.string.coverage_best_room,
                        best.roomName,
                        best.rssiDbm,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            network.worstRoom?.let { worst ->
                Text(
                    text = stringResource(
                        id = R.string.coverage_worst_room,
                        worst.roomName,
                        worst.rssiDbm,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            network.rooms.forEach { signal ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(colorFor(signal.signalClass), CircleShape),
                    )
                    Text(
                        text = signal.roomName,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(start = 6.dp),
                    )
                    Text(
                        text = signalLabel(signal),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun signalLabel(signal: RoomSignal): String {
    val quality = stringResource(
        id = when (signal.signalClass) {
            SignalClass.GOOD -> R.string.coverage_signal_good
            SignalClass.FAIR -> R.string.coverage_signal_fair
            SignalClass.POOR -> R.string.coverage_signal_poor
        },
    )
    val channel = signal.channel?.let { channel -> " · $channel" }.orEmpty()
    return "${signal.rssiDbm} dBm · $quality$channel"
}

@Composable
private fun colorFor(signalClass: SignalClass): Color = when (signalClass) {
    SignalClass.GOOD -> MaterialTheme.colorScheme.primary
    SignalClass.FAIR -> MaterialTheme.colorScheme.tertiary
    SignalClass.POOR -> MaterialTheme.colorScheme.error
}

@Composable
private fun AddRoomDialog(onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(id = R.string.coverage_new_room)) },
        text = {
            OutlinedTextField(
                value = name,
                onValueChange = { value -> name = value },
                label = { Text(text = stringResource(id = R.string.coverage_room_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(name) }) {
                Text(text = stringResource(id = R.string.coverage_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.coverage_cancel))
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
