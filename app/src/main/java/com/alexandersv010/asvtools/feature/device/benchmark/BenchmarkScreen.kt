package com.alexandersv010.asvtools.feature.device.benchmark

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import com.alexandersv010.asvtools.core.ui.components.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.feature.device.DeviceInfoRow
import com.alexandersv010.asvtools.feature.device.DeviceNotice
import com.alexandersv010.asvtools.feature.device.DeviceSection
import com.alexandersv010.asvtools.feature.device.formatOpsPerSecond

/** Benchmark ligero con nota orientativa. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BenchmarkScreen(
    uiState: BenchmarkUiState,
    onBack: () -> Unit,
    onRun: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.device_benchmark_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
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
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "disclaimer") {
                DeviceNotice(text = BENCHMARK_DISCLAIMER)
            }

            item(key = "run") {
                Column {
                    Button(
                        onClick = onRun,
                        enabled = !uiState.running,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(imageVector = Icons.Filled.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (uiState.running) {
                                stringResource(id = R.string.device_benchmark_running)
                            } else {
                                stringResource(id = R.string.device_benchmark_run)
                            },
                        )
                    }

                    if (uiState.running) {
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { uiState.progress },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = uiState.phase,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                }
            }

            uiState.error?.let { error ->
                item(key = "error") {
                    Text(text = error, color = MaterialTheme.colorScheme.error)
                }
            }

            if (uiState.done) {
                item(key = "score") {
                    DeviceSection(title = stringResource(id = R.string.device_benchmark_score)) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                text = "${uiState.score} / 1000",
                                style = MaterialTheme.typography.headlineMedium,
                            )
                            Text(
                                text = scoreLabel(uiState.score),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = formatScoreChange(uiState.changePercent),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                item(key = "details") {
                    DeviceSection(title = stringResource(id = R.string.device_benchmark_details)) {
                        DeviceInfoRow(
                            stringResource(id = R.string.device_benchmark_math),
                            formatOpsPerSecond(uiState.mathOpsPerSecond),
                        )
                        DeviceInfoRow(
                            stringResource(id = R.string.device_benchmark_sort),
                            formatOpsPerSecond(uiState.sortOpsPerSecond),
                        )
                        DeviceInfoRow(
                            stringResource(id = R.string.device_benchmark_hash),
                            String.format(
                                java.util.Locale("es", "ES"),
                                "%.0f MB/s",
                                uiState.hashMbps,
                            ),
                        )
                        DeviceInfoRow(
                            stringResource(id = R.string.device_benchmark_ram),
                            formatMemorySpeed(uiState.ramMbps),
                        )
                        DeviceInfoRow(
                            stringResource(id = R.string.device_benchmark_reference),
                            stringResource(id = R.string.device_benchmark_reference_value),
                        )
                    }
                }
            }

            if (!uiState.done && !uiState.running) {
                item(key = "idle") {
                    Text(
                        text = stringResource(id = R.string.device_benchmark_idle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item(key = "timing-note") {
                DeviceNotice(text = stringResource(id = R.string.device_benchmark_timing))
            }
        }
    }
}
