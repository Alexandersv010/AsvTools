package com.alexandersv010.asvtools.feature.bluetooth.beacon

import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Bluetooth
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.permissions.AsvToolsPermissions
import com.alexandersv010.asvtools.core.permissions.rememberPermissionsRequest
import java.util.Locale
import kotlinx.coroutines.launch

/**
 * Pantalla del emulador de beacon BLE.
 *
 * El anuncio vive únicamente con esta pantalla delante. Se para en `onPause`,
 * al salir y al destruir el ViewModel; no hay servicio en segundo plano.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BeaconEmulatorScreen(
    uiState: BeaconUiState,
    onBack: () -> Unit,
    onDraftChanged: (BeaconDraft) -> Unit,
    onGenerateNamespace: () -> Unit,
    onGenerateInstance: () -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onPause: () -> Unit,
    onRefreshBluetooth: () -> Unit,
    onErrorDismissed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    // CONNECT ya está declarado por el resto de herramientas BLE y Android lo
    // exige para consultar/activar el adaptador en Android 12+. El permiso
    // nuevo del manifiesto para esta pantalla sigue siendo ADVERTISE.
    val permissions = rememberPermissionsRequest(
        permissions = (AsvToolsPermissions.bluetoothAdvertise +
            AsvToolsPermissions.bluetoothConnect).distinct(),
    )
    var showPermissionExplanation by rememberSaveable { mutableStateOf(false) }

    val bluetoothEnabler = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        onRefreshBluetooth()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        onPause()
    }

    DisposableEffect(Unit) {
        onDispose { onStop() }
    }

    DisposableEffect(uiState.isAdvertising, uiState.isStarting) {
        val keepOn = uiState.isAdvertising || uiState.isStarting
        view.keepScreenOn = keepOn
        onDispose { view.keepScreenOn = false }
    }

    LaunchedEffect(permissions.allPermissionsGranted) {
        if (permissions.allPermissionsGranted) onRefreshBluetooth()
    }

    val handleBack: () -> Unit = {
        onStop()
        onBack()
    }
    BackHandler(enabled = uiState.isAdvertising || uiState.isStarting, onBack = handleBack)

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.beacon_title)) },
                navigationIcon = {
                    IconButton(onClick = handleBack) {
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "intro") {
                BeaconInfoCard(
                    title = stringResource(id = R.string.beacon_intro_title),
                    body = stringResource(id = R.string.beacon_intro_body),
                    warning = true,
                )
            }

            if (!uiState.hasBluetooth) {
                item(key = "no-hardware") {
                    BeaconInfoCard(
                        title = stringResource(id = R.string.beacon_no_hardware_title),
                        body = stringResource(id = R.string.beacon_no_hardware_body),
                    )
                }
            } else if (!uiState.bluetoothEnabled) {
                item(key = "bluetooth-off") {
                    BeaconInfoCard(
                        title = stringResource(id = R.string.beacon_bluetooth_off_title),
                        body = stringResource(id = R.string.beacon_bluetooth_off_body),
                    )
                }
                item(key = "enable-bluetooth") {
                    Button(
                        onClick = {
                            runCatching {
                                bluetoothEnabler.launch(
                                    Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE),
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Bluetooth,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = stringResource(id = R.string.beacon_bluetooth_off_action))
                    }
                }
            } else if (!uiState.advertisingSupported) {
                item(key = "not-supported") {
                    BeaconInfoCard(
                        title = stringResource(id = R.string.beacon_not_supported_title),
                        body = stringResource(id = R.string.beacon_not_supported_body),
                    )
                }
            } else if (!permissions.allPermissionsGranted) {
                item(key = "permission") {
                    BeaconPermissionCard(
                        onRequest = { showPermissionExplanation = true },
                        onOpenSettings = { openAppSettings(context) },
                    )
                }
            } else if (uiState.isAdvertising || uiState.isStarting) {
                item(key = "status") {
                    BeaconStatusCard(
                        uiState = uiState,
                        onStop = onStop,
                        onCopy = { text ->
                            clipboard.setText(AnnotatedString(text))
                            scope.launch {
                                snackbarHostState.showSnackbar(
                                    context.getString(R.string.beacon_copied),
                                )
                            }
                        },
                    )
                }
            } else {
                uiState.error?.let { error ->
                    item(key = "error") {
                        BeaconErrorCard(error = error, onDismiss = onErrorDismissed)
                    }
                }
                item(key = "form") {
                    BeaconForm(
                        uiState = uiState,
                        onDraftChanged = onDraftChanged,
                        onGenerateNamespace = onGenerateNamespace,
                        onGenerateInstance = onGenerateInstance,
                        onStart = onStart,
                    )
                }
            }
            item(key = "help") {
                BeaconHelpCard()
            }
        }
    }

    if (showPermissionExplanation) {
        AlertDialog(
            onDismissRequest = { showPermissionExplanation = false },
            title = { Text(text = stringResource(id = R.string.beacon_permission_title)) },
            text = { Text(text = stringResource(id = R.string.beacon_permission_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPermissionExplanation = false
                        permissions.onRequestPermissions()
                    },
                ) {
                    Text(text = stringResource(id = R.string.beacon_permission_allow))
                }
            },
            dismissButton = {
                TextButton(onClick = { showPermissionExplanation = false }) {
                    Text(text = stringResource(id = R.string.permission_dialog_dismiss))
                }
            },
        )
    }
}

@Composable
private fun BeaconForm(
    uiState: BeaconUiState,
    onDraftChanged: (BeaconDraft) -> Unit,
    onGenerateNamespace: () -> Unit,
    onGenerateInstance: () -> Unit,
    onStart: () -> Unit,
) {
    val draft = uiState.draft
    val validation = uiState.validation ?: BeaconCodec.validate(draft)
    val built = BeaconCodec.build(draft)

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(id = R.string.beacon_type_label),
                style = MaterialTheme.typography.titleSmall,
            )
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BeaconTypeChip(
                    type = BeaconType.IBEACON,
                    selected = draft.type == BeaconType.IBEACON,
                    onSelected = { onDraftChanged(draft.copy(type = it)) },
                )
                BeaconTypeChip(
                    type = BeaconType.EDDYSTONE_UID,
                    selected = draft.type == BeaconType.EDDYSTONE_UID,
                    onSelected = { onDraftChanged(draft.copy(type = it)) },
                )
                BeaconTypeChip(
                    type = BeaconType.EDDYSTONE_URL,
                    selected = draft.type == BeaconType.EDDYSTONE_URL,
                    onSelected = { onDraftChanged(draft.copy(type = it)) },
                )
            }

            when (draft.type) {
                BeaconType.IBEACON -> {
                    BeaconTextField(
                        value = draft.uuid,
                        onValueChange = { onDraftChanged(draft.copy(uuid = it)) },
                        label = stringResource(id = R.string.beacon_uuid_label),
                        hint = stringResource(id = R.string.beacon_uuid_hint),
                        error = validation.errorFor(BeaconField.UUID),
                        monospace = true,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BeaconTextField(
                            value = draft.major,
                            onValueChange = { onDraftChanged(draft.copy(major = it)) },
                            label = stringResource(id = R.string.beacon_major_label),
                            hint = stringResource(id = R.string.beacon_major_hint),
                            error = validation.errorFor(BeaconField.MAJOR),
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                        BeaconTextField(
                            value = draft.minor,
                            onValueChange = { onDraftChanged(draft.copy(minor = it)) },
                            label = stringResource(id = R.string.beacon_minor_label),
                            hint = stringResource(id = R.string.beacon_minor_hint),
                            error = validation.errorFor(BeaconField.MINOR),
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    BeaconTextField(
                        value = draft.ibeaconTxPower,
                        onValueChange = { onDraftChanged(draft.copy(ibeaconTxPower = it)) },
                        label = stringResource(id = R.string.beacon_tx_power_label),
                        hint = stringResource(id = R.string.beacon_tx_power_hint),
                        error = validation.errorFor(BeaconField.IBEACON_TX_POWER),
                        keyboardType = KeyboardType.Number,
                    )
                }

                BeaconType.EDDYSTONE_UID -> {
                    BeaconTextField(
                        value = draft.namespace,
                        onValueChange = { onDraftChanged(draft.copy(namespace = it)) },
                        label = stringResource(id = R.string.beacon_namespace_label),
                        hint = stringResource(id = R.string.beacon_namespace_hint),
                        error = validation.errorFor(BeaconField.NAMESPACE),
                        monospace = true,
                    )
                    OutlinedButton(
                        onClick = onGenerateNamespace,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(id = R.string.beacon_generate_namespace))
                    }
                    BeaconTextField(
                        value = draft.instance,
                        onValueChange = { onDraftChanged(draft.copy(instance = it)) },
                        label = stringResource(id = R.string.beacon_instance_label),
                        hint = stringResource(id = R.string.beacon_instance_hint),
                        error = validation.errorFor(BeaconField.INSTANCE),
                        monospace = true,
                    )
                    OutlinedButton(
                        onClick = onGenerateInstance,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(id = R.string.beacon_generate_instance))
                    }
                    BeaconTextField(
                        value = draft.eddystoneTxPower,
                        onValueChange = { onDraftChanged(draft.copy(eddystoneTxPower = it)) },
                        label = stringResource(id = R.string.beacon_tx_power_label),
                        hint = stringResource(id = R.string.beacon_tx_power_hint),
                        error = validation.errorFor(BeaconField.EDDYSTONE_TX_POWER),
                        keyboardType = KeyboardType.Number,
                    )
                }

                BeaconType.EDDYSTONE_URL -> {
                    BeaconTextField(
                        value = draft.url,
                        onValueChange = { onDraftChanged(draft.copy(url = it)) },
                        label = stringResource(id = R.string.beacon_url_label),
                        hint = stringResource(id = R.string.beacon_url_hint),
                        error = validation.errorFor(BeaconField.URL),
                        monospace = true,
                    )
                    BeaconTextField(
                        value = draft.urlTxPower,
                        onValueChange = { onDraftChanged(draft.copy(urlTxPower = it)) },
                        label = stringResource(id = R.string.beacon_tx_power_label),
                        hint = stringResource(id = R.string.beacon_tx_power_hint),
                        error = validation.errorFor(BeaconField.URL_TX_POWER),
                        keyboardType = KeyboardType.Number,
                    )
                }
            }

            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = if (built != null) {
                            stringResource(
                                id = R.string.beacon_bytes_value,
                                built.totalBytes,
                                BeaconCodec.MAX_ADVERTISE_BYTES,
                            )
                        } else {
                            stringResource(id = R.string.beacon_bytes_invalid)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (built == null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(id = R.string.beacon_bytes_hint),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Button(
                onClick = onStart,
                enabled = built != null && !uiState.isStarting,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.PlayArrow,
                    contentDescription = null,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(id = R.string.beacon_start))
            }
            Text(
                text = stringResource(id = R.string.beacon_foreground_note),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BeaconTypeChip(
    type: BeaconType,
    selected: Boolean,
    onSelected: (BeaconType) -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = { onSelected(type) },
        label = { Text(text = stringResource(id = type.labelRes())) },
    )
}

@Composable
private fun BeaconTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    hint: String,
    error: BeaconFieldError?,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    monospace: Boolean = false,
) {
    val errorText = error?.let { stringResource(id = it.messageRes()) }
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(text = label) },
        singleLine = true,
        isError = error != null,
        textStyle = if (monospace) {
            MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace)
        } else {
            MaterialTheme.typography.bodyMedium
        },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        supportingText = {
            Text(text = errorText ?: hint)
        },
    )
}

@Composable
private fun BeaconStatusCard(
    uiState: BeaconUiState,
    onStop: () -> Unit,
    onCopy: (String) -> Unit,
) {
    val active = uiState.active
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Bluetooth,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        id = if (uiState.isStarting) {
                            R.string.beacon_starting_title
                        } else {
                            R.string.beacon_active_title
                        },
                    ),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Text(
                text = active?.type?.let { stringResource(id = it.labelRes()) }
                    ?: stringResource(id = uiState.draft.type.labelRes()),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            if (active != null) {
                Text(
                    text = active.values,
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = FontFamily.Monospace,
                )
                Text(
                    text = stringResource(id = R.string.beacon_active_bytes, active.bytes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = stringResource(
                        id = R.string.beacon_elapsed,
                        formatBeaconTime(uiState.elapsedSeconds),
                    ),
                    style = MaterialTheme.typography.titleSmall,
                )
            } else {
                Text(
                    text = stringResource(id = R.string.beacon_starting_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (active != null) {
                    OutlinedButton(
                        onClick = { onCopy(active.copyText) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(id = R.string.beacon_copy))
                    }
                }
                Button(
                    onClick = onStop,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Stop,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(id = R.string.beacon_stop))
                }
            }
        }
    }
}

@Composable
private fun BeaconPermissionCard(
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(id = R.string.beacon_permission_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(id = R.string.beacon_permission_denied_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onRequest, modifier = Modifier.weight(1f)) {
                    Text(text = stringResource(id = R.string.beacon_permission_allow))
                }
                OutlinedButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(id = R.string.beacon_open_settings))
                }
            }
        }
    }
}

@Composable
private fun BeaconErrorCard(
    error: BeaconError,
    onDismiss: () -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = error.messageRes()),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.beacon_dismiss_error))
            }
        }
    }
}

@Composable
private fun BeaconInfoCard(
    title: String,
    body: String,
    warning: Boolean = false,
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (warning) {
                MaterialTheme.colorScheme.secondaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            },
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (warning) Icons.Outlined.Bluetooth else Icons.Outlined.Info,
                    contentDescription = null,
                    tint = if (warning) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun BeaconHelpCard() {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(id = R.string.beacon_help_title),
                style = MaterialTheme.typography.titleMedium,
            )
            HelpLine(stringResource(id = R.string.beacon_help_foreground))
            HelpLine(stringResource(id = R.string.beacon_help_no_hardware))
            HelpLine(stringResource(id = R.string.beacon_help_bytes))
            HelpLine(stringResource(id = R.string.beacon_help_limits))
            HelpLine(stringResource(id = R.string.beacon_help_storage))
        }
    }
}

@Composable
private fun HelpLine(text: String) {
    Text(
        text = "• $text",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private fun openAppSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}

private fun formatBeaconTime(totalSeconds: Long): String {
    val hours = totalSeconds / 3_600
    val minutes = (totalSeconds % 3_600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) {
        String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.ROOT, "%02d:%02d", minutes, seconds)
    }
}

@StringRes
private fun BeaconType.labelRes(): Int = when (this) {
    BeaconType.IBEACON -> R.string.beacon_type_ibeacon
    BeaconType.EDDYSTONE_UID -> R.string.beacon_type_eddystone_uid
    BeaconType.EDDYSTONE_URL -> R.string.beacon_type_eddystone_url
}

@StringRes
private fun BeaconError.messageRes(): Int = when (this) {
    BeaconError.NO_BLUETOOTH -> R.string.beacon_error_no_bluetooth
    BeaconError.BLUETOOTH_OFF -> R.string.beacon_error_bluetooth_off
    BeaconError.NOT_SUPPORTED -> R.string.beacon_error_not_supported
    BeaconError.PERMISSION -> R.string.beacon_error_permission
    BeaconError.DATA_TOO_LARGE -> R.string.beacon_error_data_too_large
    BeaconError.TOO_MANY_ADVERTISERS -> R.string.beacon_error_too_many
    BeaconError.ALREADY_STARTED -> R.string.beacon_error_already_started
    BeaconError.INTERNAL_ERROR -> R.string.beacon_error_internal
    BeaconError.FEATURE_UNSUPPORTED -> R.string.beacon_error_feature
    BeaconError.START_FAILED -> R.string.beacon_error_start
    BeaconError.UNKNOWN -> R.string.beacon_error_unknown
}

@StringRes
private fun BeaconFieldError.messageRes(): Int = when (this) {
    BeaconFieldError.REQUIRED -> R.string.beacon_validation_required
    BeaconFieldError.INVALID_UUID -> R.string.beacon_validation_uuid
    BeaconFieldError.INVALID_NUMBER -> R.string.beacon_validation_number
    BeaconFieldError.OUT_OF_RANGE -> R.string.beacon_validation_range
    BeaconFieldError.INVALID_HEX -> R.string.beacon_validation_hex
    BeaconFieldError.INVALID_LENGTH -> R.string.beacon_validation_length
    BeaconFieldError.INVALID_URL -> R.string.beacon_validation_url
    BeaconFieldError.URL_TOO_LONG -> R.string.beacon_validation_url_too_long
    BeaconFieldError.URL_NOT_ASCII -> R.string.beacon_validation_url_ascii
}

private fun BeaconValidation?.errorFor(field: BeaconField): BeaconFieldError? =
    this?.takeIf { it.field == field }?.error
