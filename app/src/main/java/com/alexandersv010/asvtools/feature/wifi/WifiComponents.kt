package com.alexandersv010.asvtools.feature.wifi

import android.os.SystemClock
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.AlertDialog
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.ui.relativeTimeText
import kotlin.math.ceil

/** Color de la calidad de la señal (excelente → mala). */
@Composable
internal fun qualityColor(quality: SignalQuality): Color = when (quality) {
    SignalQuality.EXCELLENT -> MaterialTheme.colorScheme.primary
    SignalQuality.GOOD -> MaterialTheme.colorScheme.tertiary
    SignalQuality.FAIR -> MaterialTheme.colorScheme.secondary
    SignalQuality.WEAK -> MaterialTheme.colorScheme.error
}

/** Barras de señal (4 barras, activas según el porcentaje). */
@Composable
internal fun SignalBars(
    percent: Int?,
    modifier: Modifier = Modifier,
    activeColor: Color = MaterialTheme.colorScheme.primary,
) {
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.25f)
    val activeBars = ceil(((percent ?: 0).coerceIn(0, 100) * BARS) / 100.0).toInt()
    val tint = if (activeBars == 0) inactiveColor else activeColor

    Canvas(modifier.size(width = 22.dp, height = 16.dp)) {
        val barWidth = size.width / (BARS * 2f - 1f)
        repeat(BARS) { index ->
            val barHeight = size.height * (index + 1) / BARS
            drawRoundRect(
                color = if (index < activeBars) tint else inactiveColor,
                topLeft = Offset(x = index * barWidth * 2f, y = size.height - barHeight),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f),
            )
        }
    }
}

/** Tarjeta con la red conectada, o el aviso si no hay ninguna. */
@Composable
internal fun ConnectedNetworkCard(
    info: ConnectedNetworkInfo?,
    isLoading: Boolean,
    collapsed: Boolean,
    onToggleCollapsed: () -> Unit,
    onOpenWifiSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = tween(220)),
    ) {
        when {
            isLoading && info == null -> Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(id = R.string.wifi_loading_connected),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            info == null -> Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(id = R.string.wifi_no_network_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(id = R.string.wifi_no_network_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(onClick = onOpenWifiSettings) {
                    Text(text = stringResource(id = R.string.wifi_open_settings_action))
                }
            }

            else -> ConnectedNetworkContent(
                info = info,
                collapsed = collapsed,
                onToggleCollapsed = onToggleCollapsed,
            )
        }
    }
}

@Composable
private fun ConnectedNetworkContent(
    info: ConnectedNetworkInfo,
    collapsed: Boolean,
    onToggleCollapsed: () -> Unit,
) {
    val unavailable = stringResource(id = R.string.wifi_unavailable)
    val isWifi = info.transport == NetworkTransport.WIFI
    val expandedTitle = stringResource(
        id = if (isWifi) R.string.wifi_connected_title else R.string.wifi_data_title,
    )
    val collapsedTitle = if (isWifi) {
        info.ssid ?: stringResource(id = R.string.wifi_nearby_hidden_ssid)
    } else {
        expandedTitle
    }
    val summary = if (isWifi) {
        val signal = info.rssiDbm?.let { rssi ->
            if (info.signalPercent != null) {
                stringResource(R.string.wifi_signal_compact, rssi, info.signalPercent)
            } else {
                stringResource(R.string.wifi_signal_short, rssi)
            }
        } ?: unavailable
        listOfNotNull(
            signal,
            info.band.takeIf { it != WifiBand.UNKNOWN }
                ?.let { band -> stringResource(id = band.labelRes()) },
        ).joinToString(" · ")
    } else {
        info.localIp ?: unavailable
    }
    val arrowRotation by animateFloatAsState(
        targetValue = if (collapsed) 0f else 180f,
        animationSpec = tween(durationMillis = 200),
        label = "wifiConnectedArrow",
    )
    val arrowDescription = stringResource(
        id = if (collapsed) R.string.wifi_connected_expand else R.string.wifi_connected_collapse,
    )

    Column(modifier = Modifier.padding(16.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleCollapsed),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (collapsed) collapsedTitle else expandedTitle,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (collapsed) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Outlined.ExpandMore,
                contentDescription = arrowDescription,
                modifier = Modifier.rotate(arrowRotation),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (!collapsed) {
            Spacer(modifier = Modifier.height(8.dp))
            ConnectedNetworkRows(info = info)
        }
    }
}

@Composable
private fun ConnectedNetworkRows(info: ConnectedNetworkInfo) {
    val unavailable = stringResource(id = R.string.wifi_unavailable)

    DetailRow(
        label = stringResource(id = R.string.wifi_transport_label),
        value = stringResource(id = info.transport.labelRes()),
    )
    if (info.transport == NetworkTransport.WIFI) {
        DetailRow(stringResource(R.string.wifi_ssid_label), info.ssid ?: unavailable)
        DetailRow(stringResource(R.string.wifi_bssid_label), info.bssid ?: unavailable)
        val brand = routerBrandFor(info.bssid, info.routerVendor)
        DetailRow(stringResource(R.string.wifi_router_brand_label), routerBrandText(brand))
        if (brand !is RouterBrand.Unavailable) {
            Text(
                text = stringResource(R.string.wifi_router_brand_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp, bottom = 4.dp),
            )
        }
    }
    DetailRow(stringResource(R.string.wifi_local_ip_label), info.localIp ?: unavailable)
    DetailRow(stringResource(R.string.wifi_mask_label), info.subnetMask ?: unavailable)
    DetailRow(stringResource(R.string.wifi_gateway_label), info.gateway ?: unavailable)
    DetailRow(stringResource(R.string.wifi_dns1_label), info.dns1 ?: unavailable)
    DetailRow(stringResource(R.string.wifi_dns2_label), info.dns2 ?: unavailable)

    if (info.transport == NetworkTransport.WIFI) {
        DetailRow(
            stringResource(R.string.wifi_dhcp_label),
            info.dhcpServer ?: unavailable,
        )
        DetailRow(
            stringResource(R.string.wifi_link_speed_label),
            info.linkSpeedMbps?.let { value ->
                stringResource(R.string.wifi_link_speed_value, value)
            } ?: unavailable,
        )
        DetailRow(
            stringResource(R.string.wifi_frequency_label),
            info.frequencyMhz?.let { value ->
                stringResource(R.string.wifi_frequency_value, value)
            } ?: unavailable,
        )
        DetailRow(
            stringResource(R.string.wifi_channel_label),
            info.channel?.let { value ->
                stringResource(R.string.wifi_channel_value, value)
            } ?: unavailable,
        )
        DetailRow(
            stringResource(R.string.wifi_band_label),
            stringResource(id = info.band.labelRes()),
        )
        DetailRow(
            stringResource(R.string.wifi_channel_width_label),
            info.channelWidthMhz?.let { value ->
                stringResource(R.string.wifi_channel_width_value, value)
            } ?: unavailable,
        )
        DetailRow(
            stringResource(R.string.wifi_security_label),
            info.security?.let { security -> stringResource(id = security.labelRes()) }
                ?: unavailable,
        )
        DetailRow(
            stringResource(R.string.wifi_standard_label),
            info.standard?.let { standard -> stringResource(id = standard.labelRes()) }
                ?: unavailable,
        )
        SignalDetailRow(info = info)
    }
}

@Composable
private fun SignalDetailRow(info: ConnectedNetworkInfo) {
    val unavailable = stringResource(id = R.string.wifi_unavailable)
    val quality = signalQuality(info.rssiDbm)
    val text = when {
        info.rssiDbm == null -> unavailable
        info.signalPercent == null -> stringResource(
            R.string.wifi_signal_short,
            info.rssiDbm,
        )

        else -> stringResource(
            R.string.wifi_signal_value,
            info.rssiDbm,
            info.signalPercent,
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(id = R.string.wifi_signal_label),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        SignalBars(percent = info.signalPercent)
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = FontFamily.Monospace,
        )
        if (quality != null) {
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(id = quality.labelRes()),
                style = MaterialTheme.typography.labelSmall,
                color = qualityColor(quality),
            )
        }
    }
}

/** Cabecera de redes cercanas con el botón de escanear. */
@Composable
internal fun NearbyHeader(uiState: WifiUiState, onScan: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(id = R.string.wifi_nearby_header),
                style = MaterialTheme.typography.titleMedium,
            )
            LastScanLabel(lastScanElapsedMs = uiState.lastScanElapsedMs)
        }
        if (uiState.isScanning) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                strokeWidth = 2.dp,
            )
        } else {
            OutlinedButton(
                onClick = onScan,
                enabled = uiState.retryInSeconds == null,
            ) {
                Text(
                    text = stringResource(
                        id = if (uiState.hasScanned) {
                            R.string.wifi_nearby_rescan_action
                        } else {
                            R.string.wifi_nearby_scan_action
                        },
                    ),
                )
            }
        }
    }
}

/** "Última actualización: hace X"; usa el formato relativo compartido. */
@Composable
internal fun LastScanLabel(lastScanElapsedMs: Long?) {
    val text = if (lastScanElapsedMs == null) {
        stringResource(id = R.string.wifi_nearby_never_scanned)
    } else {
        // El escaneo se marca con elapsedRealtime; se pasa a hora de pared
        // para el texto relativo compartido con el hub.
        val wallClock = System.currentTimeMillis() -
            (SystemClock.elapsedRealtime() - lastScanElapsedMs)
        stringResource(R.string.wifi_nearby_last_update, relativeTimeText(wallClock))
    }

    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** Filtros de la lista: todas, 2,4 GHz, 5 GHz, seguras y abiertas. */
@Composable
internal fun WifiFilterRow(
    selected: WifiFilter,
    onSelect: (WifiFilter) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        WifiFilter.entries.forEach { filter ->
            FilterChip(
                selected = filter == selected,
                onClick = { onSelect(filter) },
                label = { Text(text = stringResource(id = filter.labelRes())) },
            )
        }
    }
}

/** Un grupo de APs: si comparten SSID, cabecera con cuántos son (mesh). */
@Composable
internal fun NearbyGroupBlock(
    group: NearbyGroup,
    onNetworkClick: (NearbyNetwork) -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = group.label
                        ?: stringResource(id = R.string.wifi_nearby_hidden_ssid),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f),
                )
                if (group.isMesh) {
                    Text(
                        text = stringResource(
                            id = R.string.wifi_nearby_access_points,
                            group.accessPoints.size,
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            group.accessPoints.forEach { network ->
                NearbyNetworkRow(
                    network = network,
                    showSsid = group.isMesh,
                    onClick = { onNetworkClick(network) },
                )
            }
        }
    }
}

@Composable
private fun NearbyNetworkRow(
    network: NearbyNetwork,
    showSsid: Boolean,
    onClick: () -> Unit,
) {
    val unavailable = stringResource(id = R.string.wifi_unavailable)
    val hidden = stringResource(id = R.string.wifi_nearby_hidden_ssid)
    val quality = signalQuality(network.rssiDbm)

    val brand = routerBrandFor(network.bssid, network.vendor)
    val vendorText = when (brand) {
        RouterBrand.Unavailable -> stringResource(id = R.string.wifi_router_brand_unavailable_short)
        is RouterBrand.Known -> brand.vendor
        is RouterBrand.Unknown -> stringResource(id = R.string.device_unknown_value)
    }
    val subtitle = listOfNotNull(
        vendorText,
        network.channel?.let { channel -> stringResource(R.string.wifi_channel_value, channel) },
        stringResource(id = network.band.labelRes()),
        stringResource(id = network.security.labelRes()),
    ).joinToString(" · ")

    val signalText = when {
        network.rssiDbm == null -> unavailable
        network.signalPercent == null -> stringResource(
            R.string.wifi_signal_short,
            network.rssiDbm,
        )

        else -> stringResource(
            R.string.wifi_signal_compact,
            network.rssiDbm,
            network.signalPercent,
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SignalBars(percent = network.signalPercent)
        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            if (showSsid) {
                Text(
                    text = network.ssid ?: hidden,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = network.bssid,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = signalText,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
            )
            if (quality != null) {
                Text(
                    text = stringResource(id = quality.labelRes()),
                    style = MaterialTheme.typography.labelSmall,
                    color = qualityColor(quality),
                )
            }
        }
    }
}

/** Gráfico de barras por canal: altura = redes, opacidad = fuerza media. */
@Composable
internal fun ChannelCongestionChart(
    loads: List<ChannelLoad>,
    modifier: Modifier = Modifier,
) {
    if (loads.isEmpty()) return

    val maxCount = loads.maxOf { load -> load.count }.coerceAtLeast(1)

    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.wifi_channel_chart_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(id = R.string.wifi_channel_chart_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))

            loads.groupBy { load -> load.band }.forEach { (band, bandLoads) ->
                Text(
                    text = stringResource(id = band.labelRes()),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    bandLoads.forEach { load ->
                        ChannelBar(load = load, maxCount = maxCount)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun ChannelBar(load: ChannelLoad, maxCount: Int) {
    val barColor = MaterialTheme.colorScheme.primary
    // Mejor señal media → barra más opaca; sin dato, un tono tenue fijo.
    val strength = load.averageRssiDbm
        ?.let { rssi -> ((rssi + 90.0) / 60.0).coerceIn(0.25, 1.0) }
        ?: 0.35

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(
            modifier = Modifier
                .width(18.dp)
                .height(80.dp),
        ) {
            val barHeight = size.height * (load.count.toFloat() / maxCount)
            drawRoundRect(
                color = barColor.copy(alpha = strength.toFloat()),
                topLeft = Offset(x = 0f, y = size.height - barHeight),
                size = Size(size.width, barHeight),
                cornerRadius = CornerRadius(4.dp.toPx()),
            )
        }
        Text(
            text = load.count.toString(),
            style = MaterialTheme.typography.labelSmall,
        )
        Text(
            text = load.channel.toString(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Detalle completo de una red del escaneo. */
@Composable
internal fun NetworkDetailDialog(
    network: NearbyNetwork,
    onDismiss: () -> Unit,
) {
    val unavailable = stringResource(id = R.string.wifi_unavailable)
    val brand = routerBrandFor(network.bssid, network.vendor)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(id = R.string.wifi_detail_title)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                DetailRow(stringResource(R.string.wifi_ssid_label), network.ssid ?: unavailable)
                DetailRow(stringResource(R.string.wifi_bssid_label), network.bssid)
                DetailRow(
                    stringResource(R.string.wifi_router_brand_label),
                    routerBrandText(brand),
                )
                if (brand !is RouterBrand.Unavailable) {
                    Text(
                        text = stringResource(id = R.string.wifi_router_brand_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
                DetailRow(
                    stringResource(R.string.wifi_channel_label),
                    network.channel?.toString() ?: unavailable,
                )
                DetailRow(
                    stringResource(R.string.wifi_frequency_label),
                    network.frequencyMhz?.let { value ->
                        stringResource(R.string.wifi_frequency_value, value)
                    } ?: unavailable,
                )
                DetailRow(
                    stringResource(R.string.wifi_channel_width_label),
                    network.channelWidthMhz?.let { value ->
                        stringResource(R.string.wifi_channel_width_value, value)
                    } ?: unavailable,
                )
                DetailRow(
                    stringResource(R.string.wifi_security_label),
                    stringResource(id = network.security.labelRes()),
                )
                DetailRow(
                    stringResource(R.string.wifi_signal_label),
                    network.rssiDbm?.let { rssi ->
                        if (network.signalPercent != null) {
                            stringResource(
                                R.string.wifi_signal_value,
                                rssi,
                                network.signalPercent,
                            )
                        } else {
                            stringResource(R.string.wifi_signal_short, rssi)
                        }
                    } ?: unavailable,
                )
                DetailRow(
                    stringResource(R.string.wifi_detail_distance),
                    network.distanceMeters?.let { meters ->
                        stringResource(
                            R.string.wifi_detail_distance_value,
                            formatDistanceMeters(meters),
                        )
                    } ?: unavailable,
                )

                if (network.capabilities.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(id = R.string.wifi_detail_capabilities),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = readableCapabilities(network.capabilities),
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(id = R.string.wifi_detail_estimate_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (network.security == WifiSecurity.OPEN) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(id = R.string.wifi_detail_open_warning),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }

                if (network.security == WifiSecurity.WEP) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(id = R.string.wifi_detail_wep_warning),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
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

/** Aviso de la pantalla con la acción que toque en cada caso. */
@Composable
internal fun WifiNoticeCard(
    notice: WifiNotice,
    retryInSeconds: Int?,
    onRequestPermissions: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onRetry: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = notice.messageRes()),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (notice == WifiNotice.THROTTLED && retryInSeconds != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.wifi_nearby_retry_in, retryInSeconds),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            when (notice) {
                WifiNotice.PERMISSION_MISSING -> Button(onClick = onRequestPermissions) {
                    Text(text = stringResource(id = R.string.wifi_permissions_action))
                }

                WifiNotice.LOCATION_DISABLED -> Button(onClick = onOpenLocationSettings) {
                    Text(text = stringResource(id = R.string.wifi_open_location_action))
                }

                WifiNotice.THROTTLED -> OutlinedButton(
                    onClick = onRetry,
                    enabled = retryInSeconds == null,
                ) {
                    Text(text = stringResource(id = R.string.wifi_nearby_retry))
                }

                WifiNotice.EMPTY -> Button(onClick = onRetry) {
                    Text(text = stringResource(id = R.string.wifi_nearby_rescan_action))
                }

                WifiNotice.FAILED -> Button(onClick = onRetry) {
                    Text(text = stringResource(id = R.string.wifi_nearby_retry))
                }
            }
        }
    }
}

/** Nota fija de privacidad y de la exigencia de ubicación de Android. */
@Composable
internal fun WifiLocationNote() {
    Text(
        text = stringResource(id = R.string.wifi_location_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun routerBrandText(brand: RouterBrand): String = when (brand) {
    RouterBrand.Unavailable -> stringResource(R.string.wifi_router_brand_unavailable)
    is RouterBrand.Known -> brand.vendor
    is RouterBrand.Unknown -> stringResource(R.string.wifi_router_brand_unknown, brand.oui)
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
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
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.weight(1.6f),
        )
    }
}

/** Número de barras del icono de señal. */
private const val BARS = 4
