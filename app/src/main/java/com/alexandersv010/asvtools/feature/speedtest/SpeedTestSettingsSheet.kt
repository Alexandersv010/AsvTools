package com.alexandersv010.asvtools.feature.speedtest

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing

/**
 * Hoja de ajustes del test de velocidad.
 *
 * Arriba, la lista de servidores predefinidos: se eligen con un toque y se
 * recuerdan en DataStore. Abajo, «Personalizado» con las cuatro direcciones a
 * mano, validadas antes de guardar. Usa las mismas claves de DataStore que
 * antes (`speed_test_download_url`, `speed_test_upload_url`,
 * `speed_test_latency_host` y `speed_test_latency_port`), así que no se pierde
 * nada.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeedTestSettingsSheet(
    targets: SpeedTestTargets,
    servers: List<SpeedTestServerItem>,
    selectedServerId: String,
    onSelectServer: (String) -> Unit,
    onSave: (SpeedTestTargets) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Spacing.lg)
                .padding(bottom = Spacing.xl),
        ) {
            Text(text = stringResource(id = R.string.speed_test_settings_title))
            Spacer(modifier = Modifier.height(Spacing.xs))
            Text(
                text = stringResource(id = R.string.speed_test_settings_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(Spacing.sm))
            Text(
                text = stringResource(
                    id = R.string.speed_test_active_server,
                    activeServerName(servers = servers, selectedServerId = selectedServerId),
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )

            Spacer(modifier = Modifier.height(Spacing.md))
            ServerList(
                servers = servers,
                selectedServerId = selectedServerId,
                onSelectServer = onSelectServer,
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = Spacing.md))

            CustomTargetsForm(targets = targets, onSave = onSave)
        }
    }
}

/** Nombre visible del servidor que usará el siguiente test. */
@Composable
private fun activeServerName(
    servers: List<SpeedTestServerItem>,
    selectedServerId: String,
): String {
    if (selectedServerId == SpeedTestServerCatalog.AUTO_ID) {
        val best = servers.firstOrNull { item -> item.pingMs != null }?.server
        return best?.name ?: stringResource(id = R.string.speed_test_server_auto)
    }
    return servers.firstOrNull { item -> item.server.id == selectedServerId }?.server?.name
        ?: stringResource(id = R.string.speed_test_server_auto)
}

/** Lista de servidores con un toque para elegir; marca el que está activo. */
@Composable
private fun ServerList(
    servers: List<SpeedTestServerItem>,
    selectedServerId: String,
    onSelectServer: (String) -> Unit,
) {
    Text(
        text = stringResource(id = R.string.speed_test_settings_servers_header),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(Spacing.xs))
    Text(
        text = stringResource(id = R.string.speed_test_settings_select_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(Spacing.xs))

    ServerOption(
        title = stringResource(id = R.string.speed_test_server_auto),
        subtitle = stringResource(id = R.string.speed_test_server_auto_hint),
        selected = selectedServerId == SpeedTestServerCatalog.AUTO_ID,
        onClick = { onSelectServer(SpeedTestServerCatalog.AUTO_ID) },
    )

    if (servers.isEmpty()) {
        Text(
            text = stringResource(id = R.string.speed_test_server_ping_loading),
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.padding(vertical = Spacing.sm),
        )
    }

    servers.forEach { item ->
        val ping = item.pingMs?.let { value ->
            stringResource(id = R.string.speed_test_server_ping_value, value)
        } ?: stringResource(id = R.string.speed_test_server_ping_unknown)
        ServerOption(
            title = item.server.name,
            subtitle = "${item.server.region} · $ping",
            selected = item.server.id == selectedServerId,
            onClick = { onSelectServer(item.server.id) },
        )
    }
}

@Composable
private fun ServerOption(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = selected,
                onClick = onClick,
                role = Role.RadioButton,
            )
            .padding(vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(modifier = Modifier.width(Spacing.md))
        Column {
            Text(text = title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Los cuatro campos del servidor propio, con validación campo a campo. */
@Composable
private fun CustomTargetsForm(
    targets: SpeedTestTargets,
    onSave: (SpeedTestTargets) -> Unit,
) {
    var downloadUrl by rememberSaveable { mutableStateOf("") }
    var uploadUrl by rememberSaveable { mutableStateOf("") }
    var latencyHost by rememberSaveable { mutableStateOf("") }
    var latencyPort by rememberSaveable { mutableStateOf("") }
    var initialized by rememberSaveable { mutableStateOf(false) }
    var validationAttempted by rememberSaveable { mutableStateOf(false) }
    var saved by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(targets) {
        if (!initialized) {
            downloadUrl = targets.downloadUrl
            uploadUrl = targets.uploadUrl
            latencyHost = targets.latencyHost
            latencyPort = targets.latencyPort.toString()
            initialized = true
        }
    }

    val downloadStatus = SpeedTestTargetsValidation.checkUrl(downloadUrl)
    val uploadStatus = SpeedTestTargetsValidation.checkUrl(uploadUrl)
    val hostValid = SpeedTestTargetsValidation.isValidHost(latencyHost)
    val portValid = SpeedTestTargetsValidation.parsePort(latencyPort) != null
    val hasErrors = downloadStatus != SpeedTestUrlStatus.VALID ||
        uploadStatus != SpeedTestUrlStatus.VALID ||
        !hostValid ||
        !portValid

    Text(
        text = stringResource(id = R.string.speed_test_settings_custom_header),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(Spacing.xs))
    Text(
        text = stringResource(id = R.string.speed_test_settings_custom_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Spacer(modifier = Modifier.height(Spacing.sm))

    OutlinedTextField(
        value = downloadUrl,
        onValueChange = { value ->
            downloadUrl = value
            saved = false
        },
        label = { Text(text = stringResource(id = R.string.settings_download_url_label)) },
        singleLine = true,
        isError = validationAttempted && downloadStatus != SpeedTestUrlStatus.VALID,
        supportingText = urlErrorText(status = downloadStatus, visible = validationAttempted),
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(Spacing.sm))

    OutlinedTextField(
        value = uploadUrl,
        onValueChange = { value ->
            uploadUrl = value
            saved = false
        },
        label = { Text(text = stringResource(id = R.string.settings_upload_url_label)) },
        singleLine = true,
        isError = validationAttempted && uploadStatus != SpeedTestUrlStatus.VALID,
        supportingText = urlErrorText(status = uploadStatus, visible = validationAttempted),
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(Spacing.sm))

    OutlinedTextField(
        value = latencyHost,
        onValueChange = { value ->
            latencyHost = value
            saved = false
        },
        label = { Text(text = stringResource(id = R.string.settings_latency_host_label)) },
        singleLine = true,
        isError = validationAttempted && !hostValid,
        supportingText = if (validationAttempted && !hostValid) {
            { Text(text = stringResource(id = R.string.settings_invalid_host)) }
        } else {
            null
        },
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(Spacing.sm))

    OutlinedTextField(
        value = latencyPort,
        onValueChange = { value ->
            latencyPort = value.filter { character -> character.isDigit() }
            saved = false
        },
        label = { Text(text = stringResource(id = R.string.settings_latency_port_label)) },
        singleLine = true,
        isError = validationAttempted && !portValid,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        supportingText = if (validationAttempted && !portValid) {
            { Text(text = stringResource(id = R.string.settings_invalid_port)) }
        } else {
            null
        },
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(modifier = Modifier.height(Spacing.md))

    Button(
        onClick = {
            validationAttempted = true
            val port = SpeedTestTargetsValidation.parsePort(latencyPort)
            if (port != null && !hasErrors) {
                onSave(
                    SpeedTestTargets(
                        downloadUrl = downloadUrl.trim(),
                        uploadUrl = uploadUrl.trim(),
                        latencyHost = latencyHost.trim(),
                        latencyPort = port,
                    ),
                )
                saved = true
            }
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(text = stringResource(id = R.string.settings_save_action))
    }

    Spacer(modifier = Modifier.height(Spacing.sm))
    OutlinedButton(
        onClick = {
            val defaults = SpeedTestTargets()
            downloadUrl = defaults.downloadUrl
            uploadUrl = defaults.uploadUrl
            latencyHost = defaults.latencyHost
            latencyPort = defaults.latencyPort.toString()
            validationAttempted = false
            saved = false
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(text = stringResource(id = R.string.settings_restore_defaults_action))
    }

    if (saved) {
        Spacer(modifier = Modifier.height(Spacing.sm))
        Text(
            text = stringResource(id = R.string.settings_targets_saved),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

/** Texto de apoyo del campo de URL, o null si no hay nada que decir. */
@Composable
private fun urlErrorText(status: SpeedTestUrlStatus, visible: Boolean): (@Composable () -> Unit)? {
    if (!visible) return null
    val messageRes = when (status) {
        SpeedTestUrlStatus.MALFORMED -> R.string.settings_invalid_url
        SpeedTestUrlStatus.NOT_SECURE -> R.string.settings_invalid_url_http
        SpeedTestUrlStatus.EMPTY -> R.string.settings_invalid_url_empty
        SpeedTestUrlStatus.VALID -> null
    } ?: return null

    return { Text(text = stringResource(id = messageRes)) }
}
