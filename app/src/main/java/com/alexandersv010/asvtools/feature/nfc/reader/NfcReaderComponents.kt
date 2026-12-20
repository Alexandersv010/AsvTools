package com.alexandersv010.asvtools.feature.nfc.reader

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Nfc
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R

/**
 * Icono NFC con una animación de pulso suave.
 *
 * Es decorativo: el texto que lo acompaña explica el estado, así que el icono
 * no lleva descripción para el lector de pantalla.
 */
@Composable
private fun NfcPulseIcon(size: Dp = 112.dp) {
    val transition = rememberInfiniteTransition(label = "nfc-pulse")
    val scale by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "nfc-pulse-scale",
    )
    val alpha by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "nfc-pulse-alpha",
    )

    Box(
        modifier = Modifier
            .size(size)
            .scale(scale)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = alpha)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Outlined.Nfc,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(size * 0.45f),
        )
    }
}

/**
 * Tarjeta de espera: «acerca una etiqueta», leyendo o invitando a otra lectura.
 *
 * El escritor la reutiliza cambiando [title] y [body] y añadiendo su botón de
 * cancelar en [action].
 */
@Composable
internal fun NfcWaitingCard(
    isReading: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    title: String = stringResource(id = R.string.nfc_reader_waiting_title),
    body: String = stringResource(id = R.string.nfc_reader_waiting_body),
    action: (@Composable () -> Unit)? = null,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 16.dp else 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (compact) {
                Icon(
                    imageVector = Icons.Outlined.Nfc,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
            } else {
                NfcPulseIcon()
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = if (isReading) stringResource(id = R.string.nfc_reader_reading) else title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )

            if (!isReading) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (compact) {
                        stringResource(id = R.string.nfc_reader_waiting_again)
                    } else {
                        body
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            if (isReading && !compact) {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                )
            }

            if (action != null) {
                Spacer(modifier = Modifier.height(16.dp))
                action()
            }
        }
    }
}

/** Ficha de la etiqueta: tipo, resumen, UID, tecnologías, capacidad y escritura. */
@Composable
internal fun NfcTagSummaryCard(scan: NfcTagScan, modifier: Modifier = Modifier) {
    val empty = stringResource(id = R.string.nfc_value_empty)

    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(id = R.string.nfc_reader_tag_detected),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        text = stringResource(id = scan.kind.labelRes()),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            if (scan.summary.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                NfcValue(text = scan.summary)
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(4.dp))

            NfcInfoRow(
                label = stringResource(id = R.string.nfc_field_uid),
                value = scan.uid.ifBlank { empty },
            )
            NfcInfoRow(
                label = stringResource(id = R.string.nfc_field_technologies),
                value = scan.technologies.joinToString(separator = ", ").ifBlank { empty },
            )
            scan.hardware.atqa?.let { atqa ->
                NfcInfoRow(
                    label = stringResource(id = R.string.nfc_field_atqa),
                    value = atqa,
                )
            }
            scan.hardware.sak?.let { sak ->
                NfcInfoRow(
                    label = stringResource(id = R.string.nfc_field_sak),
                    value = sak,
                )
            }
            scan.hardware.systemCode?.let { code ->
                NfcInfoRow(
                    label = stringResource(id = R.string.nfc_field_system_code),
                    value = code,
                )
            }
            scan.hardware.familyName?.let { family ->
                NfcInfoRow(
                    label = stringResource(id = R.string.nfc_field_family),
                    value = family,
                )
            }
            NfcInfoRow(
                label = stringResource(id = R.string.nfc_field_capacity),
                value = if (scan.hasNdef) {
                    stringResource(id = R.string.nfc_capacity_value, scan.capacityBytes)
                } else {
                    empty
                },
            )
            NfcInfoRow(
                label = stringResource(id = R.string.nfc_field_writable),
                value = when (scan.isWritable) {
                    true -> stringResource(id = R.string.nfc_writable_yes)
                    false -> stringResource(id = R.string.nfc_writable_no)
                    null -> stringResource(id = R.string.nfc_writable_unknown)
                },
            )
            NfcInfoRow(
                label = stringResource(id = R.string.nfc_field_records),
                value = scan.records.size.toString(),
            )
        }
    }
}

/** Un registro NDEF interpretado, con sus campos según el formato. */
@Composable
internal fun NfcRecordCard(
    record: NfcRecord,
    index: Int,
    modifier: Modifier = Modifier,
) {
    val empty = stringResource(id = R.string.nfc_value_empty)

    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(id = R.string.nfc_record_number, index + 1),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(id = record.typeLabelRes()),
                    style = MaterialTheme.typography.titleSmall,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            when (record) {
                is NfcRecord.Uri -> NfcValue(text = record.uri.ifBlank { empty })

                is NfcRecord.Text -> {
                    NfcInfoRow(
                        label = stringResource(id = R.string.nfc_record_language_label),
                        value = record.language ?: stringResource(
                            id = R.string.nfc_record_language_unknown,
                        ),
                    )
                    NfcInfoRow(
                        label = stringResource(id = R.string.nfc_record_encoding_label),
                        value = if (record.isUtf16) "UTF-16" else "UTF-8",
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    NfcValue(text = record.text.ifBlank { empty })
                }

                is NfcRecord.SmartPoster -> {
                    NfcInfoRow(
                        label = stringResource(id = R.string.nfc_record_title_label),
                        value = record.title ?: empty,
                    )
                    NfcInfoRow(
                        label = stringResource(id = R.string.nfc_record_uri),
                        value = record.uri ?: empty,
                    )
                    NfcInfoRow(
                        label = stringResource(id = R.string.nfc_record_icons_label),
                        value = stringResource(id = R.string.nfc_record_icons_value, record.iconCount),
                    )
                }

                is NfcRecord.Wifi -> {
                    NfcInfoRow(
                        label = stringResource(id = R.string.nfc_wifi_ssid),
                        value = record.ssid ?: empty,
                    )
                    NfcInfoRow(
                        label = stringResource(id = R.string.nfc_wifi_key),
                        value = record.networkKey ?: empty,
                    )
                    NfcInfoRow(
                        label = stringResource(id = R.string.nfc_wifi_auth),
                        value = record.authentication ?: empty,
                    )
                    NfcInfoRow(
                        label = stringResource(id = R.string.nfc_wifi_encryption),
                        value = record.encryption ?: empty,
                    )
                    if (record.asvToolsFormat) {
                        NfcInfoRow(
                            label = stringResource(id = R.string.nfc_wifi_format),
                            value = stringResource(id = R.string.nfc_wifi_format_asvtools),
                        )
                        NfcInfoRow(
                            label = stringResource(id = R.string.nfc_wifi_hidden),
                            value = stringResource(
                                id = if (record.hidden) {
                                    R.string.nfc_wifi_hidden_yes
                                } else {
                                    R.string.nfc_wifi_hidden_no
                                },
                            ),
                        )
                    }
                }

                is NfcRecord.VCard -> {
                    NfcInfoRow(
                        label = stringResource(id = R.string.nfc_vcard_name),
                        value = record.formattedName ?: empty,
                    )
                    NfcInfoRow(
                        label = stringResource(id = R.string.nfc_vcard_phones),
                        value = record.phones.joinToString(separator = ", ").ifBlank { empty },
                    )
                    NfcInfoRow(
                        label = stringResource(id = R.string.nfc_vcard_emails),
                        value = record.emails.joinToString(separator = ", ").ifBlank { empty },
                    )
                    NfcInfoRow(
                        label = stringResource(id = R.string.nfc_vcard_org),
                        value = record.organization ?: empty,
                    )
                    NfcInfoRow(
                        label = stringResource(id = R.string.nfc_vcard_title),
                        value = record.title ?: empty,
                    )
                    NfcInfoRow(
                        label = stringResource(id = R.string.nfc_vcard_website),
                        value = record.website ?: empty,
                    )
                }

                is NfcRecord.Mime -> {
                    NfcInfoRow(
                        label = stringResource(id = R.string.nfc_mime_type),
                        value = record.mimeType,
                    )
                    NfcInfoRow(
                        label = stringResource(id = R.string.nfc_mime_size),
                        value = stringResource(id = R.string.nfc_capacity_value, record.sizeBytes),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    NfcValue(
                        text = record.text?.ifBlank { empty }
                            ?: stringResource(id = R.string.nfc_mime_binary),
                    )
                }

                NfcRecord.Empty -> NfcValue(
                    text = stringResource(id = R.string.nfc_record_empty_body),
                )

                is NfcRecord.Unknown -> {
                    NfcInfoRow(
                        label = stringResource(id = R.string.nfc_unknown_tnf),
                        value = record.tnf,
                    )
                    NfcInfoRow(
                        label = stringResource(id = R.string.nfc_unknown_type),
                        value = record.typeName,
                    )
                    NfcInfoRow(
                        label = stringResource(id = R.string.nfc_unknown_size),
                        value = stringResource(id = R.string.nfc_capacity_value, record.sizeBytes),
                    )
                    if (record.payloadPreview.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        NfcValue(text = record.payloadPreview)
                    }
                }
            }
        }
    }
}

/** Fila etiqueta/valor dentro de una tarjeta. */
@Composable
internal fun NfcInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.45f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(0.55f),
        )
    }
}

/** Bloque de contenido en monoespaciado, sobre el color de superficie variante. */
@Composable
internal fun NfcValue(text: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        )
    }
}

/** Tarjeta informativa con título y cuerpo, para avisos y estados sin NFC. */
@Composable
internal fun NfcMessageCard(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
