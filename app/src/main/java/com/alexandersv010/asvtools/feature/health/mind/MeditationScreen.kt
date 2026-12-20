package com.alexandersv010.asvtools.feature.health.mind

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.ui.components.Notice
import java.time.LocalDate

/** Meditación con temporizador, sesiones y racha. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeditationScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MeditationViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var minutesText by rememberSaveable(uiState.minutes) {
        mutableStateOf(uiState.minutes.toString())
    }
    val remaining = uiState.remaining
    val clock = "%02d:%02d".format(remaining / 60, remaining % 60)

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.mind_meditation_title)) },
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
            item(key = "timer") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(text = clock, style = MaterialTheme.typography.displayLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(3, 5, 10, 15, 30).forEach { minutes ->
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
                                MindRules.parseMeditationMinutes(text)?.let(viewModel::setMinutes)
                            },
                            label = stringResource(id = R.string.free_meditation_minutes_label),
                            errorText = if (
                                minutesText.isNotBlank() &&
                                MindRules.parseMeditationMinutes(minutesText) == null
                            ) {
                                stringResource(
                                    id = R.string.free_value_integer_range,
                                    MindRules.MIN_MEDITATION_MINUTES,
                                    MindRules.MAX_MEDITATION_MINUTES,
                                )
                            } else {
                                null
                            },
                            enabled = !uiState.running,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = viewModel::start,
                                enabled = !uiState.running,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(text = stringResource(id = R.string.mind_meditation_start))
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
                                text = stringResource(
                                    id = R.string.mind_meditation_done,
                                    uiState.minutes,
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }
            item(key = "streak") {
                Text(
                    text = stringResource(id = R.string.mind_meditation_streak, uiState.streak),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            item(key = "calendar") {
                MeditationCalendar(days = uiState.days)
            }
            item(key = "sessions-title") {
                Text(
                    text = stringResource(id = R.string.mind_meditation_sessions),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            if (uiState.sessions.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = stringResource(id = R.string.mind_meditation_empty),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            items(count = uiState.sessions.size, key = { index -> uiState.sessions[index].id }) { index ->
                val session = uiState.sessions[index]
                val date = java.time.Instant.ofEpochMilli(session.inicio)
                    .atZone(java.time.ZoneId.systemDefault())
                    .toLocalDate()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = date.toString(),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = stringResource(
                            id = R.string.mind_meditation_minutes,
                            session.duracionMin,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            item(key = "notice") {
                Notice(text = stringResource(id = R.string.mind_meditation_notice))
            }
        }
    }
}

@Composable
private fun MeditationCalendar(days: Set<Long>) {
    val today = LocalDate.now()
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        (3 downTo 0).forEach { week ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                (6 downTo 0).forEach { weekday ->
                    val date = today.minusDays((week * 7 + weekday).toLong())
                    val done = days.contains(date.toEpochDay())
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(24.dp)
                            .background(
                                color = if (done) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                shape = RoundedCornerShape(4.dp),
                            ),
                    ) {
                        Text(
                            text = date.dayOfMonth.toString(),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(1.dp),
                        )
                    }
                }
            }
        }
    }
}
