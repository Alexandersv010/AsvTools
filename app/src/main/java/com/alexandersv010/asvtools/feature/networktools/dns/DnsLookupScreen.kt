package com.alexandersv010.asvtools.feature.networktools.dns

import android.content.ClipData
import android.content.ClipboardManager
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import kotlinx.coroutines.launch

/**
 * Consultas DNS y propagación.
 *
 * La consulta muestra los registros con TTL y tiempo de respuesta; la
 * propagación compara los valores de Cloudflare, Google, Quad9, OpenDNS y el
 * DNS de la red, con texto y color en cada fila.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DnsLookupScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DnsLookupViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val copiedText = stringResource(id = R.string.dns_lookup_copied)

    fun copy(text: String) {
        val clipboard = context.getSystemService(ClipboardManager::class.java)
        clipboard?.setPrimaryClip(ClipData.newPlainText("DNS", text))
        scope.launch { snackbar.showSnackbar(copiedText) }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.dns_lookup_title)) },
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
            item(key = "dns-form") {
                DnsForm(
                    name = uiState.name,
                    type = uiState.type,
                    isRunning = uiState.isRunning,
                    onNameChange = viewModel::onNameChange,
                    onTypeSelected = viewModel::onTypeSelected,
                    onQuery = viewModel::query,
                    onPropagate = viewModel::propagate,
                )
            }

            if (uiState.isRunning) {
                item(key = "dns-progress") {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }

            uiState.error?.let { error ->
                item(key = "dns-error") {
                    DnsBanner(
                        text = stringResource(
                            id = when (error) {
                                DnsLookupErrorKind.INVALID_NAME -> R.string.dns_lookup_error_invalid
                                DnsLookupErrorKind.NO_TARGETS -> R.string.dns_lookup_error_no_targets
                            },
                        ),
                        isError = true,
                    )
                }
            }

            val result = uiState.result
            if (uiState.mode == DnsMode.QUERY && result != null) {
                item(key = "dns-result") {
                    QueryResultCard(
                        result = result,
                        type = uiState.type,
                        onCopy = {
                            viewModel.buildCopyText()?.let { text -> copy(text) }
                        },
                    )
                }
            }

            val propagation = uiState.propagation
            if (uiState.mode == DnsMode.PROPAGATION && propagation != null) {
                item(key = "dns-propagation") {
                    PropagationCard(summary = propagation)
                }
            }

            item(key = "dns-note") {
                Text(
                    text = stringResource(id = R.string.dns_lookup_note),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DnsForm(
    name: String,
    type: DnsQueryType,
    isRunning: Boolean,
    onNameChange: (String) -> Unit,
    onTypeSelected: (DnsQueryType) -> Unit,
    onQuery: () -> Unit,
    onPropagate: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = name,
            onValueChange = onNameChange,
            modifier = Modifier.fillMaxWidth(),
            label = { Text(text = stringResource(id = R.string.dns_lookup_name_label)) },
            placeholder = { Text(text = stringResource(id = R.string.dns_lookup_name_hint)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Go,
            ),
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DnsQueryType.entries.forEach { option ->
                FilterChip(
                    selected = type == option,
                    onClick = { onTypeSelected(option) },
                    label = { Text(text = option.name) },
                )
            }
        }

        if (type.isReverse) {
            Text(
                text = stringResource(id = R.string.dns_lookup_ptr_hint),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onQuery,
                enabled = name.isNotBlank() && !isRunning,
                modifier = Modifier.weight(1f),
            ) {
                Text(text = stringResource(id = R.string.dns_lookup_query_action))
            }
            OutlinedButton(
                onClick = onPropagate,
                enabled = name.isNotBlank() && !isRunning,
                modifier = Modifier.weight(1f),
            ) {
                Text(text = stringResource(id = R.string.dns_lookup_propagation_action))
            }
        }
    }
}

@Composable
private fun QueryResultCard(
    result: DnsLookupResult,
    type: DnsQueryType,
    onCopy: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(
                    id = R.string.dns_lookup_result_title,
                    result.label,
                    result.address,
                ),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))

            if (result.error != null || result.records.isEmpty()) {
                Text(
                    text = stringResource(
                        id = when (result.error) {
                            DnsLookupError.TIMEOUT -> R.string.dns_lookup_error_timeout
                            DnsLookupError.NXDOMAIN -> R.string.dns_lookup_error_nxdomain
                            DnsLookupError.SERVFAIL -> R.string.dns_lookup_error_servfail
                            DnsLookupError.EMPTY -> R.string.dns_lookup_no_records
                            DnsLookupError.INVALID -> R.string.dns_lookup_error_invalid
                            else -> R.string.dns_lookup_error_no_response
                        },
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            } else {
                Text(
                    text = stringResource(id = R.string.dns_lookup_time, result.elapsedMs),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))
                result.records.forEachIndexed { index, record ->
                    if (index > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                    Text(
                        text = "${record.type?.name ?: "?"} · TTL ${DnsLookupMath.formatTtl(record.ttlSeconds)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = record.value,
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = FontFamily.Monospace,
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = onCopy, modifier = Modifier.fillMaxWidth()) {
                    Text(text = stringResource(id = R.string.dns_lookup_copy))
                }
            }

            if (type.isReverse && result.error == DnsLookupError.NXDOMAIN) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(id = R.string.dns_lookup_ptr_hint),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PropagationCard(summary: PropagationSummary) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.dns_lookup_propagation_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (summary.majorityValues.isEmpty()) {
                    stringResource(id = R.string.dns_lookup_majority_none)
                } else {
                    stringResource(
                        id = R.string.dns_lookup_majority,
                        summary.majorityValues.joinToString(", "),
                        summary.majorityCount,
                        summary.responderCount,
                    )
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))

            summary.rows.forEachIndexed { index, row ->
                if (index > 0) HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                PropagationRowView(row = row)
            }
        }
    }
}

@Composable
private fun PropagationRowView(row: PropagationRow) {
    val statusText = stringResource(
        id = when (row.status) {
            PropagationStatus.MATCH -> R.string.dns_lookup_status_match
            PropagationStatus.DIFFERENT -> R.string.dns_lookup_status_different
            PropagationStatus.ERROR -> R.string.dns_lookup_status_error
        },
    )
    val statusColor = when (row.status) {
        PropagationStatus.MATCH -> MaterialTheme.colorScheme.primary
        PropagationStatus.DIFFERENT -> MaterialTheme.colorScheme.error
        PropagationStatus.ERROR -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    val values = when {
        row.result.error != null -> stringResource(id = R.string.dns_lookup_status_error)
        row.values.isEmpty() -> stringResource(id = R.string.dns_lookup_no_records)
        else -> row.values.joinToString(", ")
    }

    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = row.result.label,
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "$statusText · ${row.result.elapsedMs} ms",
                style = MaterialTheme.typography.labelSmall,
                color = statusColor,
            )
        }
        Text(
            text = row.result.address,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = values,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
        )
    }
}

@Composable
private fun DnsBanner(text: String, isError: Boolean, modifier: Modifier = Modifier) {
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
