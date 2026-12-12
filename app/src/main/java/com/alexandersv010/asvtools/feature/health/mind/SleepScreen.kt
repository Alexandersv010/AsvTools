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
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.ui.components.Notice

/** Higiene del sueño: ciclos de 90 minutos, recordatorio y hábitos. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SleepViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(uiState.reminder, uiState.bedtimeReminder) {
        if (uiState.reminder) {
            MindReminders.scheduleSleep(context, uiState.bedtimeReminder)
        } else {
            MindReminders.cancelSleep(context)
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.mind_sleep_title)) },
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
            item(key = "mode") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(
                        onClick = { viewModel.setMode(SleepMode.WAKE) },
                        label = { Text(text = stringResource(id = R.string.mind_sleep_from_wake)) },
                        leadingIcon = if (uiState.mode == SleepMode.WAKE) {
                            { Text(text = "✓") }
                        } else {
                            null
                        },
                    )
                    AssistChip(
                        onClick = { viewModel.setMode(SleepMode.BED) },
                        label = { Text(text = stringResource(id = R.string.mind_sleep_from_bed)) },
                        leadingIcon = if (uiState.mode == SleepMode.BED) {
                            { Text(text = "✓") }
                        } else {
                            null
                        },
                    )
                }
            }
            item(key = "time") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = MindMath.formatMinute(
                                if (uiState.mode == SleepMode.WAKE) {
                                    uiState.wakeMinute
                                } else {
                                    uiState.bedMinute
                                },
                            ),
                            style = MaterialTheme.typography.displayLarge,
                        )
                        Text(
                            text = stringResource(
                                id = if (uiState.mode == SleepMode.WAKE) {
                                    R.string.mind_sleep_wake_label
                                } else {
                                    R.string.mind_sleep_bed_label
                                },
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { viewModel.shiftTime(-15) }) {
                                Text(text = "-15")
                            }
                            OutlinedButton(onClick = { viewModel.shiftTime(15) }) {
                                Text(text = "+15")
                            }
                            OutlinedButton(onClick = { viewModel.shiftTime(-60) }) {
                                Text(text = "-1 h")
                            }
                            OutlinedButton(onClick = { viewModel.shiftTime(60) }) {
                                Text(text = "+1 h")
                            }
                        }
                    }
                }
            }
            item(key = "times") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(
                                id = if (uiState.mode == SleepMode.WAKE) {
                                    R.string.mind_sleep_bedtimes
                                } else {
                                    R.string.mind_sleep_waketimes
                                },
                            ),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        uiState.times.forEachIndexed { index, minute ->
                            val cycles = when (uiState.mode) {
                                SleepMode.WAKE -> 6 - index
                                SleepMode.BED -> 4 + index
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = MindMath.formatMinute(minute),
                                    style = MaterialTheme.typography.headlineSmall,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = stringResource(
                                        id = R.string.mind_sleep_cycles,
                                        cycles,
                                        cycles * 90 / 60,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                )
                            }
                        }
                        Text(
                            text = stringResource(id = R.string.mind_sleep_asleep),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
            item(key = "reminder") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = stringResource(id = R.string.mind_sleep_reminder),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.weight(1f),
                            )
                            Switch(
                                checked = uiState.reminder,
                                onCheckedChange = viewModel::setReminder,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(
                                    id = R.string.mind_sleep_reminder_at,
                                    MindMath.formatMinute(uiState.bedtimeReminder),
                                ),
                                modifier = Modifier.weight(1f),
                            )
                            OutlinedButton(onClick = { viewModel.shiftBedtime(-15) }) {
                                Text(text = "-15")
                            }
                            OutlinedButton(onClick = { viewModel.shiftBedtime(15) }) {
                                Text(text = "+15")
                            }
                        }
                    }
                }
            }
            item(key = "habits") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.mind_sleep_habits),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        sleepHabits().forEachIndexed { index, habit ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = MindMath.habitDone(uiState.habits, index),
                                    onCheckedChange = { viewModel.toggleHabit(index) },
                                )
                                Text(text = habit, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        Text(
                            text = stringResource(
                                id = R.string.mind_sleep_habits_done,
                                MindMath.habitsDone(uiState.habits),
                                sleepHabits().size,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
            item(key = "notice") {
                Notice(text = stringResource(id = R.string.mind_sleep_notice))
            }
        }
    }
}

@Composable
private fun sleepHabits(): List<String> = listOf(
    stringResource(id = R.string.mind_sleep_habit_screens),
    stringResource(id = R.string.mind_sleep_habit_dark),
    stringResource(id = R.string.mind_sleep_habit_caffeine),
    stringResource(id = R.string.mind_sleep_habit_same),
)
