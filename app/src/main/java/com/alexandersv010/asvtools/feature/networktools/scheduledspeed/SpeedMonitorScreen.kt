package com.alexandersv010.asvtools.feature.networktools.scheduledspeed

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.FreeValueField
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import java.util.Locale

/**
 * Monitor de velocidad programado.
 *
 * Crea pruebas cada X horas o una vez a una hora, con umbrales opcionales.
 * Activar, desactivar y borrar no pierden el historial. Las pruebas consumen
 * datos: la pantalla lo avisa.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeedMonitorScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SpeedMonitorViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleEventEffect(event = Lifecycle.Event.ON_START) {
        viewModel.refreshNotificationPermission()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { viewModel.refreshNotificationPermission() }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.speed_monitor_title)) },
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
            item(key = "monitor-hint") {
                Banner(text = stringResource(id = R.string.speed_monitor_hint), isError = false)
            }

            if (!uiState.notificationsAllowed) {
                item(key = "monitor-permission") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        ),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = stringResource(id = R.string.speed_monitor_permission_hint),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                TextButton(
                                    onClick = {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    },
                                ) {
                                    Text(text = stringResource(id = R.string.speed_monitor_permission_action))
                                }
                            }
                        }
                    }
                }
            }

            uiState.notice?.let { notice ->
                item(key = "monitor-notice") {
                    Banner(
                        text = stringResource(
                            id = when (notice) {
                                SpeedMonitorNotice.SAVED -> R.string.speed_monitor_saved
                                SpeedMonitorNotice.UPDATED -> R.string.speed_monitor_updated
                                SpeedMonitorNotice.DELETED -> R.string.speed_monitor_deleted
                                SpeedMonitorNotice.FAILED -> R.string.speed_monitor_failed_save
                            },
                        ),
                        isError = notice == SpeedMonitorNotice.FAILED,
                    )
                }
            }

            item(key = "monitor-add") {
                Button(
                    onClick = viewModel::openNew,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(imageVector = Icons.Outlined.Add, contentDescription = null)
                    Text(
                        text = stringResource(id = R.string.speed_monitor_add),
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }

            if (uiState.schedules.isEmpty()) {
                item(key = "monitor-empty") {
                    Text(
                        text = stringResource(id = R.string.speed_monitor_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            items(items = uiState.schedules, key = { schedule -> schedule.id }) { schedule ->
                ScheduleCard(
                    schedule = schedule,
                    onToggle = { enabled -> viewModel.toggle(schedule, enabled) },
                    onEdit = { viewModel.openEditor(schedule) },
                    onDelete = { viewModel.requestDelete(schedule) },
                )
            }

            if (uiState.results.isNotEmpty()) {
                item(key = "monitor-chart") {
                    SpeedScheduleChart(results = uiState.results)
                }
                item(key = "monitor-results-title") {
                    Text(
                        text = stringResource(id = R.string.speed_monitor_history_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                items(
                    items = uiState.results.take(30),
                    key = { result -> result.id },
                ) { result ->
                    ResultRow(result = result)
                }
            }
        }
    }

    val editing = uiState.editing
    if (uiState.showEditor && editing != null) {
        EditorDialog(
            schedule = editing,
            error = uiState.formError,
            onDismiss = viewModel::dismissEditor,
            onSave = viewModel::save,
        )
    }

    uiState.deleting?.let { schedule ->
        AlertDialog(
            onDismissRequest = viewModel::cancelDelete,
            title = { Text(text = stringResource(id = R.string.speed_monitor_delete_title)) },
            text = {
                Text(
                    text = stringResource(id = R.string.speed_monitor_delete_text, schedule.label),
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmDelete) {
                    Text(text = stringResource(id = R.string.speed_monitor_delete_action))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelDelete) {
                    Text(text = stringResource(id = R.string.speed_monitor_cancel))
                }
            },
        )
    }
}

@Composable
private fun ScheduleCard(
    schedule: SpeedSchedule,
    onToggle: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(text = schedule.label, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = SpeedScheduleMath.describe(
                            schedule.mode,
                            schedule.intervalHours,
                            schedule.hour,
                            schedule.minute,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = schedule.enabled, onCheckedChange = onToggle)
            }
            Text(
                text = thresholdsText(schedule.thresholds),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onEdit) {
                    Text(text = stringResource(id = R.string.speed_monitor_edit))
                }
                TextButton(onClick = onDelete) {
                    Text(text = stringResource(id = R.string.speed_monitor_delete_action))
                }
            }
        }
    }
}

@Composable
private fun thresholdsText(thresholds: SpeedThresholds): String {
    if (thresholds.isEmpty) return stringResource(id = R.string.speed_monitor_no_thresholds)
    return listOfNotNull(
        thresholds.downloadMbps?.let { value ->
            stringResource(id = R.string.speed_monitor_threshold_download, value)
        },
        thresholds.uploadMbps?.let { value ->
            stringResource(id = R.string.speed_monitor_threshold_upload, value)
        },
        thresholds.pingMs?.let { value ->
            stringResource(id = R.string.speed_monitor_threshold_ping, value)
        },
    ).joinToString(" · ")
}

@Composable
private fun ResultRow(result: SpeedScheduleResult) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (result.failed || result.thresholdCrossed) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
        ),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = result.scheduleName, style = MaterialTheme.typography.bodyMedium)
            Text(
                text = java.text.DateFormat.getDateTimeInstance(
                    java.text.DateFormat.SHORT,
                    java.text.DateFormat.SHORT,
                    Locale.getDefault(),
                ).format(java.util.Date(result.timestamp)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (result.failed) {
                Text(
                    text = stringResource(
                        id = R.string.speed_monitor_result_failed,
                        result.errorText.orEmpty(),
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error,
                )
            } else {
                Text(
                    text = "↓ %.2f Mbps · ↑ %.2f Mbps · %d ms".format(
                        Locale.US,
                        result.downloadMbps,
                        result.uploadMbps,
                        result.pingMs,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                )
                result.thresholdText?.let { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

@Composable
private fun EditorDialog(
    schedule: SpeedSchedule,
    error: ScheduleValidation?,
    onDismiss: () -> Unit,
    onSave: (
        String,
        ScheduleMode,
        Int,
        String,
        String,
        String,
        String,
        String,
    ) -> Unit,
) {
    var label by rememberSaveable(schedule.id) { mutableStateOf(schedule.label) }
    var mode by rememberSaveable(schedule.id) { mutableStateOf(schedule.mode.name) }
    var interval by rememberSaveable(schedule.id) { mutableStateOf(schedule.intervalHours) }
    var intervalText by rememberSaveable(schedule.id) {
        mutableStateOf(schedule.intervalHours.toString())
    }
    var hour by rememberSaveable(schedule.id) { mutableStateOf(schedule.hour.toString()) }
    var minute by rememberSaveable(schedule.id) { mutableStateOf(schedule.minute.toString()) }
    var download by rememberSaveable(schedule.id) {
        mutableStateOf(schedule.thresholds.downloadMbps?.toString().orEmpty())
    }
    var upload by rememberSaveable(schedule.id) {
        mutableStateOf(schedule.thresholds.uploadMbps?.toString().orEmpty())
    }
    var ping by rememberSaveable(schedule.id) {
        mutableStateOf(schedule.thresholds.pingMs?.toString().orEmpty())
    }
    val currentMode = if (mode == ScheduleMode.ONCE.name) ScheduleMode.ONCE else ScheduleMode.INTERVAL

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(
                    id = if (schedule.id == 0L) {
                        R.string.speed_monitor_new_title
                    } else {
                        R.string.speed_monitor_edit_title
                    },
                ),
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { value -> label = value },
                    label = { Text(text = stringResource(id = R.string.speed_monitor_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = currentMode == ScheduleMode.INTERVAL,
                        onClick = { mode = ScheduleMode.INTERVAL.name },
                        label = { Text(text = stringResource(id = R.string.speed_monitor_mode_interval)) },
                    )
                    FilterChip(
                        selected = currentMode == ScheduleMode.ONCE,
                        onClick = { mode = ScheduleMode.ONCE.name },
                        label = { Text(text = stringResource(id = R.string.speed_monitor_mode_once)) },
                    )
                }

                if (currentMode == ScheduleMode.INTERVAL) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SpeedScheduleMath.INTERVAL_OPTIONS.forEach { option ->
                            FilterChip(
                                selected = interval == option &&
                                    SpeedScheduleMath.parseIntervalHours(intervalText) == option,
                                onClick = {
                                    interval = option
                                    intervalText = option.toString()
                                },
                                label = { Text(text = "$option h") },
                            )
                        }
                    }
                    FreeValueField(
                        value = intervalText,
                        onValueChange = { text ->
                            intervalText = text
                            SpeedScheduleMath.parseIntervalHours(text)?.let { parsed ->
                                interval = parsed
                            }
                        },
                        label = stringResource(id = R.string.free_speed_interval_label),
                        errorText = if (
                            intervalText.isNotBlank() &&
                            SpeedScheduleMath.parseIntervalHours(intervalText) == null
                        ) {
                            stringResource(
                                id = R.string.free_value_integer_range,
                                SpeedScheduleMath.MIN_INTERVAL_HOURS,
                                SpeedScheduleMath.MAX_INTERVAL_HOURS,
                            )
                        } else {
                            null
                        },
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = hour,
                            onValueChange = { value -> hour = value.filter { char -> char.isDigit() } },
                            label = { Text(text = stringResource(id = R.string.speed_monitor_hour)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedTextField(
                            value = minute,
                            onValueChange = { value -> minute = value.filter { char -> char.isDigit() } },
                            label = { Text(text = stringResource(id = R.string.speed_monitor_minute)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Text(
                    text = stringResource(id = R.string.speed_monitor_thresholds_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedTextField(
                    value = download,
                    onValueChange = { value ->
                        download = value.filter { char -> char.isDigit() || char == '.' || char == ',' }
                    },
                    label = { Text(text = stringResource(id = R.string.speed_monitor_threshold_download_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = upload,
                    onValueChange = { value ->
                        upload = value.filter { char -> char.isDigit() || char == '.' || char == ',' }
                    },
                    label = { Text(text = stringResource(id = R.string.speed_monitor_threshold_upload_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = ping,
                    onValueChange = { value -> ping = value.filter { char -> char.isDigit() } },
                    label = { Text(text = stringResource(id = R.string.speed_monitor_threshold_ping_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (error != null) {
                    Text(
                        text = stringResource(
                            id = when (error) {
                                ScheduleValidation.INTERVAL -> R.string.speed_monitor_error_interval
                                ScheduleValidation.HOUR -> R.string.speed_monitor_error_hour
                                ScheduleValidation.DOWNLOAD_THRESHOLD -> R.string.speed_monitor_error_download
                                ScheduleValidation.UPLOAD_THRESHOLD -> R.string.speed_monitor_error_upload
                                ScheduleValidation.PING_THRESHOLD -> R.string.speed_monitor_error_ping
                                ScheduleValidation.OK -> R.string.speed_monitor_saved
                            },
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            val parsedInterval = SpeedScheduleMath.parseIntervalHours(intervalText)
            TextButton(
                onClick = {
                    onSave(
                        label,
                        currentMode,
                        parsedInterval ?: interval,
                        hour,
                        minute,
                        download,
                        upload,
                        ping,
                    )
                },
                enabled = currentMode != ScheduleMode.INTERVAL || parsedInterval != null,
            ) {
                Text(text = stringResource(id = R.string.speed_monitor_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.speed_monitor_cancel))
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
