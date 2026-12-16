package com.alexandersv010.asvtools.feature.wifi

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.permissions.AsvToolsPermissions
import com.alexandersv010.asvtools.core.permissions.PermissionsExplanationDialog
import com.alexandersv010.asvtools.core.permissions.rememberPermissionsRequest
import com.alexandersv010.asvtools.core.ui.findActivity

/**
 * Pantalla WiFi: red conectada, redes cercanas, filtros, congestión por canal
 * y detalle de cada red.
 *
 * El refresco automático y el escaneo viven en el ViewModel; la pantalla solo
 * avisa de cuándo es visible. El pull-to-refresh relee la red y vuelve a
 * escanear. Al salir de la pantalla o pasar a segundo plano se para todo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WifiScreen(
    uiState: WifiUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onScan: () -> Unit,
    onFilterSelected: (WifiFilter) -> Unit,
    onNetworkSelected: (NearbyNetwork?) -> Unit,
    onToggleConnectedCollapsed: () -> Unit,
    onScreenVisible: () -> Unit,
    onScreenHidden: () -> Unit,
    onAppMovedToBackground: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val permissions = rememberPermissionsRequest(permissions = AsvToolsPermissions.wifi)
    var showPermissionExplanation by rememberSaveable { mutableStateOf(false) }

    LifecycleEventEffect(event = Lifecycle.Event.ON_RESUME) {
        onScreenVisible()
    }

    LifecycleEventEffect(event = Lifecycle.Event.ON_PAUSE) {
        onScreenHidden()
    }

    // En una rotación la Activity se recrea: no se cancela el escaneo.
    LifecycleEventEffect(event = Lifecycle.Event.ON_STOP) {
        val activity = context.findActivity()
        if (activity?.isChangingConfigurations != true) {
            onAppMovedToBackground()
        }
    }

    LaunchedEffect(permissions.allPermissionsGranted, uiState.hasScanned) {
        if (permissions.allPermissionsGranted && !uiState.hasScanned) {
            onScan()
        }
    }

    /** Abre un ajuste del sistema (WiFi o ubicación) sin depender de la Activity. */
    fun openSystemSettings(action: String) {
        val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    val requestScan: () -> Unit = {
        if (permissions.allPermissionsGranted) {
            onScan()
        } else {
            showPermissionExplanation = true
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.tool_wifi_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = requestScan) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = stringResource(
                                id = R.string.wifi_nearby_scan_action,
                            ),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    ConnectedNetworkCard(
                        info = uiState.connected,
                        isLoading = uiState.isLoadingConnected,
                        collapsed = uiState.isConnectedCollapsed,
                        onToggleCollapsed = onToggleConnectedCollapsed,
                        onOpenWifiSettings = {
                            openSystemSettings(Settings.ACTION_WIFI_SETTINGS)
                        },
                    )
                }

                val notice = uiState.notice
                if (notice != null) {
                    item {
                        WifiNoticeCard(
                            notice = notice,
                            retryInSeconds = uiState.retryInSeconds,
                            onRequestPermissions = permissions.onRequestPermissions,
                            onOpenLocationSettings = {
                                openSystemSettings(Settings.ACTION_LOCATION_SOURCE_SETTINGS)
                            },
                            onRetry = requestScan,
                        )
                    }
                }

                item {
                    NearbyHeader(uiState = uiState, onScan = requestScan)
                }

                item {
                    WifiFilterRow(selected = uiState.filter, onSelect = onFilterSelected)
                }

                items(items = uiState.groups, key = { group -> group.key }) { group ->
                    NearbyGroupBlock(group = group, onNetworkClick = onNetworkSelected)
                }

                if (uiState.channelLoads.isNotEmpty()) {
                    item {
                        ChannelCongestionChart(loads = uiState.channelLoads)
                    }
                }

                item {
                    WifiLocationNote()
                }
            }
        }
    }

    val selected = uiState.selectedNetwork
    if (selected != null) {
        NetworkDetailDialog(
            network = selected,
            onDismiss = { onNetworkSelected(null) },
        )
    }

    if (showPermissionExplanation) {
        PermissionsExplanationDialog(
            titleRes = R.string.wifi_permission_title,
            messageRes = R.string.wifi_permission_message,
            onConfirm = {
                showPermissionExplanation = false
                permissions.onRequestPermissions()
            },
            onDismiss = { showPermissionExplanation = false },
        )
    }
}
