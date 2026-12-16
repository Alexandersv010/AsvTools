package com.alexandersv010.asvtools.feature.nfc.emulator

import android.content.pm.PackageManager
import android.nfc.NfcAdapter
import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Nfc
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Stop
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.feature.nfc.findComponentActivity
import com.alexandersv010.asvtools.feature.nfc.openNfcSettings
import com.alexandersv010.asvtools.feature.nfc.reader.NfcMessageCard
import com.alexandersv010.asvtools.feature.nfc.reader.labelRes
import com.alexandersv010.asvtools.feature.nfc.writer.NfcWriteDraft
import com.alexandersv010.asvtools.feature.nfc.writer.NfcWriteForm
import com.alexandersv010.asvtools.feature.nfc.writer.NfcWritePreviewCard
import com.alexandersv010.asvtools.feature.nfc.writer.NfcWriteTypeSelector

/**
 * Emulador de etiqueta NFC Forum Type 4.
 *
 * Reutiliza el formulario, las validaciones y la previsualización del
 * escritor. Mientras se emite, la pantalla es el único sitio desde el que se
 * puede parar: al pausar o salir se limpia el servicio preferido.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NfcEmulatorScreen(
    uiState: NfcEmulatorUiState,
    onBack: () -> Unit,
    onDraftChanged: (NfcWriteDraft) -> Unit,
    onStart: (ComponentActivity) -> Unit,
    onStop: (ComponentActivity) -> Unit,
    onErrorDismissed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = remember(context) { context.findComponentActivity() }
    val adapter = remember(context) { NfcAdapter.getDefaultAdapter(context) }
    val packageManager = context.packageManager
    val hasNfc = packageManager.hasSystemFeature(PackageManager.FEATURE_NFC)
    val hasHce = packageManager.hasSystemFeature(PackageManager.FEATURE_NFC_HOST_CARD_EMULATION)
    var nfcEnabled by remember { mutableStateOf(adapter?.isEnabled == true) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        nfcEnabled = adapter?.isEnabled == true
    }

    // La emulación solo vive con la pantalla delante: al pausar se apaga.
    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        activity?.let(onStop)
    }

    DisposableEffect(Unit) {
        onDispose { activity?.let(onStop) }
    }

    LaunchedEffect(nfcEnabled) {
        if (!nfcEnabled && uiState.isEmulating) activity?.let(onStop)
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.nfc_emulator_title)) },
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
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when {
                !hasNfc -> item(key = "emulator-no-hardware") {
                    NfcMessageCard(
                        title = stringResource(id = R.string.nfc_emulator_no_hardware_title),
                        body = stringResource(id = R.string.nfc_emulator_no_hardware_body),
                    )
                }

                !hasHce -> item(key = "emulator-no-hce") {
                    NfcMessageCard(
                        title = stringResource(id = R.string.nfc_emulator_no_hce_title),
                        body = stringResource(id = R.string.nfc_emulator_no_hce_body),
                    )
                }

                !nfcEnabled -> {
                    item(key = "emulator-disabled") {
                        NfcMessageCard(
                            title = stringResource(id = R.string.nfc_emulator_disabled_title),
                            body = stringResource(id = R.string.nfc_emulator_disabled_body),
                        )
                    }
                    item(key = "emulator-settings") {
                        Button(
                            onClick = { context.openNfcSettings() },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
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

                else -> {
                    val error = uiState.error
                    if (error != null) {
                        item(key = "emulator-error") {
                            EmulatorErrorCard(error = error, onDismiss = onErrorDismissed)
                        }
                    }

                    if (uiState.isEmulating) {
                        item(key = "emulator-status") {
                            EmulatorStatusCard(
                                uiState = uiState,
                                onStop = { activity?.let(onStop) },
                            )
                        }
                        item(key = "emulator-preview") {
                            NfcWritePreviewCard(preview = uiState.preview)
                        }
                    } else {
                        item(key = "emulator-intro") {
                            NfcMessageCard(
                                title = stringResource(id = R.string.nfc_emulator_intro_title),
                                body = stringResource(id = R.string.nfc_emulator_intro_body),
                            )
                        }
                        item(key = "emulator-types") {
                            NfcWriteTypeSelector(
                                selected = uiState.draft.type,
                                enabled = true,
                                onSelected = { type ->
                                    onDraftChanged(uiState.draft.copy(type = type))
                                },
                            )
                        }
                        item(key = "emulator-form") {
                            NfcWriteForm(
                                draft = uiState.draft,
                                validation = uiState.validation,
                                enabled = true,
                                onDraftChanged = onDraftChanged,
                            )
                        }
                        item(key = "emulator-preview") {
                            NfcWritePreviewCard(preview = uiState.preview)
                        }
                        item(key = "emulator-start") {
                            Button(
                                onClick = { activity?.let(onStart) },
                                enabled = uiState.preview != null && activity != null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PlayArrow,
                                    contentDescription = null,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = stringResource(id = R.string.nfc_emulator_start))
                            }
                        }
                    }

                    item(key = "emulator-help") {
                        EmulatorHelpCard()
                    }
                }
            }
        }
    }
}

/** Estado en vivo: contenido, espera de lector y SELECT recibidos. */
@Composable
private fun EmulatorStatusCard(
    uiState: NfcEmulatorUiState,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val preview = uiState.preview
    val empty = stringResource(id = R.string.nfc_value_empty)

    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Nfc,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(id = R.string.nfc_emulator_active_title),
                    style = MaterialTheme.typography.titleMedium,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (preview != null) {
                    stringResource(
                        id = R.string.nfc_emulator_active_content,
                        stringResource(id = preview.kind.labelRes()),
                        preview.sizeBytes,
                    )
                } else {
                    empty
                },
                style = MaterialTheme.typography.bodyMedium,
            )

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(
                    id = if (uiState.readerConnected) {
                        R.string.nfc_emulator_reader_connected
                    } else {
                        R.string.nfc_emulator_waiting
                    },
                ),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(
                    id = R.string.nfc_emulator_select_count,
                    uiState.selectCount,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(id = R.string.nfc_emulator_read_only),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onStop,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp),
            ) {
                Icon(imageVector = Icons.Outlined.Stop, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(id = R.string.nfc_emulator_stop))
            }
        }
    }
}

@Composable
private fun EmulatorErrorCard(
    error: NfcEmulatorError,
    onDismiss: () -> Unit,
) {
    val message = when (error) {
        NfcEmulatorError.NOT_PREFERRED ->
            stringResource(id = R.string.nfc_emulator_error_not_preferred)

        NfcEmulatorError.START_FAILED ->
            stringResource(id = R.string.nfc_emulator_error_start)

        NfcEmulatorError.TOO_LARGE -> stringResource(
            id = R.string.nfc_emulator_error_too_large,
            Type4TagLimits.MAX_NDEF_MESSAGE_SIZE,
        )
    }

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.nfc_emulator_dismiss_error))
            }
        }
    }
}

/** Límites reales del emulador, sin prometer lo que no hace. */
@Composable
private fun EmulatorHelpCard() {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = stringResource(id = R.string.nfc_emulator_help_title),
                style = MaterialTheme.typography.titleMedium,
            )
            HelpLine(text = stringResource(id = R.string.nfc_emulator_help_iso))
            HelpLine(text = stringResource(id = R.string.nfc_emulator_help_no_clone))
            HelpLine(text = stringResource(id = R.string.nfc_emulator_help_no_payment))
            HelpLine(
                text = stringResource(
                    id = R.string.nfc_emulator_help_size,
                    Type4TagLimits.MAX_NDEF_MESSAGE_SIZE,
                ),
            )
            HelpLine(text = stringResource(id = R.string.nfc_emulator_help_distance))
            HelpLine(text = stringResource(id = R.string.nfc_emulator_help_foreground))
            HelpLine(text = stringResource(id = R.string.nfc_emulator_help_aid))
        }
    }
}

@Composable
private fun HelpLine(text: String) {
    Text(
        text = "• $text",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
