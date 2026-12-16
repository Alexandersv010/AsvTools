package com.alexandersv010.asvtools.feature.bluetooth.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Bluetooth
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.feature.bluetooth.BleCompanies
import com.alexandersv010.asvtools.feature.bluetooth.BleDeviceKind
import com.alexandersv010.asvtools.feature.bluetooth.BleDeviceSnapshot
import com.alexandersv010.asvtools.feature.bluetooth.BleServices
import com.alexandersv010.asvtools.feature.bluetooth.BleSignalBars
import com.alexandersv010.asvtools.feature.bluetooth.kind
import com.alexandersv010.asvtools.feature.bluetooth.labelRes
import com.alexandersv010.asvtools.feature.bluetooth.signalBars
import com.alexandersv010.asvtools.feature.bluetooth.UNKNOWN_BLE_NAME
import com.alexandersv010.asvtools.feature.nfc.reader.formatNfcTimestamp
import kotlin.math.roundToInt

/**
 * Ficha de un dispositivo BLE.
 *
 * Muestra el anuncio de la última sesión y, si ya no está en memoria, el
 * registro histórico. No conecta con el dispositivo: el inspector GATT es otra
 * herramienta.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BtDeviceDetailScreen(
    uiState: BtDeviceDetailUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snapshot = uiState.device
    val known = uiState.known
    val hasData = snapshot != null || known != null

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.bt_detail_title)) },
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
        when {
            uiState.isLoading && !hasData -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    CircularProgressIndicator()
                }
            }

            !hasData -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = stringResource(id = R.string.bt_detail_not_found),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
            }

            else -> {
                val name = snapshot?.name ?: known?.name ?: UNKNOWN_BLE_NAME
                val address = snapshot?.address ?: known?.address.orEmpty()
                val kind = snapshot?.kind ?: known?.kind() ?: BleDeviceKind.UNKNOWN
                val currentRssi = snapshot?.displayRssi
                    ?: known?.avgRssi?.roundToInt()
                val maxRssi = snapshot?.rssiMax ?: known?.maxRssi
                val firstSeen = snapshot?.firstSeen ?: known?.firstSeen
                val lastSeen = snapshot?.lastSeen ?: known?.lastSeen
                val manufacturer = snapshot?.manufacturerId?.let(BleCompanies::labelOf)
                    ?: known?.manufacturer

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "header") {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Outlined.Bluetooth,
                                        contentDescription = null,
                                        modifier = Modifier.size(28.dp),
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = name,
                                            style = MaterialTheme.typography.titleLarge,
                                        )
                                        Text(
                                            text = address,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontFamily = FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    BleSignalBars(
                                        level = snapshot?.signalLevel
                                            ?: signalBars(known?.avgRssi ?: -100.0),
                                        modifier = Modifier.width(28.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    Text(
                                        text = stringResource(id = kind.labelRes()),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = when (snapshot?.connectable) {
                                            true -> stringResource(id = R.string.bt_connectable)
                                            false -> stringResource(id = R.string.bt_not_connectable)
                                            null -> stringResource(id = R.string.bt_value_unknown)
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    item(key = "rssi") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            MetricCard(
                                label = stringResource(
                                    id = if (snapshot != null) {
                                        R.string.bt_detail_current_rssi
                                    } else {
                                        R.string.bt_detail_average_rssi
                                    },
                                ),
                                value = currentRssi?.let { rssi ->
                                    stringResource(id = R.string.bt_rssi_value, rssi)
                                } ?: stringResource(id = R.string.bt_value_unknown),
                                modifier = Modifier.weight(1f),
                            )
                            MetricCard(
                                label = stringResource(id = R.string.bt_detail_max_rssi),
                                value = maxRssi?.let { rssi ->
                                    stringResource(id = R.string.bt_rssi_value, rssi)
                                } ?: stringResource(id = R.string.bt_value_unknown),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    item(key = "times") {
                        DetailSection(title = stringResource(id = R.string.bt_detail_times)) {
                            DetailRow(
                                label = stringResource(id = R.string.bt_detail_first_seen),
                                value = firstSeen?.let(::formatNfcTimestamp)
                                    ?: stringResource(id = R.string.bt_value_unknown),
                            )
                            DetailRow(
                                label = stringResource(id = R.string.bt_detail_last_seen),
                                value = lastSeen?.let(::formatNfcTimestamp)
                                    ?: stringResource(id = R.string.bt_value_unknown),
                            )
                        }
                    }

                    item(key = "services") {
                        DetailSection(title = stringResource(id = R.string.bt_detail_services)) {
                            val services = snapshot?.serviceUuids.orEmpty()
                            if (services.isEmpty()) {
                                Text(
                                    text = stringResource(id = R.string.bt_detail_no_services),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                services.forEach { uuid ->
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = BleServices.labelOf(uuid),
                                            style = MaterialTheme.typography.bodyMedium,
                                        )
                                        Text(
                                            text = uuid,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontFamily = FontFamily.Monospace,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "manufacturer") {
                        DetailSection(
                            title = stringResource(id = R.string.bt_detail_manufacturer),
                        ) {
                            Text(
                                text = manufacturer
                                    ?: stringResource(id = R.string.bt_manufacturer_unknown),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            snapshot?.manufacturerDataHex?.let { hex ->
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(
                                        id = R.string.bt_detail_manufacturer_data,
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = hex,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                        }
                    }

                    item(key = "raw") {
                        DetailSection(
                            title = stringResource(id = R.string.bt_detail_raw_advertisement),
                        ) {
                            val raw = snapshot?.rawAdvertisementHex
                            if (raw == null) {
                                Text(
                                    text = stringResource(
                                        id = R.string.bt_detail_no_advertisement,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                Text(
                                    text = raw,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                )
                            }
                        }
                    }

                    item(key = "note") {
                        Text(
                            text = stringResource(id = R.string.bt_detail_no_connect),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = value, style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
private fun DetailSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            content()
        }
    }
}

@Composable
private fun DetailRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}
