package com.alexandersv010.asvtools.feature.system.history

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Nfc
import androidx.compose.material.icons.outlined.QrCodeScanner
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material.icons.outlined.Wifi
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.ui.relativeTimeText
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Historial global: últimas acciones de todas las herramientas. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalHistoryScreen(
    uiState: GlobalHistoryUiState,
    onBack: () -> Unit,
    onQueryChanged: (String) -> Unit,
    onKindSelected: (HistoryKind?) -> Unit,
    onSinceSelected: (Long?) -> Unit,
    onDeleteEntry: (HistoryEntry) -> Unit,
    onDeleteAll: () -> Unit,
    onOpenEntry: (HistoryEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pendingDelete by remember { mutableStateOf<HistoryEntry?>(null) }
    var confirmDeleteAll by remember { mutableStateOf(false) }
    var rangeMillis by remember { mutableStateOf<Long?>(null) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.global_history_title)) },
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
                        onClick = { confirmDeleteAll = true },
                        enabled = uiState.entries.isNotEmpty(),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteSweep,
                            contentDescription = stringResource(id = R.string.global_history_delete_all),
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
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "history-search") {
                OutlinedTextField(
                    value = uiState.filter.query,
                    onValueChange = onQueryChanged,
                    label = { Text(text = stringResource(id = R.string.global_history_search)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            item(key = "history-kinds") {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = uiState.filter.kind == null,
                        onClick = { onKindSelected(null) },
                        label = { Text(text = stringResource(id = R.string.global_history_all)) },
                    )
                    HistoryKind.entries.forEach { kind ->
                        FilterChip(
                            selected = uiState.filter.kind == kind,
                            onClick = { onKindSelected(kind) },
                            label = { Text(text = stringResource(id = kind.labelRes())) },
                        )
                    }
                }
            }

            item(key = "history-dates") {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        null to R.string.global_history_range_all,
                        DAY to R.string.global_history_range_day,
                        WEEK to R.string.global_history_range_week,
                    ).forEach { (span, labelRes) ->
                        FilterChip(
                            selected = rangeMillis == span,
                            onClick = {
                                rangeMillis = span
                                onSinceSelected(
                                    span?.let { millis -> System.currentTimeMillis() - millis },
                                )
                            },
                            label = { Text(text = stringResource(id = labelRes)) },
                        )
                    }
                }
            }

            if (!uiState.isLoading && uiState.entries.isEmpty()) {
                item(key = "history-empty") {
                    Text(
                        text = stringResource(id = R.string.global_history_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 24.dp),
                    )
                }
            }

            uiState.groups.forEach { group ->
                item(key = "history-day-${group.epochDay}") {
                    Text(
                        text = dayLabel(group.epochDay),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 12.dp, bottom = 2.dp),
                    )
                }

                items(
                    items = group.entries,
                    key = { entry -> entry.key },
                ) { entry ->
                    HistoryRow(
                        entry = entry,
                        onClick = { onOpenEntry(entry) },
                        onDelete = { pendingDelete = entry },
                    )
                }
            }
        }
    }

    pendingDelete?.let { entry ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(text = stringResource(id = R.string.global_history_delete_title)) },
            text = { Text(text = stringResource(id = R.string.global_history_delete_body, entry.title)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteEntry(entry)
                        pendingDelete = null
                    },
                ) {
                    Text(text = stringResource(id = R.string.global_history_delete_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            },
        )
    }

    if (confirmDeleteAll) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAll = false },
            title = { Text(text = stringResource(id = R.string.global_history_delete_all_title)) },
            text = { Text(text = stringResource(id = R.string.global_history_delete_all_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteAll()
                        confirmDeleteAll = false
                    },
                ) {
                    Text(text = stringResource(id = R.string.global_history_delete_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDeleteAll = false }) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun HistoryRow(
    entry: HistoryEntry,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = entry.kind.icon(),
                contentDescription = stringResource(id = entry.kind.labelRes()),
                tint = MaterialTheme.colorScheme.primary,
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp),
            ) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = entry.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = relativeTimeText(entry.timestamp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = stringResource(id = R.string.global_history_delete),
                )
            }
        }
    }
}

private const val DAY = 24L * 60L * 60L * 1_000L
private const val WEEK = 7L * DAY

private fun HistoryKind.labelRes(): Int = when (this) {
    HistoryKind.NETWORK -> R.string.global_history_kind_network
    HistoryKind.CODES -> R.string.global_history_kind_codes
    HistoryKind.NFC -> R.string.global_history_kind_nfc
    HistoryKind.ROUTES -> R.string.global_history_kind_routes
    HistoryKind.MEASURES -> R.string.global_history_kind_measures
    HistoryKind.SYSTEM -> R.string.global_history_kind_system
}

private fun HistoryKind.icon(): ImageVector = when (this) {
    HistoryKind.NETWORK -> Icons.Outlined.Wifi
    HistoryKind.CODES -> Icons.Outlined.QrCodeScanner
    HistoryKind.NFC -> Icons.Outlined.Nfc
    HistoryKind.ROUTES -> Icons.Outlined.Route
    HistoryKind.MEASURES -> Icons.Outlined.Straighten
    HistoryKind.SYSTEM -> Icons.Outlined.GraphicEq
}

@Composable
private fun dayLabel(epochDay: Long): String {
    val zone = ZoneId.systemDefault()
    val date = LocalDate.ofEpochDay(epochDay)
    val today = LocalDate.now(zone)
    return when (date) {
        today -> stringResource(id = R.string.global_history_today)
        today.minusDays(1) -> stringResource(id = R.string.global_history_yesterday)
        else -> date.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale("es", "ES")))
    }
}

/** Fecha completa de una entrada, para usos puntuales. */
fun historyDateLabel(timestamp: Long): String = Instant.ofEpochMilli(timestamp)
    .atZone(ZoneId.systemDefault())
    .format(DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale("es", "ES")))
