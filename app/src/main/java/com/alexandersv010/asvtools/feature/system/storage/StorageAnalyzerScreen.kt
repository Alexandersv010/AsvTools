package com.alexandersv010.asvtools.feature.system.storage

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.ui.components.Notice

/** Analizador de almacenamiento: uso por tipo, grandes y duplicados. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StorageAnalyzerScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StorageAnalyzerViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { viewModel.onScreenVisible() }

    val deleteLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        viewModel.onSystemDeleteResult(result.resultCode == Activity.RESULT_OK)
    }

    LifecycleEventEffect(event = Lifecycle.Event.ON_RESUME) {
        viewModel.onScreenVisible()
    }

    LaunchedEffect(uiState.systemDeleteRequest?.id) {
        val request = uiState.systemDeleteRequest ?: return@LaunchedEffect
        runCatching {
            deleteLauncher.launch(
                IntentSenderRequest.Builder(request.intentSender).build(),
            )
        }.onFailure { viewModel.onSystemDeleteResult(false) }
    }

    LaunchedEffect(uiState.notice) {
        val notice = uiState.notice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(context.getString(notice.messageRes()))
        viewModel.onNoticeShown()
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.storage_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.refresh() }, enabled = !uiState.isLoading) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = stringResource(id = R.string.storage_refresh),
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
            if (uiState.isLoading) {
                item(key = "loading") {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }

            item(key = "intro") {
                Text(
                    text = stringResource(id = R.string.storage_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item(key = "total") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.storage_total_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = stringResource(
                                    id = R.string.storage_used,
                                    StorageMath.formatSize(uiState.usedBytes),
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = stringResource(
                                    id = R.string.storage_free,
                                    StorageMath.formatSize(uiState.freeBytes),
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                        LinearProgressIndicator(
                            progress = { uiState.usedFraction },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = stringResource(
                                id = R.string.storage_total_detail,
                                StorageMath.formatSize(uiState.totalBytes),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            if (!uiState.hasMediaAccess) {
                item(key = "permission") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(id = R.string.storage_permission_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = stringResource(id = R.string.storage_permission_body),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            Button(
                                onClick = {
                                    permissionLauncher.launch(
                                        viewModel.requiredPermissions().toTypedArray(),
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(text = stringResource(id = R.string.storage_permission_allow))
                            }
                        }
                    }
                }
            }

            if (!uiState.hasUsageAccess) {
                item(key = "usage") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(id = R.string.storage_usage_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = stringResource(id = R.string.storage_usage_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(text = stringResource(id = R.string.storage_usage_open))
                            }
                        }
                    }
                }
            }

            if (uiState.hasMediaAccess) {
                item(key = "categories") {
                    CategoryCard(uiState = uiState)
                }

                item(key = "largest-title") {
                    Text(
                        text = stringResource(id = R.string.storage_largest_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                if (uiState.largest.isEmpty() && !uiState.isLoading) {
                    item(key = "largest-empty") {
                        Text(
                            text = stringResource(id = R.string.storage_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                items(
                    items = uiState.largest,
                    key = { file -> "file-${file.id}" },
                ) { file ->
                    LargestFileRow(
                        file = file,
                        onOpen = {
                            val opened = openFile(context, file)
                            if (!opened) viewModel.onOpenFailed()
                        },
                        onDelete = { viewModel.requestDelete(listOf(file.uri)) },
                    )
                }

                item(key = "duplicates") {
                    DuplicatesCard(
                        uiState = uiState,
                        onScan = viewModel::startDuplicateScan,
                        onCancel = viewModel::cancelDuplicateScan,
                        onToggle = viewModel::toggleDuplicateSelection,
                        onDeleteSelected = viewModel::deleteSelectedDuplicates,
                    )
                }
            }
        }
    }

    val legacyUris = uiState.pendingLegacyDelete
    if (legacyUris != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissLegacyDelete,
            title = { Text(text = stringResource(id = R.string.storage_delete_title)) },
            text = {
                Text(
                    text = stringResource(id = R.string.storage_delete_body, legacyUris.size),
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmLegacyDelete) {
                    Text(text = stringResource(id = R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissLegacyDelete) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun CategoryCard(uiState: StorageUiState) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(id = R.string.storage_categories_title),
                style = MaterialTheme.typography.titleMedium,
            )
            val maxBytes = uiState.categories.maxOfOrNull { total -> total.bytes } ?: 0L
            if (uiState.categories.isEmpty() && !uiState.isLoading) {
                Text(
                    text = stringResource(id = R.string.storage_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            uiState.categories.forEach { total ->
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = categoryLabel(total.category),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = stringResource(
                                id = R.string.storage_category_detail,
                                StorageMath.formatSize(total.bytes),
                                total.fileCount,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    val fraction = if (maxBytes > 0L) {
                        (total.bytes.toFloat() / maxBytes).coerceIn(0f, 1f)
                    } else {
                        0f
                    }
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            if (uiState.appsBytes == null) {
                Text(
                    text = stringResource(id = R.string.storage_apps_unavailable),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Text(
                    text = stringResource(id = R.string.storage_documents_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun LargestFileRow(
    file: StorageFileInfo,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.name,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = file.path.ifBlank { file.mimeType.ifBlank { "—" } },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = StorageMath.formatSize(file.sizeBytes),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            IconButton(onClick = onOpen) {
                Icon(
                    imageVector = Icons.Outlined.OpenInNew,
                    contentDescription = stringResource(id = R.string.storage_open),
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = stringResource(id = R.string.action_delete),
                )
            }
        }
    }
}

@Composable
private fun DuplicatesCard(
    uiState: StorageUiState,
    onScan: () -> Unit,
    onCancel: () -> Unit,
    onToggle: (Long) -> Unit,
    onDeleteSelected: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(id = R.string.storage_duplicates_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(
                text = stringResource(id = R.string.storage_duplicates_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (uiState.isScanningDuplicates) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                Text(
                    text = stringResource(
                        id = R.string.storage_duplicates_progress,
                        uiState.duplicateProgress,
                        uiState.duplicateTotal,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                )
                TextButton(onClick = onCancel) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            } else {
                Button(onClick = onScan, modifier = Modifier.fillMaxWidth()) {
                    Text(text = stringResource(id = R.string.storage_duplicates_scan))
                }
            }

            if (!uiState.isScanningDuplicates && uiState.duplicatesScanned) {
                if (uiState.duplicates.isEmpty()) {
                    Notice(text = stringResource(id = R.string.storage_duplicates_none))
                } else {
                    val selectedCount = uiState.selectedDuplicateIds.size
                    Button(
                        onClick = onDeleteSelected,
                        enabled = selectedCount > 0,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(
                                id = R.string.storage_duplicates_delete,
                                selectedCount,
                            ),
                        )
                    }
                    uiState.duplicates.forEach { group ->
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Text(
                            text = stringResource(
                                id = R.string.storage_duplicates_group,
                                group.files.size,
                                StorageMath.formatSize(group.sizeBytes),
                                StorageMath.formatSize(group.wastedBytes),
                            ),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        group.files.forEach { file ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = file.id in uiState.selectedDuplicateIds,
                                    onCheckedChange = { onToggle(file.id) },
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = file.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = file.path.ifBlank { file.uri },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun categoryLabel(category: StorageCategory): String = stringResource(
    id = when (category) {
        StorageCategory.IMAGES -> R.string.storage_category_images
        StorageCategory.VIDEOS -> R.string.storage_category_videos
        StorageCategory.AUDIO -> R.string.storage_category_audio
        StorageCategory.DOCUMENTS -> R.string.storage_category_documents
        StorageCategory.APPS -> R.string.storage_category_apps
        StorageCategory.OTHER -> R.string.storage_category_other
    },
)

private fun openFile(context: android.content.Context, file: StorageFileInfo): Boolean = runCatching {
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(Uri.parse(file.uri), file.mimeType.ifBlank { "*/*" })
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, file.name))
    true
}.getOrDefault(false)

private fun StorageNotice.messageRes(): Int = when (this) {
    StorageNotice.DELETED -> R.string.storage_deleted
    StorageNotice.DELETE_FAILED -> R.string.storage_delete_failed
    StorageNotice.OPEN_FAILED -> R.string.storage_open_failed
    StorageNotice.HASH_LIMIT -> R.string.storage_hash_limit
}

