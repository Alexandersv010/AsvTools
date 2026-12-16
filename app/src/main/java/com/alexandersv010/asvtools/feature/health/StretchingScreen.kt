package com.alexandersv010.asvtools.feature.health

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import com.alexandersv010.asvtools.core.ui.components.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.ui.components.Notice

/** Estiramientos guiados, de 3 a 6 minutos, con voz y cuenta atrás. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StretchingScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StretchingViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val step = uiState.routine.steps.getOrNull(uiState.index)

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.health_stretch_title)) },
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
            item(key = "stretch-routines") {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StretchingCatalog.routines.forEach { routine ->
                        FilterChip(
                            selected = uiState.routine.id == routine.id,
                            onClick = { viewModel.selectRoutine(routine) },
                            label = { Text(text = routine.name) },
                        )
                    }
                }
            }

            item(key = "stretch-current") {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = step?.name ?: stringResource(id = R.string.health_stretch_done),
                        style = MaterialTheme.typography.titleLarge,
                    )
                    Text(
                        text = WorkoutMath.formatClock(uiState.remainingSeconds),
                        style = MaterialTheme.typography.displayLarge,
                        fontFamily = FontFamily.Monospace,
                    )
                    Text(
                        text = stringResource(
                            id = R.string.health_stretch_step,
                            uiState.index + 1,
                            uiState.routine.steps.size,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item(key = "stretch-controls") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = if (uiState.running) viewModel::pause else viewModel::start,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = stringResource(
                                    id = if (uiState.running) {
                                        R.string.health_stretch_pause
                                    } else {
                                        R.string.health_stretch_start
                                    },
                                ),
                            )
                        }
                        OutlinedButton(
                            onClick = viewModel::skip,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(text = stringResource(id = R.string.health_stretch_skip))
                        }
                    }
                    OutlinedButton(
                        onClick = viewModel::restart,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(text = stringResource(id = R.string.health_stretch_restart))
                    }
                }
            }

            item(key = "stretch-info") {
                Notice(text = uiState.routine.description + " " +
                    stringResource(
                        id = R.string.health_stretch_total,
                        StretchingCatalog.totalSeconds(uiState.routine) / 60,
                    ),
                )
            }
        }
    }
}
