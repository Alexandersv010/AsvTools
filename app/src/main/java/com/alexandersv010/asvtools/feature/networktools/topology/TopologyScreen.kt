package com.alexandersv010.asvtools.feature.networktools.topology

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Print
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Router
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material.icons.outlined.SettingsEthernet
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.onColor
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import com.alexandersv010.asvtools.feature.networktools.wol.WolMath
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Mapa de topología de la red local.
 *
 * Dibuja el router en el centro y los dispositivos del último escaneo a su
 * alrededor, agrupados por tipo. Tocar un nodo abre su ficha con las
 * herramientas que ya existen para ese aparato (puertos, Wake-on-LAN y el
 * analizador de red). Todo se dibuja con Compose, sin dependencias nuevas.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetworkTopologyScreen(
    uiState: TopologyUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onNodeSelected: (String?) -> Unit,
    onOpenNetworkScan: () -> Unit,
    onOpenPortScan: (String) -> Unit,
    onOpenWol: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.topology_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = stringResource(id = R.string.topology_refresh_action),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "topology-intro") {
                Text(
                    text = stringResource(id = R.string.topology_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item(key = "topology-summary") {
                NetworkSummaryCard(uiState = uiState)
            }

            when (uiState.phase) {
                TopologyPhase.LOADING -> {
                    item(key = "topology-loading") {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                Text(
                                    text = stringResource(id = R.string.network_scan_loading_network),
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                            }
                        }
                    }
                }

                TopologyPhase.NO_NETWORK -> {
                    item(key = "topology-no-network") {
                        StateCard(
                            title = stringResource(id = R.string.topology_no_network_title),
                            body = stringResource(id = R.string.topology_no_network_body),
                            actionLabel = stringResource(id = R.string.topology_refresh_action),
                            onAction = onRefresh,
                        )
                    }
                }

                TopologyPhase.NOT_LOCAL -> {
                    item(key = "topology-not-local") {
                        StateCard(
                            title = stringResource(id = R.string.topology_not_local_title),
                            body = stringResource(id = R.string.topology_not_local_body),
                            actionLabel = stringResource(id = R.string.topology_refresh_action),
                            onAction = onRefresh,
                        )
                    }
                }

                TopologyPhase.FAILED -> {
                    item(key = "topology-failed") {
                        StateCard(
                            title = stringResource(id = R.string.topology_failed_title),
                            body = stringResource(id = R.string.topology_failed_body),
                            actionLabel = stringResource(id = R.string.topology_refresh_action),
                            onAction = onRefresh,
                        )
                    }
                }

                TopologyPhase.EMPTY -> {
                    item(key = "topology-empty") {
                        StateCard(
                            title = stringResource(id = R.string.topology_empty_title),
                            body = stringResource(id = R.string.topology_empty_body),
                            actionLabel = stringResource(id = R.string.topology_open_scan),
                            onAction = onOpenNetworkScan,
                        )
                    }
                }

                TopologyPhase.READY -> {
                    val graph = uiState.graph
                    if (graph != null) {
                        item(key = "topology-map") {
                            TopologyMapCard(
                                graph = graph,
                                selectedNodeId = uiState.selectedNodeId,
                                onNodeClick = onNodeSelected,
                            )
                        }
                        item(key = "topology-legend") {
                            TopologyLegend(groups = graph.groups)
                        }
                        val selected = uiState.selectedNode
                        if (selected != null) {
                            item(key = "topology-detail-${selected.id}") {
                                SelectedNodeCard(
                                    node = selected,
                                    onDismiss = { onNodeSelected(null) },
                                    onOpenNetworkScan = onOpenNetworkScan,
                                    onOpenPortScan = onOpenPortScan,
                                    onOpenWol = onOpenWol,
                                )
                            }
                        } else {
                            item(key = "topology-hint") {
                                Text(
                                    text = stringResource(id = R.string.topology_tap_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            item(key = "topology-note") {
                Text(
                    text = stringResource(id = R.string.topology_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun NetworkSummaryCard(
    uiState: TopologyUiState,
    modifier: Modifier = Modifier,
) {
    val graph = uiState.graph
    val devicesLabel = when {
        graph == null -> "—"
        else -> graph.totalDevices.toString()
    }

    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.network_scan_network_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.height(4.dp))
            DetailLine(
                label = stringResource(id = R.string.network_scan_network_name_label),
                value = uiState.networkName ?: stringResource(id = R.string.network_scan_network_fallback),
            )
            DetailLine(
                label = stringResource(id = R.string.network_scan_local_ip_label),
                value = uiState.localIp ?: "—",
            )
            DetailLine(
                label = stringResource(id = R.string.network_scan_gateway_label),
                value = uiState.gatewayIp ?: "—",
            )
            DetailLine(
                label = stringResource(id = R.string.network_scan_devices_label),
                value = devicesLabel,
            )
        }
    }
}

@Composable
private fun TopologyMapCard(
    graph: TopologyGraph,
    selectedNodeId: String?,
    onNodeClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    val labelWidth = 82.dp
    val routerSize = 48.dp
    val deviceSize = 36.dp
    val labelGapPx = with(density) { 2.dp.toPx() }
    val maxRadiusPx = min(canvasSize.width.toFloat(), canvasSize.height.toFloat()) * MAP_RADIUS_FRACTION
    val centerX = canvasSize.width / 2f
    val centerY = canvasSize.height / 2f
    val ringColor = MaterialTheme.colorScheme.outlineVariant
    val lineColor = MaterialTheme.colorScheme.outlineVariant
    val selectedLine = MaterialTheme.colorScheme.primary
    val selectedBorder = MaterialTheme.colorScheme.onSurface

    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(vertical = 12.dp)) {
            Text(
                text = stringResource(id = R.string.topology_map_title),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(380.dp)
                    .onSizeChanged { size -> canvasSize = size },
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val radius = min(size.width, size.height) * MAP_RADIUS_FRACTION
                    val center = Offset(size.width / 2f, size.height / 2f)
                    listOf(0.58f, 0.92f).forEach { factor ->
                        drawCircle(
                            color = ringColor,
                            radius = radius * factor,
                            center = center,
                            style = Stroke(width = 1.dp.toPx()),
                        )
                    }
                    graph.devices.forEach { node ->
                        val end = Offset(
                            center.x + node.x * radius,
                            center.y + node.y * radius,
                        )
                        val isSelected = node.id == selectedNodeId
                        drawLine(
                            color = if (isSelected) selectedLine else lineColor,
                            start = center,
                            end = end,
                            strokeWidth = if (isSelected) 2.dp.toPx() else 1.dp.toPx(),
                        )
                    }
                }

                graph.nodes.forEach { node ->
                    val isRouter = node.isGateway
                    val nodeSize = if (isRouter) routerSize else deviceSize
                    val nodeSizePx = with(density) { nodeSize.toPx() }
                    val nodeX = centerX + node.x * maxRadiusPx
                    val nodeY = centerY + node.y * maxRadiusPx
                    val isSelected = node.id == selectedNodeId
                    val label = if (isRouter && node.name.isNullOrBlank()) {
                        stringResource(id = R.string.topology_router_name)
                    } else {
                        TopologyMath.shortLabel(node)
                    }
                    val nodeDescription = stringResource(
                        id = R.string.topology_node_a11y,
                        label,
                        node.ip.ifBlank { stringResource(id = R.string.device_unknown_value) },
                    )

                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (nodeX - nodeSizePx / 2f).roundToInt(),
                                    (nodeY - nodeSizePx / 2f).roundToInt(),
                                )
                            }
                            .size(nodeSize)
                            .background(groupColor(node.group), CircleShape)
                            .border(
                                width = if (isSelected) 3.dp else 2.dp,
                                color = if (isSelected) selectedBorder else MaterialTheme.colorScheme.surface,
                                shape = CircleShape,
                            )
                            .clickable { onNodeClick(node.id) }
                            .semantics { contentDescription = nodeDescription },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = groupIcon(node.group),
                            contentDescription = null,
                            tint = onColor(groupColor(node.group)),
                            modifier = Modifier.size(if (isRouter) 24.dp else 18.dp),
                        )
                    }

                    val labelWidthPx = with(density) { labelWidth.toPx() }
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    (nodeX - labelWidthPx / 2f).roundToInt(),
                                    (nodeY + nodeSizePx / 2f + labelGapPx).roundToInt(),
                                )
                            }
                            .width(labelWidth),
                    )
                }
            }
        }
    }
}

@Composable
private fun TopologyLegend(
    groups: List<TopologyGroupCount>,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        groups.forEach { item ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(groupColor(item.group), CircleShape),
                )
                Text(
                    text = stringResource(
                        id = R.string.topology_legend_item,
                        stringResource(id = item.group.labelRes()),
                        item.count,
                    ),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
}

@Composable
private fun SelectedNodeCard(
    node: TopologyNode,
    onDismiss: () -> Unit,
    onOpenNetworkScan: () -> Unit,
    onOpenPortScan: (String) -> Unit,
    onOpenWol: (String, String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val displayName = node.name?.takeIf { it.isNotBlank() }
        ?: node.vendor?.takeIf { it.isNotBlank() }
        ?: if (node.isGateway) {
            stringResource(id = R.string.topology_router_name)
        } else {
            stringResource(id = R.string.network_scan_nameless)
        }
    val normalizedMac = WolMath.normalizeMac(node.mac)

    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = displayName,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onDismiss) {
                    Text(text = stringResource(id = R.string.action_close))
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            DetailLine(
                label = stringResource(id = R.string.device_detail_ip),
                value = node.ip.ifBlank { stringResource(id = R.string.device_unknown_value) },
            )
            DetailLine(
                label = stringResource(id = R.string.device_detail_mac),
                value = node.mac ?: stringResource(id = R.string.device_mac_unavailable),
            )
            DetailLine(
                label = stringResource(id = R.string.device_detail_vendor),
                value = node.vendor ?: stringResource(id = R.string.device_unknown_value),
            )
            DetailLine(
                label = stringResource(id = R.string.device_detail_type),
                value = stringResource(id = node.group.labelRes()),
            )
            node.reason?.takeIf { it.isNotBlank() }?.let { reason ->
                DetailLine(
                    label = stringResource(id = R.string.device_detail_reason),
                    value = reason,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            if (node.ip.isNotBlank()) {
                Button(
                    onClick = { onOpenPortScan(node.ip) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.SettingsEthernet,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(text = stringResource(id = R.string.topology_open_portscan))
                }
            }
            if (normalizedMac != null) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { onOpenWol(displayName, normalizedMac) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.topology_open_wol))
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            TextButton(
                onClick = onOpenNetworkScan,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(id = R.string.topology_open_scan))
            }
        }
    }
}

@Composable
private fun StateCard(
    title: String,
    body: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onAction,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = actionLabel)
            }
        }
    }
}

@Composable
private fun DetailLine(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.padding(top = 4.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
        )
    }
}

@Composable
private fun TopologyGroup.labelRes(): Int = when (this) {
    TopologyGroup.ROUTER -> R.string.topology_group_router
    TopologyGroup.MOBILE -> R.string.topology_group_mobile
    TopologyGroup.COMPUTER -> R.string.topology_group_computer
    TopologyGroup.PRINTER -> R.string.topology_group_printer
    TopologyGroup.IOT -> R.string.topology_group_iot
    TopologyGroup.UNKNOWN -> R.string.topology_group_unknown
}

private fun groupIcon(group: TopologyGroup): ImageVector = when (group) {
    TopologyGroup.ROUTER -> Icons.Outlined.Router
    TopologyGroup.MOBILE -> Icons.Outlined.PhoneAndroid
    TopologyGroup.COMPUTER -> Icons.Outlined.Computer
    TopologyGroup.PRINTER -> Icons.Outlined.Print
    TopologyGroup.IOT -> Icons.Outlined.Sensors
    TopologyGroup.UNKNOWN -> Icons.Outlined.HelpOutline
}

private fun groupColor(group: TopologyGroup): Color = when (group) {
    TopologyGroup.ROUTER -> Color(0xFF1E88E5)
    TopologyGroup.MOBILE -> Color(0xFF43A047)
    TopologyGroup.COMPUTER -> Color(0xFF8E24AA)
    TopologyGroup.PRINTER -> Color(0xFFFB8C00)
    TopologyGroup.IOT -> Color(0xFF00897B)
    TopologyGroup.UNKNOWN -> Color(0xFF757575)
}

private const val MAP_RADIUS_FRACTION = 0.40f
