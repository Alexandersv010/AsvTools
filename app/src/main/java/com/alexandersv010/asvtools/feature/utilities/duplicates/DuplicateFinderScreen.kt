package com.alexandersv010.asvtools.feature.utilities.duplicates

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.core.ui.components.AsvPanelScaffold
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.EmptyState
import com.alexandersv010.asvtools.core.ui.components.Notice
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.hubToolKey
import com.alexandersv010.asvtools.feature.system.storage.StorageMath
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Duplicados por SHA-256: carpetas elegidas con el selector del sistema,
 * agrupado por tamaño y huella, selección que conserva siempre una copia y
 * borrado confirmado. Si un borrado falla, se avisa y se sigue con el resto.
 */
@Composable
fun DuplicateFinderScreen(
    uiState: DuplicateFinderUiState,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onAddFolder: (Uri) -> Unit,
    onRemoveFolder: (String) -> Unit,
    onStartScan: () -> Unit,
    onCancelScan: () -> Unit,
    onToggleFile: (String) -> Unit,
    onSelectExtras: (String) -> Unit,
    onRequestDelete: () -> Unit,
    onDismissConfirm: () -> Unit,
    onConfirmDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        if (uri != null) onAddFolder(uri)
    }

    AsvPanelScaffold(
        toolId = ToolId.UTILITIES,
        title = stringResource(id = R.string.duplicates_title),
        onBack = onBack,
        onOpenSettings = onOpenSettings,
        favoriteKey = hubToolKey(ToolId.UTILITIES, R.string.tool_duplicates_title),
        modifier = modifier,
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
            item(key = "duplicates-intro") {
                Notice(text = stringResource(id = R.string.duplicates_intro))
            }

            item(key = "duplicates-actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                ) {
                    Button(
                        onClick = { folderPicker.launch(null) },
                        enabled = !uiState.busy,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(id = R.string.duplicates_add_folder))
                    }
                    OutlinedButton(
                        onClick = onStartScan,
                        enabled = uiState.folders.isNotEmpty() && !uiState.busy,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = stringResource(
                                id = if (uiState.hasScanned) {
                                    R.string.duplicates_scan_again
                                } else {
                                    R.string.duplicates_scan
                                },
                            ),
                        )
                    }
                }
            }

            if (uiState.folders.isEmpty()) {
                item(key = "duplicates-no-folders") {
                    EmptyState(text = stringResource(id = R.string.duplicates_empty_folders))
                }
            } else {
                items(
                    items = uiState.folders,
                    key = { folder -> "folder-${folder.uri}" },
                ) { folder ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = Spacing.md, end = Spacing.xs, top = 2.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Folder,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(modifier = Modifier.width(Spacing.md))
                            Text(
                                text = folder.label,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = { onRemoveFolder(folder.uri) },
                                enabled = !uiState.busy,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(
                                        id = R.string.duplicates_remove_folder,
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            if (uiState.isScanning) {
                item(key = "duplicates-scanning") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(Spacing.md),
                            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                        ) {
                            val progress = uiState.progress
                            if (progress != null && progress.total > 0) {
                                LinearProgressIndicator(
                                    progress = {
                                        (progress.done.toFloat() / progress.total.toFloat())
                                            .coerceIn(0f, 1f)
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            } else {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            }
                            Text(
                                text = scanProgressText(progress),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedButton(
                                onClick = onCancelScan,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(text = stringResource(id = R.string.duplicates_cancel))
                            }
                        }
                    }
                }
            }

            uiState.notice?.let { notice ->
                item(key = "duplicates-notice") {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                        Notice(text = noticeText(notice))
                        if (notice is DuplicateNotice.Deleted && notice.failedNames.isNotEmpty()) {
                            Notice(
                                text = stringResource(
                                    id = R.string.duplicates_delete_failed,
                                    notice.failedNames.size,
                                    notice.failedNames.joinToString(separator = ", "),
                                ),
                            )
                        }
                    }
                }
            }

            if (uiState.hasScanned && !uiState.isScanning) {
                if (uiState.truncated) {
                    item(key = "duplicates-limit") {
                        Notice(
                            text = stringResource(
                                id = R.string.duplicates_limit_reached,
                                DuplicateScanner.MAX_FILES,
                            ),
                        )
                    }
                }

                item(key = "duplicates-summary") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(Spacing.md),
                            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                        ) {
                            Text(
                                text = stringResource(
                                    id = R.string.duplicates_summary,
                                    uiState.scannedFiles,
                                    uiState.groups.size,
                                ),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = stringResource(
                                    id = R.string.duplicates_recoverable,
                                    StorageMath.formatSize(uiState.potentialBytes),
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (uiState.selectedCount > 0) {
                                Text(
                                    text = stringResource(
                                        id = R.string.duplicates_selected_label,
                                        uiState.selectedCount,
                                        StorageMath.formatSize(uiState.selectedBytes),
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Button(
                                onClick = onRequestDelete,
                                enabled = uiState.canDelete,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = if (uiState.isDeleting) {
                                        stringResource(id = R.string.duplicates_deleting)
                                    } else {
                                        stringResource(
                                            id = R.string.duplicates_delete_selected,
                                            uiState.selectedCount,
                                            StorageMath.formatSize(uiState.selectedBytes),
                                        )
                                    },
                                )
                            }
                            if (uiState.isDeleting) {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }

                if (uiState.groups.isEmpty()) {
                    item(key = "duplicates-empty") {
                        EmptyState(text = stringResource(id = R.string.duplicates_no_groups))
                    }
                } else {
                    items(
                        items = uiState.groups,
                        key = { group -> "group-${group.key}" },
                    ) { group ->
                        DuplicateGroupCard(
                            group = group,
                            selected = uiState.selected,
                            busy = uiState.busy,
                            onToggleFile = onToggleFile,
                            onSelectExtras = { onSelectExtras(group.key) },
                        )
                    }
                }
            }
        }
    }

    if (uiState.showConfirm) {
        AlertDialog(
            onDismissRequest = onDismissConfirm,
            title = { Text(text = stringResource(id = R.string.duplicates_confirm_title)) },
            text = {
                Text(
                    text = stringResource(
                        id = R.string.duplicates_confirm_message,
                        uiState.selectedCount,
                        StorageMath.formatSize(uiState.selectedBytes),
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmDelete) {
                    Text(text = stringResource(id = R.string.duplicates_confirm_button))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissConfirm) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun scanProgressText(progress: DuplicateScanProgress?): String = when {
    progress == null -> stringResource(id = R.string.duplicates_phase_enumerating, 0)
    progress.phase == DuplicateScanPhase.ENUMERATING -> stringResource(
        id = R.string.duplicates_phase_enumerating,
        progress.done,
    )

    progress.total == 0 -> stringResource(id = R.string.duplicates_phase_no_candidates)
    else -> stringResource(
        id = R.string.duplicates_phase_hashing,
        progress.done,
        progress.total,
    )
}

@Composable
private fun noticeText(notice: DuplicateNotice): String = when (notice) {
    DuplicateNotice.ScanFailed -> stringResource(id = R.string.duplicates_scan_failed)
    DuplicateNotice.Cancelled -> stringResource(id = R.string.duplicates_cancelled)
    is DuplicateNotice.Deleted -> stringResource(
        id = R.string.duplicates_deleted,
        notice.deletedCount,
        StorageMath.formatSize(notice.freedBytes),
    )
}

@Composable
private fun DuplicateGroupCard(
    group: DuplicateGroup,
    selected: Set<String>,
    busy: Boolean,
    onToggleFile: (String) -> Unit,
    onSelectExtras: () -> Unit,
) {
    val selectedInGroup = DuplicateMath.selectedInGroup(group, selected)
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(vertical = Spacing.xs)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = Spacing.md, end = Spacing.xs),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(
                            id = R.string.duplicates_group_header,
                            group.copyCount,
                            StorageMath.formatSize(group.sizeBytes),
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(
                            id = R.string.duplicates_group_recoverable,
                            StorageMath.formatSize(group.wastedBytes),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TextButton(
                    onClick = onSelectExtras,
                    enabled = !busy && selectedInGroup < group.copyCount - 1,
                ) {
                    Text(text = stringResource(id = R.string.duplicates_select_extras))
                }
            }
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
            )
            group.files.forEach { file ->
                val checked = file.uri in selected
                val canToggle = !busy && DuplicateMath.canSelect(group, selected, file.uri)
                val isLastKept = !checked &&
                    selectedInGroup == group.copyCount - 1
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = Spacing.xs, end = Spacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(
                        checked = checked,
                        onCheckedChange = { onToggleFile(file.uri) },
                        enabled = canToggle,
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = file.name,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${StorageMath.formatSize(file.sizeBytes)} · " +
                                formatDate(file.lastModifiedMillis),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = file.path,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (isLastKept) {
                            Text(
                                text = stringResource(id = R.string.duplicates_keep_only),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun formatDate(millis: Long): String {
    if (millis <= 0L) return "—"
    return SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(millis))
}
