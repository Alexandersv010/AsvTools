package com.alexandersv010.asvtools.feature.codes.scanner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.feature.nfc.reader.NfcInfoRow
import com.alexandersv010.asvtools.feature.nfc.reader.NfcValue

/** Tarjeta que explica el permiso y ofrece pedirlo o abrir los ajustes. */
@Composable
internal fun CameraPermissionCard(
    shouldShowRationale: Boolean,
    onRequest: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.codes_permission_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(
                    id = if (shouldShowRationale) {
                        R.string.codes_permission_rationale
                    } else {
                        R.string.codes_permission_body
                    },
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(onClick = onRequest) {
                Text(text = stringResource(id = R.string.codes_permission_grant))
            }
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedButton(onClick = onOpenSettings) {
                Text(text = stringResource(id = R.string.codes_permission_settings))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(id = R.string.codes_permission_settings_hint),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Ficha de un código leído: formato, tipo, valor crudo y acciones según el
 * contenido. El valor siempre se puede copiar y compartir.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun QrResultCard(
    scan: QrScanResult,
    onScanAgain: () -> Unit,
    onOpenHistory: () -> Unit,
    onMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val noAppMessage = stringResource(id = R.string.codes_no_app)
    val copyMessage = stringResource(id = R.string.codes_copy_done)
    val shareChooser = stringResource(id = R.string.codes_share_chooser)
    val content = scan.content

    fun report(success: Boolean) {
        if (!success) onMessage(noAppMessage)
    }

    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.codes_result_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = stringResource(id = content.type.labelRes),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        text = BarcodeFormats.labelOf(scan.format),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            NfcInfoRow(
                label = stringResource(id = R.string.codes_result_format),
                value = BarcodeFormats.labelOf(scan.format),
            )

            when (content) {
                is QrContent.Wifi -> {
                    NfcInfoRow(
                        label = stringResource(id = R.string.codes_wifi_ssid),
                        value = content.ssid.ifBlank { "—" },
                    )
                    content.security?.let { security ->
                        NfcInfoRow(
                            label = stringResource(id = R.string.codes_wifi_security),
                            value = security,
                        )
                    }
                    content.password?.let { password ->
                        NfcInfoRow(
                            label = stringResource(id = R.string.codes_wifi_password),
                            value = password,
                        )
                    }
                    if (content.hidden) {
                        NfcInfoRow(
                            label = stringResource(id = R.string.codes_wifi_hidden),
                            value = stringResource(id = R.string.codes_yes),
                        )
                    }
                }

                is QrContent.Contact -> {
                    content.name?.let { name ->
                        NfcInfoRow(
                            label = stringResource(id = R.string.codes_contact_name),
                            value = name,
                        )
                    }
                    content.phone?.let { phone ->
                        NfcInfoRow(
                            label = stringResource(id = R.string.codes_contact_phone),
                            value = phone,
                        )
                    }
                    content.email?.let { email ->
                        NfcInfoRow(
                            label = stringResource(id = R.string.codes_contact_email),
                            value = email,
                        )
                    }
                }

                is QrContent.Email -> {
                    NfcInfoRow(
                        label = stringResource(id = R.string.codes_contact_email),
                        value = content.address,
                    )
                }

                is QrContent.Phone -> {
                    NfcInfoRow(
                        label = stringResource(id = R.string.codes_contact_phone),
                        value = content.number,
                    )
                }

                is QrContent.Sms -> {
                    NfcInfoRow(
                        label = stringResource(id = R.string.codes_contact_phone),
                        value = content.number,
                    )
                }

                is QrContent.Location -> {
                    val coordinates = if (content.latitude != null && content.longitude != null) {
                        "${content.latitude}, ${content.longitude}"
                    } else {
                        null
                    }
                    coordinates?.let { value ->
                        NfcInfoRow(
                            label = stringResource(id = R.string.codes_location_coordinates),
                            value = value,
                        )
                    }
                    content.query?.let { query ->
                        NfcInfoRow(
                            label = stringResource(id = R.string.codes_location_query),
                            value = query,
                        )
                    }
                }

                is QrContent.Url, is QrContent.Text -> Unit
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(id = R.string.codes_result_value),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            NfcValue(text = scan.value)

            Spacer(modifier = Modifier.height(12.dp))
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (content) {
                    is QrContent.Url -> OutlinedButton(
                        onClick = { report(QrIntents.openUrl(context, content.url)) },
                    ) {
                        Text(text = stringResource(id = R.string.codes_action_open_url))
                    }

                    is QrContent.Wifi -> {
                        OutlinedButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(content.ssid))
                                onMessage(copyMessage)
                            },
                            enabled = content.ssid.isNotBlank(),
                        ) {
                            Text(text = stringResource(id = R.string.codes_action_copy_ssid))
                        }
                        content.password?.let { password ->
                            OutlinedButton(
                                onClick = {
                                    clipboard.setText(AnnotatedString(password))
                                    onMessage(copyMessage)
                                },
                            ) {
                                Text(
                                    text = stringResource(id = R.string.codes_action_copy_password),
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { report(QrIntents.openWifiSettings(context)) },
                        ) {
                            Text(text = stringResource(id = R.string.codes_action_open_wifi))
                        }
                    }

                    is QrContent.Contact -> {
                        if (content.name != null || content.phone != null || content.email != null) {
                            OutlinedButton(
                                onClick = { report(QrIntents.addContact(context, content)) },
                            ) {
                                Text(text = stringResource(id = R.string.codes_action_add_contact))
                            }
                        }
                        content.phone?.let { phone ->
                            OutlinedButton(
                                onClick = { report(QrIntents.dial(context, phone)) },
                            ) {
                                Text(text = stringResource(id = R.string.codes_action_call))
                            }
                        }
                    }

                    is QrContent.Email -> OutlinedButton(
                        onClick = { report(QrIntents.sendEmail(context, content)) },
                    ) {
                        Text(text = stringResource(id = R.string.codes_action_send_email))
                    }

                    is QrContent.Phone -> OutlinedButton(
                        onClick = { report(QrIntents.dial(context, content.number)) },
                    ) {
                        Text(text = stringResource(id = R.string.codes_action_call))
                    }

                    is QrContent.Sms -> {
                        OutlinedButton(
                            onClick = { report(QrIntents.sendSms(context, content)) },
                        ) {
                            Text(text = stringResource(id = R.string.codes_action_send_sms))
                        }
                        OutlinedButton(
                            onClick = { report(QrIntents.dial(context, content.number)) },
                        ) {
                            Text(text = stringResource(id = R.string.codes_action_call))
                        }
                    }

                    is QrContent.Location -> OutlinedButton(
                        onClick = { report(QrIntents.openMap(context, content)) },
                    ) {
                        Text(text = stringResource(id = R.string.codes_action_open_map))
                    }

                    is QrContent.Text -> Unit
                }

                OutlinedButton(
                    onClick = {
                        clipboard.setText(AnnotatedString(scan.value))
                        onMessage(copyMessage)
                    },
                ) {
                    Text(text = stringResource(id = R.string.codes_action_copy))
                }

                OutlinedButton(
                    onClick = { report(QrIntents.share(context, scan.value, shareChooser)) },
                ) {
                    Text(text = stringResource(id = R.string.codes_action_share))
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = onScanAgain) {
                    Text(text = stringResource(id = R.string.codes_scan_again))
                }
                OutlinedButton(onClick = onOpenHistory) {
                    Text(text = stringResource(id = R.string.codes_open_history))
                }
            }
        }
    }
}
