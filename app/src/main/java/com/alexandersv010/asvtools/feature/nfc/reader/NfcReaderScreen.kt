package com.alexandersv010.asvtools.feature.nfc.reader

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.provider.Settings
import androidx.activity.ComponentActivity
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Nfc
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.alexandersv010.asvtools.R
import kotlinx.coroutines.launch

/**
 * Flags del reader mode: las cuatro tecnologías NFC que admite Android.
 *
 * No se usa `FLAG_READER_SKIP_NDEF_CHECK`: el sistema lee y valida el NDEF y la
 * app parsea después el `NdefMessage` con `Ndef.get(tag)`. Tampoco se usa
 * `FLAG_READER_NO_PLATFORM_SOUNDS`, así el usuario oye el pitido del sistema.
 */
private val READER_FLAGS: Int = NfcAdapter.FLAG_READER_NFC_A or
    NfcAdapter.FLAG_READER_NFC_B or
    NfcAdapter.FLAG_READER_NFC_F or
    NfcAdapter.FLAG_READER_NFC_V

/**
 * Lector de etiquetas NFC.
 *
 * Activa `enableReaderMode` al volver a primer plano y lo desactiva al salir
 * (`disableReaderMode`), de modo que la app no retiene el lector cuando no se
 * ve. Si el móvil no tiene NFC o lo tiene apagado, lo explica sin romper nada.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NfcReaderScreen(
    uiState: NfcReaderUiState,
    onBack: () -> Unit,
    onOpenHistory: () -> Unit,
    onTagDiscovered: (Tag) -> Unit,
    onSaveTag: () -> Unit,
    onNoticeShown: () -> Unit,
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
                                    READER_FLAGS,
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

    val snackbarHostState = remember { SnackbarHostState() }
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val copyDoneMessage = stringResource(id = R.string.nfc_copy_done)
    val savedMessage = stringResource(id = R.string.nfc_saved_message)
    val saveErrorMessage = stringResource(id = R.string.nfc_save_error)
    val shareHeader = stringResource(id = R.string.nfc_share_header)
    val shareSubject = stringResource(id = R.string.nfc_share_subject)
    val shareChooser = stringResource(id = R.string.nfc_share_chooser)

    LaunchedEffect(uiState.notice) {
        val notice = uiState.notice ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(
            if (notice == NfcSaveNotice.SAVED) savedMessage else saveErrorMessage,
        )
        onNoticeShown()
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.nfc_reader_title)) },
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
                                id = R.string.nfc_reader_history_action,
                            ),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        val scan = uiState.scan

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (!hasNfc) {
                item(key = "nfc-no-hardware") {
                    NfcMessageCard(
                        title = stringResource(id = R.string.nfc_reader_no_hardware_title),
                        body = stringResource(id = R.string.nfc_reader_no_hardware_body),
                    )
                }
            } else {
                if (!nfcEnabled) {
                    item(key = "nfc-disabled") {
                        NfcNoticeCard(
                            title = stringResource(id = R.string.nfc_reader_disabled_title),
                            body = stringResource(id = R.string.nfc_reader_disabled_body),
                            action = {
                                Button(onClick = { context.openNfcSettings() }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Nfc,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(
                                            id = R.string.nfc_reader_open_settings,
                                        ),
                                    )
                                }
                            },
                        )
                    }
                }

                if (nfcEnabled) {
                    if (scan == null) {
                        item(key = "nfc-waiting") {
                            NfcWaitingCard(isReading = uiState.isReading)
                        }
                    }

                    if (uiState.readError) {
                        item(key = "nfc-read-error") {
                            NfcMessageCard(
                                title = stringResource(id = R.string.nfc_reader_error_title),
                                body = stringResource(id = R.string.nfc_reader_error_body),
                            )
                        }
                    }

                    if (scan != null) {
                        item(key = "nfc-summary") {
                            NfcTagSummaryCard(scan = scan)
                        }

                        itemsIndexed(
                            items = scan.records,
                            key = { index, _ -> "nfc-record-$index" },
                        ) { index, record ->
                            NfcRecordCard(record = record, index = index)
                        }

                        item(key = "nfc-actions") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onSaveTag,
                                    enabled = !uiState.isSaved && !uiState.isSaving,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Save,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = stringResource(
                                            id = if (uiState.isSaved) {
                                                R.string.nfc_saved_action
                                            } else {
                                                R.string.nfc_save_action
                                            },
                                        ),
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            val text = NfcTagFormatter.describe(scan)
                                            context.shareText(
                                                text = "$shareHeader\n\n$text",
                                                subject = shareSubject,
                                                chooserTitle = shareChooser,
                                            )
                                        },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Share,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(text = stringResource(id = R.string.nfc_share_tag_action))
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            clipboard.setText(
                                                AnnotatedString(NfcTagFormatter.describe(scan)),
                                            )
                                            scope.launch {
                                                snackbarHostState.showSnackbar(copyDoneMessage)
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.ContentCopy,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(text = stringResource(id = R.string.nfc_copy_action))
                                    }
                                }
                            }
                        }

                        item(key = "nfc-waiting-again") {
                            NfcWaitingCard(isReading = false, compact = true)
                        }
                    }
                }
            }
        }
    }
}

/** Tarjeta informativa con una acción, para el aviso de NFC desactivado. */
@Composable
private fun NfcNoticeCard(
    title: String,
    body: String,
    action: @Composable () -> Unit,
    modifier: Modifier = Modifier,
) {
    androidx.compose.material3.Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            action()
        }
    }
}

/** Abre los ajustes de NFC; si el dispositivo no los expone, los de conectividad. */
private fun Context.openNfcSettings() {
    val nfcSettings = Intent(Settings.ACTION_NFC_SETTINGS)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val opened = runCatching { startActivity(nfcSettings) }.isSuccess
    if (!opened) {
        runCatching {
            startActivity(
                Intent(Settings.ACTION_WIRELESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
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

/** Activity que aloja la composición; el reader mode la necesita. */
private fun Context.findComponentActivity(): ComponentActivity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is ComponentActivity) return current
        current = current.baseContext
    }
    return current as? ComponentActivity
}
