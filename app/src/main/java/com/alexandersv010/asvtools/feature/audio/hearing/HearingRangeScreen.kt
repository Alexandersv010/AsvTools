package com.alexandersv010.asvtools.feature.audio.hearing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.core.ui.components.AsvPanelCard
import com.alexandersv010.asvtools.core.ui.components.AsvResultPanel
import com.alexandersv010.asvtools.core.ui.components.AsvTaskScaffold
import com.alexandersv010.asvtools.core.ui.components.Notice
import com.alexandersv010.asvtools.core.ui.components.hubToolKey
import com.alexandersv010.asvtools.core.ui.components.panelAccent
import com.alexandersv010.asvtools.feature.audio.AudioOutput
import com.alexandersv010.asvtools.feature.audio.tonegen.TONE_SAMPLE_RATE
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.math.sin

/** Barrido de tono para estimar el límite audible, con volumen limitado. */
@Composable
fun HearingRangeScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = panelAccent(ToolId.AUDIO)
    var state by remember { mutableStateOf(HearingMath.initial()) }
    var steps by remember { mutableIntStateOf(0) }
    var playing by remember { mutableStateOf(false) }
    var volume by remember { mutableFloatStateOf(0.2f) }
    val safeVolume = HearingMath.safeVolume(volume)
    val currentVolume by rememberUpdatedState(safeVolume)
    val frequency = state.currentHz

    LaunchedEffect(playing, frequency) {
        if (!playing) return@LaunchedEffect
        val output = AudioOutput()
        if (!output.open()) {
            playing = false
            return@LaunchedEffect
        }
        try {
            withContext(Dispatchers.Default) {
                val block = ShortArray(AudioOutput.BLOCK_FRAMES)
                val step = 2.0 * Math.PI * frequency / TONE_SAMPLE_RATE
                var angle = 0.0
                while (isActive) {
                    val amplitude = currentVolume
                    for (index in block.indices) {
                        angle += step
                        if (angle > 2.0 * Math.PI) angle -= 2.0 * Math.PI
                        block[index] = (sin(angle) * amplitude * Short.MAX_VALUE).toInt().toShort()
                    }
                    if (!output.write(block)) break
                }
            }
        } finally {
            output.release()
        }
    }

    val done = state.done
    val resultText = if (done) format0(state.resultHz) else ""
    val supporting = if (done) {
        stringResource(
            id = R.string.hearing_result_supporting,
            format0(state.lowHz),
            format0(state.highHz),
            steps,
        )
    } else {
        stringResource(id = R.string.hearing_ready_hint)
    }
    val copyText = if (done) {
        buildString {
            appendLine(stringResource(id = R.string.audio_tool_hearing_title))
            appendLine("${stringResource(id = R.string.hearing_result_label)}: $resultText Hz")
            appendLine(supporting)
        }.trim()
    } else {
        ""
    }

    AsvTaskScaffold(
        toolId = ToolId.AUDIO,
        title = stringResource(id = R.string.audio_tool_hearing_title),
        onBack = onBack,
        modifier = modifier,
        favoriteKey = hubToolKey(ToolId.AUDIO, R.string.audio_tool_hearing_title),
        bottomPanel = {
            AsvResultPanel(
                label = stringResource(id = R.string.hearing_result_label),
                value = resultText,
                unit = stringResource(id = R.string.hearing_hz_unit),
                supporting = supporting,
                accent = accent,
                copyText = copyText,
                onClear = {
                    playing = false
                    state = HearingMath.initial()
                    steps = 0
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(horizontal = Spacing.lg, vertical = Spacing.xs),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Notice(text = stringResource(id = R.string.hearing_safety))
            Text(
                text = stringResource(id = R.string.hearing_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AsvPanelCard {
                Text(
                    text = stringResource(id = R.string.hearing_frequency),
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                )
                Text(
                    text = stringResource(id = R.string.hearing_current_hz, format0(frequency)),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = if (playing) {
                        stringResource(id = R.string.hearing_playing, format0(frequency))
                    } else {
                        stringResource(id = R.string.hearing_stopped)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Button(
                    onClick = { playing = !playing },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = stringResource(
                            id = if (playing) R.string.hearing_stop else R.string.hearing_play,
                        ),
                    )
                }
                Text(
                    text = stringResource(
                        id = R.string.hearing_volume,
                        (safeVolume * 100f).roundToInt(),
                    ),
                    style = MaterialTheme.typography.labelLarge,
                )
                Slider(
                    value = safeVolume,
                    onValueChange = { value ->
                        volume = HearingMath.safeVolume(value)
                    },
                    valueRange = 0f..HearingMath.MAX_VOLUME,
                )
                Text(
                    text = stringResource(id = R.string.hearing_volume_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                Button(
                    onClick = {
                        state = HearingMath.answer(state, heard = true)
                        steps += 1
                        playing = false
                    },
                    enabled = !done,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(text = stringResource(id = R.string.hearing_heard))
                }
                OutlinedButton(
                    onClick = {
                        state = HearingMath.answer(state, heard = false)
                        steps += 1
                        playing = false
                    },
                    enabled = !done,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(text = stringResource(id = R.string.hearing_not_heard))
                }
            }
            if (done) {
                Notice(
                    text = stringResource(
                        id = R.string.hearing_done,
                        format0(state.resultHz),
                    ),
                )
            }
            OutlinedButton(
                onClick = {
                    playing = false
                    state = HearingMath.initial()
                    steps = 0
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = stringResource(id = R.string.hearing_restart))
            }
        }
    }
}

private fun format0(value: Double): String =
    String.format(Locale.getDefault(), "%.0f", value)
