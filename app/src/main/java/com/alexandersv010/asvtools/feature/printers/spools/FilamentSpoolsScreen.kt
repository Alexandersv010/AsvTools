package com.alexandersv010.asvtools.feature.printers.spools

import android.nfc.NfcAdapter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Nfc
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.ui.components.AsvChip
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import com.alexandersv010.asvtools.data.local.entity.FilamentSpoolEntity
import com.alexandersv010.asvtools.feature.nfc.findComponentActivity
import com.alexandersv010.asvtools.feature.nfc.openNfcSettings
import com.alexandersv010.asvtools.feature.printers.gcode.FilamentMaterial
import java.util.Locale

private val SPOOL_READER_FLAGS: Int = NfcAdapter.FLAG_READER_NFC_A or
    NfcAdapter.FLAG_READER_NFC_B or
    NfcAdapter.FLAG_READER_NFC_F or
    NfcAdapter.FLAG_READER_NFC_V

/**
 * Bobinas de filamento: inventario local, consumo manual o desde G-code y
 * etiquetas NFC OpenSpool (lectura y escritura).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilamentSpoolsScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FilamentSpoolsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val pickGcode = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) viewModel.pickGcode(uri) }

    val adapter = remember(context) { NfcAdapter.getDefaultAdapter(context) }
    val activity = remember(context) { context.findComponentActivity() }
    var nfcEnabled by remember { mutableStateOf(adapter?.isEnabled == true) }
    val nfcActive = uiState.nfcMode != null && !uiState.nfcBusy
    val lifecycleOwner = LocalLifecycleOwner.current
    val latestTagHandler = rememberUpdatedState(viewModel::onTagDiscovered)

    DisposableEffect(adapter, activity, lifecycleOwner, nfcActive) {
        val currentAdapter = adapter
        val currentActivity = activity
        if (currentAdapter == null || currentActivity == null || !nfcActive) {
            onDispose { }
        } else {
            val callback = NfcAdapter.ReaderCallback { tag -> latestTagHandler.value(tag) }
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> {
                        nfcEnabled = currentAdapter.isEnabled
                        if (nfcEnabled) {
                            runCatching {
                                currentAdapter.enableReaderMode(
                                    currentActivity,
                                    callback,
                                    SPOOL_READER_FLAGS,
                                    null,
                                )
                            }
                        }
                    }

                    Lifecycle.Event.ON_PAUSE ->
                        runCatching { currentAdapter.disableReaderMode(currentActivity) }

                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                nfcEnabled = currentAdapter.isEnabled
                if (nfcEnabled) {
                    runCatching {
                        currentAdapter.enableReaderMode(
                            currentActivity,
                            callback,
                            SPOOL_READER_FLAGS,
                            null,
                        )
                    }
                }
            }
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                runCatching { currentAdapter.disableReaderMode(currentActivity) }
            }
        }
    }

    val noticeMessage = when (uiState.notice) {
        SpoolNotice.SAVED -> stringResource(id = R.string.spool_notice_saved)
        SpoolNotice.DELETED -> stringResource(id = R.string.spool_notice_deleted)
        SpoolNotice.CONSUMED -> stringResource(id = R.string.spool_notice_consumed)
        SpoolNotice.GCODE_FAILED -> stringResource(id = R.string.spool_notice_gcode_failed)
        SpoolNotice.GCODE_APPLIED -> stringResource(id = R.string.spool_notice_gcode_applied)
        SpoolNotice.NFC_READ_OK -> stringResource(id = R.string.spool_notice_nfc_read_ok)
        SpoolNotice.NFC_READ_NOT_OPENSPOOL ->
            stringResource(id = R.string.spool_notice_nfc_not_openspool)
        SpoolNotice.NFC_READ_FAILED -> stringResource(id = R.string.spool_notice_nfc_read_failed)
        SpoolNotice.NFC_WRITE_OK -> stringResource(id = R.string.spool_notice_nfc_write_ok)
        SpoolNotice.NFC_WRITE_READ_ONLY ->
            stringResource(id = R.string.spool_notice_nfc_write_read_only)
        SpoolNotice.NFC_WRITE_TOO_LARGE ->
            stringResource(id = R.string.spool_notice_nfc_write_too_large)
        SpoolNotice.NFC_WRITE_FAILED -> stringResource(id = R.string.spool_notice_nfc_write_failed)
        null -> null
    }
    LaunchedEffect(uiState.notice, noticeMessage) {
        val message = noticeMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        viewModel.clearNotice()
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.spool_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = viewModel::startNfcRead) {
                        Icon(
                            imageVector = Icons.Outlined.Nfc,
                            contentDescription = stringResource(id = R.string.spool_nfc_read_action),
                        )
                    }
                    IconButton(onClick = viewModel::openNewForm) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = stringResource(id = R.string.spool_add),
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
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "spool-intro") {
                Text(
                    text = stringResource(id = R.string.spool_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (uiState.loading) {
                item(key = "spool-loading") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp))
                        Text(
                            text = stringResource(id = R.string.spool_loading),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            } else if (uiState.spools.isEmpty()) {
                item(key = "spool-empty") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = stringResource(id = R.string.spool_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(id = R.string.spool_empty_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = viewModel::openNewForm,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(text = stringResource(id = R.string.spool_add))
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = viewModel::startNfcRead,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(text = stringResource(id = R.string.spool_nfc_read_action))
                            }
                        }
                    }
                }
            } else {
                items(items = uiState.spools, key = { spool -> spool.id }) { spool ->
                    SpoolRow(spool = spool, onClick = { viewModel.selectSpool(spool.id) })
                }
            }
            item(key = "spool-note") {
                Text(
                    text = stringResource(id = R.string.spool_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }

    uiState.form?.let { form ->
        SpoolFormDialog(
            form = form,
            onChange = viewModel::updateForm,
            onMaterial = viewModel::setFormMaterial,
            onSave = viewModel::saveForm,
            onDismiss = viewModel::closeForm,
        )
    }

    val detail = uiState.detailId?.let { id -> uiState.spools.firstOrNull { it.id == id } }
    if (detail != null && uiState.form == null && uiState.nfcMode == null) {
        SpoolDetailDialog(
            spool = detail,
            consumeText = uiState.consumeText,
            consumeError = uiState.consumeError,
            gcodeLoading = uiState.gcodeLoading,
            onConsumeText = viewModel::setConsumeText,
            onConsume = viewModel::consumeManual,
            onGcode = { pickGcode.launch(arrayOf("*/*")) },
            onNfcWrite = viewModel::startNfcWrite,
            onEdit = { viewModel.openEditForm(detail) },
            onDelete = { viewModel.askDelete(detail.id) },
            onDismiss = { viewModel.selectSpool(null) },
        )
    }

    uiState.gcodePending?.let { pending ->
        AlertDialog(
            onDismissRequest = viewModel::cancelGcode,
            title = { Text(text = stringResource(id = R.string.spool_gcode_confirm_title)) },
            text = {
                Text(
                    text = stringResource(
                        id = R.string.spool_gcode_confirm_body,
                        pending.fileName,
                        SpoolMath.formatGrams(pending.grams),
                        SpoolMath.formatGrams(pending.remainingAfter),
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmGcode) {
                    Text(text = stringResource(id = R.string.spool_consume_action))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelGcode) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            },
        )
    }

    uiState.pendingDeleteId?.let { deleteId ->
        val target = uiState.spools.firstOrNull { it.id == deleteId }
        AlertDialog(
            onDismissRequest = viewModel::cancelDelete,
            title = { Text(text = stringResource(id = R.string.spool_delete_title)) },
            text = {
                Text(
                    text = stringResource(
                        id = R.string.spool_delete_body,
                        target?.brand?.takeIf { it.isNotBlank() } ?: stringResource(id = R.string.spool_title),
                    ),
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmDelete) {
                    Text(text = stringResource(id = R.string.action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelDelete) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            },
        )
    }

    uiState.nfcMode?.let { mode ->
        AlertDialog(
            onDismissRequest = viewModel::cancelNfc,
            icon = { Icon(imageVector = Icons.Outlined.Nfc, contentDescription = null) },
            title = {
                Text(
                    text = stringResource(
                        id = if (mode == SpoolNfcMode.READ) {
                            R.string.spool_nfc_read_title
                        } else {
                            R.string.spool_nfc_write_title
                        },
                    ),
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(
                            id = if (mode == SpoolNfcMode.READ) {
                                R.string.spool_nfc_read_body
                            } else {
                                R.string.spool_nfc_write_body
                            },
                        ),
                    )
                    when {
                        adapter == null -> Text(
                            text = stringResource(id = R.string.spool_nfc_no_hardware),
                            color = MaterialTheme.colorScheme.error,
                        )

                        !nfcEnabled -> {
                            Text(
                                text = stringResource(id = R.string.spool_nfc_disabled),
                                color = MaterialTheme.colorScheme.error,
                            )
                            TextButton(onClick = { context.openNfcSettings() }) {
                                Text(text = stringResource(id = R.string.spool_nfc_open_settings))
                            }
                        }

                        else -> Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(18.dp))
                            Text(
                                text = stringResource(
                                    id = when {
                                        uiState.nfcBusy && mode == SpoolNfcMode.READ ->
                                            R.string.spool_nfc_reading
                                        uiState.nfcBusy -> R.string.spool_nfc_writing
                                        else -> R.string.spool_nfc_waiting
                                    },
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = viewModel::cancelNfc) {
                    Text(text = stringResource(id = R.string.action_cancel))
                }
            },
        )
    }
}

@Composable
private fun SpoolRow(
    spool: FilamentSpoolEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val percent = SpoolMath.remainingPercent(spool.remainingGrams, spool.initialGrams)
    val swatch = Color(SpoolMath.colorArgb(spool.colorHex) ?: 0xFF9E9E9EL)
    val brand = spool.brand.ifBlank { stringResource(id = R.string.spool_no_brand) }

    Card(onClick = onClick, modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(swatch, CircleShape)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$brand · ${spool.material}",
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = listOf(
                            spool.colorName.takeIf { it.isNotBlank() },
                            "#${spool.colorHex}",
                        ).filterNotNull().joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = SpoolMath.formatPercent(percent),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (percent / 100.0).toFloat() },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(
                    id = R.string.spool_remaining_format,
                    SpoolMath.formatGrams(spool.remainingGrams),
                    SpoolMath.formatGrams(spool.initialGrams),
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SpoolDetailDialog(
    spool: FilamentSpoolEntity,
    consumeText: String,
    consumeError: Boolean,
    gcodeLoading: Boolean,
    onConsumeText: (String) -> Unit,
    onConsume: () -> Unit,
    onGcode: () -> Unit,
    onNfcWrite: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val percent = SpoolMath.remainingPercent(spool.remainingGrams, spool.initialGrams)
    val temps = SpoolMath.defaultTemps(FilamentMaterial.fromToken(spool.material) ?: FilamentMaterial.PLA)
    val swatch = Color(SpoolMath.colorArgb(spool.colorHex) ?: 0xFF9E9E9EL)
    val brand = spool.brand.ifBlank { stringResource(id = R.string.spool_no_brand) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "$brand · ${spool.material}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(swatch, CircleShape)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                    )
                    Text(
                        text = listOf(
                            spool.colorName.takeIf { it.isNotBlank() },
                            "#${spool.colorHex}",
                        ).filterNotNull().joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                Text(
                    text = stringResource(id = R.string.spool_detail_remaining),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = "${SpoolMath.formatGrams(spool.remainingGrams)} · " +
                        SpoolMath.formatPercent(percent),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                LinearProgressIndicator(
                    progress = { (percent / 100.0).toFloat() },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = stringResource(
                        id = R.string.spool_remaining_format,
                        SpoolMath.formatGrams(spool.remainingGrams),
                        SpoolMath.formatGrams(spool.initialGrams),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                SpoolLine(
                    label = stringResource(id = R.string.spool_field_diameter),
                    value = String.format(Locale("es", "ES"), "%.2f mm", spool.diameterMm),
                )
                SpoolLine(
                    label = stringResource(id = R.string.spool_detail_temps),
                    value = "${spool.minTempC.takeIf { it > 0 } ?: temps.nozzleMinC}–" +
                        "${spool.maxTempC.takeIf { it > 0 } ?: temps.nozzleMaxC} °C",
                )
                SpoolLine(
                    label = stringResource(id = R.string.spool_field_price),
                    value = if (spool.price > 0.0) {
                        String.format(Locale("es", "ES"), "%.2f €", spool.price)
                    } else {
                        "—"
                    },
                )
                SpoolLine(
                    label = stringResource(id = R.string.spool_detail_date),
                    value = spool.purchaseDate.ifBlank { "—" },
                )

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(id = R.string.spool_consume_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = consumeText,
                        onValueChange = onConsumeText,
                        label = { Text(text = stringResource(id = R.string.spool_consume_hint)) },
                        singleLine = true,
                        isError = consumeError,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1f),
                    )
                    Button(onClick = onConsume) {
                        Text(text = stringResource(id = R.string.spool_consume_action))
                    }
                }
                if (consumeError) {
                    Text(
                        text = stringResource(id = R.string.spool_consume_invalid),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                OutlinedButton(
                    onClick = onGcode,
                    enabled = !gcodeLoading,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (gcodeLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = stringResource(
                            id = if (gcodeLoading) {
                                R.string.spool_gcode_loading
                            } else {
                                R.string.spool_gcode_action
                            },
                        ),
                    )
                }
                OutlinedButton(
                    onClick = onNfcWrite,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.spool_nfc_write_action))
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = stringResource(id = R.string.spool_edit_action))
                }
                TextButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = stringResource(id = R.string.action_delete))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.action_close))
            }
        },
    )
}

@Composable
private fun SpoolFormDialog(
    form: SpoolFormState,
    onChange: (SpoolFormState) -> Unit,
    onMaterial: (FilamentMaterial) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val swatch = Color(SpoolMath.colorArgb(form.colorHex) ?: 0xFF9E9E9EL)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(
                    id = if (form.id > 0L) R.string.spool_form_edit_title else R.string.spool_form_new_title,
                ),
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (form.fromNfc) {
                    Text(
                        text = stringResource(id = R.string.spool_form_from_nfc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                SpoolField(
                    label = stringResource(id = R.string.spool_field_brand),
                    value = form.brand,
                    onValueChange = { value -> onChange(form.copy(brand = value)) },
                )
                Text(
                    text = stringResource(id = R.string.spool_field_material),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    FilamentMaterial.entries.forEach { material ->
                        AsvChip(
                            label = material.label,
                            selected = form.material == material,
                            onClick = { onMaterial(material) },
                        )
                    }
                }
                SpoolField(
                    label = stringResource(id = R.string.spool_field_color_name),
                    value = form.colorName,
                    onValueChange = { value -> onChange(form.copy(colorName = value)) },
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(swatch, CircleShape)
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape),
                    )
                    SpoolField(
                        label = stringResource(id = R.string.spool_field_color_hex),
                        value = form.colorHex,
                        onValueChange = { value -> onChange(form.copy(colorHex = value)) },
                        modifier = Modifier.weight(1f),
                    )
                }
                SpoolField(
                    label = stringResource(id = R.string.spool_field_diameter),
                    value = form.diameterText,
                    onValueChange = { value -> onChange(form.copy(diameterText = value)) },
                    isError = SpoolField.DIAMETER in form.invalid,
                    keyboardType = KeyboardType.Decimal,
                )
                SpoolField(
                    label = stringResource(id = R.string.spool_field_initial),
                    value = form.initialText,
                    onValueChange = { value -> onChange(form.copy(initialText = value)) },
                    isError = SpoolField.INITIAL in form.invalid,
                    keyboardType = KeyboardType.Decimal,
                )
                SpoolField(
                    label = stringResource(id = R.string.spool_field_remaining),
                    value = form.remainingText,
                    onValueChange = { value -> onChange(form.copy(remainingText = value)) },
                    isError = SpoolField.REMAINING in form.invalid,
                    keyboardType = KeyboardType.Decimal,
                )
                SpoolField(
                    label = stringResource(id = R.string.spool_field_price),
                    value = form.priceText,
                    onValueChange = { value -> onChange(form.copy(priceText = value)) },
                    isError = SpoolField.PRICE in form.invalid,
                    keyboardType = KeyboardType.Decimal,
                )
                SpoolField(
                    label = stringResource(id = R.string.spool_field_date),
                    value = form.purchaseDateText,
                    onValueChange = { value -> onChange(form.copy(purchaseDateText = value)) },
                    isError = SpoolField.DATE in form.invalid,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SpoolField(
                        label = stringResource(id = R.string.spool_field_temp_min),
                        value = form.minTempText,
                        onValueChange = { value -> onChange(form.copy(minTempText = value)) },
                        isError = SpoolField.TEMPERATURE in form.invalid,
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f),
                    )
                    SpoolField(
                        label = stringResource(id = R.string.spool_field_temp_max),
                        value = form.maxTempText,
                        onValueChange = { value -> onChange(form.copy(maxTempText = value)) },
                        isError = SpoolField.TEMPERATURE in form.invalid,
                        keyboardType = KeyboardType.Number,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (form.invalid.isNotEmpty()) {
                    Text(
                        text = stringResource(id = R.string.spool_form_invalid),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onSave) {
                Text(text = stringResource(id = R.string.action_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.action_cancel))
            }
        },
    )
}

@Composable
private fun SpoolField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(text = label) },
        singleLine = true,
        isError = isError,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
private fun SpoolLine(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(top = 2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
        )
    }
}
