package com.alexandersv010.asvtools.feature.printers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.theme.sectionAccent
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.core.ui.components.EmptyState
import com.alexandersv010.asvtools.core.ui.components.Notice
import com.alexandersv010.asvtools.core.ui.components.ToolRow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrinterListScreen(
    onBack: () -> Unit,
    onAdd: () -> Unit,
    onEdit: (Long) -> Unit,
    onOpen: (Long) -> Unit,
    onAddDiscovered: (name: String, typeToken: String, baseUrl: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PrinterListViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val accent = sectionAccent(ToolId.PRINTERS)

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.printer_list_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.setShowSettings(true) }) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(id = R.string.printer_settings_title),
                        )
                    }
                    IconButton(onClick = onAdd) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = stringResource(id = R.string.printer_list_add),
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
            contentPadding = PaddingValues(
                start = Spacing.lg,
                top = Spacing.sm,
                end = Spacing.lg,
                bottom = Spacing.xl,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            item(key = "printer-list-intro") {
                Notice(text = stringResource(id = R.string.printer_list_intro))
            }
            item(key = "printer-discovery") {
                DiscoveryCard(
                    uiState = uiState,
                    accent = accent,
                    onDiscover = viewModel::startDiscovery,
                    onCancel = viewModel::cancelDiscovery,
                    onDismiss = viewModel::dismissDiscovery,
                    onAdd = { candidate ->
                        onAddDiscovered(candidate.name, candidate.type.name, candidate.baseUrl)
                    },
                )
            }
            if (uiState.loaded && uiState.printers.isEmpty() && !uiState.discovering) {
                item(key = "printer-list-empty") {
                    EmptyState(
                        text = stringResource(id = R.string.printer_list_empty),
                        actionLabel = stringResource(id = R.string.printer_list_add),
                        onAction = onAdd,
                    )
                }
            }
            items(items = uiState.printers, key = { printer -> printer.id }) { printer ->
                PrinterRowCard(
                    printer = printer,
                    accent = accent,
                    onOpen = { onOpen(printer.id) },
                    onEdit = { onEdit(printer.id) },
                    onDelete = { viewModel.requestDelete(printer) },
                )
            }
        }

        if (uiState.showSettings) {
            PrinterSettingsSheet(
                pollIntervalSeconds = uiState.pollIntervalSeconds,
                onSelectInterval = viewModel::setPollInterval,
                onDismiss = { viewModel.setShowSettings(false) },
            )
        }

        uiState.deleteTarget?.let { target ->
            AlertDialog(
                onDismissRequest = viewModel::dismissDelete,
                title = { Text(text = stringResource(id = R.string.printer_list_delete_title)) },
                text = {
                    Text(text = stringResource(id = R.string.printer_list_delete_body, target.name))
                },
                confirmButton = {
                    TextButton(onClick = viewModel::confirmDelete) {
                        Text(text = stringResource(id = R.string.printer_list_delete_action))
                    }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::dismissDelete) {
                        Text(text = stringResource(id = R.string.action_cancel))
                    }
                },
            )
        }
    }
}

@Composable
private fun typeLabel(type: PrinterType): String = stringResource(
    id = when (type) {
        PrinterType.OCTOPRINT -> R.string.printer_form_type_octoprint
        PrinterType.MOONRAKER -> R.string.printer_form_type_moonraker
    },
)

@Composable
private fun DiscoveryCard(
    uiState: PrinterListUiState,
    accent: Color,
    onDiscover: () -> Unit,
    onCancel: () -> Unit,
    onDismiss: () -> Unit,
    onAdd: (DiscoveredPrinter) -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(com.alexandersv010.asvtools.core.theme.Radius.group),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.md, vertical = Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            when {
                uiState.discovering -> {
                    Text(
                        text = stringResource(id = R.string.printer_discover_searching),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    LinearProgressIndicator(
                        progress = { uiState.discoveryProgress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    TextButton(
                        onClick = onCancel,
                        modifier = Modifier.align(Alignment.End),
                    ) {
                        Text(text = stringResource(id = R.string.printer_discover_cancel))
                    }
                }

                uiState.discoveryFinished -> {
                    val title = when {
                        uiState.discoveryError -> stringResource(id = R.string.printer_discover_error)
                        uiState.discovered.isEmpty() -> stringResource(id = R.string.printer_discover_none)
                        else -> stringResource(
                            id = R.string.printer_discover_found_title,
                            uiState.discovered.size,
                        )
                    }
                    Text(text = title, style = MaterialTheme.typography.titleSmall)
                    if (!uiState.discoveryError && uiState.discovered.isNotEmpty()) {
                        uiState.discovered.forEach { candidate ->
                            DiscoveredRow(
                                candidate = candidate,
                                accent = accent,
                                onAdd = { onAdd(candidate) },
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text(text = stringResource(id = R.string.printer_discover_close))
                        }
                    }
                }

                else -> {
                    Text(
                        text = stringResource(id = R.string.printer_discover_title),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Button(
                        onClick = onDiscover,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                        )
                        Text(
                            text = stringResource(id = R.string.printer_discover_button),
                            modifier = Modifier.padding(start = Spacing.sm),
                        )
                    }
                    Text(
                        text = stringResource(id = R.string.printer_discover_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun DiscoveredRow(
    candidate: DiscoveredPrinter,
    accent: Color,
    onAdd: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.Print,
            contentDescription = null,
            tint = accent,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = Spacing.sm),
        ) {
            Text(
                text = candidate.name,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${typeLabel(candidate.type)} · ${candidate.baseUrl}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (candidate.evidence.isNotBlank()) {
                Text(
                    text = "${candidate.source} · ${candidate.evidence}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        TextButton(onClick = onAdd) {
            Text(text = stringResource(id = R.string.printer_discover_add))
        }
    }
}

@Composable
private fun PrinterRowCard(
    printer: PrinterProfile,
    accent: Color,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val webcamLabel = stringResource(
        id = if (printer.hasWebcam) R.string.printer_card_webcam else R.string.printer_card_no_webcam,
    )
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(com.alexandersv010.asvtools.core.theme.Radius.group),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs)) {
            ToolRow(
                title = printer.name,
                description = "${typeLabel(printer.type)} · ${printer.baseUrl} · $webcamLabel",
                icon = Icons.Outlined.Print,
                accent = accent,
                onClick = onOpen,
                trailing = {
                    Row {
                        IconButton(onClick = onEdit) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = stringResource(id = R.string.printer_list_edit),
                            )
                        }
                        IconButton(onClick = onDelete) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = stringResource(id = R.string.printer_list_delete),
                            )
                        }
                    }
                },
            )
        }
    }
}
