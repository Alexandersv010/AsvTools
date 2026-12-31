package com.alexandersv010.asvtools.feature.nfc.writer

import android.app.PendingIntent
import android.content.Intent
import android.content.IntentFilter
import android.nfc.NfcAdapter
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Nfc
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.alexandersv010.asvtools.MainActivity
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.feature.nfc.findComponentActivity
import com.alexandersv010.asvtools.feature.nfc.openNfcSettings
import com.alexandersv010.asvtools.feature.nfc.reader.NfcMessageCard
import com.alexandersv010.asvtools.feature.nfc.reader.NfcTagFormatter
import com.alexandersv010.asvtools.feature.nfc.reader.NfcValue
import com.alexandersv010.asvtools.feature.nfc.reader.NfcWaitingCard

/**
 * Escritor de etiquetas NFC.
 *
 * Fases: formulario → confirmación → espera (foreground dispatch) → escritura →
 * éxito o error. El bloqueo como solo lectura se pide después de escribir y
 * necesita su propia confirmación. La pantalla nunca escribe hasta que el
 * usuario pulsa el botón y confirma.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NfcWriterScreen(
    uiState: NfcWriterUiState,
    onBack: () -> Unit,
    onOpenHistory: () -> Unit,
    onDraftChanged: (NfcWriteDraft) -> Unit,
    onLockAfterWriteChanged: (Boolean) -> Unit,
    onStartWrite: () -> Unit,
    onCancelWrite: () -> Unit,
    onRetryWrite: () -> Unit,
    onWriteAnother: () -> Unit,
    onBackToForm: () -> Unit,
    onConfirmLock: () -> Unit,
    onDismissLock: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findComponentActivity() }
    val adapter = remember(context) { NfcAdapter.getDefaultAdapter(context) }
    val hasNfc = adapter != null
    var nfcEnabled by remember { mutableStateOf(adapter?.isEnabled == true) }
    val lifecycleOwner = LocalLifecycleOwner.current

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        nfcEnabled = adapter?.isEnabled == true
    }

    NfcWriteForegroundDispatch(
        adapter = adapter,
        activity = activity,
        listening = uiState.phase == NfcWritePhase.WAITING,
        lifecycleOwner = lifecycleOwner,
    )

    var showConfirmation by rememberSaveable { mutableStateOf(false) }
    var showAdvanced by rememberSaveable { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    LaunchedEffect(uiState.phase) {
        if (uiState.phase != NfcWritePhase.FORM) showConfirmation = false
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.nfc_writer_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenHistory) {
                        Icon(
                            imageVector = Icons.Outlined.History,
                            contentDescription = stringResource(
                                id = R.string.nfc_writer_history_action,
                            ),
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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!hasNfc) {
                item(key = "nfc-writer-no-hardware") {
                    NfcMessageCard(
                        title = stringResource(id = R.string.nfc_writer_no_hardware_title),
                        body = stringResource(id = R.string.nfc_writer_no_hardware_body),
                    )
                }
            } else if (!nfcEnabled) {
                item(key = "nfc-writer-disabled") {
                    NfcMessageCard(
                        title = stringResource(id = R.string.nfc_writer_disabled_title),
                        body = stringResource(id = R.string.nfc_writer_disabled_body),
                    )
                }
                item(key = "nfc-writer-open-settings") {
                    Button(
                        onClick = { context.openNfcSettings() },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Nfc,
                            contentDescription = null,
                        )
                        Text(
                            text = stringResource(id = R.string.nfc_reader_open_settings),
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
                if (uiState.phase == NfcWritePhase.WAITING) {
                    item(key = "nfc-writer-disabled-cancel") {
                        TextButton(onClick = onCancelWrite, modifier = Modifier.fillMaxWidth()) {
                            Text(text = stringResource(id = R.string.nfc_write_cancel_waiting))
                        }
                    }
                }
            } else {
                when (uiState.phase) {
                    NfcWritePhase.FORM -> {
                        item(key = "nfc-writer-types") {
                            NfcWriteTypeSelector(
                                selected = uiState.draft.type,
                                enabled = true,
                                onSelected = { type ->
                                    onDraftChanged(uiState.draft.copy(type = type))
                                },
                            )
                        }
                        item(key = "nfc-writer-form") {
                            NfcWriteForm(
                                draft = uiState.draft,
                                validation = uiState.validation,
                                enabled = true,
                                onDraftChanged = onDraftChanged,
                            )
                        }
                        item(key = "nfc-writer-advanced") {
                            NfcWriteAdvancedOptions(
                                expanded = showAdvanced,
                                lockAfterWrite = uiState.lockAfterWrite,
                                enabled = true,
                                onExpandedChange = { expanded -> showAdvanced = expanded },
                                onLockChanged = onLockAfterWriteChanged,
                            )
                        }
                        item(key = "nfc-writer-preview") {
                            NfcWritePreviewCard(preview = uiState.preview)
                        }
                        item(key = "nfc-writer-start") {
                            Button(
                                onClick = { showConfirmation = true },
                                enabled = uiState.preview != null,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(text = stringResource(id = R.string.nfc_write_action))
                            }
                        }
                    }

                    NfcWritePhase.WAITING -> item(key = "nfc-writer-waiting") {
                        NfcWaitingCard(
                            isReading = false,
                            title = stringResource(id = R.string.nfc_write_waiting_title),
                            body = stringResource(id = R.string.nfc_write_waiting_body),
                            action = { NfcWriteWaitingAction(onCancel = onCancelWrite) },
                        )
                    }

                    NfcWritePhase.WRITING -> item(key = "nfc-writer-writing") {
                        NfcWriteProgressCard()
                    }

                    NfcWritePhase.SUCCESS -> {
                        val result = uiState.result
                        if (result != null) {
                            item(key = "nfc-writer-success") {
                                NfcWriteSuccessCard(
                                    result = result,
                                    lockError = uiState.lockError,
                                    onWriteAnother = onWriteAnother,
                                    onBackToForm = onBackToForm,
                                )
                            }
                        }
                    }

                    NfcWritePhase.ERROR -> {
                        val failure = uiState.failure
                        if (failure != null) {
                            item(key = "nfc-writer-error") {
                                NfcWriteFailureCard(
                                    failure = failure,
                                    onRetry = onRetryWrite,
                                    onBackToForm = onBackToForm,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val preview = uiState.preview
    if (showConfirmation && preview != null) {
        ModalBottomSheet(
            onDismissRequest = { showConfirmation = false },
            sheetState = sheetState,
        ) {
            NfcWriteConfirmation(
                draft = uiState.draft,
                preview = preview,
                lockAfterWrite = uiState.lockAfterWrite,
                onConfirm = {
                    showConfirmation = false
                    onStartWrite()
                },
                onDismiss = { showConfirmation = false },
            )
        }
    }

    if (uiState.showLockConfirmation) {
        AlertDialog(
            onDismissRequest = onDismissLock,
            title = { Text(text = stringResource(id = R.string.nfc_write_lock_confirm_title)) },
            text = { Text(text = stringResource(id = R.string.nfc_write_lock_confirm_message)) },
            confirmButton = {
                TextButton(onClick = onConfirmLock) {
                    Text(text = stringResource(id = R.string.nfc_write_lock_confirm_action))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissLock) {
                    Text(text = stringResource(id = R.string.nfc_write_lock_confirm_cancel))
                }
            },
        )
    }
}

/** Resumen exacto de lo que se va a escribir, con el aviso de sobrescritura. */
@Composable
internal fun NfcWriteConfirmation(
    draft: NfcWriteDraft,
    preview: NfcWritePreview,
    lockAfterWrite: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(id = R.string.nfc_write_confirm_title),
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            text = stringResource(id = draft.type.labelRes()),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = stringResource(id = R.string.nfc_write_size_value, preview.sizeBytes),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 220.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            NfcValue(text = NfcTagFormatter.describeRecords(preview.records))
        }

        Text(
            text = stringResource(id = R.string.nfc_write_confirm_overwrite),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
        )

        if (lockAfterWrite) {
            Text(
                text = stringResource(id = R.string.nfc_write_confirm_lock_warning),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }

        Button(onClick = onConfirm, modifier = Modifier.fillMaxWidth()) {
            Text(text = stringResource(id = R.string.nfc_write_confirm_action))
        }
        TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
            Text(text = stringResource(id = R.string.nfc_cancel))
        }
    }
}

/**
 * Activa el foreground dispatch solo mientras se espera una etiqueta.
 *
 * Usa un PendingIntent propio con FLAG_ACTIVITY_SINGLE_TOP; el Tag llega a
 * `MainActivity.onNewIntent` y de ahí a [NfcWriteDispatcher]. Al salir de la
 * fase de espera o de la pantalla se desactiva: nunca convive con el reader
 * mode del lector.
 */
@Composable
internal fun NfcWriteForegroundDispatch(
    adapter: NfcAdapter?,
    activity: ComponentActivity?,
    listening: Boolean,
    lifecycleOwner: LifecycleOwner,
) {
    DisposableEffect(adapter, activity, lifecycleOwner, listening) {
        val currentAdapter = adapter
        val currentActivity = activity

        if (currentAdapter == null || currentActivity == null || !listening) {
            onDispose { }
        } else {
            val pendingIntent = PendingIntent.getActivity(
                currentActivity,
                0,
                Intent(currentActivity, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
            )
            val ndefFilter = IntentFilter(NfcAdapter.ACTION_NDEF_DISCOVERED).apply {
                addDataType("*/*")
            }
            val filters = arrayOf(
                ndefFilter,
                IntentFilter(NfcAdapter.ACTION_TAG_DISCOVERED),
            )
            var enabled = false

            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> {
                        if (currentAdapter.isEnabled) {
                            enabled = runCatching {
                                currentAdapter.enableForegroundDispatch(
                                    currentActivity,
                                    pendingIntent,
                                    filters,
                                    null,
                                )
                            }.isSuccess
                        }
                    }

                    Lifecycle.Event.ON_PAUSE -> {
                        if (enabled) {
                            runCatching {
                                currentAdapter.disableForegroundDispatch(currentActivity)
                            }
                        }
                        enabled = false
                    }

                    else -> Unit
                }
            }

            lifecycleOwner.lifecycle.addObserver(observer)

            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                if (enabled) {
                    runCatching { currentAdapter.disableForegroundDispatch(currentActivity) }
                }
            }
        }
    }
}
