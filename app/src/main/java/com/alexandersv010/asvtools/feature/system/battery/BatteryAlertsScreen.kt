package com.alexandersv010.asvtools.feature.system.battery

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BatteryAlert
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import java.util.Locale

/** Pantalla de avisos de carga: nivel alto, nivel bajo y temperatura. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatteryAlertsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BatteryAlertsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showEditor by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<Long?>(null) }
    var editingKind by rememberSaveable { mutableStateOf(BatteryAlertKind.HIGH_LEVEL.name) }
    var editingThreshold by rememberSaveable { mutableStateOf("") }

    LifecycleEventEffect(Lifecycle.Event.ON_START) {
        viewModel.refreshNotificationPermission()
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { viewModel.refreshNotificationPermission() }

    fun openNew() {
        editingId = null
        editingKind = BatteryAlertKind.HIGH_LEVEL.name
        editingThreshold = BatteryAlertMath.formatThreshold(
            BatteryAlertKind.HIGH_LEVEL,
            BatteryAlertMath.defaultThreshold(BatteryAlertKind.HIGH_LEVEL),
        )
        showEditor = true
    }

    fun openEdit(alert: BatteryAlert) {
        editingId = alert.id
        editingKind = alert.kind.name
        editingThreshold = BatteryAlertMath.formatThreshold(alert.kind, alert.threshold)
        showEditor = true
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.battery_alerts_title)) },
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
            item(key = "intro") {
                Text(
                    text = stringResource(id = R.string.battery_alerts_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (!uiState.notificationsAllowed) {
                item(key = "permission") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        ),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = stringResource(id = R.string.battery_alerts_permission),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                TextButton(
                                    onClick = {
                                        permissionLauncher.launch(
                                            Manifest.permission.POST_NOTIFICATIONS,
                                        )
                                    },
                                ) {
                                    Text(
                                        text = stringResource(
                                            id = R.string.battery_alerts_permission_action,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            uiState.reading?.let { reading ->
                item(key = "reading") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(id = R.string.battery_alerts_level_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = "${reading.level} %",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(id = R.string.battery_alerts_temp_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "%.1f °C",
                                        reading.temperatureC,
                                    ).replace('.', ','),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                        }
                    }
                }
            }

            item(key = "add") {
                Button(
                    onClick = { openNew() },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(imageVector = Icons.Outlined.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(id = R.string.battery_alerts_add))
                }
            }

            if (uiState.alerts.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = stringResource(id = R.string.battery_alerts_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            items(items = uiState.alerts, key = { alert -> alert.id }) { alert ->
                BatteryAlertCard(
                    alert = alert,
                    onToggle = { enabled -> viewModel.toggle(alert, enabled) },
                    onEdit = { openEdit(alert) },
                    onDelete = { viewModel.deleteAlert(alert) },
                )
            }

            item(key = "note") {
                Text(
                    text = stringResource(id = R.string.battery_alerts_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (showEditor) {
        val kind = runCatching { BatteryAlertKind.valueOf(editingKind) }
            .getOrDefault(BatteryAlertKind.HIGH_LEVEL)
        val parsed = BatteryAlertMath.parseThreshold(kind, editingThreshold)
        AlertDialog(
            onDismissRequest = { showEditor = false },
            title = {
                Text(
                    text = stringResource(
                        id = if (editingId == null) {
                            R.string.battery_alerts_new_title
                        } else {
                            R.string.battery_alerts_edit_title
                        },
                    ),
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(id = R.string.battery_alerts_kind_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    BatteryAlertKind.entries.forEach { option ->
                        FilterChip(
                            selected = kind == option,
                            onClick = {
                                editingKind = option.name
                                editingThreshold = BatteryAlertMath.formatThreshold(
                                    option,
                                    BatteryAlertMath.defaultThreshold(option),
                                )
                            },
                            label = { Text(text = stringResource(id = option.labelRes())) },
                        )
                    }
                    OutlinedTextField(
                        value = editingThreshold,
                        onValueChange = { value ->
                            editingThreshold = value.filter { character ->
                                character.isDigit() || character == ',' || character == '.'
                            }
                        },
                        label = {
                            Text(
                                text = stringResource(
                                    id = if (kind == BatteryAlertKind.HIGH_TEMP) {
                                        R.string.battery_alerts_threshold_temp
                                    } else {
                                        R.string.battery_alerts_threshold_percent
                                    },
                                ),
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (editingThreshold.isNotBlank() && parsed == null) {
                        Text(
                            text = stringResource(
                                id = if (kind == BatteryAlertKind.HIGH_TEMP) {
                                    R.string.battery_alerts_range_temp
                                } else {
                                    R.string.battery_alerts_range_percent
                                },
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val threshold = parsed ?: return@TextButton
                        viewModel.saveAlert(kind, threshold, editingId)
                        showEditor = false
                    },
                    enabled = parsed != null,
                ) {
                    Text(text = stringResource(id = R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditor = false }) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun BatteryAlertCard(
    alert: BatteryAlert,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (alert.kind == BatteryAlertKind.HIGH_TEMP) {
                        Icons.Outlined.Thermostat
                    } else {
                        Icons.Outlined.BatteryAlert
                    },
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(id = alert.kind.labelRes()),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = if (alert.kind == BatteryAlertKind.HIGH_TEMP) {
                            stringResource(
                                id = R.string.battery_alerts_desc_temp,
                                BatteryAlertMath.formatThreshold(alert.kind, alert.threshold),
                            )
                        } else {
                            stringResource(
                                id = if (alert.kind == BatteryAlertKind.HIGH_LEVEL) {
                                    R.string.battery_alerts_desc_high
                                } else {
                                    R.string.battery_alerts_desc_low
                                },
                                BatteryAlertMath.formatThreshold(alert.kind, alert.threshold),
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = alert.enabled, onCheckedChange = onToggle)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onEdit) {
                    Text(text = stringResource(id = R.string.action_edit))
                }
                TextButton(onClick = onDelete) {
                    Text(text = stringResource(id = R.string.action_delete))
                }
            }
        }
    }
}

private fun BatteryAlertKind.labelRes(): Int = when (this) {
    BatteryAlertKind.HIGH_LEVEL -> R.string.battery_alerts_kind_high
    BatteryAlertKind.LOW_LEVEL -> R.string.battery_alerts_kind_low
    BatteryAlertKind.HIGH_TEMP -> R.string.battery_alerts_kind_temp
}
