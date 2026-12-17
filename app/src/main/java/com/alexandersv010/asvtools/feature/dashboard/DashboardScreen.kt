package com.alexandersv010.asvtools.feature.dashboard

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.IconButton
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Radius
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.theme.sectionAccent
import com.alexandersv010.asvtools.core.tools.Tool
import com.alexandersv010.asvtools.core.ui.components.DataRow
import com.alexandersv010.asvtools.core.ui.components.IconAction
import com.alexandersv010.asvtools.core.ui.components.Notice
import com.alexandersv010.asvtools.core.ui.components.ToolRow
import com.alexandersv010.asvtools.core.ui.relativeTimeText
import com.alexandersv010.asvtools.feature.wifi.NetworkTransport

/** Pantalla con ViewModel del cuadro de mando. */
@Composable
fun DashboardRouteScreen(
    onOpenTool: (Tool) -> Unit,
    onOpenSpeedTest: () -> Unit,
    onOpenSpeedHistory: () -> Unit,
    onOpenHealth: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    DashboardScreen(
        uiState = uiState,
        onOpenTool = onOpenTool,
        onOpenSpeedTest = onOpenSpeedTest,
        onOpenSpeedHistory = onOpenSpeedHistory,
        onOpenHealth = onOpenHealth,
        onOpenSettings = onOpenSettings,
        onBack = onBack,
        modifier = modifier,
    )
}

/**
 * Cuadro de mando de inicio.
 *
 * Enseña los accesos rápidos (favoritas y secciones más usadas), la red, la
 * última velocidad y la racha de salud. Si los datos todavía no han llegado,
 * pinta la parrilla de secciones para que el arranque no se quede en blanco.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onOpenTool: (Tool) -> Unit,
    onOpenSpeedTest: () -> Unit,
    onOpenSpeedHistory: () -> Unit,
    onOpenHealth: () -> Unit,
    onOpenSettings: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.dashboard_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconAction(
                        icon = Icons.Outlined.Settings,
                        description = stringResource(id = R.string.hub_settings_content_description),
                        onClick = onOpenSettings,
                    )
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = Spacing.lg,
                top = Spacing.sm,
                end = Spacing.lg,
                bottom = Spacing.xl,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            if (uiState.loading) {
                item(key = "loading") {
                    Notice(text = stringResource(id = R.string.dashboard_loading))
                }
                item(key = "fallback-title") {
                    Text(
                        text = stringResource(id = R.string.dashboard_sections_hint),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(items = uiState.sections, key = { tool -> tool.id.name }) { tool ->
                    SectionRow(tool = tool, onClick = { onOpenTool(tool) })
                }
                return@LazyColumn
            }

            item(key = "quick") {
                DashboardCard(title = stringResource(id = R.string.dashboard_quick_title)) {
                    if (uiState.quickTools.isEmpty()) {
                        Text(
                            text = stringResource(id = R.string.dashboard_quick_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        ) {
                            uiState.quickTools.forEach { tool ->
                                AssistChip(
                                    onClick = { onOpenTool(tool) },
                                    label = { Text(text = stringResource(id = tool.titleRes)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = tool.icon,
                                            contentDescription = null,
                                            tint = sectionAccent(tool.id),
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }

            item(key = "network") {
                val network = uiState.network
                DashboardCard(title = stringResource(id = R.string.dashboard_network_title)) {
                    if (network == null) {
                        Text(
                            text = stringResource(id = R.string.dashboard_network_checking),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        DataRow(
                            label = stringResource(id = R.string.dashboard_network_state),
                            value = stringResource(
                                id = if (network.connected) {
                                    R.string.dashboard_network_connected
                                } else {
                                    R.string.dashboard_network_disconnected
                                },
                            ),
                        )
                        if (network.connected) {
                            DataRow(
                                label = stringResource(id = R.string.dashboard_network_ssid),
                                value = network.ssid
                                    ?: stringResource(
                                        id = transportLabel(network.transport),
                                    ),
                            )
                            network.rssiDbm?.let { rssi ->
                                DataRow(
                                    label = stringResource(id = R.string.dashboard_network_signal),
                                    value = stringResource(
                                        id = R.string.wifi_signal_short,
                                        rssi,
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            item(key = "speed") {
                DashboardCard(title = stringResource(id = R.string.dashboard_speed_title)) {
                    val speed = uiState.lastSpeed
                    if (speed == null) {
                        Text(
                            text = stringResource(id = R.string.dashboard_speed_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        DataRow(
                            label = stringResource(id = R.string.dashboard_speed_download),
                            value = "%.1f Mbps".format(speed.downloadMbps),
                        )
                        DataRow(
                            label = stringResource(id = R.string.dashboard_speed_upload),
                            value = "%.1f Mbps".format(speed.uploadMbps),
                        )
                        DataRow(
                            label = stringResource(id = R.string.dashboard_speed_ping),
                            value = stringResource(id = R.string.dns_lookup_time, speed.pingMs),
                        )
                        Text(
                            text = stringResource(
                                id = R.string.dashboard_speed_when,
                                speed.network,
                                relativeTimeText(speed.timestamp),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        OutlinedButton(onClick = onOpenSpeedTest) {
                            Text(text = stringResource(id = R.string.dashboard_speed_measure))
                        }
                        OutlinedButton(onClick = onOpenSpeedHistory) {
                            Text(text = stringResource(id = R.string.dashboard_speed_history))
                        }
                    }
                }
            }

            item(key = "health") {
                DashboardCard(title = stringResource(id = R.string.dashboard_health_title)) {
                    DataRow(
                        label = stringResource(id = R.string.dashboard_health_current),
                        value = stringResource(
                            id = R.string.dashboard_health_days,
                            uiState.streakDays,
                        ),
                    )
                    DataRow(
                        label = stringResource(id = R.string.dashboard_health_best),
                        value = stringResource(
                            id = R.string.dashboard_health_days,
                            uiState.bestStreak,
                        ),
                    )
                    if (uiState.streakDays == 0) {
                        Text(
                            text = stringResource(id = R.string.dashboard_health_empty),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    OutlinedButton(onClick = onOpenHealth) {
                        Text(text = stringResource(id = R.string.dashboard_health_open))
                    }
                }
            }
        }
    }
}

/** Tarjeta suave con título, igual que el resto de la app. */
@Composable
private fun DashboardCard(title: String, content: @Composable () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Radius.group),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleSmall)
            content()
        }
    }
}

/** Fila de sección para la parrilla de respaldo. */
@Composable
private fun SectionRow(tool: Tool, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Radius.group),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs)) {
            ToolRow(
                title = stringResource(id = tool.titleRes),
                description = stringResource(id = tool.descriptionRes),
                icon = tool.icon,
                accent = sectionAccent(tool.id),
                onClick = onClick,
            )
        }
    }
}

/** Nombre de la red para el tipo de conexión cuando no hay SSID. */
private fun transportLabel(transport: NetworkTransport?): Int = when (transport) {
    NetworkTransport.WIFI -> R.string.wifi_transport_wifi
    NetworkTransport.CELLULAR -> R.string.wifi_transport_cellular
    NetworkTransport.ETHERNET -> R.string.wifi_transport_ethernet
    NetworkTransport.OTHER, null -> R.string.wifi_transport_other
}

