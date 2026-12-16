package com.alexandersv010.asvtools.feature.networkscan

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.CompareArrows
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.export.CsvExportEffects
import com.alexandersv010.asvtools.core.export.CsvExportUiState
import com.alexandersv010.asvtools.data.local.entity.ScanWithDevices

/**
 * Historial de escaneos guardados: fecha, red y número de dispositivos.
 * Al abrir uno se ve su detalle; arriba se puede comparar o exportar todo a
 * CSV y compartirlo con el selector del sistema.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanHistoryScreen(
    uiState: ScanHistoryUiState,
    exportState: CsvExportUiState,
    onBack: () -> Unit,
    onOpenScan: (Long) -> Unit,
    onOpenComparison: () -> Unit,
    onExportCsv: () -> Unit,
    onExportHandled: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }

    CsvExportEffects(
        exportState = exportState,
        snackbarHostState = snackbarHostState,
        onHandled = onExportHandled,
    )

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.scan_history_title)) },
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
                        onClick = onExportCsv,
                        enabled = !exportState.isExporting && uiState.scans.isNotEmpty(),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FileDownload,
                            contentDescription = stringResource(
                                id = R.string.export_csv_action,
                            ),
                        )
                    }
                    IconButton(onClick = onOpenComparison) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.CompareArrows,
                            contentDescription = stringResource(
                                id = R.string.network_scan_compare_action,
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

                uiState.isError -> EmptyStateMessage(
                    text = stringResource(id = R.string.scan_history_error),
                    hint = null,
                )

                uiState.scans.isEmpty() -> EmptyStateMessage(
                    text = stringResource(id = R.string.scan_history_empty),
                    hint = stringResource(id = R.string.scan_history_empty_hint),
                )

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(
                        items = uiState.scans,
                        key = { scan -> scan.scan.id },
                    ) { scan ->
                        ScanHistoryRow(
                            scan = scan,
                            onClick = { onOpenScan(scan.scan.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScanHistoryRow(
    scan: ScanWithDevices,
    onClick: () -> Unit,
) {
    DeviceRow(
        icon = Icons.Outlined.Router,
        title = formatTimestamp(scan.scan.timestamp),
        subtitle = listOf(
            scan.scan.networkName ?: stringResource(id = R.string.network_scan_network_fallback),
            stringResource(id = R.string.scan_history_device_count, scan.scan.deviceCount),
        ).joinToString(separator = " · "),
        trailing = null,
        onClick = onClick,
    )
}
