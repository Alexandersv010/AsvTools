package com.alexandersv010.asvtools.feature.networktools.bufferbloat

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.data.local.entity.BufferbloatResultEntity

/** Detalle de un resultado de bufferbloat. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BufferbloatDetailScreen(
    uiState: BufferbloatDetailUiState,
    onBack: () -> Unit,
    onDeleted: () -> Unit,
    onDeleteResult: () -> Unit,
    onDeleteErrorDismissed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState.isDeleted) {
        if (uiState.isDeleted) onDeleted()
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.bufferbloat_detail_title)) },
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
                        onClick = { showDeleteDialog = true },
                        enabled = uiState.result != null && !uiState.isDeleting,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(
                                id = R.string.bufferbloat_detail_delete,
                            ),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when {
                uiState.isLoading -> CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                )

                uiState.isMissing || uiState.result == null -> Text(
                    text = stringResource(id = R.string.bufferbloat_detail_missing),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )

                else -> BufferbloatDetailContent(
                    result = uiState.result,
                    deleteError = uiState.deleteError,
                    onDeleteErrorDismissed = onDeleteErrorDismissed,
                )
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = {
                Text(text = stringResource(id = R.string.bufferbloat_detail_delete_title))
            },
            text = {
                Text(text = stringResource(id = R.string.bufferbloat_detail_delete_message))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteResult()
                    },
                ) {
                    Text(text = stringResource(id = R.string.bufferbloat_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(text = stringResource(id = R.string.bufferbloat_cancel))
                }
            },
        )
    }
}

@Composable
private fun BufferbloatDetailContent(
    result: BufferbloatResultEntity,
    deleteError: Boolean,
    onDeleteErrorDismissed: () -> Unit,
) {
    val grade = bufferbloatGradeOf(result.grade)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (deleteError) {
            item(key = "bufferbloat-delete-error") {
                Column {
                    BufferbloatBanner(
                        text = stringResource(id = R.string.bufferbloat_detail_delete_error),
                    )
                    TextButton(onClick = onDeleteErrorDismissed) {
                        Text(text = stringResource(id = R.string.bufferbloat_cancel))
                    }
                }
            }
        }

        item(key = "bufferbloat-summary") {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = formatBufferbloatTimestamp(result.timestamp),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        if (grade != null) {
                            BufferbloatGradeBadge(grade = grade)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    if (grade != null) {
                        Text(
                            text = stringResource(id = grade.explanationRes()),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }

                    if (!result.reliable) {
                        Spacer(modifier = Modifier.height(12.dp))
                        BufferbloatBanner(
                            text = stringResource(id = R.string.bufferbloat_unreliable),
                        )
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
                            value = formatBufferbloatMs(result.baselineMs),
                            modifier = Modifier.weight(1f),
                        )
                        BufferbloatLargeMetric(
                            label = stringResource(id = R.string.bufferbloat_loaded_label),
                            value = formatBufferbloatMs(result.loadedMs),
                            modifier = Modifier.weight(1f),
                        )
                        BufferbloatLargeMetric(
                            label = stringResource(id = R.string.bufferbloat_delta_label),
                            value = formatBufferbloatMs(result.deltaMs),
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(
                            id = R.string.bufferbloat_increase_line,
                            formatBufferbloatIncrease(result.increasePercent),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }

        item(key = "bufferbloat-details") {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    BufferbloatInfoRow(
                        label = stringResource(id = R.string.bufferbloat_detail_host),
                        value = result.host,
                    )
                    BufferbloatInfoRow(
                        label = stringResource(id = R.string.bufferbloat_detail_load_server),
                        value = result.loadServer,
                    )
                    BufferbloatInfoRow(
                        label = stringResource(id = R.string.bufferbloat_detail_recovery),
                        value = formatBufferbloatMs(result.recoveryMs),
                    )
                    BufferbloatInfoRow(
                        label = stringResource(id = R.string.bufferbloat_detail_p95),
                        value = stringResource(
                            id = R.string.bufferbloat_detail_p95_value,
                            formatBufferbloatMs(result.baselineP95Ms),
                            formatBufferbloatMs(result.loadedP95Ms),
                        ),
                    )
                    BufferbloatInfoRow(
                        label = stringResource(id = R.string.bufferbloat_detail_load_bytes),
                        value = formatBufferbloatBytes(result.loadBytes),
                    )
                    BufferbloatInfoRow(
                        label = stringResource(id = R.string.bufferbloat_detail_reliable),
                        value = stringResource(
                            id = if (result.reliable) {
                                R.string.bufferbloat_detail_reliable_yes
                            } else {
                                R.string.bufferbloat_detail_reliable_no
                            },
                        ),
                    )
                    BufferbloatInfoRow(
                        label = stringResource(id = R.string.bufferbloat_detail_samples),
                        value = stringResource(
                            id = R.string.bufferbloat_detail_samples_value,
                            result.baselineSamples,
                            result.loadedSamples,
                        ),
                    )
                }
            }
        }

        item(key = "bufferbloat-thresholds") {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(id = R.string.bufferbloat_thresholds),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(id = R.string.bufferbloat_reliability_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun BufferbloatInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
        )
    }
}
