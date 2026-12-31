package com.alexandersv010.asvtools.feature.audio.spectrum

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.permissions.AsvToolsPermissions
import com.alexandersv010.asvtools.core.permissions.PermissionsExplanationDialog
import com.alexandersv010.asvtools.core.permissions.rememberPermissionsRequest
import com.alexandersv010.asvtools.core.ui.components.AsvChip
import com.alexandersv010.asvtools.core.ui.components.AsvSettingsSheet
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.OutlinedCard
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import com.alexandersv010.asvtools.core.ui.components.SettingsHint
import com.alexandersv010.asvtools.core.ui.components.TopAppBar

/**
 * Analizador de espectro de audio en vivo.
 *
 * Escucha el micrófono solo mientras la pantalla está visible y no está en
 * pausa. La FFT y la escala logarítmica se calculan en [SpectrumViewModel]; la
 * pantalla pinta las barras, la frecuencia dominante y el pico en dB.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpectrumScreen(
    uiState: SpectrumUiState,
    onBack: () -> Unit,
    onScreenVisible: () -> Unit,
    onScreenHidden: () -> Unit,
    onPermissionChanged: (Boolean) -> Unit,
    onTogglePause: () -> Unit,
    onWindowChanged: (SpectrumWindow) -> Unit,
    onScaleChanged: (SpectrumScale) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val permission = rememberPermissionsRequest(AsvToolsPermissions.microphone)
    var showExplanation by rememberSaveable { mutableStateOf(false) }
    var askedOnEntry by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (!permission.allPermissionsGranted && !askedOnEntry) {
            askedOnEntry = true
            showExplanation = true
        }
    }

    LaunchedEffect(permission.allPermissionsGranted) {
        onPermissionChanged(permission.allPermissionsGranted)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        onScreenVisible()
    }

    LifecycleEventEffect(Lifecycle.Event.ON_PAUSE) {
        onScreenHidden()
    }

    DisposableEffect(Unit) {
        onDispose { onScreenHidden() }
    }

    if (showExplanation) {
        PermissionsExplanationDialog(
            titleRes = R.string.spectrum_permission_explanation_title,
            messageRes = R.string.spectrum_permission_explanation_body,
            onConfirm = {
                showExplanation = false
                permission.onRequestPermissions()
            },
            onDismiss = { showExplanation = false },
        )
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.spectrum_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showSettings = true }) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = stringResource(id = R.string.spectrum_settings_title),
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
            item(key = "spectrum-intro") {
                Text(
                    text = stringResource(id = R.string.spectrum_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (!uiState.hasMicrophone) {
                item(key = "spectrum-no-mic") {
                    ErrorCard(
                        title = stringResource(id = R.string.spectrum_no_microphone_title),
                        body = stringResource(id = R.string.spectrum_no_microphone_body),
                    )
                }
            } else if (!permission.allPermissionsGranted) {
                item(key = "spectrum-permission") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = stringResource(id = R.string.spectrum_permission_title),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(id = R.string.spectrum_permission_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Button(onClick = { showExplanation = true }) {
                                Text(text = stringResource(id = R.string.spectrum_permission_action))
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedButton(onClick = { openAppSettings(context) }) {
                                Text(text = stringResource(id = R.string.spectrum_permission_settings))
                            }
                        }
                    }
                }
            } else {
                uiState.error?.let { error ->
                    item(key = "spectrum-error") {
                        ErrorCard(
                            title = stringResource(id = R.string.spectrum_error_title),
                            body = stringResource(
                                id = when (error) {
                                    SpectrumError.PERMISSION_DENIED -> R.string.spectrum_permission_body
                                    SpectrumError.RECORD_FAILED -> R.string.spectrum_error_body
                                },
                            ),
                        )
                    }
                }

                item(key = "spectrum-chart") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = stringResource(id = R.string.spectrum_chart_title),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = if (uiState.isPaused) {
                                        stringResource(id = R.string.spectrum_paused_label)
                                    } else if (uiState.isRunning) {
                                        stringResource(id = R.string.spectrum_live_label)
                                    } else {
                                        stringResource(id = R.string.spectrum_stopped_label)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            SpectrumChart(
                                bars = uiState.bars,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp),
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = stringResource(id = R.string.spectrum_axis_low),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = stringResource(id = R.string.spectrum_axis_mid),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = stringResource(id = R.string.spectrum_axis_high),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = stringResource(
                                    id = if (uiState.isPaused) {
                                        R.string.spectrum_paused_hint
                                    } else {
                                        R.string.spectrum_capture_stopped
                                    },
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                item(key = "spectrum-reading") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReadingTile(
                            label = stringResource(id = R.string.spectrum_dominant_label),
                            value = uiState.dominantHz?.let { hz ->
                                SpectrumMath.formatFrequency(hz)
                            } ?: "—",
                            modifier = Modifier.weight(1f),
                        )
                        ReadingTile(
                            label = stringResource(id = R.string.spectrum_peak_label),
                            value = uiState.peakDb?.let { db ->
                                SpectrumMath.formatDb(db)
                            } ?: "—",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                item(key = "spectrum-controls") {
                    Button(
                        onClick = onTogglePause,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(
                                id = if (uiState.isPaused) {
                                    R.string.spectrum_resume
                                } else {
                                    R.string.spectrum_pause
                                },
                            ),
                        )
                    }
                }

                item(key = "spectrum-note") {
                    Text(
                        text = stringResource(id = R.string.spectrum_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (showSettings) {
        AsvSettingsSheet(
            title = stringResource(id = R.string.spectrum_settings_title),
            onDismiss = { showSettings = false },
        ) {
            Text(
                text = stringResource(id = R.string.spectrum_window_title),
                style = MaterialTheme.typography.titleSmall,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SpectrumWindow.entries.forEach { window ->
                    AsvChip(
                        label = stringResource(
                            id = when (window) {
                                SpectrumWindow.W1024 -> R.string.spectrum_window_1024
                                SpectrumWindow.W2048 -> R.string.spectrum_window_2048
                            },
                        ),
                        selected = uiState.window == window,
                        onClick = { onWindowChanged(window) },
                    )
                }
            }
            Text(
                text = stringResource(id = R.string.spectrum_scale_title),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.padding(top = 8.dp),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SpectrumScale.entries.forEach { scale ->
                    AsvChip(
                        label = stringResource(
                            id = when (scale) {
                                SpectrumScale.AUTO -> R.string.spectrum_scale_auto
                                SpectrumScale.WIDE -> R.string.spectrum_scale_wide
                                SpectrumScale.NARROW -> R.string.spectrum_scale_narrow
                            },
                        ),
                        selected = uiState.scale == scale,
                        onClick = { onScaleChanged(scale) },
                    )
                }
            }
            SettingsHint(text = stringResource(id = R.string.spectrum_settings_hint))
            OutlinedButton(
                onClick = { showSettings = false },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(id = R.string.spectrum_settings_done))
            }
        }
    }
}

@Composable
private fun SpectrumChart(
    bars: List<Float>,
    modifier: Modifier = Modifier,
) {
    val barColor = MaterialTheme.colorScheme.primary
    val topColor = MaterialTheme.colorScheme.secondary
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Canvas(modifier = modifier) {
        val top = 6.dp.toPx()
        val chartHeight = size.height - top
        repeat(4) { index ->
            val y = top + chartHeight * index / 3f
            drawLine(
                color = gridColor,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx(),
            )
        }
        if (bars.isEmpty()) return@Canvas
        val slot = size.width / bars.size
        val gap = (slot * 0.18f).coerceAtMost(3.dp.toPx())
        val barWidth = (slot - gap).coerceAtLeast(1f)
        bars.forEachIndexed { index, level ->
            val fraction = level.coerceIn(0f, 1f)
            val height = chartHeight * fraction
            if (height <= 0f) return@forEachIndexed
            val x = index * slot + gap / 2f
            drawRect(
                color = barColor.copy(alpha = 0.55f + 0.45f * fraction),
                topLeft = Offset(x, size.height - height),
                size = Size(barWidth, height),
            )
            // Un punto más claro marca la parte alta de la barra.
            if (fraction > 0.6f) {
                drawRect(
                    color = topColor,
                    topLeft = Offset(x, size.height - height),
                    size = Size(barWidth, minOf(2.dp.toPx(), height)),
                )
            }
        }
    }
}

@Composable
private fun ReadingTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    OutlinedCard(modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ErrorCard(
    title: String,
    body: String,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}

private fun openAppSettings(context: Context) {
    val intent = Intent(
        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
        Uri.fromParts("package", context.packageName, null),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
}
