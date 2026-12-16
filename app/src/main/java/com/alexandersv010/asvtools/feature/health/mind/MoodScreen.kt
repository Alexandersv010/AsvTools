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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AssistChip
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.ui.components.Notice
import java.util.Locale

/** Diario de ánimo del 1 al 5 con etiquetas, nota e historial. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoodScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MoodViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var mood by remember { mutableStateOf(3) }
    var tag by remember { mutableStateOf(MoodTag.SLEEP) }
    var note by remember { mutableStateOf("") }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.mind_mood_title)) },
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
            item(key = "register") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.mind_mood_how),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            (1..5).forEach { value ->
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    IconButton(onClick = { mood = value }) {
                                        Text(
                                            text = face(value),
                                            style = MaterialTheme.typography.headlineMedium,
                                        )
                                    }
                                    Text(
                                        text = value.toString(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (mood == value) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                            }
                        }
                        Text(
                            text = stringResource(id = R.string.mind_mood_tag),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MoodTag.entries.forEach { option ->
                                AssistChip(
                                    onClick = { tag = option },
                                    label = {
                                        Text(
                                            text = tagLabel(option),
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    },
                                    leadingIcon = if (tag == option) {
                                        { Text(text = "✓") }
                                    } else {
                                        null
                                    },
                                )
                            }
                        }
                        OutlinedTextField(
                            value = note,
                            onValueChange = { note = it },
                            label = { Text(text = stringResource(id = R.string.mind_mood_note)) },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = {
                                viewModel.add(mood, tag, note)
                                note = ""
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(text = stringResource(id = R.string.mind_mood_save))
                        }
                    }
                }
            }
            item(key = "averages") {
                Text(
                    text = stringResource(
                        id = R.string.mind_mood_averages,
                        average(uiState.weekAverage),
                        average(uiState.monthAverage),
                        uiState.topTag?.let { top -> tagLabel(top) }
                            ?: stringResource(id = R.string.mind_mood_no_data),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            item(key = "week") {
                MoodChart(values = uiState.week, title = stringResource(id = R.string.mind_mood_week))
            }
            item(key = "month") {
                MoodChart(
                    values = uiState.month,
                    title = stringResource(id = R.string.mind_mood_month),
                )
            }
            item(key = "history") {
                Text(
                    text = stringResource(id = R.string.mind_mood_history),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            items(items = uiState.entries, key = { entry -> entry.id }) { entry ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = face(entry.animo),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 8.dp),
                    ) {
                        Text(
                            text = "${entry.fecha} · ${tagLabel(entry.etiqueta)}",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        if (entry.nota.isNotBlank()) {
                            Text(
                                text = entry.nota,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    IconButton(onClick = { viewModel.delete(entry.id) }) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(id = R.string.action_delete),
                        )
                    }
                }
            }
            item(key = "notice") {
                Notice(text = stringResource(id = R.string.mind_mood_notice))
            }
        }
    }
}

@Composable
private fun MoodChart(values: List<Int?>, title: String) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                values.forEach { value ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height((4 + (value ?: 0) * 12).dp)
                            .background(
                                color = if (value == null) {
                                    MaterialTheme.colorScheme.surfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                                },
                                shape = RoundedCornerShape(2.dp),
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun face(value: Int): String = when (value.coerceIn(1, 5)) {
    1 -> "😞"
    2 -> "🙁"
    3 -> "😐"
    4 -> "🙂"
    else -> "😄"
}

@Composable
private fun tagLabel(tag: MoodTag): String = when (tag) {
    MoodTag.SLEEP -> stringResource(id = R.string.mind_tag_sleep)
    MoodTag.WORK -> stringResource(id = R.string.mind_tag_work)
    MoodTag.SPORT -> stringResource(id = R.string.mind_tag_sport)
    MoodTag.FAMILY -> stringResource(id = R.string.mind_tag_family)
    MoodTag.HEALTH -> stringResource(id = R.string.mind_tag_health)
    MoodTag.OTHER -> stringResource(id = R.string.mind_tag_other)
}

private fun average(value: Double): String =
    if (value <= 0) "—" else String.format(Locale.getDefault(), "%.1f", value)
