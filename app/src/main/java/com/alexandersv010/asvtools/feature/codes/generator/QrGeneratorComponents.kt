package com.alexandersv010.asvtools.feature.codes.generator

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.FreeValueField
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.onColor

/** Chips para elegir el tipo de contenido del QR. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun QrTypeSelector(
    selected: QrDraftType,
    onSelected: (QrDraftType) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QrDraftType.entries.forEach { type ->
                FilterChip(
                    selected = selected == type,
                    onClick = { onSelected(type) },
                    label = { Text(text = stringResource(id = type.labelRes())) },
                )
            }
        }
    }
}

/** Formulario del tipo elegido, con el error en su campo. */
@Composable
internal fun QrDraftForm(
    draft: QrDraft,
    validation: QrValidation?,
    onDraftChanged: (QrDraft) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when (draft.type) {
            QrDraftType.TEXT -> QrTextField(
                value = draft.text,
                onValueChange = { value -> onDraftChanged(draft.copy(text = value)) },
                label = stringResource(id = R.string.codes_generator_text_label),
                placeholder = stringResource(id = R.string.codes_generator_text_placeholder),
                error = validation.takeIf { it == QrValidation.TEXT_EMPTY },
                minLines = 3,
            )

            QrDraftType.URL -> QrTextField(
                value = draft.url,
                onValueChange = { value -> onDraftChanged(draft.copy(url = value)) },
                label = stringResource(id = R.string.codes_generator_url_label),
                placeholder = stringResource(id = R.string.codes_generator_url_placeholder),
                error = validation.takeIf {
                    it == QrValidation.URL_EMPTY || it == QrValidation.URL_INVALID
                },
                keyboardType = KeyboardType.Uri,
            )

            QrDraftType.WIFI -> QrWifiForm(draft, validation, onDraftChanged)
            QrDraftType.VCARD -> QrContactForm(draft, validation, onDraftChanged)
            QrDraftType.EMAIL -> QrEmailForm(draft, validation, onDraftChanged)
            QrDraftType.SMS -> QrSmsForm(draft, validation, onDraftChanged)
            QrDraftType.PHONE -> QrTextField(
                value = draft.phone,
                onValueChange = { value -> onDraftChanged(draft.copy(phone = value)) },
                label = stringResource(id = R.string.codes_generator_phone_label),
                error = validation.takeIf {
                    it == QrValidation.PHONE_EMPTY || it == QrValidation.PHONE_INVALID
                },
                keyboardType = KeyboardType.Phone,
            )

            QrDraftType.LOCATION -> QrLocationForm(draft, validation, onDraftChanged)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QrWifiForm(
    draft: QrDraft,
    validation: QrValidation?,
    onDraftChanged: (QrDraft) -> Unit,
) {
    var showPassword by rememberSaveable { mutableStateOf(false) }
    val isOpen = draft.wifiSecurity == QrWifiSecurity.OPEN

    QrTextField(
        value = draft.wifiSsid,
        onValueChange = { value -> onDraftChanged(draft.copy(wifiSsid = value)) },
        label = stringResource(id = R.string.codes_generator_wifi_ssid),
        error = validation.takeIf { it == QrValidation.WIFI_SSID_EMPTY },
    )

    Text(
        text = stringResource(id = R.string.codes_generator_wifi_security),
        style = MaterialTheme.typography.labelLarge,
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        QrWifiSecurity.entries.forEach { security ->
            FilterChip(
                selected = draft.wifiSecurity == security,
                onClick = { onDraftChanged(draft.copy(wifiSecurity = security)) },
                label = { Text(stringResource(id = security.labelRes())) },
            )
        }
    }

    QrTextField(
        value = draft.wifiPassword,
        onValueChange = { value -> onDraftChanged(draft.copy(wifiPassword = value)) },
        label = stringResource(id = R.string.codes_generator_wifi_password),
        error = validation.takeIf {
            it == QrValidation.WIFI_PASSWORD_EMPTY || it == QrValidation.WIFI_PASSWORD_SHORT
        },
        enabled = !isOpen,
        visualTransformation = if (showPassword) {
            VisualTransformation.None
        } else {
            PasswordVisualTransformation()
        },
        trailingIcon = {
            IconButton(onClick = { showPassword = !showPassword }) {
                Icon(
                    imageVector = if (showPassword) {
                        Icons.Outlined.VisibilityOff
                    } else {
                        Icons.Outlined.Visibility
                    },
                    contentDescription = stringResource(
                        id = if (showPassword) {
                            R.string.codes_generator_hide_password
                        } else {
                            R.string.codes_generator_show_password
                        },
                    ),
                )
            }
        },
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(id = R.string.codes_generator_wifi_hidden),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        Switch(
            checked = draft.wifiHidden,
            onCheckedChange = { checked -> onDraftChanged(draft.copy(wifiHidden = checked)) },
        )
    }
}

@Composable
private fun QrContactForm(
    draft: QrDraft,
    validation: QrValidation?,
    onDraftChanged: (QrDraft) -> Unit,
) {
    QrTextField(
        value = draft.contactName,
        onValueChange = { value -> onDraftChanged(draft.copy(contactName = value)) },
        label = stringResource(id = R.string.codes_generator_contact_name),
        error = validation.takeIf { it == QrValidation.VCARD_NAME_EMPTY },
    )
    QrTextField(
        value = draft.contactTitle,
        onValueChange = { value -> onDraftChanged(draft.copy(contactTitle = value)) },
        label = stringResource(id = R.string.codes_generator_contact_title),
    )
    QrTextField(
        value = draft.contactPhone,
        onValueChange = { value -> onDraftChanged(draft.copy(contactPhone = value)) },
        label = stringResource(id = R.string.codes_generator_contact_phone),
        error = validation.takeIf { it == QrValidation.VCARD_PHONE_INVALID },
        keyboardType = KeyboardType.Phone,
    )
    QrTextField(
        value = draft.contactEmail,
        onValueChange = { value -> onDraftChanged(draft.copy(contactEmail = value)) },
        label = stringResource(id = R.string.codes_generator_contact_email),
        error = validation.takeIf { it == QrValidation.VCARD_EMAIL_INVALID },
        keyboardType = KeyboardType.Email,
    )
    QrTextField(
        value = draft.contactCompany,
        onValueChange = { value -> onDraftChanged(draft.copy(contactCompany = value)) },
        label = stringResource(id = R.string.codes_generator_contact_company),
    )
    QrTextField(
        value = draft.contactWebsite,
        onValueChange = { value -> onDraftChanged(draft.copy(contactWebsite = value)) },
        label = stringResource(id = R.string.codes_generator_contact_website),
        keyboardType = KeyboardType.Uri,
    )
}

@Composable
private fun QrEmailForm(
    draft: QrDraft,
    validation: QrValidation?,
    onDraftChanged: (QrDraft) -> Unit,
) {
    QrTextField(
        value = draft.emailTo,
        onValueChange = { value -> onDraftChanged(draft.copy(emailTo = value)) },
        label = stringResource(id = R.string.codes_generator_email_to),
        error = validation.takeIf {
            it == QrValidation.EMAIL_EMPTY || it == QrValidation.EMAIL_INVALID
        },
        keyboardType = KeyboardType.Email,
    )
    QrTextField(
        value = draft.emailSubject,
        onValueChange = { value -> onDraftChanged(draft.copy(emailSubject = value)) },
        label = stringResource(id = R.string.codes_generator_email_subject),
    )
    QrTextField(
        value = draft.emailBody,
        onValueChange = { value -> onDraftChanged(draft.copy(emailBody = value)) },
        label = stringResource(id = R.string.codes_generator_email_body),
        minLines = 3,
    )
}

@Composable
private fun QrSmsForm(
    draft: QrDraft,
    validation: QrValidation?,
    onDraftChanged: (QrDraft) -> Unit,
) {
    QrTextField(
        value = draft.smsNumber,
        onValueChange = { value -> onDraftChanged(draft.copy(smsNumber = value)) },
        label = stringResource(id = R.string.codes_generator_sms_number),
        error = validation.takeIf {
            it == QrValidation.SMS_NUMBER_EMPTY || it == QrValidation.SMS_NUMBER_INVALID
        },
        keyboardType = KeyboardType.Phone,
    )
    QrTextField(
        value = draft.smsMessage,
        onValueChange = { value -> onDraftChanged(draft.copy(smsMessage = value)) },
        label = stringResource(id = R.string.codes_generator_sms_message),
        minLines = 3,
    )
}

@Composable
private fun QrLocationForm(
    draft: QrDraft,
    validation: QrValidation?,
    onDraftChanged: (QrDraft) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        QrTextField(
            value = draft.latitude,
            onValueChange = { value -> onDraftChanged(draft.copy(latitude = value)) },
            label = stringResource(id = R.string.codes_generator_latitude),
            error = validation.takeIf {
                it == QrValidation.LOCATION_LAT_EMPTY || it == QrValidation.LOCATION_LAT_INVALID
            },
            keyboardType = KeyboardType.Decimal,
            modifier = Modifier.weight(1f),
        )
        QrTextField(
            value = draft.longitude,
            onValueChange = { value -> onDraftChanged(draft.copy(longitude = value)) },
            label = stringResource(id = R.string.codes_generator_longitude),
            error = validation.takeIf {
                it == QrValidation.LOCATION_LNG_EMPTY || it == QrValidation.LOCATION_LNG_INVALID
            },
            keyboardType = KeyboardType.Decimal,
            modifier = Modifier.weight(1f),
        )
    }
    Text(
        text = stringResource(id = R.string.codes_generator_location_hint),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Corrección de errores y tamaño del PNG. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun QrSettingsSection(
    errorCorrection: QrErrorCorrection,
    imageSize: QrImageSize,
    customImageSizeText: String,
    customImageSizePx: Int?,
    customImageSizeInvalid: Boolean,
    onErrorCorrectionChanged: (QrErrorCorrection) -> Unit,
    onImageSizeChanged: (QrImageSize) -> Unit,
    onCustomImageSizeChanged: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = stringResource(id = R.string.codes_generator_settings_title),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = stringResource(id = R.string.codes_generator_ecc_label),
            style = MaterialTheme.typography.labelLarge,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QrErrorCorrection.entries.forEach { level ->
                FilterChip(
                    selected = errorCorrection == level,
                    onClick = { onErrorCorrectionChanged(level) },
                    label = { Text(level.name) },
                )
            }
        }
        Text(
            text = stringResource(id = R.string.codes_generator_ecc_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Text(
            text = stringResource(id = R.string.codes_generator_size_label),
            style = MaterialTheme.typography.labelLarge,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            QrImageSize.entries.forEach { size ->
                FilterChip(
                    selected = customImageSizePx == null && imageSize == size,
                    onClick = { onImageSizeChanged(size) },
                    label = { Text("${size.pixels} px") },
                )
            }
        }
        FreeValueField(
            value = customImageSizeText,
            onValueChange = onCustomImageSizeChanged,
            label = stringResource(id = R.string.free_qr_size_label),
            errorText = if (customImageSizeInvalid) {
                stringResource(
                    id = R.string.free_value_integer_range,
                    QrImageSizeRules.MIN_PX,
                    QrImageSizeRules.MAX_PX,
                )
            } else {
                null
            },
        )
    }
}

/** Vista previa en vivo del QR con sus datos y el aviso de capacidad. */
@Composable
internal fun QrPreviewCard(
    preview: ImageBitmap?,
    tooLarge: Boolean,
    validation: QrValidation?,
    payload: String?,
    label: String,
    errorCorrection: QrErrorCorrection,
    imageSizePx: Int,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(id = R.string.codes_generator_preview_title),
                style = MaterialTheme.typography.titleMedium,
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(Color.White),
                contentAlignment = Alignment.Center,
            ) {
                when {
                    preview != null -> Image(
                        bitmap = preview,
                        contentDescription = stringResource(
                            id = R.string.codes_generator_preview_a11y,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f),
                    )

                    tooLarge -> Text(
                        text = stringResource(id = R.string.codes_generator_error_too_large),
                        style = MaterialTheme.typography.bodyMedium,
                        color = onColor(Color.White),
                        modifier = Modifier.padding(24.dp),
                    )

                    validation != null -> Text(
                        text = stringResource(id = validation.messageRes()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = onColor(Color.White),
                        modifier = Modifier.padding(24.dp),
                    )

                    else -> Text(
                        text = stringResource(id = R.string.codes_generator_preview_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = onColor(Color.White).copy(alpha = 0.78f),
                        modifier = Modifier.padding(24.dp),
                    )
                }
            }

            if (payload != null) {
                Text(
                    text = payload,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(
                        id = R.string.codes_generator_preview_meta,
                        label,
                        errorCorrection.name,
                        imageSizePx,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun QrTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    placeholder: String? = null,
    error: QrValidation? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    enabled: Boolean = true,
    minLines: Int = 1,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        singleLine = minLines == 1,
        minLines = minLines,
        isError = error != null,
        label = { Text(label) },
        placeholder = if (placeholder != null) {
            { Text(text = placeholder) }
        } else {
            null
        },
        supportingText = if (error != null) {
            { Text(text = stringResource(id = error.messageRes())) }
        } else {
            null
        },
        visualTransformation = visualTransformation,
        trailingIcon = trailingIcon,
        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType,
            imeAction = ImeAction.Next,
        ),
    )
}
