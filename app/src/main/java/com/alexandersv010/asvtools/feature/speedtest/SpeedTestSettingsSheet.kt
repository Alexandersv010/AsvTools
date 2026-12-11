package com.alexandersv010.asvtools.feature.speedtest

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing

/**
 * Hoja de ajustes del test de velocidad.
 *
 * Usa las mismas claves de DataStore que antes usaba Ajustes generales
 * (`speed_test_download_url`, `speed_test_upload_url`, `speed_test_latency_host`
 * y `speed_test_latency_port`), así que no se pierde nada.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpeedTestSettingsSheet(
    targets: SpeedTestTargets,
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
            Spacer(modifier = Modifier.height(Spacing.sm))
            Text(
                text = stringResource(id = R.string.speed_test_settings_hint),
                style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
                color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(Spacing.md))
            SpeedTestTargetsForm(targets = targets, onSave = onSave)
        }
    }
}

/** Los cuatro campos del servidor propio, con validación y valores por defecto. */
@Composable
private fun SpeedTestTargetsForm(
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

    val downloadInvalid = validationAttempted &&
        !SpeedTestTargetsValidation.isValidUrl(downloadUrl)
    val uploadInvalid = validationAttempted &&
        !SpeedTestTargetsValidation.isValidUrl(uploadUrl)
    val hostInvalid = validationAttempted &&
        !SpeedTestTargetsValidation.isValidHost(latencyHost)
    val parsedPort = SpeedTestTargetsValidation.parsePort(latencyPort)
    val portInvalid = validationAttempted && parsedPort == null

    OutlinedTextField(
        value = downloadUrl,
        onValueChange = { value ->
            downloadUrl = value
            saved = false
        },
        label = { Text(text = stringResource(id = R.string.settings_download_url_label)) },
        singleLine = true,
        isError = downloadInvalid,
        supportingText = if (downloadInvalid) {
            { Text(text = stringResource(id = R.string.settings_invalid_url)) }
        } else {
            null
        },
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
        isError = uploadInvalid,
        supportingText = if (uploadInvalid) {
            { Text(text = stringResource(id = R.string.settings_invalid_url)) }
        } else {
            null
        },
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
        isError = hostInvalid,
        supportingText = if (hostInvalid) {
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
        isError = portInvalid,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        supportingText = if (portInvalid) {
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
            val validFields = SpeedTestTargetsValidation.isValidUrl(downloadUrl.trim()) &&
                SpeedTestTargetsValidation.isValidUrl(uploadUrl.trim()) &&
                SpeedTestTargetsValidation.isValidHost(latencyHost.trim())
            if (port != null && validFields) {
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
            saved = true
            onSave(defaults)
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(text = stringResource(id = R.string.settings_restore_defaults_action))
    }

    if (saved) {
        Spacer(modifier = Modifier.height(Spacing.sm))
        Text(
            text = stringResource(id = R.string.settings_targets_saved),
            style = androidx.compose.material3.MaterialTheme.typography.labelMedium,
            color = androidx.compose.material3.MaterialTheme.colorScheme.primary,
        )
    }
}
