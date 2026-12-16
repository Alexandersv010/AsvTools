package com.alexandersv010.asvtools.feature.networktools.selfports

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
 * Puertos del propio móvil.
 *
 * Escanea 127.0.0.1 y las IPv4 locales sobre los puertos comunes y el rango
 * elegido. Solo el propio dispositivo; se para al cancelar o al salir.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SelfPortsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SelfPortsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LifecycleEventEffect(event = Lifecycle.Event.ON_START) {
        viewModel.refreshTargets()
    }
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
                title = { Text(text = stringResource(id = R.string.self_ports_title)) },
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
            item(key = "self-hint") {
                Banner(text = stringResource(id = R.string.self_ports_hint), isError = false)
            }

            uiState.error?.let { error ->
                item(key = "self-error") {
                    Banner(
                        text = stringResource(
                            id = when (error) {
                                SelfPortsError.RANGE -> R.string.self_ports_error_range
                                SelfPortsError.NO_TARGETS -> R.string.self_ports_error_targets
                            },
                        ),
                        isError = true,
                    )
                }
            }

            if (uiState.cancelled && !uiState.isScanning) {
                item(key = "self-cancelled") {
                    Banner(text = stringResource(id = R.string.self_ports_cancelled), isError = false)
                }
            }

            item(key = "self-form") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = uiState.rangeText,
                        onValueChange = viewModel::onRangeChange,
                        label = { Text(text = stringResource(id = R.string.self_ports_range)) },
                        singleLine = true,
                        enabled = !uiState.isScanning,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Done,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = viewModel::start,
                            enabled = !uiState.isScanning,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(text = stringResource(id = R.string.self_ports_start))
                        }
                        OutlinedButton(
                            onClick = viewModel::cancel,
                            enabled = uiState.isScanning,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(text = stringResource(id = R.string.self_ports_cancel))
                        }
                    }
                }
            }

            if (uiState.targets.isNotEmpty()) {
                item(key = "self-targets") {
                    Text(
                        text = stringResource(
                            id = R.string.self_ports_targets,
                            uiState.targets.joinToString(" · ") { target ->
                                "${target.address} (${target.interfaceLabel})"
                            },
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontFamily = FontFamily.Monospace,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (uiState.isScanning) {
                item(key = "self-progress") {
                    Column {
                        LinearProgressIndicator(
                            progress = {
                                SelfPortsMath.progress(uiState.completed, uiState.total)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(
                                id = R.string.self_ports_progress,
                                uiState.completed,
                                uiState.total,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (!uiState.isScanning && uiState.total > 0 && uiState.openPorts.isEmpty()) {
                item(key = "self-none") {
                    Text(
                        text = stringResource(id = R.string.self_ports_none),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (uiState.openPorts.isNotEmpty()) {
                item(key = "self-open-title") {
                    Text(
                        text = stringResource(
                            id = R.string.self_ports_open_title,
                            uiState.openPorts.size,
                        ),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                items(
                    items = uiState.openPorts,
                    key = { item -> item.address + ":" + item.port },
                ) { item ->
                    OpenPortRow(item = item)
                }
            }
        }
    }
}

@Composable
private fun OpenPortRow(item: OpenSelfPort) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${item.address}:${item.port}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.weight(1f),
                )
                Text(text = item.service, style = MaterialTheme.typography.labelMedium)
            }
            Text(
                text = stringResource(id = R.string.self_ports_interface, item.interfaceLabel),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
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
