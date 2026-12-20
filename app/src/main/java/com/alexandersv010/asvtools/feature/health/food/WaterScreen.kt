package com.alexandersv010.asvtools.feature.health.food

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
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
import com.alexandersv010.asvtools.core.theme.Motion
import com.alexandersv010.asvtools.core.ui.components.Notice
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupCard
import com.alexandersv010.asvtools.core.ui.components.SettingsSwitchRow

/** Recordatorio de agua con objetivo, historial y avisos. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WaterScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WaterViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var goalText by rememberSaveable(uiState.goal) { mutableStateOf(uiState.goal.toString()) }
    var intervalText by rememberSaveable(uiState.interval) {
        mutableStateOf(uiState.interval.toString())
    }

    LaunchedEffect(uiState.reminders, uiState.interval) {
        if (uiState.reminders) {
            WaterReminders.schedule(context, uiState.interval)
        } else {
            WaterReminders.cancel(context)
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.food_water_title)) },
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
            item(key = "today") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(
                                id = R.string.food_water_count,
                                uiState.vasos,
                                uiState.goal,
                            ),
                            style = MaterialTheme.typography.displaySmall,
                        )
                        Text(
                            text = stringResource(
                                id = R.string.food_water_ml,
                                uiState.vasos * uiState.mlPorVaso,
                                uiState.goal * uiState.mlPorVaso,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        LinearProgressIndicator(
                            progress = {
                                if (uiState.goal <= 0) 0f
                                else (uiState.vasos.toFloat() / uiState.goal).coerceIn(0f, 1f)
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = viewModel::addCup,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp),
                        ) {
                            Text(
                                text = stringResource(id = R.string.food_water_add_cup),
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        OutlinedButton(
                            onClick = viewModel::removeCup,
                            enabled = uiState.vasos > 0,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(text = stringResource(id = R.string.food_water_remove_cup))
                        }
                    }
                }
            }
            item(key = "goal") {
                SettingsGroupCard {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(id = R.string.food_water_goal, uiState.goal),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(6, 8, 10, 12).forEach { goal ->
                                AssistChip(
                                    onClick = {
                                        goalText = goal.toString()
                                        viewModel.setGoal(goal)
                                    },
                                    label = { Text(text = "$goal") },
                                    leadingIcon = if (uiState.goal == goal) {
                                        { Text(text = "✓") }
                                    } else {
                                        null
                                    },
                                )
                            }
                        }
                        FreeValueField(
                            value = goalText,
                            onValueChange = { text ->
                                goalText = text
                                WaterMath.parseGoal(text)?.let(viewModel::setGoal)
                            },
                            label = stringResource(id = R.string.free_water_goal_label),
                            errorText = if (
                                goalText.isNotBlank() && WaterMath.parseGoal(goalText) == null
                            ) {
                                stringResource(
                                    id = R.string.free_value_integer_range,
                                    WaterMath.MIN_GOAL,
                                    WaterMath.MAX_GOAL,
                                )
                            } else {
                                null
                            },
                        )
                    }
                }
            }
            item(key = "week") {
                WeekWaterChart(week = uiState.week, goal = uiState.goal)
            }
            item(key = "reminders") {
                SettingsGroupCard {
                    SettingsSwitchRow(
                        title = stringResource(id = R.string.food_water_reminders),
                        checked = uiState.reminders,
                        onCheckedChange = viewModel::setReminders,
                    )
                    AnimatedVisibility(
                        visible = uiState.reminders,
                        enter = expandVertically(animationSpec = tween(Motion.SLOW)),
                        exit = shrinkVertically(animationSpec = tween(Motion.FAST)),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = stringResource(id = R.string.food_water_every),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(1, 2, 3).forEach { hours ->
                                    AssistChip(
                                        onClick = {
                                            intervalText = hours.toString()
                                            viewModel.setInterval(hours)
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(
                                                    id = R.string.food_water_hours,
                                                    hours,
                                                ),
                                            )
                                        },
                                        leadingIcon = if (uiState.interval == hours) {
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
                                    WaterMath.parseIntervalHours(text)?.let(viewModel::setInterval)
                                },
                                label = stringResource(id = R.string.free_water_interval_label),
                                errorText = if (
                                    intervalText.isNotBlank() &&
                                    WaterMath.parseIntervalHours(intervalText) == null
                                ) {
                                    stringResource(
                                        id = R.string.free_value_integer_range,
                                        WaterMath.MIN_INTERVAL_HOURS,
                                        WaterMath.MAX_INTERVAL_HOURS,
                                    )
                                } else {
                                    null
                                },
                            )
                            androidx.compose.foundation.layout.Spacer(
                                modifier = Modifier.height(4.dp),
                            )
                        }
                    }
                }
            }
            item(key = "notice") {
                Notice(text = stringResource(id = R.string.food_water_notice))
            }
        }
    }
}

@Composable
private fun WeekWaterChart(week: List<Int>, goal: Int) {
    val max = (week.maxOrNull() ?: 0).coerceAtLeast(goal).coerceAtLeast(1)
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(id = R.string.food_water_week),
                style = MaterialTheme.typography.titleMedium,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                week.forEach { vasos ->
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .height(((vasos.toFloat() / max) * 60f).dp.coerceAtLeast(2.dp))
                                .fillMaxWidth()
                                .background(
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(4.dp),
                                ),
                        )
                        Text(text = vasos.toString(), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
