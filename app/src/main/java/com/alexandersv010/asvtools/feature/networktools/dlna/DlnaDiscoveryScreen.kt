package com.alexandersv010.asvtools.feature.networktools.dlna

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.OpenInNew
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import kotlinx.coroutines.launch

/**
 * Dispositivos DLNA/UPnP de la red local.
 *
 * Al tocar un dispositivo se abre su ficha con la descripción completa, la URL
 * de descripción para copiar y, si ofrece AVTransport, un formulario para
 * enviar una URL y reproducirla o pararla.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DlnaDiscoveryScreen(
    uiState: DlnaUiState,
    onBack: () -> Unit,
    onSearch: () -> Unit,
    onCancel: () -> Unit,
    onMediaUrlChange: (String) -> Unit,
    onSendMedia: (DlnaDevice) -> Unit,
    onStopMedia: (DlnaDevice) -> Unit,
    onNoticeShown: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val copiedText = stringResource(id = R.string.dlna_copied)
    val openFailed = stringResource(id = R.string.dlna_open_failed)
    var expandedKey by rememberSaveable { mutableStateOf<String?>(null) }

    val noticeText = when (uiState.notice) {
        DlnaNotice.SENT -> stringResource(id = R.string.dlna_sent_ok)
        DlnaNotice.STOPPED -> stringResource(id = R.string.dlna_stopped_ok)
        DlnaNotice.FAILED -> uiState.noticeDetail?.takeIf { it.isNotBlank() }?.let { detail ->
            stringResource(id = R.string.dlna_failed_detail, detail)
        } ?: stringResource(id = R.string.dlna_action_failed)
        DlnaNotice.NO_TRANSPORT -> stringResource(id = R.string.dlna_no_avtransport)
        DlnaNotice.EMPTY_URL -> stringResource(id = R.string.dlna_empty_url)
        DlnaNotice.INVALID_URL -> stringResource(id = R.string.dlna_invalid_url)
        null -> null
    }

    LaunchedEffect(uiState.notice) {
        if (noticeText != null) {
            snackbarHostState.showSnackbar(noticeText)
            onNoticeShown()
        }
    }

    fun copy(value: String) {
        clipboard.setText(AnnotatedString(value))
        scope.launch { snackbarHostState.showSnackbar(copiedText) }
    }

    fun open(value: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(value))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }.onFailure {
            scope.launch { snackbarHostState.showSnackbar(openFailed) }
        }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.dlna_title)) },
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
            item(key = "dlna-search") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(Spacing.lg)) {
                        Text(
                            text = stringResource(id = R.string.dlna_intro_title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(modifier = Modifier.height(Spacing.xs))
                        Text(
                            text = stringResource(id = R.string.dlna_intro_body),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (!uiState.isSearching) {
                            Spacer(modifier = Modifier.height(Spacing.md))
                            Button(
                                onClick = onSearch,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    stringResource(
                                        id = if (uiState.phase == DlnaPhase.IDLE) {
                                            R.string.dlna_search_action
                                        } else {
                                            R.string.dlna_search_again_action
                                        },
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            when (uiState.phase) {
                DlnaPhase.SEARCHING -> item(key = "dlna-progress") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(Spacing.lg)) {
                            Text(
                                text = stringResource(id = R.string.dlna_searching_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(modifier = Modifier.height(Spacing.xs))
                            Text(
                                text = stringResource(id = R.string.dlna_searching_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(Spacing.md))
                            LinearProgressIndicator(
                                progress = { uiState.progress.coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(modifier = Modifier.height(Spacing.md))
                            OutlinedButton(
                                onClick = onCancel,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(stringResource(id = R.string.dlna_cancel))
                            }
                        }
                    }
                }

                DlnaPhase.IDLE -> item(key = "dlna-idle") {
                    Text(
                        text = stringResource(id = R.string.dlna_idle_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                DlnaPhase.CANCELLED -> item(key = "dlna-cancelled") {
                    Text(
                        text = stringResource(id = R.string.dlna_cancelled),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }

                DlnaPhase.FAILED -> item(key = "dlna-failed") {
                    Text(
                        text = stringResource(id = R.string.dlna_failed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                DlnaPhase.FINISHED -> {
                    if (uiState.isEmpty) {
                        item(key = "dlna-empty") {
                            Text(
                                text = stringResource(id = R.string.dlna_empty),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    } else {
                        item(key = "dlna-summary") {
                            Text(
                                text = stringResource(id = R.string.dlna_summary, uiState.devices.size),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        items(
                            items = uiState.devices,
                            key = { device -> device.key },
                        ) { device ->
                            DlnaDeviceCard(
                                device = device,
                                expanded = expandedKey == device.key,
                                uiState = uiState,
                                onToggle = {
                                    expandedKey = if (expandedKey == device.key) null else device.key
                                },
                                onCopy = ::copy,
                                onOpen = ::open,
                                onMediaUrlChange = onMediaUrlChange,
                                onSendMedia = { onSendMedia(device) },
                                onStopMedia = { onStopMedia(device) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DlnaDeviceCard(
    device: DlnaDevice,
    expanded: Boolean,
    uiState: DlnaUiState,
    onToggle: () -> Unit,
    onCopy: (String) -> Unit,
    onOpen: (String) -> Unit,
    onMediaUrlChange: (String) -> Unit,
    onSendMedia: () -> Unit,
    onStopMedia: () -> Unit,
) {
    Card(
        onClick = onToggle,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(Spacing.lg)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = device.displayName,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.height(Spacing.xs))
                    Text(
                        text = dlnaCategoryLabel(device.category),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(modifier = Modifier.height(Spacing.xs))
                Text(
                    text = device.ip?.let { ip ->
                        device.port?.let { port -> "$ip:$port" } ?: ip
                    } ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (!expanded) {
                Spacer(modifier = Modifier.height(Spacing.xs))
                Text(
                    text = stringResource(id = R.string.dlna_tap_for_details),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                return@Column
            }

            Spacer(modifier = Modifier.height(Spacing.md))
            DlnaDetailLine(
                label = stringResource(id = R.string.dlna_field_type),
                value = dlnaCategoryLabel(device.category) +
                    (device.deviceType?.let { " · $it" } ?: ""),
            )
            device.manufacturer?.takeIf { it.isNotBlank() }?.let { value ->
                DlnaDetailLine(
                    label = stringResource(id = R.string.dlna_field_manufacturer),
                    value = value,
                )
            }
            device.modelName?.takeIf { it.isNotBlank() }?.let { value ->
                DlnaDetailLine(
                    label = stringResource(id = R.string.dlna_field_model),
                    value = value,
                )
            }
            device.ip?.let { value ->
                DlnaDetailLine(
                    label = stringResource(id = R.string.dlna_field_ip),
                    value = value,
                )
            }
            device.port?.let { value ->
                DlnaDetailLine(
                    label = stringResource(id = R.string.dlna_field_port),
                    value = value.toString(),
                )
            }
            device.server?.takeIf { it.isNotBlank() }?.let { value ->
                DlnaDetailLine(
                    label = stringResource(id = R.string.dlna_field_server),
                    value = value,
                )
            }
            if (device.services.isNotEmpty()) {
                DlnaDetailLine(
                    label = stringResource(id = R.string.dlna_field_services),
                    value = device.services.joinToString("\n") { service -> service.serviceType },
                )
            }

            Spacer(modifier = Modifier.height(Spacing.sm))
            Text(
                text = stringResource(id = R.string.dlna_field_description_url),
                style = MaterialTheme.typography.labelLarge,
            )
            Spacer(modifier = Modifier.height(Spacing.xs))
            Text(
                text = device.locationUrl,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
            )
            Spacer(modifier = Modifier.height(Spacing.xs))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                OutlinedButton(
                    onClick = { onCopy(device.locationUrl) },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.padding(end = Spacing.xs),
                    )
                    Text(stringResource(id = R.string.dlna_copy_url))
                }
                OutlinedButton(
                    onClick = { onOpen(device.locationUrl) },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.padding(end = Spacing.xs),
                    )
                    Text(stringResource(id = R.string.dlna_open_url))
                }
            }

            Spacer(modifier = Modifier.height(Spacing.md))
            Text(
                text = stringResource(id = R.string.dlna_send_title),
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(modifier = Modifier.height(Spacing.xs))
            if (!device.hasAvTransport) {
                Text(
                    text = stringResource(id = R.string.dlna_no_avtransport),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                Text(
                    text = stringResource(id = R.string.dlna_send_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(Spacing.sm))
                OutlinedTextField(
                    value = uiState.mediaUrl,
                    onValueChange = onMediaUrlChange,
                    singleLine = true,
                    label = { Text(stringResource(id = R.string.dlna_send_url_label)) },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(Spacing.sm))
                val busy = uiState.busyKey == device.key
                Button(
                    onClick = onSendMedia,
                    enabled = uiState.busyKey == null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(id = R.string.dlna_send_play))
                }
                Spacer(modifier = Modifier.height(Spacing.xs))
                OutlinedButton(
                    onClick = onStopMedia,
                    enabled = uiState.busyKey == null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        stringResource(
                            id = if (busy) R.string.dlna_working else R.string.dlna_stop,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun DlnaDetailLine(label: String, value: String) {
    Column(modifier = Modifier.padding(bottom = Spacing.xs)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun dlnaCategoryLabel(category: DlnaCategory): String = stringResource(
    id = when (category) {
        DlnaCategory.TV -> R.string.dlna_kind_tv
        DlnaCategory.SPEAKER -> R.string.dlna_kind_speaker
        DlnaCategory.RENDERER -> R.string.dlna_kind_renderer
        DlnaCategory.SERVER -> R.string.dlna_kind_server
        DlnaCategory.OTHER -> R.string.dlna_kind_other
    },
)
