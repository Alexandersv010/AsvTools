package com.alexandersv010.asvtools.feature.health.mind

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AssistChip
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.FreeValueField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.ui.components.Notice

/** Ruido blanco, rosa, marrón y lluvia, con volumen y apagado. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhiteNoiseScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var type by remember { mutableStateOf(NoiseType.WHITE) }
    var volume by remember { mutableFloatStateOf(0.5f) }
    var minutes by remember { mutableIntStateOf(30) }
    var customMinutesText by rememberSaveable { mutableStateOf("") }
    var playing by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.mind_noise_title)) },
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "types") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.mind_noise_type),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        NoiseType.entries.forEach { option ->
                            AssistChip(
                                onClick = { type = option },
                                label = { Text(text = noiseLabel(option)) },
                                leadingIcon = if (type == option) {
                                    { Text(text = "✓") }
                                } else {
                                    null
                                },
                            )
                        }
                    }
                }
            }
            item(key = "volume") {
                Column {
                    Text(
                        text = stringResource(id = R.string.mind_noise_volume, (volume * 100).toInt()),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Slider(
                        value = volume,
                        onValueChange = { value ->
                            volume = value
                            if (playing) {
                                WhiteNoiseService.start(context, type, volume, minutes)
                            }
                        },
                    )
                }
            }
            item(key = "timer") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(id = R.string.mind_noise_timer),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 30, 60, 0).forEach { option ->
                            AssistChip(
                                onClick = {
                                    minutes = option
                                    customMinutesText = if (option == 0) "" else option.toString()
                                },
                                label = {
                                    Text(
                                        text = if (option == 0) {
                                            stringResource(id = R.string.mind_noise_off)
                                        } else {
                                            "$option min"
                                        },
                                    )
                                },
                                leadingIcon = if (minutes == option) {
                                    { Text(text = "✓") }
                                } else {
                                    null
                                },
                            )
                        }
                    }
                    FreeValueField(
                        value = customMinutesText,
                        onValueChange = { text ->
                            customMinutesText = text
                            MindRules.parseNoiseTimerMinutes(text)?.let { parsed ->
                                minutes = parsed
                            }
                        },
                        label = stringResource(id = R.string.free_noise_timer_label),
                        errorText = if (
                            customMinutesText.isNotBlank() &&
                            MindRules.parseNoiseTimerMinutes(customMinutesText) == null
                        ) {
                            stringResource(
                                id = R.string.free_value_integer_range,
                                MindRules.MIN_NOISE_TIMER_MINUTES,
                                MindRules.MAX_NOISE_TIMER_MINUTES,
                            )
                        } else {
                            null
                        },
                    )
                }
            }
            item(key = "actions") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            WhiteNoiseService.start(context, type, volume, minutes)
                            playing = true
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = stringResource(id = R.string.mind_noise_play))
                    }
                    OutlinedButton(
                        onClick = {
                            WhiteNoiseService.stop(context)
                            playing = false
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = stringResource(id = R.string.mind_stop))
                    }
                }
            }
            item(key = "notice") {
                Notice(
                    text = stringResource(
                        id = if (playing) {
                            R.string.mind_noise_playing
                        } else {
                            R.string.mind_noise_notice
                        },
                    ),
                )
            }
        }
    }
}

@Composable
private fun noiseLabel(type: NoiseType): String = when (type) {
    NoiseType.WHITE -> stringResource(id = R.string.mind_noise_white)
    NoiseType.PINK -> stringResource(id = R.string.mind_noise_pink)
    NoiseType.BROWN -> stringResource(id = R.string.mind_noise_brown)
    NoiseType.RAIN -> stringResource(id = R.string.mind_noise_rain)
}
