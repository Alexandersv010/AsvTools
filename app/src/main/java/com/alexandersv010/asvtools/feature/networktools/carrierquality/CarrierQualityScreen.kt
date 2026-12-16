package com.alexandersv010.asvtools.feature.networktools.carrierquality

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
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
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import java.text.DateFormat
import java.util.Date
import java.util.Locale

/**
 * Calidad por operador y roaming.
 *
 * Mide latencia, jitter, pérdida y, si se pide, descarga; guarda cada muestra y
 * muestra el historial agrupado y ordenado por calidad.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CarrierQualityScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CarrierQualityViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LifecycleEventEffect(event = Lifecycle.Event.ON_START) {
        viewModel.refreshCarrier()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { viewModel.refreshCarrier() }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.carrier_title)) },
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
            item(key = "carrier-current") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = stringResource(id = R.string.carrier_current_title),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = uiState.carrier.operator,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = stringResource(
                                id = if (uiState.carrier.roaming) {
                                    R.string.carrier_roaming_yes
                                } else {
                                    R.string.carrier_roaming_no
                                },
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(
                                id = R.string.carrier_network_type,
                                uiState.carrier.networkType,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !uiState.hasPhonePermission) {
                item(key = "carrier-permission") {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        ),
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(
                                text = stringResource(id = R.string.carrier_permission_hint),
                                style = MaterialTheme.typography.bodySmall,
                            )
                            TextButton(
                                onClick = {
                                    permissionLauncher.launch(Manifest.permission.READ_PHONE_STATE)
                                },
                            ) {
                                Text(text = stringResource(id = R.string.carrier_permission_action))
                            }
                        }
                    }
                }
            }

            uiState.notice?.let { notice ->
                item(key = "carrier-notice") {
                    Banner(
                        text = stringResource(
                            id = when (notice) {
                                CarrierNotice.SAVED -> R.string.carrier_saved
                                CarrierNotice.FAILED -> R.string.carrier_failed
                                CarrierNotice.NO_NETWORK -> R.string.carrier_no_network
                                CarrierNotice.DELETED -> R.string.carrier_deleted
                            },
                        ),
                        isError = notice == CarrierNotice.NO_NETWORK || notice == CarrierNotice.FAILED,
                    )
                }
            }

            item(key = "carrier-form") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(id = R.string.carrier_download_toggle),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Text(
                                text = stringResource(id = R.string.carrier_download_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = uiState.includeDownload,
                            onCheckedChange = viewModel::setIncludeDownload,
                            enabled = !uiState.isMeasuring,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = viewModel::measure,
                            enabled = !uiState.isMeasuring,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(text = stringResource(id = R.string.carrier_measure))
                        }
                        OutlinedButton(
                            onClick = viewModel::cancelMeasure,
                            enabled = uiState.isMeasuring,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(text = stringResource(id = R.string.carrier_cancel))
                        }
                    }
                    if (uiState.isMeasuring) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text(
                            text = uiState.phase,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (uiState.groups.isEmpty()) {
                item(key = "carrier-empty") {
                    Text(
                        text = stringResource(id = R.string.carrier_empty),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                item(key = "carrier-ranking-title") {
                    Text(
                        text = stringResource(id = R.string.carrier_ranking_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                items(items = uiState.groups, key = { group -> group.key }) { group ->
                    GroupCard(
                        group = group,
                        isBest = group.key == CarrierQualityMath.best(uiState.groups)?.key,
                        onDelete = { viewModel.requestDeleteGroup(group) },
                    )
                }
                item(key = "carrier-chart") {
                    CarrierLatencyChart(groups = uiState.groups)
                }
                item(key = "carrier-delete-all") {
                    TextButton(onClick = viewModel::deleteAll) {
                        Text(text = stringResource(id = R.string.carrier_delete_all))
                    }
                }
            }
        }
    }

    uiState.deletingGroup?.let { group ->
        AlertDialog(
            onDismissRequest = viewModel::cancelDelete,
            title = { Text(text = stringResource(id = R.string.carrier_delete_title)) },
            text = {
                Text(
                    text = stringResource(
                        id = R.string.carrier_delete_text,
                        CarrierQualityMath.groupLabel(group.operator, group.roaming),
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmDeleteGroup) {
                    Text(text = stringResource(id = R.string.carrier_delete_action))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelDelete) {
                    Text(text = stringResource(id = R.string.carrier_cancel))
                }
            },
        )
    }
}

@Composable
private fun GroupCard(group: CarrierGroup, isBest: Boolean, onDelete: () -> Unit) {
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
                    text = CarrierQualityMath.groupLabel(group.operator, group.roaming),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = qualityLabel(group.quality),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = stringResource(
                    id = R.string.carrier_group_stats,
                    group.sampleCount,
                    group.medianLatencyMs,
                    group.meanJitterMs,
                    String.format(Locale.US, "%.1f", group.meanLossPercent),
                ),
                style = MaterialTheme.typography.labelSmall,
            )
            Text(
                text = stringResource(
                    id = R.string.carrier_group_download,
                    CarrierQualityMath.formatMbps(group.medianDownMbps),
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = DateFormat.getDateTimeInstance(
                    DateFormat.SHORT,
                    DateFormat.SHORT,
                    Locale.getDefault(),
                ).format(Date(group.lastAt)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TextButton(onClick = onDelete) {
                Text(text = stringResource(id = R.string.carrier_delete_action))
            }
        }
    }
}

@Composable
private fun qualityLabel(quality: CarrierQuality): String = stringResource(
    id = when (quality) {
        CarrierQuality.EXCELLENT -> R.string.carrier_quality_excellent
        CarrierQuality.GOOD -> R.string.carrier_quality_good
        CarrierQuality.FAIR -> R.string.carrier_quality_fair
        CarrierQuality.POOR -> R.string.carrier_quality_poor
    },
)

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
