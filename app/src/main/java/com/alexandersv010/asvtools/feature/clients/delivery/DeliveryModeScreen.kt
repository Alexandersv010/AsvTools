package com.alexandersv010.asvtools.feature.clients.delivery

import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.ui.components.Notice
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupCard
import com.alexandersv010.asvtools.feature.clients.ClientVisitMath
import com.alexandersv010.asvtools.feature.codes.generator.QrEncoder
import com.alexandersv010.asvtools.feature.codes.generator.QrErrorCorrection

/** Pantalla con ViewModel del modo entrega. */
@Composable
fun DeliveryModeRouteScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DeliveryModeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    DeliveryModeScreen(
        uiState = uiState,
        onBack = onBack,
        onClientChange = viewModel::setClient,
        onNetworkChange = viewModel::setNetwork,
        onDeviceChange = viewModel::setDevice,
        onAccountChange = viewModel::setAccount,
        onNotesChange = viewModel::setNotes,
        onToggleStep = viewModel::toggleStep,
        onShowQr = { show -> viewModel.setShowQr(show) },
        onSaveVisit = viewModel::saveVisit,
        onNoticeShown = viewModel::onNoticeShown,
        modifier = modifier,
    )
}

/**
 * Modo entrega: un asistente para dejar un Chromecast listo en casa de un
 * cliente.
 *
 * Pide los datos, deja marcar los cuatro pasos y escribe un resumen que se
 * comparte como texto, se enseña en un QR o se apunta en la ficha del cliente.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveryModeScreen(
    uiState: DeliveryModeUiState,
    onBack: () -> Unit,
    onClientChange: (String) -> Unit,
    onNetworkChange: (String) -> Unit,
    onDeviceChange: (String) -> Unit,
    onAccountChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onToggleStep: (DeliveryStep) -> Unit,
    onShowQr: (Boolean) -> Unit,
    onSaveVisit: () -> Unit,
    onNoticeShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val summary = DeliveryModeMath.summary(
        fields = uiState.fields,
        done = uiState.done,
        dateLabel = ClientVisitMath.dayLabel(ClientVisitMath.todayMillis()),
    )
    val savedText = stringResource(id = R.string.delivery_saved)
    val noMatchText = stringResource(id = R.string.delivery_no_match)

    LaunchedEffect(uiState.notice) {
        val text = when (uiState.notice) {
            DeliveryNotice.SAVED -> savedText
            DeliveryNotice.NO_MATCH -> noMatchText
            null -> null
        }
        if (text != null) {
            snackbarHostState.showSnackbar(text)
            onNoticeShown()
        }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.delivery_title)) },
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
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            item(key = "delivery-intro") {
                Notice(text = stringResource(id = R.string.delivery_intro))
            }

            item(key = "delivery-fields") {
                SettingsGroupCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                    ) {
                        OutlinedTextField(
                            value = uiState.fields.client,
                            onValueChange = onClientChange,
                            label = { Text(text = stringResource(id = R.string.delivery_client)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = uiState.fields.network,
                            onValueChange = onNetworkChange,
                            label = { Text(text = stringResource(id = R.string.delivery_network)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = uiState.fields.device,
                            onValueChange = onDeviceChange,
                            label = { Text(text = stringResource(id = R.string.delivery_device)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = uiState.fields.account,
                            onValueChange = onAccountChange,
                            label = { Text(text = stringResource(id = R.string.delivery_account)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = uiState.fields.notes,
                            onValueChange = onNotesChange,
                            label = { Text(text = stringResource(id = R.string.delivery_notes)) },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            item(key = "delivery-steps") {
                SettingsGroupCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(id = R.string.delivery_checklist),
                                style = MaterialTheme.typography.titleSmall,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = DeliveryModeMath.progressText(uiState.done),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Text(
                            text = stringResource(id = R.string.delivery_checklist_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        DeliveryModeMath.steps.forEach { step ->
                            val checked = step in uiState.done
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = Spacing.xs),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { onToggleStep(step) },
                                )
                                Text(
                                    text = DeliveryModeMath.stepText(step),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }
            }

            item(key = "delivery-summary") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(Spacing.lg)) {
                        Text(
                            text = stringResource(id = R.string.delivery_summary),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = Spacing.sm),
                        )
                    }
                }
            }

            item(key = "delivery-actions") {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    OutlinedButton(
                        onClick = { onShowQr(true) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = stringResource(id = R.string.delivery_qr))
                    }
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, summary)
                            }
                            context.startActivity(
                                Intent.createChooser(
                                    intent,
                                    context.getString(R.string.delivery_share_chooser),
                                ),
                            )
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = stringResource(id = R.string.delivery_share))
                    }
                }
            }

            item(key = "delivery-save") {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    Button(
                        onClick = onSaveVisit,
                        enabled = !uiState.isSaving,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = stringResource(id = R.string.delivery_save_visit))
                    }
                    Text(
                        text = if (uiState.matchedAccount == null) {
                            stringResource(id = R.string.delivery_save_hint_missing)
                        } else {
                            stringResource(
                                id = R.string.delivery_save_hint_found,
                                uiState.matchedAccount.cliente,
                            )
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (uiState.showQr) {
        QrDialog(summary = summary, onDismiss = { onShowQr(false) })
    }
}

/** Dialogo con el resumen en QR, o el aviso si no cabe. */
@Composable
private fun QrDialog(summary: String, onDismiss: () -> Unit) {
    val bitmap = remember(summary) {
        if (!DeliveryModeMath.fitsQr(summary)) {
            null
        } else {
            runCatching {
                QrEncoder.bitmap(summary, QrErrorCorrection.M, QR_SIZE_PX)
            }.getOrNull()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(id = R.string.delivery_qr_title)) },
        text = {
            if (bitmap == null) {
                Text(text = stringResource(id = R.string.delivery_qr_too_long))
            } else {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = stringResource(id = R.string.delivery_qr_title),
                    modifier = Modifier.size(240.dp),
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.action_cancel))
            }
        },
    )
}

private const val QR_SIZE_PX = 640
