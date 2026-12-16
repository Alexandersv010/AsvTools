package com.alexandersv010.asvtools.feature.networktools.traceroute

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
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
 * Traceroute y comprobación de MTU.
 *
 * El recorrido usa UDP con TTL: sin root Android no deja leer el origen del
 * ICMP de tiempo excedido, así que los saltos intermedios suelen salir como
 * «sin respuesta». El aviso del método está en la propia pantalla.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TracerouteScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TracerouteViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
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
                title = { Text(text = stringResource(id = R.string.traceroute_title)) },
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
            item(key = "trace-method") {
                TraceBanner(
                    text = stringResource(id = R.string.traceroute_method_body),
                    isError = false,
                )
            }

            item(key = "trace-form") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = uiState.destination,
                        onValueChange = viewModel::onDestinationChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(text = stringResource(id = R.string.traceroute_destination_label)) },
                        placeholder = { Text(text = stringResource(id = R.string.traceroute_destination_hint)) },
                        singleLine = true,
                        enabled = !uiState.isRunning,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Uri,
                            imeAction = ImeAction.Go,
                        ),
                    )
                    OutlinedTextField(
                        value = uiState.maxHopsText,
                        onValueChange = viewModel::onMaxHopsChange,
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(text = stringResource(id = R.string.traceroute_max_hops_label)) },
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
                            enabled = uiState.canStart,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(text = stringResource(id = R.string.traceroute_start))
                        }
                        OutlinedButton(
                            onClick = viewModel::cancel,
                            enabled = uiState.isRunning,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(text = stringResource(id = R.string.traceroute_cancel))
                        }
                    }
                }
            }

            if (uiState.isRunning) {
                item(key = "trace-progress") {
                    Column {
                        LinearProgressIndicator(
                            progress = {
                                TracerouteMath.progress(uiState.currentTtl, uiState.maxHops)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(
                                id = R.string.traceroute_progress,
                                uiState.currentTtl,
                                uiState.maxHops,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            uiState.error?.let { error ->
                item(key = "trace-error") {
                    TraceBanner(
                        text = stringResource(
                            id = when (error) {
                                TraceError.INVALID_HOST -> R.string.traceroute_error_invalid
                                TraceError.RESOLVE_FAILED -> R.string.traceroute_error_resolve
                                TraceError.ICMP_UNAVAILABLE -> R.string.traceroute_error_icmp
                            },
                        ),
                        isError = true,
                    )
                }
            }

            if (uiState.cancelled && !uiState.isRunning) {
                item(key = "trace-cancelled") {
                    TraceBanner(
                        text = stringResource(id = R.string.traceroute_cancelled),
                        isError = false,
                    )
                }
            }

            if (uiState.hops.isNotEmpty()) {
                item(key = "trace-hops-title") {
                    Text(
                        text = stringResource(id = R.string.traceroute_hops_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                items(items = uiState.hops, key = { hop -> hop.number }) { hop ->
                    HopRow(hop = hop)
                }
            }

            uiState.summary?.let { summary ->
                item(key = "trace-summary") {
                    TraceBanner(
                        text = stringResource(
                            id = when (summary.outcome) {
                                TraceOutcome.REACHED -> R.string.traceroute_summary_reached
                                TraceOutcome.LIMIT -> R.string.traceroute_summary_limit
                                TraceOutcome.NO_ANSWER -> R.string.traceroute_summary_none
                            },
                            summary.reachedHop ?: summary.hopCount,
                            summary.maxHops,
                        ),
                        isError = summary.outcome == TraceOutcome.NO_ANSWER,
                    )
                }
            }

            item(key = "trace-mtu") {
                MtuCard(
                    uiState = uiState,
                    onCheck = viewModel::checkMtu,
                )
            }
        }
    }
}

@Composable
private fun HopRow(hop: TracerouteHop) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${hop.number}.",
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(end = 12.dp),
            )
            Text(
                text = TracerouteMath.hopLabel(hop),
                style = MaterialTheme.typography.bodyMedium,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = TracerouteMath.formatLatency(hop.latencyMs),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MtuCard(uiState: TracerouteUiState, onCheck: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.traceroute_mtu_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(id = R.string.traceroute_mtu_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))

            uiState.mtu?.let { estimate ->
                Text(
                    text = stringResource(
                        id = R.string.traceroute_mtu_result,
                        TracerouteMath.mtuSummary(estimate),
                    ),
                    style = MaterialTheme.typography.titleSmall,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(id = R.string.traceroute_mtu_warning),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            uiState.mtuError?.let { error ->
                Text(
                    text = stringResource(
                        id = when (error) {
                            TraceError.INVALID_HOST -> R.string.traceroute_error_invalid
                            TraceError.RESOLVE_FAILED -> R.string.traceroute_error_resolve
                            TraceError.ICMP_UNAVAILABLE -> R.string.traceroute_error_icmp
                        },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = onCheck,
                enabled = !uiState.isCheckingMtu && !uiState.isRunning,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(
                        id = if (uiState.isCheckingMtu) {
                            R.string.traceroute_mtu_checking
                        } else {
                            R.string.traceroute_mtu_check
                        },
                    ),
                )
            }
        }
    }
}

@Composable
private fun TraceBanner(text: String, isError: Boolean, modifier: Modifier = Modifier) {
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
