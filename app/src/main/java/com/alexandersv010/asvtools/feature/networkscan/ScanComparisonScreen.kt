package com.alexandersv010.asvtools.feature.networkscan

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.data.local.entity.ScanEntity
import com.alexandersv010.asvtools.data.local.entity.ScanWithDevices

/**
 * Comparación de dos escaneos.
 *
 * Por defecto compara el último con el anterior; con los desplegables se puede
 * elegir otra pareja. Muestra nuevos, desaparecidos y presentes en ambos.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanComparisonScreen(
    uiState: ScanComparisonUiState,
    onBack: () -> Unit,
    onSelectFirst: (Long) -> Unit,
    onSelectSecond: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.comparison_title)) },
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
        when {
            uiState.isLoading -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator()
            }

            uiState.notEnoughScans -> EmptyStateMessage(
                text = stringResource(id = R.string.comparison_not_enough),
                hint = null,
                modifier = Modifier.padding(innerPadding),
            )

            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    ScanSelectorCard(
                        label = stringResource(id = R.string.comparison_first_scan),
                        scans = uiState.scans,
                        selectedId = uiState.firstScanId,
                        onSelect = onSelectFirst,
                    )
                }
                item {
                    ScanSelectorCard(
                        label = stringResource(id = R.string.comparison_second_scan),
                        scans = uiState.scans,
                        selectedId = uiState.secondScanId,
                        onSelect = onSelectSecond,
                    )
                }

                if (uiState.isError) {
                    item {
                        NoticeBanner(
                            text = stringResource(id = R.string.comparison_error),
                            isError = true,
                        )
                    }
                }

                val comparison = uiState.comparison
                if (comparison != null) {
                    item {
                        ComparisonGroupCard(
                            title = stringResource(
                                id = R.string.comparison_new_header,
                                comparison.newDevices.size,
                            ),
                            ips = comparison.newDevices,
                        )
                    }
                    item {
                        ComparisonGroupCard(
                            title = stringResource(
                                id = R.string.comparison_missing_header,
                                comparison.missingDevices.size,
                            ),
                            ips = comparison.missingDevices,
                        )
                    }
                    item {
                        ComparisonGroupCard(
                            title = stringResource(
                                id = R.string.comparison_unchanged_header,
                                comparison.unchangedDevices.size,
                            ),
                            ips = comparison.unchangedDevices,
                        )
                    }
                    item {
                        Text(
                            text = stringResource(id = R.string.comparison_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScanSelectorCard(
    label: String,
    scans: List<ScanWithDevices>,
    selectedId: Long?,
    onSelect: (Long) -> Unit,
) {
    var open by rememberSaveable { mutableStateOf(false) }
    val selected = scans.firstOrNull { scan -> scan.scan.id == selectedId }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { open = true }
                .padding(16.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (selected != null) scanLabel(selected.scan) else "—",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.Outlined.ArrowDropDown,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(text = label) },
            text = {
                LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                    items(
                        items = scans,
                        key = { scan -> scan.scan.id },
                    ) { scan ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(
                                    selected = scan.scan.id == selectedId,
                                    role = Role.RadioButton,
                                    onClick = {
                                        onSelect(scan.scan.id)
                                        open = false
                                    },
                                )
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = scan.scan.id == selectedId,
                                onClick = null,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = scanLabel(scan.scan),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { open = false }) {
                    Text(text = stringResource(id = R.string.action_close))
                }
            },
        )
    }
}

@Composable
private fun scanLabel(scan: ScanEntity): String =
    "${formatTimestamp(scan.timestamp)} · " +
        (scan.networkName ?: stringResource(id = R.string.network_scan_network_fallback))

@Composable
private fun ComparisonGroupCard(title: String, ips: List<String>) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (ips.isEmpty()) {
                Text(
                    text = stringResource(id = R.string.comparison_empty_group),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                ips.forEach { ip ->
                    Text(
                        text = ip,
                        style = MaterialTheme.typography.bodyMedium,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }
        }
    }
}
