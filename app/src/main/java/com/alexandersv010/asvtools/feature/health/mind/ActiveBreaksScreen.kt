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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.ui.components.Notice
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupCard
import com.alexandersv010.asvtools.core.ui.components.SettingsHint
import com.alexandersv010.asvtools.core.ui.components.SettingsSwitchRow

/** Pausas activas con recordatorio, guía corta y cuenta del día. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActiveBreaksScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ActiveBreaksViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var minutesText by rememberSaveable(uiState.minutes) {
        mutableStateOf(uiState.minutes.toString())
    }
    var intervalText by rememberSaveable(uiState.interval) {
        mutableStateOf(uiState.interval.toString())
    }

    LaunchedEffect(uiState.enabled, uiState.interval) {
        if (uiState.enabled) {
            MindReminders.scheduleBreaks(context, uiState.interval)
        } else {
            MindReminders.cancelBreaks(context)
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.mind_break_title)) },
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
            item(key = "count") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(
                                id = R.string.mind_break_count,
                                uiState.countToday,
                            ),
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            text = if (uiState.running) {
                                activeBreakSteps[uiState.step.coerceIn(0, activeBreakSteps.lastIndex)]
                            } else {
                                stringResource(id = R.string.mind_break_choose)
                            },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        if (uiState.running) {
                            Text(
                                text = "%02d:%02d".format(
                                    uiState.remaining / 60,
                                    uiState.remaining % 60,
                                ),
                                style = MaterialTheme.typography.displaySmall,
                            )
                            LinearProgressIndicator(
                                progress = {
                                    if (uiState.minutes <= 0) 0f
                                    else (uiState.remaining.toFloat() / (uiState.minutes * 60))
                                        .coerceIn(0f, 1f)
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = viewModel::start,
                                enabled = !uiState.running,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(text = stringResource(id = R.string.mind_break_start))
                            }
                            OutlinedButton(
                                onClick = viewModel::stop,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(text = stringResource(id = R.string.mind_stop))
                            }
                        }
                        if (uiState.finished) {
                            Text(
                                text = stringResource(id = R.string.mind_break_done),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }
            item(key = "length") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(id = R.string.mind_break_length),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1, 2, 3).forEach { minutes ->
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
                            MindRules.parseBreakMinutes(text)?.let(viewModel::setMinutes)
                        },
                        label = stringResource(id = R.string.free_break_minutes_label),
                        errorText = if (
                            minutesText.isNotBlank() &&
                            MindRules.parseBreakMinutes(minutesText) == null
                        ) {
                            stringResource(
                                id = R.string.free_value_integer_range,
                                MindRules.MIN_BREAK_MINUTES,
                                MindRules.MAX_BREAK_MINUTES,
                            )
                        } else {
                            null
                        },
                        enabled = !uiState.running,
                    )
                }
            }
            item(key = "settings") {
                SettingsGroupCard {
                    SettingsSwitchRow(
                        title = stringResource(id = R.string.mind_break_reminder),
                        checked = uiState.enabled,
                        onCheckedChange = viewModel::setEnabled,
                    )
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.mind_break_every),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(45, 60, 90).forEach { minutes ->
                                AssistChip(
                                    onClick = {
                                        intervalText = minutes.toString()
                                        viewModel.setInterval(minutes)
                                    },
                                    label = { Text(text = "$minutes min") },
                                    leadingIcon = if (uiState.interval == minutes) {
                                        { Text(text = "✓") }
                                    } else {
                                        null
                                    },
                                )
                            }
                        }
                        FreeValueField(
                            value = intervalText,
                            onValueChange = { text ->
                                intervalText = text
                                MindRules.parseBreakInterval(text)?.let(viewModel::setInterval)
                            },
                            label = stringResource(id = R.string.free_break_interval_label),
                            errorText = if (
                                intervalText.isNotBlank() &&
                                MindRules.parseBreakInterval(intervalText) == null
                            ) {
                                stringResource(
                                    id = R.string.free_value_integer_range,
                                    MindRules.MIN_BREAK_INTERVAL,
                                    MindRules.MAX_BREAK_INTERVAL,
                                )
                            } else {
                                null
                            },
                        )
                    }
                    SettingsHint(
                        text = stringResource(
                            id = R.string.mind_break_window,
                            uiState.windowStart,
                            uiState.windowEnd,
                        ),
                    )
                    androidx.compose.foundation.layout.Spacer(
                        modifier = Modifier.padding(bottom = 4.dp),
                    )
                }
            }
            item(key = "notice") {
                Notice(text = stringResource(id = R.string.mind_break_notice))
            }
        }
    }
}
