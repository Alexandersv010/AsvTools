package com.alexandersv010.asvtools.feature.nfc.history

import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.data.local.entity.NfcTagEntity
import com.alexandersv010.asvtools.feature.nfc.reader.NfcInfoRow
import com.alexandersv010.asvtools.feature.nfc.reader.formatNfcTimestamp
import com.alexandersv010.asvtools.feature.nfc.reader.labelRes
import com.alexandersv010.asvtools.feature.nfc.reader.nfcTagKindOf
import com.alexandersv010.asvtools.feature.nfc.reader.nfcTagLabel
import kotlinx.coroutines.launch

/** Detalle de una etiqueta NFC guardada, con copiar, compartir y borrar. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NfcDetailScreen(
    uiState: NfcDetailUiState,
    onBack: () -> Unit,
    onDeleted: () -> Unit,
    onDeleteTag: () -> Unit,
    onDeleteErrorDismissed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val copyDoneMessage = stringResource(id = R.string.nfc_copy_done)
    val shareHeader = stringResource(id = R.string.nfc_share_header)
    val shareSubject = stringResource(id = R.string.nfc_share_subject)
    val shareChooser = stringResource(id = R.string.nfc_share_chooser)

    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(uiState.isDeleted) {
        if (uiState.isDeleted) onDeleted()
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.nfc_detail_title)) },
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
                        enabled = uiState.tag != null && !uiState.isDeleting,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(id = R.string.nfc_detail_delete),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        val tag = uiState.tag

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when {
                uiState.isLoading -> CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                )

                tag == null || uiState.isMissing -> Text(
                    text = stringResource(id = R.string.nfc_detail_missing),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(24.dp),
                    style = MaterialTheme.typography.bodyLarge,
                )

                else -> NfcDetailContent(
                    tag = tag,
                    deleteError = uiState.deleteError,
                    onDeleteErrorDismissed = onDeleteErrorDismissed,
                    onShare = {
                        context.shareText(
                            text = "$shareHeader\n\n${tag.content}",
                            subject = shareSubject,
                            chooserTitle = shareChooser,
                        )
                    },
                    onCopy = {
                        clipboard.setText(AnnotatedString(tag.content))
                        scope.launch { snackbarHostState.showSnackbar(copyDoneMessage) }
                    },
                )
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(text = stringResource(id = R.string.nfc_detail_delete_title)) },
            text = { Text(text = stringResource(id = R.string.nfc_detail_delete_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteTag()
                    },
                ) {
                    Text(text = stringResource(id = R.string.nfc_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(text = stringResource(id = R.string.nfc_cancel))
                }
            },
        )
    }
}

@Composable
private fun NfcDetailContent(
    tag: NfcTagEntity,
    deleteError: Boolean,
    onDeleteErrorDismissed: () -> Unit,
    onShare: () -> Unit,
    onCopy: () -> Unit,
) {
    val empty = stringResource(id = R.string.nfc_value_empty)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (deleteError) {
            item(key = "nfc-delete-error") {
                Column {
                    Text(
                        text = stringResource(id = R.string.nfc_detail_delete_error),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                    TextButton(onClick = onDeleteErrorDismissed) {
                        Text(text = stringResource(id = R.string.nfc_cancel))
                    }
                }
            }
        }

        item(key = "nfc-detail-header") {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Text(
                            text = stringResource(id = nfcTagKindOf(tag.type).labelRes()),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = nfcTagLabel(type = tag.type, summary = tag.summary),
                        style = MaterialTheme.typography.titleMedium,
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider()
                    Spacer(modifier = Modifier.height(4.dp))

                    NfcInfoRow(
                        label = stringResource(id = R.string.nfc_detail_date),
                        value = formatNfcTimestamp(tag.timestamp),
                    )
                    NfcInfoRow(
                        label = stringResource(id = R.string.nfc_field_origin),
                        value = stringResource(
                            id = if (tag.origin == NfcTagEntity.ORIGIN_WRITE) {
                                R.string.nfc_origin_write
                            } else {
                                R.string.nfc_origin_read
                            },
                        ),
                    )
                    NfcInfoRow(
                        label = stringResource(id = R.string.nfc_field_uid),
                        value = tag.uid.ifBlank { empty },
                    )
                    NfcInfoRow(
                        label = stringResource(id = R.string.nfc_field_technologies),
                        value = tag.technologies.ifBlank { empty },
                    )
                    NfcInfoRow(
                        label = stringResource(id = R.string.nfc_field_capacity),
                        value = if (tag.capacityBytes > 0) {
                            stringResource(id = R.string.nfc_capacity_value, tag.capacityBytes)
                        } else {
                            empty
                        },
                    )
                    NfcInfoRow(
                        label = stringResource(id = R.string.nfc_field_writable),
                        value = when (tag.isWritable) {
                            true -> stringResource(id = R.string.nfc_writable_yes)
                            false -> stringResource(id = R.string.nfc_writable_no)
                            null -> stringResource(id = R.string.nfc_writable_unknown)
                        },
                    )
                }
            }
        }

        item(key = "nfc-detail-content") {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = stringResource(id = R.string.nfc_detail_content),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        SelectionContainer {
                            Text(
                                text = tag.content,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }
            }
        }

        item(key = "nfc-detail-actions") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onShare, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(id = R.string.nfc_detail_share))
                }
                OutlinedButton(onClick = onCopy, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = stringResource(id = R.string.nfc_detail_copy))
                }
            }
        }
    }
}

/** Comparte texto plano con el selector del sistema. */
private fun Context.shareText(text: String, subject: String, chooserTitle: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching { startActivity(Intent.createChooser(send, chooserTitle)) }
}
