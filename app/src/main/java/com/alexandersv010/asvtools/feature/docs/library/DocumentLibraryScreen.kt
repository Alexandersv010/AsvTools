package com.alexandersv010.asvtools.feature.docs.library

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * «Documentos guardados»: lista, búsqueda y acciones.
 *
 * Abrir usa el lector PDF del sistema con una URI de FileProvider; compartir
 * manda el mismo PDF con `ACTION_SEND`. Nada sale del móvil salvo cuando el
 * usuario elige compartir.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentLibraryScreen(
    uiState: DocumentLibraryUiState,
    onBack: () -> Unit,
    onQuery: (String) -> Unit,
    fileUri: (LibraryDocument) -> Uri?,
    onShareRecorded: (LibraryDocument) -> Unit,
    onNoViewer: () -> Unit,
    onAskDelete: (LibraryDocument) -> Unit,
    onConfirmDelete: () -> Unit,
    onCancelDelete: () -> Unit,
    onStartRename: (LibraryDocument) -> Unit,
    onRenameText: (String) -> Unit,
    onConfirmRename: () -> Unit,
    onCancelRename: () -> Unit,
    onNoticeShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val deletedMessage = stringResource(id = R.string.docs_library_deleted)
    val deleteFailedMessage = stringResource(id = R.string.docs_library_delete_failed)
    val renameFailedMessage = stringResource(id = R.string.docs_library_rename_failed)
    val shareFailedMessage = stringResource(id = R.string.docs_library_share_failed)
    val noViewerMessage = stringResource(id = R.string.docs_library_no_viewer)

    LaunchedEffect(uiState.notice) {
        val message = when (uiState.notice) {
            LibraryNotice.DELETED -> deletedMessage
            LibraryNotice.DELETE_FAILED -> deleteFailedMessage
            LibraryNotice.RENAME_FAILED -> renameFailedMessage
            LibraryNotice.SHARE_FAILED -> shareFailedMessage
            LibraryNotice.NO_VIEWER -> noViewerMessage
            null -> return@LaunchedEffect
        }
        snackbarHostState.showSnackbar(message)
        onNoticeShown()
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.docs_library_title)) },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
        ) {
            OutlinedTextField(
                value = uiState.query,
                onValueChange = onQuery,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(text = stringResource(id = R.string.docs_library_search)) },
                leadingIcon = {
                    Icon(imageVector = Icons.Outlined.Search, contentDescription = null)
                },
                trailingIcon = {
                    if (uiState.query.isNotEmpty()) {
                        IconButton(onClick = { onQuery("") }) {
                            Icon(
                                imageVector = Icons.Filled.Clear,
                                contentDescription = stringResource(id = R.string.docs_library_clear_search),
                            )
                        }
                    }
                },
            )

            if (uiState.documents.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Description,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = if (uiState.query.isBlank()) {
                            stringResource(id = R.string.docs_library_empty)
                        } else {
                            stringResource(id = R.string.docs_library_no_results)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(items = uiState.documents, key = { document -> document.id }) { document ->
                        DocumentRow(
                            document = document,
                            onOpen = {
                                val uri = fileUri(document) ?: return@DocumentRow
                                try {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(uri, "application/pdf")
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        },
                                    )
                                } catch (_: ActivityNotFoundException) {
                                    onNoViewer()
                                }
                            },
                            onShare = {
                                val uri = fileUri(document) ?: return@DocumentRow
                                try {
                                    val send = Intent(Intent.ACTION_SEND).apply {
                                        type = "application/pdf"
                                        putExtra(Intent.EXTRA_STREAM, uri)
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(Intent.createChooser(send, document.name))
                                    onShareRecorded(document)
                                } catch (_: ActivityNotFoundException) {
                                    onNoViewer()
                                }
                            },
                            onRename = { onStartRename(document) },
                            onDelete = { onAskDelete(document) },
                        )
                    }
                }
            }
        }
    }

    uiState.pendingDelete?.let { document ->
        AlertDialog(
            onDismissRequest = onCancelDelete,
            title = { Text(text = stringResource(id = R.string.docs_library_delete_title)) },
            text = {
                Text(text = stringResource(id = R.string.docs_library_delete_message, document.name))
            },
            confirmButton = {
                TextButton(onClick = onConfirmDelete) {
                    Text(text = stringResource(id = R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = onCancelDelete) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            },
        )
    }

    uiState.pendingRename?.let { document ->
        AlertDialog(
            onDismissRequest = onCancelRename,
            title = { Text(text = stringResource(id = R.string.docs_library_rename_title)) },
            text = {
                OutlinedTextField(
                    value = uiState.renameText,
                    onValueChange = onRenameText,
                    singleLine = true,
                    label = { Text(text = stringResource(id = R.string.docs_scanner_name)) },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = onConfirmRename,
                    enabled = uiState.renameText.isNotBlank() &&
                        uiState.renameText != document.name,
                ) {
                    Text(text = stringResource(id = R.string.action_save))
                }
            },
            dismissButton = {
                TextButton(onClick = onCancelRename) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun DocumentRow(
    document: LibraryDocument,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }

    Card(onClick = onOpen, modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(width = 54.dp, height = 72.dp)
                    .background(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(4.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                val thumbnail = document.thumbnail
                if (thumbnail != null) {
                    Image(
                        bitmap = thumbnail.asImageBitmap(),
                        contentDescription = document.name,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Description,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = document.name,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(
                        id = R.string.docs_library_details,
                        document.pageCount,
                        formatDate(document.createdAt),
                        document.sizeLabel,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = stringResource(id = R.string.docs_library_actions),
                    )
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(text = stringResource(id = R.string.action_open)) },
                        leadingIcon = {
                            Icon(imageVector = Icons.Outlined.OpenInNew, contentDescription = null)
                        },
                        onClick = {
                            menuOpen = false
                            onOpen()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(text = stringResource(id = R.string.action_share)) },
                        leadingIcon = {
                            Icon(imageVector = Icons.Outlined.Share, contentDescription = null)
                        },
                        onClick = {
                            menuOpen = false
                            onShare()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(text = stringResource(id = R.string.action_rename)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.DriveFileRenameOutline,
                                contentDescription = null,
                            )
                        },
                        onClick = {
                            menuOpen = false
                            onRename()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text(text = stringResource(id = R.string.action_delete)) },
                        leadingIcon = {
                            Icon(imageVector = Icons.Outlined.Delete, contentDescription = null)
                        },
                        onClick = {
                            menuOpen = false
                            onDelete()
                        },
                    )
                }
            }
        }
    }
}

/** Fecha corta y local, por ejemplo «11 dic 2026, 14:30». */
private fun formatDate(timestamp: Long): String {
    val formatter = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale("es", "ES"))
    return Instant.ofEpochMilli(timestamp)
        .atZone(ZoneId.systemDefault())
        .format(formatter)
}
