package com.alexandersv010.asvtools.feature.nfc.writer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.feature.nfc.reader.NfcInfoRow
import com.alexandersv010.asvtools.feature.nfc.reader.NfcValue
import com.alexandersv010.asvtools.feature.nfc.reader.labelRes

/** Chips para elegir el contenido que se va a escribir. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NfcWriteTypeSelector(
    selected: NfcWriteType,
    enabled: Boolean,
    onSelected: (NfcWriteType) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            NfcWriteType.entries.forEach { type ->
                FilterChip(
                    selected = selected == type,
                    onClick = { onSelected(type) },
                    enabled = enabled,
                    label = { Text(text = stringResource(id = type.labelRes())) },
                )
            }
        }

        Text(
            text = stringResource(id = selected.descriptionRes()),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Formulario del tipo elegido, con el error de validación en su campo. */
@Composable
internal fun NfcWriteForm(
    draft: NfcWriteDraft,
    validation: NfcWriteValidation?,
    enabled: Boolean,
    onDraftChanged: (NfcWriteDraft) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when (draft.type) {
            NfcWriteType.URL -> NfcUrlForm(draft, validation, enabled, onDraftChanged)
            NfcWriteType.WIFI -> NfcWifiForm(draft, validation, enabled, onDraftChanged)
            NfcWriteType.VCARD -> NfcVCardForm(draft, validation, enabled, onDraftChanged)
            NfcWriteType.TEXT -> NfcTextForm(draft, validation, enabled, onDraftChanged)
            NfcWriteType.APP -> NfcAppForm()
        }

        if (validation == NfcWriteValidation.INVALID_CONTENT) {
            Text(
                text = stringResource(id = validation.messageRes()),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun NfcUrlForm(
    draft: NfcWriteDraft,
    validation: NfcWriteValidation?,
    enabled: Boolean,
    onDraftChanged: (NfcWriteDraft) -> Unit,
) {
    val error = validation?.takeIf {
        it == NfcWriteValidation.URL_EMPTY || it == NfcWriteValidation.URL_INVALID
    }

    OutlinedTextField(
        value = draft.url,
        onValueChange = { value -> onDraftChanged(draft.copy(url = value)) },
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        singleLine = true,
        isError = error != null,
        label = { Text(text = stringResource(id = R.string.nfc_write_url_label)) },
        placeholder = { Text(text = stringResource(id = R.string.nfc_write_url_placeholder)) },
        supportingText = {
            Text(
                text = stringResource(
                    id = error?.messageRes() ?: R.string.nfc_write_url_hint,
                ),
            )
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Uri,
            imeAction = ImeAction.Next,
        ),
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun NfcWifiForm(
    draft: NfcWriteDraft,
    validation: NfcWriteValidation?,
    enabled: Boolean,
    onDraftChanged: (NfcWriteDraft) -> Unit,
) {
    val ssidError = validation?.takeIf { it == NfcWriteValidation.WIFI_SSID_EMPTY }
    val passwordError = validation?.takeIf {
        it == NfcWriteValidation.WIFI_PASSWORD_EMPTY || it == NfcWriteValidation.WIFI_PASSWORD_SHORT
    }
    val isOpen = draft.wifiSecurity == WifiSecurity.OPEN
    var showPassword by rememberSaveable { mutableStateOf(false) }

    OutlinedTextField(
        value = draft.wifiSsid,
        onValueChange = { value -> onDraftChanged(draft.copy(wifiSsid = value)) },
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        singleLine = true,
        isError = ssidError != null,
        label = { Text(text = stringResource(id = R.string.nfc_write_wifi_ssid)) },
        supportingText = {
            if (ssidError != null) {
                Text(text = stringResource(id = ssidError.messageRes()))
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
    )

    Text(
        text = stringResource(id = R.string.nfc_write_wifi_security),
        style = MaterialTheme.typography.labelLarge,
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        WifiSecurity.entries.forEach { security ->
            FilterChip(
                selected = draft.wifiSecurity == security,
                onClick = { onDraftChanged(draft.copy(wifiSecurity = security)) },
                enabled = enabled,
                label = { Text(text = stringResource(id = security.labelRes())) },
            )
        }
    }

    OutlinedTextField(
        value = draft.wifiPassword,
        onValueChange = { value -> onDraftChanged(draft.copy(wifiPassword = value)) },
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled && !isOpen,
        singleLine = true,
        isError = passwordError != null,
        label = { Text(text = stringResource(id = R.string.nfc_write_wifi_password)) },
        supportingText = {
            Text(
                text = when {
                    passwordError != null -> stringResource(id = passwordError.messageRes())
                    isOpen -> stringResource(id = R.string.nfc_write_wifi_open_note)
                    else -> stringResource(id = R.string.nfc_write_wifi_password_hint)
                },
            )
        },
        visualTransformation = if (showPassword) {
            VisualTransformation.None
        } else {
            PasswordVisualTransformation()
        },
        trailingIcon = {
            IconButton(
                onClick = { showPassword = !showPassword },
                enabled = enabled && !isOpen,
            ) {
                Icon(
                    imageVector = if (showPassword) {
                        Icons.Outlined.VisibilityOff
                    } else {
                        Icons.Outlined.Visibility
                    },
                    contentDescription = stringResource(
                        id = if (showPassword) {
                            R.string.nfc_write_wifi_hide_password
                        } else {
                            R.string.nfc_write_wifi_show_password
                        },
                    ),
                )
            }
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Password,
            imeAction = ImeAction.Done,
        ),
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(id = R.string.nfc_write_wifi_hidden),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = stringResource(id = R.string.nfc_write_wifi_hidden_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = draft.wifiHidden,
            onCheckedChange = { value -> onDraftChanged(draft.copy(wifiHidden = value)) },
            enabled = enabled,
        )
    }
}

@Composable
private fun NfcVCardForm(
    draft: NfcWriteDraft,
    validation: NfcWriteValidation?,
    enabled: Boolean,
    onDraftChanged: (NfcWriteDraft) -> Unit,
) {
    val nameError = validation?.takeIf { it == NfcWriteValidation.VCARD_NAME_EMPTY }
    val emailError = validation?.takeIf { it == NfcWriteValidation.VCARD_EMAIL_INVALID }

    OutlinedTextField(
        value = draft.contactName,
        onValueChange = { value -> onDraftChanged(draft.copy(contactName = value)) },
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        singleLine = true,
        isError = nameError != null,
        label = { Text(text = stringResource(id = R.string.nfc_write_vcard_name)) },
        supportingText = {
            if (nameError != null) {
                Text(text = stringResource(id = nameError.messageRes()))
            }
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Text,
            imeAction = ImeAction.Next,
        ),
    )

    OutlinedTextField(
        value = draft.contactPhone,
        onValueChange = { value -> onDraftChanged(draft.copy(contactPhone = value)) },
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        singleLine = true,
        label = { Text(text = stringResource(id = R.string.nfc_write_vcard_phone)) },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Phone,
            imeAction = ImeAction.Next,
        ),
    )

    OutlinedTextField(
        value = draft.contactEmail,
        onValueChange = { value -> onDraftChanged(draft.copy(contactEmail = value)) },
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        singleLine = true,
        isError = emailError != null,
        label = { Text(text = stringResource(id = R.string.nfc_write_vcard_email)) },
        supportingText = {
            if (emailError != null) {
                Text(text = stringResource(id = emailError.messageRes()))
            }
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next,
        ),
    )

    OutlinedTextField(
        value = draft.contactCompany,
        onValueChange = { value -> onDraftChanged(draft.copy(contactCompany = value)) },
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        singleLine = true,
        label = { Text(text = stringResource(id = R.string.nfc_write_vcard_company)) },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
    )

    OutlinedTextField(
        value = draft.contactWebsite,
        onValueChange = { value -> onDraftChanged(draft.copy(contactWebsite = value)) },
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        singleLine = true,
        label = { Text(text = stringResource(id = R.string.nfc_write_vcard_website)) },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Uri,
            imeAction = ImeAction.Done,
        ),
    )
}

@Composable
private fun NfcTextForm(
    draft: NfcWriteDraft,
    validation: NfcWriteValidation?,
    enabled: Boolean,
    onDraftChanged: (NfcWriteDraft) -> Unit,
) {
    val error = validation?.takeIf { it == NfcWriteValidation.TEXT_EMPTY }

    OutlinedTextField(
        value = draft.text,
        onValueChange = { value -> onDraftChanged(draft.copy(text = value)) },
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        minLines = 4,
        isError = error != null,
        label = { Text(text = stringResource(id = R.string.nfc_write_text_label)) },
        supportingText = {
            if (error != null) {
                Text(text = stringResource(id = error.messageRes()))
            }
        },
        keyboardOptions = KeyboardOptions(
            keyboardType = KeyboardType.Text,
            imeAction = ImeAction.Default,
        ),
    )
}

@Composable
private fun NfcAppForm() {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.nfc_write_app_body),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))
            NfcValue(text = NdefMessageBuilder.APP_URI)
        }
    }
}

/** Bloqueo opcional, plegado por defecto y con aviso de que es irreversible. */
@Composable
internal fun NfcWriteAdvancedOptions(
    expanded: Boolean,
    lockAfterWrite: Boolean,
    enabled: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onLockChanged: (Boolean) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TextButton(onClick = { onExpandedChange(!expanded) }) {
            Icon(
                imageVector = if (expanded) {
                    Icons.Outlined.KeyboardArrowUp
                } else {
                    Icons.Outlined.KeyboardArrowDown
                },
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = stringResource(id = R.string.nfc_write_advanced))
        }

        if (expanded) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(id = R.string.nfc_write_lock),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(
                                text = stringResource(id = R.string.nfc_write_lock_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = lockAfterWrite,
                            onCheckedChange = onLockChanged,
                            enabled = enabled,
                        )
                    }
                }
            }
        }
    }
}

/** Previsualización del NDEF construido, con el mismo parser del lector. */
@Composable
internal fun NfcWritePreviewCard(
    preview: NfcWritePreview?,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.nfc_write_preview_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (preview == null) {
                Text(
                    text = stringResource(id = R.string.nfc_write_preview_empty),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                NfcInfoRow(
                    label = stringResource(id = R.string.nfc_write_preview_type),
                    value = stringResource(id = preview.kind.labelRes()),
                )
                NfcInfoRow(
                    label = stringResource(id = R.string.nfc_write_preview_size),
                    value = stringResource(id = R.string.nfc_write_size_value, preview.sizeBytes),
                )
                NfcInfoRow(
                    label = stringResource(id = R.string.nfc_write_preview_records),
                    value = preview.records.size.toString(),
                )
                NfcInfoRow(
                    label = stringResource(id = R.string.nfc_write_preview_summary),
                    value = preview.summary.ifBlank { stringResource(id = R.string.nfc_value_empty) },
                )
            }
        }
    }
}

/** Escribiendo: no se puede cancelar una escritura en curso. */
@Composable
internal fun NfcWriteProgressCard(modifier: Modifier = Modifier) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(id = R.string.nfc_write_writing),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(id = R.string.nfc_write_writing_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(16.dp))
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
    }
}

/** Resultado correcto, con el estado final y los accesos a repetir o volver. */
@Composable
internal fun NfcWriteSuccessCard(
    result: NfcWriteSuccess,
    lockError: Boolean,
    onWriteAnother: () -> Unit,
    onBackToForm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val empty = stringResource(id = R.string.nfc_value_empty)

    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.nfc_write_success_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(id = R.string.nfc_write_success_body, result.bytesWritten),
                style = MaterialTheme.typography.bodyMedium,
            )

            Spacer(modifier = Modifier.height(8.dp))
            NfcInfoRow(
                label = stringResource(id = R.string.nfc_field_uid),
                value = result.uid.ifBlank { empty },
            )
            NfcInfoRow(
                label = stringResource(id = R.string.nfc_field_technologies),
                value = result.technologies.joinToString(separator = ", ").ifBlank { empty },
            )
            NfcInfoRow(
                label = stringResource(id = R.string.nfc_field_capacity),
                value = if (result.capacityBytes > 0) {
                    stringResource(id = R.string.nfc_capacity_value, result.capacityBytes)
                } else {
                    empty
                },
            )
            NfcInfoRow(
                label = stringResource(id = R.string.nfc_field_writable),
                value = stringResource(
                    id = if (result.locked) {
                        R.string.nfc_write_success_locked
                    } else {
                        R.string.nfc_write_success_writable
                    },
                ),
            )

            if (!result.historySaved) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(id = R.string.nfc_write_history_error),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            if (lockError) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(id = R.string.nfc_write_lock_error),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onWriteAnother, modifier = Modifier.fillMaxWidth()) {
                Text(text = stringResource(id = R.string.nfc_write_again))
            }
            TextButton(onClick = onBackToForm, modifier = Modifier.fillMaxWidth()) {
                Text(text = stringResource(id = R.string.nfc_write_back_to_form))
            }
        }
    }
}

/** Error de escritura con reintento manual. */
@Composable
internal fun NfcWriteFailureCard(
    failure: NfcWriteOutcome,
    onRetry: () -> Unit,
    onBackToForm: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.nfc_write_error_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.error,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = nfcWriteFailureMessage(failure),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onRetry, modifier = Modifier.fillMaxWidth()) {
                Text(text = stringResource(id = R.string.nfc_write_retry))
            }
            TextButton(onClick = onBackToForm, modifier = Modifier.fillMaxWidth()) {
                Text(text = stringResource(id = R.string.nfc_write_back_to_form))
            }
        }
    }
}

/** Texto del error según lo que devolvió el intento de escritura. */
@Composable
internal fun nfcWriteFailureMessage(failure: NfcWriteOutcome): String = when (failure) {
    is NfcWriteOutcome.TooLarge -> stringResource(
        id = R.string.nfc_write_error_too_large,
        failure.requiredBytes,
        failure.capacityBytes,
    )

    NfcWriteOutcome.ReadOnly -> stringResource(id = R.string.nfc_write_error_read_only)
    NfcWriteOutcome.NotSupported -> stringResource(id = R.string.nfc_write_error_not_supported)
    NfcWriteOutcome.FormatFailed -> stringResource(id = R.string.nfc_write_error_format)
    NfcWriteOutcome.TagLost -> stringResource(id = R.string.nfc_write_error_tag_lost)
    NfcWriteOutcome.TimedOut -> stringResource(id = R.string.nfc_write_error_timeout)
    NfcWriteOutcome.Failed -> stringResource(id = R.string.nfc_write_error_failed)
    is NfcWriteOutcome.Success -> stringResource(
        id = R.string.nfc_write_success_body,
        failure.bytesWritten,
    )
}

/** Tarjeta de espera del escritor: reutiliza el pulso del lector. */
@Composable
internal fun NfcWriteWaitingAction(onCancel: () -> Unit) {
    OutlinedButton(onClick = onCancel) {
        Text(text = stringResource(id = R.string.nfc_write_cancel_waiting))
    }
}
