package com.alexandersv010.asvtools.feature.networktools.wifirtt

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Settings
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupCard
import com.alexandersv010.asvtools.core.ui.components.SettingsHint
import com.alexandersv010.asvtools.core.ui.components.SettingsSwitchRow
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.permissions.AsvToolsPermissions
import com.alexandersv010.asvtools.core.permissions.rememberPermissionsRequest
import com.alexandersv010.asvtools.core.theme.Spacing

/**
 * Distancia al router con Wi-Fi RTT (802.11mc).
 *
 * Lista los puntos de acceso compatibles y muestra distancia, error estimado y
 * número de medidas. Si el móvil o los AP no lo soportan, lo explica y deja la
 * lista vacía; no se inventan distancias a partir de la señal.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WifiRttScreen(
    uiState: WifiRttUiState,
    onBack: () -> Unit,
    onSearch: () -> Unit,
    onPermissionChanged: () -> Unit,
    onShowDetailsChanged: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onCloseSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val permissions = rememberPermissionsRequest(permissions = AsvToolsPermissions.wifi)

    LaunchedEffect(permissions.allPermissionsGranted) {
        onPermissionChanged()
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.rtt_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(id = R.string.rtt_settings_title),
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
            contentPadding = PaddingValues(
                start = Spacing.lg,
                top = Spacing.sm,
                end = Spacing.lg,
                bottom = Spacing.xl,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            item(key = "rtt-intro") {
                Text(
                    text = stringResource(id = R.string.rtt_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            val unsupported = uiState.unsupported
            if (unsupported != null) {
                item(key = "rtt-unsupported") {
                    MessageCard(
                        title = stringResource(id = unsupported.titleRes()),
                        body = stringResource(id = unsupported.bodyRes()),
                    )
                }
            } else if (!permissions.allPermissionsGranted) {
                item(key = "rtt-permission") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(Spacing.lg)) {
                            Text(
                                text = stringResource(id = R.string.rtt_permission_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(modifier = Modifier.height(Spacing.xs))
                            Text(
                                text = stringResource(id = R.string.rtt_permission_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(Spacing.md))
                            Button(onClick = permissions.onRequestPermissions) {
                                Text(text = stringResource(id = R.string.rtt_permission_action))
                            }
                        }
                    }
                }
            } else {
                item(key = "rtt-actions") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(Spacing.lg)) {
                            if (uiState.isWorking) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp))
                                    Text(
                                        text = stringResource(
                                            id = if (uiState.isScanning) {
                                                R.string.rtt_searching
                                            } else {
                                                R.string.rtt_ranging
                                            },
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                                Spacer(modifier = Modifier.height(Spacing.sm))
                            }

                            uiState.message?.let { message ->
                                Text(
                                    text = stringResource(id = message.labelRes()),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                )
                                Spacer(modifier = Modifier.height(Spacing.sm))
                            }

                            Button(
                                onClick = onSearch,
                                enabled = !uiState.isWorking,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = stringResource(
                                        id = if (uiState.hasSearched) {
                                            R.string.rtt_repeat_action
                                        } else {
                                            R.string.rtt_search_action
                                        },
                                    ),
                                )
                            }
                        }
                    }
                }

                if (uiState.hasSearched && uiState.accessPoints.isNotEmpty()) {
                    item(key = "rtt-list-title") {
                        Text(
                            text = stringResource(
                                id = R.string.rtt_ap_list_title,
                                uiState.accessPoints.size,
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(top = Spacing.sm),
                        )
                    }

                    items(
                        items = uiState.accessPoints,
                        key = { accessPoint -> "rtt-ap-${accessPoint.bssid}" },
                    ) { accessPoint ->
                        val measurement = uiState.measurements.firstOrNull { item ->
                            item.bssid.equals(accessPoint.bssid, ignoreCase = true)
                        }
                        AccessPointResultCard(
                            accessPoint = accessPoint,
                            measurement = measurement,
                            isRanging = uiState.isRanging,
                            showDetails = uiState.showDetails,
                        )
                    }
                }
            }
        }
    }

    if (uiState.settingsOpen) {
        ModalBottomSheet(
            onDismissRequest = onCloseSettings,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = Spacing.lg, end = Spacing.lg, bottom = Spacing.xl),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Text(
                    text = stringResource(id = R.string.rtt_settings_title),
                    style = MaterialTheme.typography.titleLarge,
                )
                SettingsGroupCard {
                    SettingsSwitchRow(
                        title = stringResource(id = R.string.rtt_settings_details),
                        subtitle = stringResource(id = R.string.rtt_settings_details_body),
                        checked = uiState.showDetails,
                        onCheckedChange = onShowDetailsChanged,
                    )
                }
                SettingsHint(text = stringResource(id = R.string.rtt_settings_hint))
                Button(
                    onClick = onCloseSettings,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.rtt_settings_done))
                }
            }
        }
    }
}

@Composable
private fun AccessPointResultCard(
    accessPoint: RttAccessPoint,
    measurement: RttMeasurement?,
    isRanging: Boolean,
    showDetails: Boolean,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(Spacing.lg)) {
            Text(
                text = accessPoint.ssid ?: stringResource(id = R.string.rtt_hidden_ssid),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = accessPoint.bssid,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(Spacing.sm))

            when {
                measurement?.failure != null -> {
                    Text(
                        text = stringResource(id = measurement.failure.labelRes()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                measurement != null -> {
                    Text(
                        text = RttMath.formatDistance(measurement.distanceM),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = stringResource(
                            id = R.string.rtt_error_label,
                            RttMath.formatStdDev(measurement.stdDevM),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(modifier = Modifier.height(Spacing.xs))
                    Text(
                        text = stringResource(
                            id = R.string.rtt_measurements_label,
                            RttMath.formatMeasurements(
                                measurement.successfulMeasurements,
                                measurement.attemptedMeasurements,
                            ),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                isRanging -> {
                    Text(
                        text = stringResource(id = R.string.rtt_waiting_measurement),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                else -> {
                    Text(
                        text = stringResource(id = R.string.rtt_no_measurement),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (showDetails) {
                Spacer(modifier = Modifier.height(Spacing.sm))
                Text(
                    text = stringResource(id = R.string.rtt_frequency_label, accessPoint.frequencyMhz),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val rssi = measurement?.rssiDbm ?: accessPoint.levelDbm
                Text(
                    text = stringResource(id = R.string.rtt_rssi_label, rssi),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun MessageCard(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(Spacing.lg)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.error,
            )
            Spacer(modifier = Modifier.height(Spacing.xs))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun RttUnsupported.titleRes(): Int = when (this) {
    RttUnsupported.OLD_ANDROID -> R.string.rtt_unsupported_old_title
    RttUnsupported.NO_FEATURE -> R.string.rtt_unsupported_feature_title
    RttUnsupported.NO_SERVICE -> R.string.rtt_unsupported_service_title
    RttUnsupported.NO_PERMISSION -> R.string.rtt_permission_title
}

private fun RttUnsupported.bodyRes(): Int = when (this) {
    RttUnsupported.OLD_ANDROID -> R.string.rtt_unsupported_old_body
    RttUnsupported.NO_FEATURE -> R.string.rtt_unsupported_feature_body
    RttUnsupported.NO_SERVICE -> R.string.rtt_unsupported_service_body
    RttUnsupported.NO_PERMISSION -> R.string.rtt_permission_body
}

private fun RttMessage.labelRes(): Int = when (this) {
    RttMessage.NO_COMPATIBLE_APS -> R.string.rtt_no_aps_message
    RttMessage.SCAN_FAILED -> R.string.rtt_scan_failed
    RttMessage.RANGING_FAILED -> R.string.rtt_ranging_failed
}

private fun RttFailure.labelRes(): Int = when (this) {
    RttFailure.DOES_NOT_SUPPORT -> R.string.rtt_failed_not_supported
    RttFailure.FAILED -> R.string.rtt_failed_generic
}
