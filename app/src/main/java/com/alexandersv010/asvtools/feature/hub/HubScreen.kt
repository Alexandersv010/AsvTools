package com.alexandersv010.asvtools.feature.hub

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.alexandersv010.asvtools.BuildConfig
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.tools.Tool
import com.alexandersv010.asvtools.core.ui.relativeTimeText
import com.alexandersv010.asvtools.feature.nfc.reader.nfcTagLabel
import com.alexandersv010.asvtools.feature.speedtest.formatMbps
import com.alexandersv010.asvtools.feature.wifi.labelRes

/**
 * Hub de herramientas de AsvTools.
 *
 * Pinta una cuadrícula con una tarjeta por herramienta leída del registro
 * central, con su dato real de estado (último escaneo, último test o red
 * actual). El pie muestra la versión y, si no hay datos todavía, una pista.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HubScreen(
    uiState: HubUiState,
    onToolClick: (Tool) -> Unit,
    onSettingsClick: () -> Unit,
    onScreenResumed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LifecycleEventEffect(event = Lifecycle.Event.ON_RESUME) {
        onScreenResumed()
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.hub_title)) },
                actions = {
                    IconButton(onClick = onSettingsClick) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(
                                id = R.string.hub_settings_content_description,
                            ),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 160.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                top = innerPadding.calculateTopPadding() + 8.dp,
                end = 16.dp,
                bottom = innerPadding.calculateBottomPadding() + 16.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = stringResource(id = R.string.hub_tools_header),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }

            items(
                items = uiState.tools,
                key = { tool -> tool.id.name },
            ) { tool ->
                ToolCard(
                    tool = tool,
                    status = hubStatusText(
                        uiState.statuses[tool.id] ?: HubToolStatus.Empty,
                    ),
                    onClick = { onToolClick(tool) },
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                HubFooter(hasAnyData = uiState.hasAnyData)
            }
        }
    }
}

/** Texto localizado del estado de una herramienta. */
@Composable
private fun hubStatusText(status: HubToolStatus): String = when (status) {
    HubToolStatus.Empty -> stringResource(id = R.string.hub_status_no_data)

    is HubToolStatus.LastScan -> stringResource(
        id = R.string.hub_status_last_scan,
        relativeTimeText(status.timestamp),
        status.deviceCount,
    )

    is HubToolStatus.LastSpeedTest -> stringResource(
        id = R.string.hub_status_last_speed,
        formatMbps(status.downloadMbps),
        formatMbps(status.uploadMbps),
        relativeTimeText(status.timestamp),
    )

    is HubToolStatus.Wifi -> if (!status.hasWifi) {
        stringResource(id = R.string.hub_status_wifi_off)
    } else {
        stringResource(
            id = R.string.hub_status_wifi,
            status.ssid ?: stringResource(id = R.string.hub_status_wifi_unknown),
            status.quality?.let { quality -> stringResource(id = quality.labelRes()) }
                ?: stringResource(id = R.string.wifi_unavailable),
        )
    }

    is HubToolStatus.LastNfcTag -> stringResource(
        id = R.string.hub_status_last_nfc,
        nfcTagLabel(type = status.type, summary = status.summary),
        relativeTimeText(status.timestamp),
    )
}

/** Pie discreto: pista cuando no hay datos y versión de la app. */
@Composable
private fun HubFooter(hasAnyData: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (!hasAnyData) {
            Text(
                text = stringResource(id = R.string.hub_empty_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
        }

        Text(
            text = stringResource(
                id = R.string.settings_version_label,
                BuildConfig.VERSION_NAME,
            ),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
