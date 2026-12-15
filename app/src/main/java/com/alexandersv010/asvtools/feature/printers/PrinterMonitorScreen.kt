package com.alexandersv010.asvtools.feature.printers

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Radius
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.theme.sectionAccent
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.core.ui.components.DataRow
import com.alexandersv010.asvtools.core.ui.components.EmptyState
import com.alexandersv010.asvtools.core.ui.components.Notice
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupCard
import com.alexandersv010.asvtools.core.ui.components.SettingsSwitchRow
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrinterMonitorScreen(
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PrinterMonitorViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var showPermissionDialog by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) viewModel.setWatching(true)
    }

    val notificationsGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED

    // La actualización periódica y la cámara solo funcionan con la pantalla abierta.
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> viewModel.onScreenStarted()
                Lifecycle.Event.ON_STOP -> viewModel.onScreenStopped()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            viewModel.onScreenStarted()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.onScreenStopped()
        }
    }

    LaunchedEffect(uiState.commandNotice) {
        if (uiState.commandNotice != null) {
            delay(4_000L)
            viewModel.clearCommandNotice()
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = uiState.printer?.name
                            ?: stringResource(id = R.string.printer_monitor_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    uiState.printer?.let { printer ->
                        IconButton(onClick = { onEdit(printer.id) }) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = stringResource(id = R.string.printer_monitor_edit),
                            )
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        if (uiState.missing) {
            EmptyState(
                text = stringResource(id = R.string.printer_list_not_found),
                modifier = Modifier.padding(innerPadding),
                actionLabel = stringResource(id = R.string.action_back),
                onAction = onBack,
            )
            return@Scaffold
        }
        val printer = uiState.printer
        if (printer == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = Spacing.lg,
                top = Spacing.sm,
                end = Spacing.lg,
                bottom = Spacing.xl,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            uiState.error?.let { failure ->
                item(key = "monitor-error") {
                    Notice(text = failureText(failure))
                }
            }
            if (uiState.commandError) {
                item(key = "monitor-command-error") {
                    Notice(text = stringResource(id = R.string.printer_monitor_command_failed))
                }
            }
            if (uiState.watchError) {
                item(key = "monitor-watch-error") {
                    Notice(text = stringResource(id = R.string.printer_monitor_watch_failed))
                }
            }
            uiState.commandNotice?.let { command ->
                item(key = "monitor-command-notice") {
                    Notice(text = commandNoticeText(command))
                }
            }
            item(key = "monitor-status") {
                StatusCard(uiState = uiState)
            }
            item(key = "monitor-temps") {
                TempsCard(snapshot = uiState.snapshot)
            }
            item(key = "monitor-controls") {
                ControlsCard(
                    uiState = uiState,
                    onPause = viewModel::pause,
                    onResume = viewModel::resume,
                    onCancel = viewModel::requestCancel,
                )
            }
            item(key = "monitor-refresh") {
                RefreshCard(
                    uiState = uiState,
                    onToggle = viewModel::setAutoRefresh,
                    onRefreshNow = viewModel::refreshNow,
                )
            }
            item(key = "monitor-watch") {
                SettingsGroupCard {
                    SettingsSwitchRow(
                        title = stringResource(id = R.string.printer_monitor_watch_title),
                        subtitle = stringResource(id = R.string.printer_monitor_watch_hint),
                        checked = uiState.isWatching,
                        onCheckedChange = { enabled ->
                            if (!enabled) {
                                viewModel.setWatching(false)
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !notificationsGranted
                            ) {
                                showPermissionDialog = true
                            } else {
                                viewModel.setWatching(true)
                            }
                        },
                    )
                }
            }
            item(key = "monitor-camera") {
                CameraCard(
                    camera = uiState.camera,
                    hasWebcam = printer.hasWebcam,
                    onRefresh = viewModel::refreshCamera,
                )
            }
        }

        if (uiState.showCancelDialog) {
            AlertDialog(
                onDismissRequest = viewModel::dismissCancel,
                title = { Text(text = stringResource(id = R.string.printer_monitor_cancel_title)) },
                text = { Text(text = stringResource(id = R.string.printer_monitor_cancel_body)) },
                confirmButton = {
                    TextButton(onClick = viewModel::confirmCancel) {
                        Text(text = stringResource(id = R.string.printer_monitor_cancel_confirm))
                    }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::dismissCancel) {
                        Text(text = stringResource(id = R.string.printer_monitor_cancel_keep))
                    }
                },
            )
        }

        if (showPermissionDialog) {
            AlertDialog(
                onDismissRequest = { showPermissionDialog = false },
                title = { Text(text = stringResource(id = R.string.printer_watch_permission_title)) },
                text = { Text(text = stringResource(id = R.string.printer_watch_permission_message)) },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showPermissionDialog = false
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        },
                    ) {
                        Text(text = stringResource(id = R.string.printer_watch_permission_allow))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showPermissionDialog = false }) {
                        Text(text = stringResource(id = R.string.printer_watch_permission_cancel))
                    }
                },
            )
        }
    }
}

@Composable
private fun failureText(failure: PrinterFailure): String = stringResource(
    id = when (failure) {
        PrinterFailure.INSECURE_HTTP -> R.string.printer_error_insecure_http
        PrinterFailure.TIMEOUT -> R.string.printer_error_timeout
        PrinterFailure.UNREACHABLE -> R.string.printer_error_unreachable
        PrinterFailure.TLS -> R.string.printer_error_tls
        PrinterFailure.UNAUTHORIZED -> R.string.printer_error_unauthorized
        PrinterFailure.INVALID_RESPONSE -> R.string.printer_error_invalid_response
        PrinterFailure.KEY_MISSING -> R.string.printer_error_key_missing
        PrinterFailure.KEY_UNREADABLE -> R.string.printer_error_key_unreadable
        PrinterFailure.COMMAND_FAILED -> R.string.printer_monitor_command_failed
    },
)

@Composable
private fun statusLabel(status: PrinterStatus): String = stringResource(
    id = when (status) {
        PrinterStatus.PRINTING -> R.string.printer_status_printing
        PrinterStatus.PAUSED -> R.string.printer_status_paused
        PrinterStatus.READY -> R.string.printer_status_ready
        PrinterStatus.ERROR -> R.string.printer_status_error
        PrinterStatus.UNKNOWN -> R.string.printer_status_unknown
    },
)

@Composable
private fun commandNoticeText(command: PrinterCommand): String = stringResource(
    id = when (command) {
        PrinterCommand.PAUSE -> R.string.printer_monitor_command_done_pause
        PrinterCommand.RESUME -> R.string.printer_monitor_command_done_resume
        PrinterCommand.CANCEL -> R.string.printer_monitor_command_done_cancel
    },
)

@Composable
private fun temperatureLine(actual: Double?, target: Double?): String {
    if (actual == null && target == null) return "—"
    return stringResource(
        id = R.string.printer_monitor_temp_value,
        PrinterFormat.temperature(actual),
        PrinterFormat.temperature(target),
    )
}

@Composable
private fun StatusCard(uiState: PrinterMonitorUiState) {
    val snapshot = uiState.snapshot
    val accent = sectionAccent(ToolId.PRINTERS)
    SettingsGroupCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg, vertical = Spacing.xs),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(id = R.string.printer_monitor_status_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                if (uiState.refreshing) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                    )
                }
            }
            if (snapshot == null) {
                Text(
                    text = stringResource(
                        id = if (uiState.error != null) {
                            R.string.printer_monitor_no_data
                        } else {
                            R.string.printer_monitor_loading
                        },
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = Spacing.sm),
                )
            } else {
                DataRow(
                    label = stringResource(id = R.string.printer_monitor_state),
                    value = statusLabel(snapshot.status),
                    modifier = Modifier.padding(top = Spacing.xs),
                )
                snapshot.fileName?.takeIf { it.isNotBlank() }?.let { file ->
                    DataRow(
                        label = stringResource(id = R.string.printer_monitor_file),
                        value = file,
                    )
                }
                snapshot.progress?.let { progress ->
                    DataRow(
                        label = stringResource(id = R.string.printer_monitor_progress),
                        value = PrinterFormat.progress(progress),
                    )
                    LinearProgressIndicator(
                        progress = { (progress / 100.0).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = Spacing.xs),
                        color = accent,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    )
                }
                DataRow(
                    label = stringResource(id = R.string.printer_monitor_remaining),
                    value = PrinterFormat.remaining(snapshot.remainingSeconds),
                )
                snapshot.stateMessage?.takeIf { it.isNotBlank() }?.let { message ->
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(vertical = Spacing.xs),
                    )
                }
                uiState.lastUpdatedAt?.let { at ->
                    Text(
                        text = stringResource(
                            id = R.string.printer_monitor_updated,
                            PrinterFormat.clockTime(at),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = Spacing.xs, bottom = Spacing.xs),
                    )
                }
            }
        }
    }
}

@Composable
private fun TempsCard(snapshot: PrinterSnapshot?) {
    SettingsGroupCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg, vertical = Spacing.xs),
        ) {
            Text(
                text = stringResource(id = R.string.printer_monitor_temps_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            DataRow(
                label = stringResource(id = R.string.printer_monitor_nozzle),
                value = temperatureLine(snapshot?.nozzleTemp, snapshot?.nozzleTarget),
                modifier = Modifier.padding(top = Spacing.xs),
            )
            DataRow(
                label = stringResource(id = R.string.printer_monitor_bed),
                value = temperatureLine(snapshot?.bedTemp, snapshot?.bedTarget),
            )
        }
    }
}

@Composable
private fun ControlsCard(
    uiState: PrinterMonitorUiState,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
) {
    val status = uiState.snapshot?.status
    val busy = uiState.commandInFlight != null
    val active = status == PrinterStatus.PRINTING || status == PrinterStatus.PAUSED
    SettingsGroupCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg, vertical = Spacing.xs),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Text(
                text = stringResource(id = R.string.printer_monitor_controls_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                FilledTonalButton(
                    onClick = onPause,
                    enabled = status == PrinterStatus.PRINTING && !busy,
                    modifier = Modifier.weight(1f),
                ) {
                    if (uiState.commandInFlight == PrinterCommand.PAUSE) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(imageVector = Icons.Outlined.Pause, contentDescription = null)
                    }
                    Spacer(modifier = Modifier.width(Spacing.xs))
                    Text(text = stringResource(id = R.string.printer_monitor_pause))
                }
                FilledTonalButton(
                    onClick = onResume,
                    enabled = status == PrinterStatus.PAUSED && !busy,
                    modifier = Modifier.weight(1f),
                ) {
                    if (uiState.commandInFlight == PrinterCommand.RESUME) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(imageVector = Icons.Outlined.PlayArrow, contentDescription = null)
                    }
                    Spacer(modifier = Modifier.width(Spacing.xs))
                    Text(text = stringResource(id = R.string.printer_monitor_resume))
                }
            }
            OutlinedButton(
                onClick = onCancel,
                enabled = active && !busy,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (uiState.commandInFlight == PrinterCommand.CANCEL) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(imageVector = Icons.Outlined.Cancel, contentDescription = null)
                }
                Spacer(modifier = Modifier.width(Spacing.xs))
                Text(text = stringResource(id = R.string.printer_monitor_cancel))
            }
            if (!active) {
                Text(
                    text = stringResource(id = R.string.printer_monitor_controls_unavailable),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = Spacing.xs),
                )
            }
        }
    }
}

@Composable
private fun RefreshCard(
    uiState: PrinterMonitorUiState,
    onToggle: (Boolean) -> Unit,
    onRefreshNow: () -> Unit,
) {
    SettingsGroupCard {
        SettingsSwitchRow(
            title = stringResource(id = R.string.printer_monitor_auto_refresh),
            subtitle = stringResource(
                id = R.string.printer_monitor_auto_refresh_hint,
                uiState.pollIntervalSeconds,
            ),
            checked = uiState.autoRefresh,
            onCheckedChange = onToggle,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg, vertical = Spacing.xs),
        ) {
            OutlinedButton(
                onClick = onRefreshNow,
                enabled = !uiState.refreshing,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (uiState.refreshing) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Icon(imageVector = Icons.Outlined.Refresh, contentDescription = null)
                }
                Spacer(modifier = Modifier.width(Spacing.xs))
                Text(text = stringResource(id = R.string.printer_monitor_refresh_now))
            }
        }
    }
}

@Composable
private fun CameraCard(
    camera: PrinterCameraState,
    hasWebcam: Boolean,
    onRefresh: () -> Unit,
) {
    SettingsGroupCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.lg, vertical = Spacing.xs),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Text(
                text = stringResource(id = R.string.printer_camera_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            if (!hasWebcam) {
                Text(
                    text = stringResource(id = R.string.printer_camera_none),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                return@Column
            }
            val frame = camera.frame
            if (frame != null) {
                Image(
                    bitmap = frame.asImageBitmap(),
                    contentDescription = stringResource(id = R.string.printer_camera_a11y),
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp, max = 360.dp)
                        .clip(RoundedCornerShape(Radius.small))
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                )
            } else if (camera.loading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(28.dp),
                            strokeWidth = 3.dp,
                        )
                        Spacer(modifier = Modifier.height(Spacing.sm))
                        Text(
                            text = stringResource(id = R.string.printer_camera_loading),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (camera.error) {
                Text(
                    text = stringResource(id = R.string.printer_camera_error),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (frame != null) {
                    Text(
                        text = stringResource(
                            id = if (camera.isStream) {
                                R.string.printer_camera_live
                            } else {
                                R.string.printer_camera_snapshot
                            },
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
                TextButton(onClick = onRefresh, enabled = !camera.loading) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(Spacing.xs))
                    Text(text = stringResource(id = R.string.printer_camera_refresh))
                }
            }
        }
    }
}
