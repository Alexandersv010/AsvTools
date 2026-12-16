package com.alexandersv010.asvtools.feature.device.avtest

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import com.alexandersv010.asvtools.core.ui.components.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.feature.device.CHART_HEIGHT
import com.alexandersv010.asvtools.feature.device.DeviceBar
import com.alexandersv010.asvtools.feature.device.DeviceNotice
import com.alexandersv010.asvtools.feature.device.DeviceSection
import com.alexandersv010.asvtools.feature.device.SingleLineChart

/**
 * Test de altavoz y micrófono.
 *
 * El barrido va de 200 a 4.000 Hz y dura 4 s por vuelta. La grabación se queda
 * en la caché y se puede escuchar al momento.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AvTestScreen(
    uiState: AvTestUiState,
    onBack: () -> Unit,
    onChannel: (SpeakerChannel) -> Unit,
    onToggleSpeaker: () -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onToggleRecordingPlayback: () -> Unit,
    onPermissionDenied: () -> Unit,
    onHidden: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> if (!granted) onPermissionDenied() }

    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_PAUSE) {
        onHidden()
    }
    androidx.compose.runtime.DisposableEffect(Unit) {
        onDispose { onHidden() }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.device_av_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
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
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "speaker") {
                DeviceSection(title = stringResource(id = R.string.device_av_speaker)) {
                    Text(
                        text = stringResource(id = R.string.device_av_speaker_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SpeakerChannel.entries.forEach { channel ->
                            FilterChip(
                                selected = uiState.channel == channel,
                                onClick = { onChannel(channel) },
                                label = { Text(text = channel.label) },
                            )
                        }
                    }
                    Button(onClick = onToggleSpeaker, modifier = Modifier.fillMaxWidth()) {
                        Icon(
                            imageVector = if (uiState.speakerPlaying) {
                                Icons.Filled.Stop
                            } else {
                                Icons.Filled.PlayArrow
                            },
                            contentDescription = null,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (uiState.speakerPlaying) {
                                stringResource(id = R.string.device_av_stop)
                            } else {
                                stringResource(id = R.string.device_av_play)
                            },
                        )
                    }
                    uiState.speakerError?.let { error ->
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }

            item(key = "microphone") {
                DeviceSection(title = stringResource(id = R.string.device_av_microphone)) {
                    Text(
                        text = stringResource(id = R.string.device_av_mic_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    if (uiState.permissionDenied) {
                        DeviceNotice(
                            text = stringResource(id = R.string.device_av_permission),
                            modifier = Modifier.padding(top = 8.dp),
                        )
                        OutlinedButton(
                            onClick = { permissionLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp),
                        ) {
                            Text(text = stringResource(id = R.string.device_av_grant))
                        }
                    } else {
                        Row(
                            modifier = Modifier.padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = {
                                    if (uiState.recording) onStopRecording() else onStartRecording()
                                },
                                enabled = !uiState.playingRecording,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(
                                    imageVector = if (uiState.recording) {
                                        Icons.Filled.Stop
                                    } else {
                                        Icons.Filled.Mic
                                    },
                                    contentDescription = null,
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (uiState.recording) {
                                        stringResource(id = R.string.device_av_stop_record)
                                    } else {
                                        stringResource(id = R.string.device_av_record)
                                    },
                                )
                            }
                            OutlinedButton(
                                onClick = onToggleRecordingPlayback,
                                enabled = uiState.hasRecording && !uiState.recording,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = if (uiState.playingRecording) {
                                        stringResource(id = R.string.device_av_stop)
                                    } else {
                                        stringResource(id = R.string.device_av_listen)
                                    },
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        DeviceBar(
                            fraction = (uiState.levelDb - MIN_LEVEL_DB) / (0f - MIN_LEVEL_DB),
                            label = String.format(
                                java.util.Locale("es", "ES"),
                                "%.0f dBFS · pico %.0f dBFS",
                                uiState.levelDb,
                                uiState.peakDb,
                            ),
                        )

                        if (uiState.recording) {
                            DeviceBar(
                                fraction = uiState.recordProgress,
                                label = stringResource(id = R.string.device_av_recording),
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }

                        if (uiState.levels.size >= 2) {
                            SingleLineChart(
                                values = uiState.levels,
                                min = MIN_LEVEL_DB,
                                max = 0f,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(CHART_HEIGHT),
                            )
                        }
                    }
                }
            }

            item(key = "notice") {
                DeviceNotice(text = stringResource(id = R.string.device_av_notice))
            }
        }
    }
}
