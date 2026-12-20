package com.alexandersv010.asvtools.feature.health.food

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Temporizador de ayuno con ventanas, progreso e historial. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FastingScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: FastingViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var hoursText by rememberSaveable(uiState.targetHours) {
        mutableStateOf(uiState.targetHours.toString())
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.food_fasting_title)) },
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
            item(key = "timer") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = viewModel.elapsedText(uiState.elapsedHours),
                            style = MaterialTheme.typography.displayLarge,
                        )
                        Text(
                            text = stringResource(
                                id = R.string.food_fasting_target,
                                uiState.targetHours,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        LinearProgressIndicator(
                            progress = { uiState.progress },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (uiState.active != null) {
                            Button(
                                onClick = viewModel::stop,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(text = stringResource(id = R.string.food_fasting_stop))
                            }
                        } else {
                            Button(
                                onClick = viewModel::start,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(text = stringResource(id = R.string.food_fasting_start))
                            }
                        }
                    }
                }
            }
            if (uiState.active == null) {
                item(key = "plans") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(id = R.string.food_fasting_plan),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FastingMath.plans.forEach { plan ->
                                    AssistChip(
                                        onClick = {
                                            hoursText = plan.hours.toString()
                                            viewModel.setHours(plan.hours)
                                        },
                                        label = { Text(text = plan.label) },
                                        leadingIcon = if (uiState.targetHours == plan.hours) {
                                            { Text(text = "✓") }
                                        } else {
                                            null
                                        },
                                    )
                                }
                                AssistChip(
                                    onClick = {
                                        val next = (uiState.targetHours + 2)
                                            .coerceAtMost(FastingMath.MAX_HOURS)
                                        hoursText = next.toString()
                                        viewModel.setHours(next)
                                    },
                                    label = { Text(text = "+2 h") },
                                )
                            }
                            FreeValueField(
                                value = hoursText,
                                onValueChange = { text ->
                                    hoursText = text
                                    FastingMath.parseHours(text)?.let(viewModel::setHours)
                                },
                                label = stringResource(id = R.string.free_fasting_hours_label),
                                errorText = if (
                                    hoursText.isNotBlank() &&
                                    FastingMath.parseHours(hoursText) == null
                                ) {
                                    stringResource(
                                        id = R.string.free_value_integer_range,
                                        FastingMath.MIN_HOURS,
                                        FastingMath.MAX_HOURS,
                                    )
                                } else {
                                    null
                                },
                            )
                        }
                    }
                }
            }
            item(key = "streak") {
                Text(
                    text = stringResource(id = R.string.food_fasting_streak, uiState.streak),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            if (uiState.sessions.isEmpty()) {
                item(key = "empty") {
                    Text(
                        text = stringResource(id = R.string.food_fasting_empty),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            items(items = uiState.sessions.take(30), key = { session -> session.id }) { session ->
                val hours = FastingMath.durationHours(session) ?: 0.0
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = dateText(session.inicio),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            text = stringResource(
                                id = R.string.food_fasting_session,
                                hours,
                                session.horasObjetivo,
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (session.completado) {
                        Text(text = "✓", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
            item(key = "notice") {
                Notice(text = stringResource(id = R.string.food_fasting_notice))
            }
        }
    }
}

private fun dateText(millis: Long): String {
    val format = SimpleDateFormat("d MMM HH:mm", Locale.getDefault())
    return format.format(Date(millis))
}
