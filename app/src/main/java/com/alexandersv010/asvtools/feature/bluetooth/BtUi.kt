package com.alexandersv010.asvtools.feature.bluetooth

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.data.local.entity.BtDeviceEntity

@StringRes
fun BleDeviceKind.labelRes(): Int = when (this) {
    BleDeviceKind.BEACON -> R.string.bt_type_beacon
    BleDeviceKind.AUDIO -> R.string.bt_type_audio
    BleDeviceKind.WEARABLE -> R.string.bt_type_wearable
    BleDeviceKind.COMPUTER -> R.string.bt_type_computer
    BleDeviceKind.PHONE -> R.string.bt_type_phone
    BleDeviceKind.NETWORK -> R.string.bt_type_network
    BleDeviceKind.UNKNOWN -> R.string.bt_type_unknown
}

fun BtDeviceEntity.kind(): BleDeviceKind =
    BleDeviceKind.entries.firstOrNull { kind -> kind.name == type } ?: BleDeviceKind.UNKNOWN

/** Barras de señal accesibles, de 0 a 4. */
@Composable
fun BleSignalBars(
    level: Int,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(id = R.string.bt_signal_bars, level)
    Row(
        modifier = modifier.semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        repeat(4) { index ->
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height((6 + index * 4).dp)
                    .background(
                        color = if (index < level) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        shape = RoundedCornerShape(2.dp),
                    ),
            )
        }
    }
}
