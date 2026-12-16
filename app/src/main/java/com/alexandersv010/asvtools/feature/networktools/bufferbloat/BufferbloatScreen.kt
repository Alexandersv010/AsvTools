package com.alexandersv010.asvtools.feature.networktools.bufferbloat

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.History
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R

/**
 * Test de bufferbloat.
 *
 * Muestra la fase y el tiempo restante, permite cancelar, y al terminar
 * enseña reposo, bajo carga y aumento, la nota A–F con explicación y el aviso
 * si la carga no fue suficiente.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BufferbloatScreen(
    uiState: BufferbloatUiState,
    onBack: () -> Unit,
    onStart: () -> Unit,
    onCancel: () -> Unit,
    onOpenHistory: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val progressDescription = stringResource(id = R.string.bufferbloat_progress_a11y)
    val historyDescription = stringResource(id = R.string.bufferbloat_history_a11y)
    val phaseDescription = stringResource(
        id = R.string.bufferbloat_phase_label,
        stringResource(id = uiState.progress.phase.labelRes()),
    )

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.bufferbloat_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onOpenHistory,
                        modifier = Modifier.semantics {
                            contentDescription = historyDescription
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = stringResource(
                                id = R.string.bufferbloat_history_action,
                            ),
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
            item(key = "bufferbloat-control") {
                ControlCard(
                    uiState = uiState,
                    onStart = onStart,
                    onCancel = onCancel,
                )
            }

            if (uiState.isRunning) {
                item(key = "bufferbloat-progress") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = phaseDescription,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = stringResource(
                                    id = R.string.bufferbloat_remaining,
                                    uiState.remainingSeconds,
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = {
                                    uiState.progress.fraction.coerceIn(0f, 1f)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .semantics { contentDescription = progressDescription },
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text(
                                    text = stringResource(
                                        id = R.string.bufferbloat_baseline_partial,
                                        formatBufferbloatMs(uiState.baselineMs),
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                                Text(
                                    text = stringResource(
                                        id = R.string.bufferbloat_loaded_partial,
                                        formatBufferbloatMs(uiState.loadedMs),
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                    }
                }
            }

            if (uiState.phase == BufferbloatPhase.CANCELLED) {
                item(key = "bufferbloat-cancelled") {
                    BufferbloatBanner(
                        text = stringResource(id = R.string.bufferbloat_cancelled),
                    )
                }
            }

            val error = uiState.error
            if (uiState.phase == BufferbloatPhase.FAILED && error != null) {
                item(key = "bufferbloat-error") {
                    BufferbloatBanner(text = stringResource(id = error.messageRes()))
                }
            }

            if (uiState.phase == BufferbloatPhase.FINISHED &&
                uiState.baselineMs != null &&
                uiState.loadedMs != null &&
                uiState.deltaMs != null
            ) {
                item(key = "bufferbloat-result") {
                    ResultCard(uiState = uiState)
                }
            }

            if (uiState.phase == BufferbloatPhase.IDLE) {
                item(key = "bufferbloat-idle") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = stringResource(id = R.string.bufferbloat_idle_hint),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(id = R.string.bufferbloat_threshold_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ControlCard(
    uiState: BufferbloatUiState,
    onStart: () -> Unit,
    onCancel: () -> Unit,
) {
    val startDescription = stringResource(
        id = if (uiState.phase == BufferbloatPhase.FINISHED) {
            R.string.bufferbloat_repeat_a11y
        } else {
            R.string.bufferbloat_start_a11y
        },
    )
    val cancelDescription = stringResource(id = R.string.bufferbloat_cancel_a11y)

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (uiState.host.isNotBlank()) {
                Text(
                    text = stringResource(id = R.string.bufferbloat_host_line, uiState.host),
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                )
            }
            if (uiState.loadServer.isNotBlank()) {
                Text(
                    text = stringResource(
                        id = R.string.bufferbloat_load_server_line,
                        uiState.loadServer,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (uiState.isRunning) {
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = cancelDescription },
                ) {
                    Text(text = stringResource(id = R.string.bufferbloat_cancel))
                }
            } else {
                Button(
                    onClick = onStart,
                    enabled = uiState.canStart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = startDescription },
                ) {
                    Text(
                        text = stringResource(
                            id = if (uiState.phase == BufferbloatPhase.FINISHED) {
                                R.string.bufferbloat_repeat
                            } else {
                                R.string.bufferbloat_start
                            },
                        ),
                    )
                }
            }

            if (!uiState.isRunning && uiState.phase != BufferbloatPhase.FINISHED) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(id = R.string.bufferbloat_idle_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun ResultCard(uiState: BufferbloatUiState) {
    val grade = uiState.grade

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(id = R.string.bufferbloat_grade_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                if (grade != null) {
                    BufferbloatGradeBadge(grade = grade)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BufferbloatLargeMetric(
                    label = stringResource(id = R.string.bufferbloat_baseline_label),
                    value = formatBufferbloatMs(uiState.baselineMs),
                    modifier = Modifier.weight(1f),
                )
                BufferbloatLargeMetric(
                    label = stringResource(id = R.string.bufferbloat_loaded_label),
                    value = formatBufferbloatMs(uiState.loadedMs),
                    modifier = Modifier.weight(1f),
                )
                BufferbloatLargeMetric(
                    label = stringResource(id = R.string.bufferbloat_delta_label),
                    value = formatBufferbloatMs(uiState.deltaMs),
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(
                    id = R.string.bufferbloat_increase_line,
                    formatBufferbloatIncrease(uiState.increasePercent),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )

            if (grade != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(id = grade.explanationRes()),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }

            if (!uiState.reliable) {
                Spacer(modifier = Modifier.height(12.dp))
                BufferbloatBanner(
                    text = stringResource(id = R.string.bufferbloat_unreliable),
                )
            }

            if (uiState.savedResultId == null) {
                Spacer(modifier = Modifier.height(12.dp))
                BufferbloatBanner(text = stringResource(id = R.string.bufferbloat_save_error))
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(id = R.string.bufferbloat_thresholds),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
