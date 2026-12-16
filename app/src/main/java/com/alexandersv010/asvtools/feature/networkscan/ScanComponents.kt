package com.alexandersv010.asvtools.feature.networkscan

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.DeviceUnknown
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.outlined.Tv
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.data.local.entity.DeviceEntity

/** Icono de cada tipo de dispositivo. */
internal fun DeviceType.icon(): ImageVector = when (this) {
    DeviceType.GATEWAY -> Icons.Outlined.Router
    DeviceType.MOBILE -> Icons.Outlined.Smartphone
    DeviceType.COMPUTER -> Icons.Outlined.Computer
    DeviceType.TV -> Icons.Outlined.Tv
    DeviceType.PRINTER -> Icons.Outlined.Print
    DeviceType.IOT -> Icons.Outlined.Sensors
    DeviceType.UNKNOWN -> Icons.Outlined.DeviceUnknown
}

/** Nombre visible de cada tipo de dispositivo. */
@StringRes
internal fun DeviceType.labelRes(): Int = when (this) {
    DeviceType.GATEWAY -> R.string.device_type_gateway
    DeviceType.MOBILE -> R.string.device_type_mobile
    DeviceType.COMPUTER -> R.string.device_type_computer
    DeviceType.TV -> R.string.device_type_tv
    DeviceType.PRINTER -> R.string.device_type_printer
    DeviceType.IOT -> R.string.device_type_iot
    DeviceType.UNKNOWN -> R.string.device_type_unknown
}

/** Fila de un dispositivo (se reutiliza en el escaneo, el historial y el detalle). */
@Composable
internal fun DeviceRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailing: String?,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val clickableModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Card(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(clickableModifier)
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (trailing != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = trailing,
                    style = MaterialTheme.typography.labelMedium,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** Fila de un dispositivo encontrado en el escaneo actual. */
@Composable
internal fun ScannedDeviceRow(
    device: ScannedDevice,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val unknownValue = stringResource(id = R.string.device_unknown_value)
    val unknownMac = stringResource(id = R.string.device_mac_unknown)

    DeviceRow(
        icon = device.deviceType.icon(),
        title = device.hostname ?: device.ip,
        subtitle = listOf(
            device.ip,
            device.mac ?: unknownMac,
            device.vendor ?: unknownValue,
        ).joinToString(separator = " · "),
        trailing = stringResource(id = R.string.device_response_time, device.responseTimeMs),
        onClick = onClick,
        modifier = modifier,
    )
}

/** Fila de un dispositivo guardado en el historial. */
@Composable
internal fun StoredDeviceRow(
    device: DeviceEntity,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val unknownValue = stringResource(id = R.string.device_unknown_value)
    val unknownMac = stringResource(id = R.string.device_mac_unknown)
    val deviceType = DeviceType.fromStorageValue(device.deviceType)

    DeviceRow(
        icon = deviceType.icon(),
        title = device.hostname ?: device.ip,
        subtitle = listOf(
            device.ip,
            device.mac ?: unknownMac,
            device.vendor ?: unknownValue,
        ).joinToString(separator = " · "),
        trailing = device.responseTimeMs?.let { millis ->
            stringResource(id = R.string.device_response_time, millis)
        },
        onClick = onClick,
        modifier = modifier,
    )
}

/** Fila "etiqueta: valor" de un resumen (red actual o detalle de escaneo). */
@Composable
internal fun SummaryRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
        )
    }
}

/** Diálogo con todos los campos de un dispositivo. */
@Composable
internal fun DeviceDetailDialog(
    title: String,
    rows: List<Pair<String, String>>,
    onDismiss: () -> Unit,
    note: String? = null,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title) },
        text = {
            Column {
                rows.forEach { (label, value) ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = value,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
                if (note != null) {
                    Text(
                        text = note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(id = R.string.action_close))
            }
        },
    )
}

/** Aviso en forma de tarjeta, para estados límite y errores suaves. */
@Composable
internal fun NoticeBanner(
    text: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
) {
    val containerColor = if (isError) {
        MaterialTheme.colorScheme.errorContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val contentColor = if (isError) {
        MaterialTheme.colorScheme.onErrorContainer
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = containerColor),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(12.dp),
            style = MaterialTheme.typography.bodySmall,
            color = contentColor,
        )
    }
}

/** Estado vacío o de error, centrado en la pantalla. */
@Composable
internal fun EmptyStateMessage(
    text: String,
    hint: String?,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
            )
            if (hint != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = hint,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
