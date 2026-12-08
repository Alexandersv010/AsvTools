package com.alexandersv010.asvtools.feature.compass.route

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.permissions.PermissionsExplanationDialog
import com.alexandersv010.asvtools.core.permissions.rememberPermissionsRequest
import com.alexandersv010.asvtools.feature.compass.route.ui.RouteMap
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Rastreador de ruta.
 *
 * La grabación la lleva el servicio en primer plano; esta pantalla solo pinta
 * el estado compartido, pide permisos en contexto y permite iniciar, pausar,
 * reanudar o terminar. El mapa usa osmdroid con teselas Mapnik y atribución
 * visible a OpenStreetMap.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RouteTrackerScreen(
    uiState: RouteTrackingState,
    settings: RouteSettingsUiState,
    onBack: () -> Unit,
    onOpenHistory: () -> Unit,
    onStart: (String) -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onFinish: () -> Unit,
    onDismissError: () -> Unit,
    onFilterChanged: (Boolean) -> Unit,
    onSnapChanged: (Boolean) -> Unit,
    onEndpointChanged: (String) -> Unit,
    onApiKeyChanged: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val permissions = rememberPermissionsRequest(
        permissions = listOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ),
    )
    val fineGranted = hasPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
    val coarseGranted = hasPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION)
    val hasLocationPermission = fineGranted || coarseGranted
    var notificationsGranted by remember { mutableStateOf(notificationsGranted(context)) }
    var locationEnabled by remember { mutableStateOf(isLocationEnabled(context)) }
    var showPermissionExplanation by rememberSaveable { mutableStateOf(false) }
    var showNotificationDialog by rememberSaveable { mutableStateOf(false) }
    var showFinishDialog by rememberSaveable { mutableStateOf(false) }
    var pendingStart by rememberSaveable { mutableStateOf(false) }
    var centerRequest by rememberSaveable { mutableIntStateOf(0) }
    var routeName by rememberSaveable {
        mutableStateOf(defaultRouteName(System.currentTimeMillis()))
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        notificationsGranted = granted
        if (pendingStart) {
            pendingStart = false
            onStart(routeName)
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        notificationsGranted = notificationsGranted(context)
        locationEnabled = isLocationEnabled(context)
    }

    val startAction: () -> Unit = {
        when {
            !hasLocationPermission -> showPermissionExplanation = true
            !locationEnabled -> openLocationSettings(context)
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !notificationsGranted -> {
                pendingStart = true
                showNotificationDialog = true
            }

            else -> onStart(routeName)
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.route_tracker_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenHistory) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = stringResource(id = R.string.route_history_action),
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
            item(key = "route-intro") {
                Text(
                    text = stringResource(id = R.string.route_tracker_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (!hasLocationPermission) {
                item(key = "route-permission") {
                    RoutePermissionCard(
                        onRequest = { showPermissionExplanation = true },
                        onOpenSettings = { openAppSettings(context) },
                    )
                }
            } else if (!locationEnabled) {
                item(key = "route-location-disabled") {
                    RouteActionCard(
                        title = stringResource(id = R.string.route_location_disabled_title),
                        body = stringResource(id = R.string.route_location_disabled_body),
                        action = stringResource(id = R.string.route_location_disabled_action),
                        onAction = { openLocationSettings(context) },
                    )
                }
            }

            if (hasLocationPermission && coarseGranted && !fineGranted) {
                item(key = "route-approximate") {
                    RouteWarningCard(
                        text = stringResource(id = R.string.route_approximate_warning),
                    )
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !notificationsGranted && hasLocationPermission
            ) {
                item(key = "route-notification") {
                    RouteWarningCard(
                        text = stringResource(id = R.string.route_notification_missing),
                    )
                }
            }

            item(key = "route-map") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                        .clip(RoundedCornerShape(20.dp)),
                ) {
                    RouteMap(
                        points = uiState.points.map { point ->
                            RouteMapPoint(point.latitude, point.longitude)
                        },
                        current = uiState.currentPoint,
                        centerRequest = centerRequest,
                        fitPoints = (uiState.isRecovered || uiState.status == RouteTrackingStatus.FINISHED) &&
                            uiState.points.isNotEmpty(),
                        modifier = Modifier.fillMaxSize(),
                    )
                    FilledIconButton(
                        onClick = { centerRequest++ },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MyLocation,
                            contentDescription = stringResource(id = R.string.route_center_map),
                        )
                    }
                }
            }

            if (uiState.canStartNew) {
                item(key = "route-name") {
                    OutlinedTextField(
                        value = routeName,
                        onValueChange = { value -> routeName = value.take(60) },
                        label = { Text(text = stringResource(id = R.string.route_name_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            item(key = "route-controls") {
                RouteControlCard(
                    uiState = uiState,
                    canStart = hasLocationPermission && locationEnabled,
                    onStart = startAction,
                    onPause = onPause,
                    onResume = onResume,
                    onFinish = { showFinishDialog = true },
                )
            }

            item(key = "route-settings") {
                RouteSettingsCard(
                    settings = settings,
                    onFilterChanged = onFilterChanged,
                    onSnapChanged = onSnapChanged,
                    onEndpointChanged = onEndpointChanged,
                    onApiKeyChanged = onApiKeyChanged,
                )
            }

            if (uiState.isRestoring) {
                item(key = "route-restoring") {
                    Column {
                        Text(
                            text = stringResource(id = R.string.route_restoring),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }
                }
            }

            if (uiState.isRecovered && uiState.isActive) {
                item(key = "route-recovered") {
                    RouteInfoCard(
                        title = stringResource(id = R.string.route_recovered_title),
                        body = stringResource(id = R.string.route_recovered_body),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    )
                }
            }

            if (uiState.isSignalLost) {
                item(key = "route-signal-lost") {
                    RouteWarningCard(
                        text = stringResource(id = R.string.route_signal_lost),
                        isError = true,
                    )
                }
            }

            if (uiState.isAccuracyPoor) {
                item(key = "route-accuracy-warning") {
                    RouteWarningCard(
                        text = stringResource(
                            id = R.string.route_accuracy_warning,
                            formatRouteAccuracy(uiState.accuracyMeters),
                        ),
                        isError = true,
                    )
                }
            }

            item(key = "route-stats") {
                RouteStatsCard(uiState = uiState)
            }

            if (uiState.status == RouteTrackingStatus.FINISHED) {
                item(key = "route-finished") {
                    RouteInfoCard(
                        title = stringResource(id = R.string.route_finished_title),
                        body = stringResource(id = R.string.route_finished_body),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                    )
                }
            }

            uiState.error?.let { error ->
                item(key = "route-error") {
                    RouteErrorCard(
                        error = error,
                        onDismiss = onDismissError,
                    )
                }
            }

            item(key = "route-note") {
                Text(
                    text = stringResource(id = R.string.route_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (showPermissionExplanation) {
        PermissionsExplanationDialog(
            titleRes = R.string.route_permission_title,
            messageRes = R.string.route_permission_message,
            onConfirm = {
                showPermissionExplanation = false
                permissions.onRequestPermissions()
            },
            onDismiss = { showPermissionExplanation = false },
        )
    }

    if (showNotificationDialog) {
        AlertDialog(
            onDismissRequest = {
                showNotificationDialog = false
                pendingStart = false
            },
            title = {
                Text(text = stringResource(id = R.string.route_notification_permission_title))
            },
            text = {
                Text(text = stringResource(id = R.string.route_notification_permission_message))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showNotificationDialog = false
                        notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    },
                ) {
                    Text(
                        text = stringResource(
                            id = R.string.route_notification_permission_allow,
                        ),
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showNotificationDialog = false
                        pendingStart = false
                        onStart(routeName)
                    },
                ) {
                    Text(
                        text = stringResource(
                            id = R.string.route_notification_permission_skip,
                        ),
                    )
                }
            },
        )
    }

    if (showFinishDialog) {
        AlertDialog(
            onDismissRequest = { showFinishDialog = false },
            title = { Text(text = stringResource(id = R.string.route_finish_title)) },
            text = { Text(text = stringResource(id = R.string.route_finish_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showFinishDialog = false
                        onFinish()
                    },
                ) {
                    Text(text = stringResource(id = R.string.route_finish_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showFinishDialog = false }) {
                    Text(text = stringResource(id = R.string.route_cancel))
                }
            },
        )
    }
}

@Composable
private fun RouteControlCard(
    uiState: RouteTrackingState,
    canStart: Boolean,
    onStart: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onFinish: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when (uiState.status) {
                            RouteTrackingStatus.IDLE -> {
                                stringResource(id = R.string.route_status_idle)
                            }

                            RouteTrackingStatus.RECORDING -> {
                                stringResource(id = R.string.route_status_recording)
                            }

                            RouteTrackingStatus.PAUSED -> {
                                stringResource(id = R.string.route_status_paused)
                            }

                            RouteTrackingStatus.FINISHED -> {
                                stringResource(id = R.string.route_status_finished)
                            }
                        },
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = if (uiState.routeName.isNotBlank()) {
                            uiState.routeName
                        } else {
                            stringResource(id = R.string.route_no_name)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Button(
                    onClick = when (uiState.status) {
                        RouteTrackingStatus.RECORDING -> onPause
                        RouteTrackingStatus.PAUSED -> onResume
                        else -> onStart
                    },
                    enabled = when (uiState.status) {
                        RouteTrackingStatus.RECORDING, RouteTrackingStatus.PAUSED -> true
                        else -> canStart && !uiState.isRestoring
                    },
                ) {
                    Icon(
                        imageVector = when (uiState.status) {
                            RouteTrackingStatus.RECORDING -> Icons.Outlined.Pause
                            else -> Icons.Outlined.PlayArrow
                        },
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when (uiState.status) {
                            RouteTrackingStatus.RECORDING -> {
                                stringResource(id = R.string.route_pause)
                            }

                            RouteTrackingStatus.PAUSED -> {
                                stringResource(id = R.string.route_resume)
                            }

                            else -> stringResource(id = R.string.route_start)
                        },
                    )
                }
            }

            if (uiState.isActive) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onFinish,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Stop,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(id = R.string.route_finish))
                }
            }

            if (!uiState.isActive && uiState.status == RouteTrackingStatus.FINISHED) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(id = R.string.route_start_new_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/**
 * Ajustes de grabación: filtro de señal y snap a vías.
 *
 * El snap está apagado por defecto y su aviso deja claro que envía los puntos
 * a un servidor público y necesita conexión. Aquí solo se guardan las
 * preferencias: no se lanza ninguna petición ni trabajo en segundo plano.
 */
@Composable
private fun RouteSettingsCard(
    settings: RouteSettingsUiState,
    onFilterChanged: (Boolean) -> Unit,
    onSnapChanged: (Boolean) -> Unit,
    onEndpointChanged: (String) -> Unit,
    onApiKeyChanged: (String) -> Unit,
) {
    var endpointDraft by rememberSaveable { mutableStateOf(settings.valhallaEndpoint) }
    var apiKeyDraft by rememberSaveable { mutableStateOf(settings.valhallaApiKey) }

    // Solo se refrescan cuando el ajuste guardado cambia (carga o "Guardar").
    LaunchedEffect(settings.valhallaEndpoint) {
        endpointDraft = settings.valhallaEndpoint
    }
    LaunchedEffect(settings.valhallaApiKey) {
        apiKeyDraft = settings.valhallaApiKey
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.route_settings_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(id = R.string.route_settings_filter_title),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = stringResource(id = R.string.route_settings_filter_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = settings.filterEnabled,
                    onCheckedChange = onFilterChanged,
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(id = R.string.route_settings_snap_title),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(
                        text = stringResource(id = R.string.route_settings_snap_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = settings.snapToRoadsEnabled,
                    onCheckedChange = onSnapChanged,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (settings.snapToRoadsEnabled) {
                    stringResource(id = R.string.route_settings_snap_enabled_warning)
                } else {
                    stringResource(id = R.string.route_settings_snap_disabled_note)
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (settings.snapToRoadsEnabled) {
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = endpointDraft,
                    onValueChange = { value -> endpointDraft = value.take(300) },
                    label = { Text(text = stringResource(id = R.string.route_settings_endpoint_label)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = apiKeyDraft,
                    onValueChange = { value -> apiKeyDraft = value.take(200) },
                    label = { Text(text = stringResource(id = R.string.route_settings_api_key_label)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        onEndpointChanged(endpointDraft)
                        onApiKeyChanged(apiKeyDraft)
                    },
                ) {
                    Text(text = stringResource(id = R.string.route_settings_save))
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(id = R.string.route_settings_snap_privacy),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun RouteStatsCard(uiState: RouteTrackingState) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.route_live_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RouteMetric(
                    label = stringResource(id = R.string.route_metric_distance),
                    value = formatRouteDistance(uiState.distanceMeters),
                    modifier = Modifier.weight(1f),
                )
                RouteMetric(
                    label = stringResource(id = R.string.route_metric_duration),
                    value = formatRouteDuration(uiState.durationMs),
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RouteMetric(
                    label = stringResource(id = R.string.route_metric_pace),
                    value = formatRoutePace(uiState.averageSpeedMps),
                    modifier = Modifier.weight(1f),
                )
                RouteMetric(
                    label = stringResource(id = R.string.route_metric_speed),
                    value = formatRouteSpeed(uiState.currentSpeedMps),
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RouteMetric(
                    label = stringResource(id = R.string.route_metric_altitude),
                    value = formatRouteAltitude(uiState.altitudeMeters),
                    modifier = Modifier.weight(1f),
                )
                RouteMetric(
                    label = stringResource(id = R.string.route_metric_accuracy),
                    value = formatRouteAccuracy(uiState.accuracyMeters),
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            RouteMetric(
                label = stringResource(id = R.string.route_metric_points),
                value = uiState.pointCount.toString(),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(
                    id = R.string.route_summary_extra,
                    formatRouteDistance(uiState.distanceMeters),
                    formatRouteElevation(uiState.elevationGainMeters),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RouteMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .background(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun RoutePermissionCard(
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.route_permission_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(id = R.string.route_permission_message),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onRequest) {
                    Text(text = stringResource(id = R.string.route_permission_allow))
                }
                OutlinedButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(id = R.string.route_open_settings))
                }
            }
        }
    }
}

@Composable
private fun RouteActionCard(
    title: String,
    body: String,
    action: String,
    onAction: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(onClick = onAction) {
                Text(text = action)
            }
        }
    }
}

@Composable
private fun RouteWarningCard(
    text: String,
    isError: Boolean = false,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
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
            modifier = Modifier.padding(14.dp),
            style = MaterialTheme.typography.bodySmall,
            color = if (isError) {
                MaterialTheme.colorScheme.onErrorContainer
            } else {
                MaterialTheme.colorScheme.onSecondaryContainer
            },
        )
    }
}

@Composable
private fun RouteInfoCard(
    title: String,
    body: String,
    containerColor: Color,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = body, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun RouteErrorCard(
    error: RouteRecordingError,
    onDismiss: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = when (error) {
                    RouteRecordingError.PERMISSION -> {
                        stringResource(id = R.string.route_error_permission)
                    }

                    RouteRecordingError.LOCATION_DISABLED -> {
                        stringResource(id = R.string.route_error_location_disabled)
                    }

                    RouteRecordingError.START_FAILED -> {
                        stringResource(id = R.string.route_error_start_failed)
                    }

                    RouteRecordingError.SAVE_FAILED -> {
                        stringResource(id = R.string.route_error_save_failed)
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.route_dismiss))
            }
        }
    }
}

private fun hasPermission(context: Context, permission: String): Boolean =
    ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

private fun notificationsGranted(context: Context): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        hasPermission(context, Manifest.permission.POST_NOTIFICATIONS)

private fun isLocationEnabled(context: Context): Boolean {
    val manager = context.getSystemService(LocationManager::class.java) ?: return false
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        manager.isLocationEnabled
    } else {
        @Suppress("DEPRECATION")
        manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }
}

private fun openLocationSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

private fun openAppSettings(context: Context) {
    runCatching {
        context.startActivity(
            Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${context.packageName}"),
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}
