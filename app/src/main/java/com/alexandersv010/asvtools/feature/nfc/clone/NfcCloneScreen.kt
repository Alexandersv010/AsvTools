package com.alexandersv010.asvtools.feature.nfc.clone

import android.nfc.NfcAdapter
import android.nfc.Tag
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Nfc
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import com.alexandersv010.asvtools.feature.nfc.findComponentActivity
import com.alexandersv010.asvtools.feature.nfc.openNfcSettings
import com.alexandersv010.asvtools.feature.nfc.reader.labelRes
import com.alexandersv010.asvtools.feature.nfc.writer.NfcWriteOutcome

private val CLONE_READER_FLAGS: Int = NfcAdapter.FLAG_READER_NFC_A or
    NfcAdapter.FLAG_READER_NFC_B or
    NfcAdapter.FLAG_READER_NFC_F or
    NfcAdapter.FLAG_READER_NFC_V

/**
 * Copiar una etiqueta NFC en otra.
 *
 * El lector se activa solo mientras la pantalla está en primer plano. La
 * primera etiqueta se guarda en memoria y la siguiente recibe una copia
 * exacta del mensaje NDEF; nada sale del móvil.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NfcCloneScreen(
    uiState: NfcCloneUiState,
    onBack: () -> Unit,
    onTagDiscovered: (Tag) -> Unit,
    onWriteAnother: () -> Unit,
    onRetryTarget: () -> Unit,
    onChangeSource: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findComponentActivity() }
    val adapter = remember(context) { NfcAdapter.getDefaultAdapter(context) }
    val hasNfc = adapter != null
    var nfcEnabled by remember { mutableStateOf(adapter?.isEnabled == true) }

    val lifecycleOwner = LocalLifecycleOwner.current
    val latestTagHandler = rememberUpdatedState(onTagDiscovered)

    DisposableEffect(adapter, activity, lifecycleOwner) {
        val currentAdapter = adapter
        val currentActivity = activity

        if (currentAdapter == null || currentActivity == null) {
            onDispose { }
        } else {
            val readerCallback = NfcAdapter.ReaderCallback { tag ->
                latestTagHandler.value(tag)
            }

            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> {
                        nfcEnabled = currentAdapter.isEnabled
                        if (nfcEnabled) {
                            runCatching {
                                currentAdapter.enableReaderMode(
                                    currentActivity,
                                    readerCallback,
                                    CLONE_READER_FLAGS,
                                    null,
                                )
                            }
                        }
                    }

                    Lifecycle.Event.ON_PAUSE -> {
                        runCatching { currentAdapter.disableReaderMode(currentActivity) }
                    }

                    else -> Unit
                }
            }

            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                runCatching { currentAdapter.disableReaderMode(currentActivity) }
            }
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.nfc_clone_title)) },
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
            contentPadding = PaddingValues(
                start = Spacing.lg,
                top = Spacing.sm,
                end = Spacing.lg,
                bottom = Spacing.xl,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            item(key = "clone-intro") {
                Text(
                    text = stringResource(id = R.string.nfc_clone_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (!hasNfc) {
                item(key = "clone-no-hardware") {
                    CloneInfoCard(
                        title = stringResource(id = R.string.nfc_reader_no_hardware_title),
                        body = stringResource(id = R.string.nfc_reader_no_hardware_body),
                    )
                }
            } else if (!nfcEnabled) {
                item(key = "clone-disabled") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(Spacing.lg)) {
                            Text(
                                text = stringResource(id = R.string.nfc_reader_disabled_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(modifier = Modifier.height(Spacing.xs))
                            Text(
                                text = stringResource(id = R.string.nfc_reader_disabled_body),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(Spacing.md))
                            Button(onClick = { context.openNfcSettings() }) {
                                Icon(
                                    imageVector = Icons.Outlined.Nfc,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = stringResource(id = R.string.nfc_reader_open_settings))
                            }
                        }
                    }
                }
            } else {
                item(key = "clone-source") {
                    SourceCard(
                        uiState = uiState,
                        onChangeSource = onChangeSource,
                    )
                }

                uiState.message?.let { message ->
                    item(key = "clone-message") {
                        CloneInfoCard(
                            title = stringResource(id = R.string.nfc_clone_notice_title),
                            body = stringResource(id = message.labelRes()),
                            isError = true,
                        )
                    }
                }

                item(key = "clone-target") {
                    TargetCard(
                        uiState = uiState,
                        onWriteAnother = onWriteAnother,
                        onRetryTarget = onRetryTarget,
                        onChangeSource = onChangeSource,
                    )
                }

                item(key = "clone-note") {
                    Text(
                        text = stringResource(id = R.string.nfc_clone_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = Spacing.sm),
                    )
                }
            }
        }
    }
}

@Composable
private fun SourceCard(
    uiState: NfcCloneUiState,
    onChangeSource: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(Spacing.lg)) {
            Text(
                text = stringResource(id = R.string.nfc_clone_source_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(Spacing.xs))

            val source = uiState.source
            if (source == null) {
                Text(
                    text = stringResource(id = R.string.nfc_clone_source_waiting),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (uiState.isWorking) {
                    Spacer(modifier = Modifier.height(Spacing.sm))
                    WorkingRow(text = stringResource(id = R.string.nfc_clone_reading_source))
                }
            } else {
                Text(
                    text = stringResource(id = source.kind.labelRes()),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                if (source.summary.isNotBlank()) {
                    Text(
                        text = source.summary,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Text(
                    text = NfcCloneRules.summary(source.records.size, source.bytes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(Spacing.sm))
                OutlinedButton(
                    onClick = onChangeSource,
                    enabled = !uiState.isWorking && uiState.phase != NfcClonePhase.WRITING,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.nfc_clone_change_source))
                }
            }
        }
    }
}

@Composable
private fun TargetCard(
    uiState: NfcCloneUiState,
    onWriteAnother: () -> Unit,
    onRetryTarget: () -> Unit,
    onChangeSource: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(Spacing.lg)) {
            Text(
                text = stringResource(id = R.string.nfc_clone_target_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(Spacing.xs))

            when (uiState.phase) {
                NfcClonePhase.WAITING_SOURCE -> Text(
                    text = stringResource(id = R.string.nfc_clone_target_waiting_source),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                NfcClonePhase.WAITING_TARGET -> {
                    Text(
                        text = stringResource(id = R.string.nfc_clone_target_waiting),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                NfcClonePhase.WRITING -> WorkingRow(
                    text = stringResource(id = R.string.nfc_clone_writing),
                )

                NfcClonePhase.SUCCESS -> {
                    Text(
                        text = stringResource(id = R.string.nfc_clone_success_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(Spacing.xs))
                    Text(
                        text = stringResource(
                            id = R.string.nfc_clone_success_body,
                            uiState.bytesWritten ?: 0,
                            uiState.targetUid.orEmpty().ifBlank { "—" },
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(modifier = Modifier.height(Spacing.sm))
                    Button(
                        onClick = onWriteAnother,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = stringResource(id = R.string.nfc_clone_write_another))
                    }
                    OutlinedButton(
                        onClick = onChangeSource,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = Spacing.xs),
                    ) {
                        Text(text = stringResource(id = R.string.nfc_clone_change_source))
                    }
                }

                NfcClonePhase.ERROR -> {
                    Text(
                        text = stringResource(id = R.string.nfc_clone_error_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                    Spacer(modifier = Modifier.height(Spacing.xs))
                    Text(
                        text = failureText(uiState.failure),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(Spacing.sm))
                    Button(
                        onClick = onRetryTarget,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = stringResource(id = R.string.nfc_clone_retry))
                    }
                    OutlinedButton(
                        onClick = onChangeSource,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = Spacing.xs),
                    ) {
                        Text(text = stringResource(id = R.string.nfc_clone_change_source))
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkingRow(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
    ) {
        CircularProgressIndicator(modifier = Modifier.size(20.dp))
        Text(text = text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun CloneInfoCard(
    title: String,
    body: String,
    isError: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(Spacing.lg)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(Spacing.xs))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun failureText(outcome: NfcWriteOutcome?): String = when (outcome) {
    is NfcWriteOutcome.ReadOnly -> stringResource(id = R.string.nfc_clone_error_read_only)
    is NfcWriteOutcome.TooLarge -> stringResource(
        id = R.string.nfc_clone_error_too_large,
        outcome.requiredBytes,
        outcome.capacityBytes,
    )

    is NfcWriteOutcome.NotSupported -> stringResource(id = R.string.nfc_clone_error_not_supported)
    is NfcWriteOutcome.FormatFailed -> stringResource(id = R.string.nfc_clone_error_format)
    is NfcWriteOutcome.TagLost -> stringResource(id = R.string.nfc_clone_error_tag_lost)
    is NfcWriteOutcome.TimedOut -> stringResource(id = R.string.nfc_clone_error_timeout)
    is NfcWriteOutcome.Failed -> stringResource(id = R.string.nfc_clone_error_failed)
    is NfcWriteOutcome.Success -> ""
    null -> stringResource(id = R.string.nfc_clone_error_failed)
}

private fun NfcCloneMessage.labelRes(): Int = when (this) {
    NfcCloneMessage.SOURCE_NO_NDEF -> R.string.nfc_clone_message_no_ndef
    NfcCloneMessage.SOURCE_EMPTY -> R.string.nfc_clone_message_empty
    NfcCloneMessage.SOURCE_TOO_LARGE -> R.string.nfc_clone_message_too_large
    NfcCloneMessage.SOURCE_READ_FAILED -> R.string.nfc_clone_message_read_failed
    NfcCloneMessage.SAME_TAG -> R.string.nfc_clone_message_same_tag
}
