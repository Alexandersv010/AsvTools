package com.alexandersv010.asvtools.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import com.alexandersv010.asvtools.core.permissions.PermissionRequestCard
import com.alexandersv010.asvtools.core.permissions.PermissionsRequestState
import com.alexandersv010.asvtools.core.theme.ThemeMode
import com.alexandersv010.asvtools.feature.speedtest.SpeedTestTargets
import com.alexandersv010.asvtools.feature.speedtest.SpeedTestTargetsValidation

/**
 * Pantalla de Ajustes de AsvTools.
 *
 * Tema (claro/oscuro/sistema), servidores del test de velocidad, estado de los
 * permisos y versión de la app.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    speedTestTargets: SpeedTestTargets,
    appVersion: String,
    permissionsState: PermissionsRequestState,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onSpeedTestTargetsChanged: (SpeedTestTargets) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.settings_title)) },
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            SectionHeader(text = stringResource(id = R.string.settings_theme_header))

            ThemeMode.entries.forEach { mode ->
                ThemeModeOption(
                    mode = mode,
                    selected = mode == themeMode,
                    onSelect = { onThemeModeSelected(mode) },
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

            SectionHeader(text = stringResource(id = R.string.settings_speedtest_header))
            SpeedTestTargetsSection(
                targets = speedTestTargets,
                onSaveTargets = onSpeedTestTargetsChanged,
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

            SectionHeader(text = stringResource(id = R.string.settings_permissions_header))
            PermissionRequestCard(state = permissionsState)

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

            SectionHeader(text = stringResource(id = R.string.settings_about_header))
            Text(
                text = stringResource(id = R.string.settings_version_label, appVersion),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

/**
 * Servidores del test de velocidad con validación básica.
 *
 * Los campos se rellenan una vez con lo guardado; después el usuario edita y
 * pulsa Guardar (o restaura los valores de Cloudflare).
 */
@Composable
private fun SpeedTestTargetsSection(
    targets: SpeedTestTargets,
    onSaveTargets: (SpeedTestTargets) -> Unit,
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

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(id = R.string.settings_speedtest_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))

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
        Spacer(modifier = Modifier.height(8.dp))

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
        Spacer(modifier = Modifier.height(8.dp))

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
        Spacer(modifier = Modifier.height(8.dp))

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
        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = {
                validationAttempted = true
                val port = SpeedTestTargetsValidation.parsePort(latencyPort)
                val validFields = SpeedTestTargetsValidation.isValidUrl(downloadUrl.trim()) &&
                    SpeedTestTargetsValidation.isValidUrl(uploadUrl.trim()) &&
                    SpeedTestTargetsValidation.isValidHost(latencyHost.trim())
                if (port != null && validFields) {
                    onSaveTargets(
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
        Spacer(modifier = Modifier.height(8.dp))

        OutlinedButton(
            onClick = {
                val defaults = SpeedTestTargets()
                downloadUrl = defaults.downloadUrl
                uploadUrl = defaults.uploadUrl
                latencyHost = defaults.latencyHost
                latencyPort = defaults.latencyPort.toString()
                validationAttempted = false
                saved = true
                onSaveTargets(defaults)
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(id = R.string.settings_restore_defaults_action))
        }

        if (saved) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(id = R.string.settings_targets_saved),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 8.dp),
    )
}

/** Opción de tema: toda la fila es seleccionable y accesible como un radio. */
@Composable
private fun ThemeModeOption(
    mode: ThemeMode,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(
                selected = selected,
                onClick = onSelect,
                role = Role.RadioButton,
            )
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            selected = selected,
            onClick = null,
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = stringResource(id = mode.labelRes()),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

/** Nombre visible de cada modo de tema. */
@StringRes
private fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.SYSTEM -> R.string.settings_theme_system
    ThemeMode.LIGHT -> R.string.settings_theme_light
    ThemeMode.DARK -> R.string.settings_theme_dark
}
