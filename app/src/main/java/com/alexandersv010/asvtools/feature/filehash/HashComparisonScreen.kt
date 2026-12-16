package com.alexandersv010.asvtools.feature.filehash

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Fingerprint
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.feature.images.formatFileSize
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.launch

/**
 * «Comparar archivos por hash».
 *
 * Dos huecos independientes, cada uno con el selector de documentos del
 * sistema. Mientras se leen se ve el progreso y se puede cancelar; al terminar
 * aparecen MD5, SHA-1 y SHA-256 con su botón de copiar.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HashComparisonScreen(
    uiState: HashUiState,
    onBack: () -> Unit,
    onPick: (HashSlot, Uri) -> Unit,
    onClear: (HashSlot) -> Unit,
    onCancel: (HashSlot) -> Unit,
    onRetry: (HashSlot) -> Unit,
    onHashAnyway: () -> Unit,
    onNoticeShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val fileErrorMessage = stringResource(id = R.string.hash_file_error)
    val hashErrorMessage = stringResource(id = R.string.hash_calculate_error)
    val copiedMessage = stringResource(id = R.string.hash_copied)

    val pickFirst = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) onPick(HashSlot.FIRST, uri) }

    val pickSecond = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) onPick(HashSlot.SECOND, uri) }

    LaunchedEffect(uiState.notice) {
        val notice = uiState.notice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            when (notice) {
                HashNotice.FILE_FAILED -> fileErrorMessage
                HashNotice.HASH_FAILED -> hashErrorMessage
            },
        )
        onNoticeShown()
    }

    val copy: (String) -> Unit = { value ->
        clipboard.setText(AnnotatedString(value))
        scope.launch { snackbarHostState.showSnackbar(copiedMessage) }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.hash_title)) },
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
            item(key = "intro") {
                Text(
                    text = stringResource(id = R.string.hash_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item(key = "first") {
                HashSlotCard(
                    title = stringResource(id = R.string.hash_slot_first),
                    slot = uiState.first,
                    onPick = { pickFirst.launch(arrayOf("*/*")) },
                    onClear = { onClear(HashSlot.FIRST) },
                    onCancel = { onCancel(HashSlot.FIRST) },
                    onRetry = { onRetry(HashSlot.FIRST) },
                    onCopy = copy,
                )
            }

            item(key = "second") {
                HashSlotCard(
                    title = stringResource(id = R.string.hash_slot_second),
                    slot = uiState.second,
                    onPick = { pickSecond.launch(arrayOf("*/*")) },
                    onClear = { onClear(HashSlot.SECOND) },
                    onCancel = { onCancel(HashSlot.SECOND) },
                    onRetry = { onRetry(HashSlot.SECOND) },
                    onCopy = copy,
                )
            }

            item(key = "comparison") {
                ComparisonCard(
                    comparison = uiState.comparison,
                    canHashAnyway = uiState.canHashAnyway,
                    onHashAnyway = onHashAnyway,
                )
            }

        }
    }
}

@Composable
private fun HashSlotCard(
    title: String,
    slot: HashSlotUi,
    onPick: () -> Unit,
    onClear: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    onCopy: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val info = slot.info

    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )

            if (info == null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(id = R.string.hash_slot_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = onPick, modifier = Modifier.fillMaxWidth()) {
                    Icon(imageVector = Icons.Outlined.Fingerprint, contentDescription = null)
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(text = stringResource(id = R.string.hash_pick))
                }
            } else {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = info.name,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(
                    id = R.string.hash_file_meta,
                    formatFileSize(info.sizeBytes),
                    formatDate(info.lastModifiedMillis),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            when (val status = slot.status) {
                is HashSlotStatus.Working -> {
                    Spacer(modifier = Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { status.progress },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(id = R.string.hash_calculating),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        TextButton(onClick = onCancel) {
                            Text(text = stringResource(id = R.string.hash_cancel))
                        }
                    }
                }

                is HashSlotStatus.Done -> {
                    Spacer(modifier = Modifier.height(8.dp))
                    HashAlgorithm.all.forEach { algorithm ->
                        HashRow(
                            label = algorithm.label,
                            value = status.digests[algorithm].orEmpty(),
                            onCopy = onCopy,
                        )
                    }
                }

                is HashSlotStatus.Failed -> {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(id = R.string.hash_calculate_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                    TextButton(onClick = onRetry) {
                        Text(text = stringResource(id = R.string.hash_retry))
                    }
                }

                HashSlotStatus.Empty -> {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(onClick = onPick, modifier = Modifier.weight(1f)) {
                            Text(text = stringResource(id = R.string.hash_change))
                        }
                        TextButton(onClick = onClear) {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = null,
                            )
                            Text(text = stringResource(id = R.string.hash_clear))
                        }
                    }
                }
            }

            if (slot.status !is HashSlotStatus.Empty) {
                TextButton(onClick = onClear) {
                    Text(text = stringResource(id = R.string.hash_clear))
                }
            }
            }
        }
    }
}

@Composable
private fun HashRow(
    label: String,
    value: String,
    onCopy: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth().padding(top = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { onCopy(value) }) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = stringResource(id = R.string.hash_copy),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        SelectionContainer {
            Text(
                text = value,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 12.sp,
                ),
            )
        }
    }
}

@Composable
private fun ComparisonCard(
    comparison: HashComparison?,
    canHashAnyway: Boolean,
    onHashAnyway: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            when (comparison) {
                HashComparison.IDENTICAL -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = stringResource(id = R.string.hash_identical),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    Text(
                        text = stringResource(id = R.string.hash_identical_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }

                HashComparison.DIFFERENT -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                        )
                        Text(
                            text = stringResource(id = R.string.hash_different),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    Text(
                        text = stringResource(id = R.string.hash_different_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }

                HashComparison.SIZE_DIFFERENT -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                        )
                        Text(
                            text = stringResource(id = R.string.hash_different),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                    Text(
                        text = stringResource(id = R.string.hash_size_different_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                    if (canHashAnyway) {
                        TextButton(onClick = onHashAnyway) {
                            Text(text = stringResource(id = R.string.hash_anyway))
                        }
                    }
                }

                null -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text(
                        text = stringResource(id = R.string.hash_waiting),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (comparison != null) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                Text(
                    text = stringResource(id = R.string.hash_private_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun formatDate(millis: Long): String {
    if (millis <= 0L) return "—"
    return runCatching {
        DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
            .format(Date(millis))
    }.getOrDefault("—")
}
