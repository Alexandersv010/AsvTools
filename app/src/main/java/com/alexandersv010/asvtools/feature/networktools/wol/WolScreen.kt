package com.alexandersv010.asvtools.feature.networktools.wol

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.PowerSettingsNew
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R

/**
 * Wake-on-LAN.
 *
 * Lista los equipos guardados con su MAC y su difusión, y envía el paquete
 * mágico al puerto elegido (9 por defecto) y, si se activa, también al 7.
 * Solo funciona en la misma red y con el equipo preparado.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WolScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WolViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var alsoPort7 by rememberSaveable { mutableStateOf(false) }
    var editorError by remember { mutableStateOf<Int?>(null) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.wol_title)) },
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "wol-hint") {
                WolBanner(
                    text = stringResource(id = R.string.wol_hint),
                    isError = false,
                )
            }

            uiState.notice?.let { notice ->
                item(key = "wol-notice") {
                    WolBanner(
                        text = stringResource(
                            id = when (notice) {
                                WolNotice.SENT -> R.string.wol_sent
                                WolNotice.SEND_FAILED -> R.string.wol_send_failed
                                WolNotice.SAVED -> R.string.wol_saved
                                WolNotice.DELETED -> R.string.wol_deleted
                                WolNotice.SAVE_FAILED -> R.string.wol_save_failed
                            },
                        ),
                        isError = notice == WolNotice.SEND_FAILED || notice == WolNotice.SAVE_FAILED,
                    )
                }
            }

            item(key = "wol-actions") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            editorError = null
                            viewModel.openNewDevice()
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(imageVector = Icons.Outlined.Add, contentDescription = null)
                        Text(
                            text = stringResource(id = R.string.wol_add_action),
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(id = R.string.wol_also_port7),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Switch(
                            checked = alsoPort7,
                            onCheckedChange = { value -> alsoPort7 = value },
                        )
                    }
                }
            }

            if (uiState.devices.isEmpty()) {
                item(key = "wol-empty") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        ),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = stringResource(id = R.string.wol_empty_title),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(id = R.string.wol_empty_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            items(items = uiState.devices, key = { device -> device.id }) { device ->
                DeviceCard(
                    device = device,
                    isWaking = uiState.wakingId == device.id,
                    onWake = { viewModel.wake(device, alsoPort7) },
                    onEdit = {
                        editorError = null
                        viewModel.openEditor(device)
                    },
                    onDelete = { viewModel.requestDelete(device) },
                )
            }

            item(key = "wol-footer") {
                Text(
                    text = stringResource(id = R.string.wol_network_hint, uiState.suggestedBroadcast),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    val editing = uiState.editing
    if (uiState.showEditor && editing != null) {
        DeviceEditorDialog(
            device = editing,
            errorRes = editorError,
            onDismiss = viewModel::dismissEditor,
            onSave = { name, mac, broadcast, port ->
                val normalized = WolMath.normalizeMac(mac)
                when {
                    name.isBlank() -> editorError = R.string.wol_error_name
                    normalized == null -> editorError = R.string.wol_error_mac
                    WolMath.broadcastFor(broadcast, 24) == null &&
                        broadcast != "255.255.255.255" -> editorError = R.string.wol_error_broadcast
                    !WolMath.isValidPort(port) -> editorError = R.string.wol_error_port
                    else -> {
                        editorError = null
                        viewModel.save(
                            editing.copy(
                                name = name.trim(),
                                mac = normalized,
                                broadcast = broadcast.trim(),
                                port = port!!,
                            ),
                        )
                    }
                }
            },
        )
    }

    uiState.deleting?.let { device ->
        AlertDialog(
            onDismissRequest = viewModel::cancelDelete,
            title = { Text(text = stringResource(id = R.string.wol_delete_title)) },
            text = { Text(text = stringResource(id = R.string.wol_delete_text, device.name)) },
            confirmButton = {
                TextButton(onClick = viewModel::confirmDelete) {
                    Text(text = stringResource(id = R.string.wol_delete_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelDelete) {
                    Text(text = stringResource(id = R.string.wol_cancel))
                }
            },
        )
    }
}

@Composable
private fun DeviceCard(
    device: WolDevice,
    isWaking: Boolean,
    onWake: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = device.name, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = device.mac,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(id = R.string.wol_device_target, device.broadcast, device.port),
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onWake,
                    enabled = !isWaking,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(imageVector = Icons.Outlined.PowerSettingsNew, contentDescription = null)
                    Text(
                        text = stringResource(id = R.string.wol_wake_action),
                        modifier = Modifier.padding(start = 6.dp),
                    )
                }
                OutlinedButton(onClick = onEdit) {
                    Text(text = stringResource(id = R.string.wol_edit_action))
                }
                TextButton(onClick = onDelete) {
                    Text(text = stringResource(id = R.string.wol_delete_confirm))
                }
            }
        }
    }
}

@Composable
private fun DeviceEditorDialog(
    device: WolDevice,
    errorRes: Int?,
    onDismiss: () -> Unit,
    onSave: (String, String, String, Int?) -> Unit,
) {
    var name by rememberSaveable(device.id) { mutableStateOf(device.name) }
    var mac by rememberSaveable(device.id) { mutableStateOf(device.mac) }
    var broadcast by rememberSaveable(device.id) { mutableStateOf(device.broadcast) }
    var portText by rememberSaveable(device.id) { mutableStateOf(device.port.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(
                    id = if (device.id == 0L) R.string.wol_new_title else R.string.wol_edit_title,
                ),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { value -> name = value },
                    label = { Text(text = stringResource(id = R.string.wol_name_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = mac,
                    onValueChange = { value -> mac = value },
                    label = { Text(text = stringResource(id = R.string.wol_mac_label)) },
                    placeholder = { Text(text = "AA:BB:CC:DD:EE:FF") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = broadcast,
                    onValueChange = { value -> broadcast = value },
                    label = { Text(text = stringResource(id = R.string.wol_broadcast_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = portText,
                    onValueChange = { value -> portText = value },
                    label = { Text(text = stringResource(id = R.string.wol_port_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (errorRes != null) {
                    Text(
                        text = stringResource(id = errorRes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(name, mac, broadcast, portText.trim().toIntOrNull()) },
            ) {
                Text(text = stringResource(id = R.string.wol_save_action))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.wol_cancel))
            }
        },
    )
}

@Composable
private fun WolBanner(text: String, isError: Boolean, modifier: Modifier = Modifier) {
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
