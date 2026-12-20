package com.alexandersv010.asvtools.feature.health.mind

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.ui.components.Notice
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupCard
import com.alexandersv010.asvtools.core.ui.components.SettingsSwitchRow

/** Respiración guiada con círculo, voz opcional y cuenta de respiraciones. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BreathingScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: BreathingViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var minutesText by rememberSaveable(uiState.minutes) {
        mutableStateOf(uiState.minutes.toString())
    }
    val scale by animateFloatAsState(
        targetValue = BreathingMath.circleScale(uiState.pattern, uiState.position),
        animationSpec = tween(durationMillis = 700),
        label = "breath",
    )

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.mind_breathing_title)) },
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
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item(key = "circle") {
                Box(
                    modifier = Modifier
                        .padding(vertical = 12.dp)
                        .size(220.dp)
                        .scale(scale)
                        .background(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                            shape = CircleShape,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = uiState.position?.let { position ->
                                BreathingMath.phaseLabel(position.fase)
                            } ?: stringResource(id = R.string.mind_breathing_ready),
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        val remaining = uiState.position?.stepRemaining ?: 0
                        if (remaining > 0) {
                            Text(
                                text = remaining.toString(),
                                style = MaterialTheme.typography.displaySmall,
                            )
                        }
                    }
                }
            }
            item(key = "patterns") {
                SettingsGroupCard {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.mind_breathing_pattern),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            (BreathingMath.patterns + BreathingMath.custom(
                                uiState.customInhale,
                                uiState.customHold,
                                uiState.customExhale,
                            )).forEach { pattern ->
                                AssistChip(
                                    onClick = { viewModel.selectPattern(pattern) },
                                    label = { Text(text = pattern.label) },
                                    leadingIcon = if (uiState.pattern.id == pattern.id) {
                                        { Text(text = "✓") }
                                    } else {
                                        null
                                    },
                                )
                            }
                        }
                        Text(
                            text = stringResource(id = R.string.mind_breathing_minutes),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(1, 3, 5, 10).forEach { minutes ->
                                AssistChip(
                                    onClick = {
                                        minutesText = minutes.toString()
                                        viewModel.setMinutes(minutes)
                                    },
                                    label = { Text(text = "$minutes min") },
                                    leadingIcon = if (uiState.minutes == minutes) {
                                        { Text(text = "✓") }
                                    } else {
                                        null
                                    },
                                )
                            }
                        }
                        FreeValueField(
                            value = minutesText,
                            onValueChange = { text ->
                                minutesText = text
                                MindRules.parseBreathingMinutes(text)?.let(viewModel::setMinutes)
                            },
                            label = stringResource(id = R.string.free_breathing_minutes_label),
                            errorText = if (
                                minutesText.isNotBlank() &&
                                MindRules.parseBreathingMinutes(minutesText) == null
                            ) {
                                stringResource(
                                    id = R.string.free_value_integer_range,
                                    MindRules.MIN_BREATHING_MINUTES,
                                    MindRules.MAX_BREATHING_MINUTES,
                                )
                            } else {
                                null
                            },
                            enabled = !uiState.running,
                        )
                        SettingsSwitchRow(
                            title = stringResource(id = R.string.mind_breathing_sound),
                            checked = uiState.sound,
                            onCheckedChange = { viewModel.toggleSound() },
                        )
                        SettingsSwitchRow(
                            title = stringResource(id = R.string.mind_breathing_eyes),
                            checked = uiState.eyesClosed,
                            onCheckedChange = { viewModel.toggleEyesClosed() },
                        )
                    }
                }
            }
            item(key = "actions") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = viewModel::start,
                        enabled = !uiState.running,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = stringResource(id = R.string.mind_breathing_start))
                    }
                    OutlinedButton(
                        onClick = viewModel::stop,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(text = stringResource(id = R.string.mind_stop))
                    }
                }
            }
            if (uiState.finished) {
                item(key = "finished") {
                    Text(
                        text = stringResource(id = R.string.mind_breathing_done, uiState.breaths),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
            item(key = "count") {
                Text(
                    text = stringResource(id = R.string.mind_breathing_count, uiState.breaths),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            item(key = "notice") {
                Notice(text = stringResource(id = R.string.mind_breathing_notice))
            }
        }
    }
}
