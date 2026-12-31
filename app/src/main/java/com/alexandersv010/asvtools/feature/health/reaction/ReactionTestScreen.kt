package com.alexandersv010.asvtools.feature.health.reaction

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Radius
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.core.ui.components.AsvResultPanel
import com.alexandersv010.asvtools.core.ui.components.AsvTaskScaffold
import com.alexandersv010.asvtools.core.ui.components.hubToolKey
import com.alexandersv010.asvtools.core.ui.components.onPanelAccent
import com.alexandersv010.asvtools.core.ui.components.panelAccent
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.random.Random

private enum class ReactionPhase { IDLE, WAITING, READY }

/** Test de reacción táctil con media y mejor marca de la sesión. */
@Composable
fun ReactionTestScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = panelAccent(ToolId.HEALTH)
    var phase by remember { mutableStateOf(ReactionPhase.IDLE) }
    var startNanos by remember { mutableLongStateOf(0L) }
    var tooSoon by remember { mutableStateOf(false) }
    var attemptCounter by remember { mutableIntStateOf(0) }
    val attempts = remember { mutableStateListOf<Long>() }
    val stats = ReactionMath.stats(attempts)

    LaunchedEffect(attemptCounter, phase) {
        if (phase != ReactionPhase.WAITING) return@LaunchedEffect
        delay(Random.nextLong(1_400L, 4_200L))
        if (phase == ReactionPhase.WAITING) {
            startNanos = System.nanoTime()
            phase = ReactionPhase.READY
        }
    }

    fun startAttempt() {
        tooSoon = false
        phase = ReactionPhase.WAITING
        attemptCounter += 1
    }

    fun registerTap() {
        val elapsed = ((System.nanoTime() - startNanos) / 1_000_000L).coerceAtLeast(1L)
        attempts += elapsed
        phase = ReactionPhase.IDLE
    }

    val average = stats.averageMs
    val supporting = if (average != null) {
        stringResource(
            id = R.string.reaction_result_supporting,
            stats.bestMs ?: 0,
            stats.attempts,
        )
    } else {
        stringResource(id = R.string.reaction_ready_hint)
    }
    val copyText = if (average != null) {
        buildString {
            appendLine(stringResource(id = R.string.health_reaction_title))
            appendLine(stringResource(id = R.string.reaction_result_label) + ": $average ms")
            appendLine(stringResource(id = R.string.reaction_best_copy, stats.bestMs ?: 0))
            appendLine(stringResource(id = R.string.reaction_attempts_copy, stats.attempts))
        }.trim()
    } else {
        ""
    }

    AsvTaskScaffold(
        toolId = ToolId.HEALTH,
        title = stringResource(id = R.string.health_reaction_title),
        onBack = onBack,
        modifier = modifier,
        favoriteKey = hubToolKey(ToolId.HEALTH, R.string.health_reaction_title),
        bottomPanel = {
            AsvResultPanel(
                label = stringResource(id = R.string.reaction_result_label),
                value = average?.toString().orEmpty(),
                unit = stringResource(id = R.string.reaction_ms_unit),
                supporting = supporting,
                accent = accent,
                copyText = copyText,
                onClear = {
                    attempts.clear()
                    tooSoon = false
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(horizontal = Spacing.lg, vertical = Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Text(
                text = stringResource(id = R.string.reaction_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            when (phase) {
                ReactionPhase.IDLE -> {
                    Button(
                        onClick = { startAttempt() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 120.dp),
                        shape = RoundedCornerShape(Radius.large),
                    ) {
                        Text(
                            text = stringResource(id = R.string.reaction_start),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (tooSoon) {
                        Text(
                            text = stringResource(id = R.string.reaction_too_soon),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    if (stats.lastMs != null) {
                        Text(
                            text = stringResource(id = R.string.reaction_attempt_result, stats.lastMs ?: 0),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                ReactionPhase.WAITING -> Surface(
                    onClick = {
                        phase = ReactionPhase.IDLE
                        tooSoon = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 220.dp),
                    shape = RoundedCornerShape(Radius.large),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(id = R.string.reaction_wait),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                    }
                }

                ReactionPhase.READY -> Surface(
                    onClick = { registerTap() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 220.dp),
                    shape = RoundedCornerShape(Radius.large),
                    color = accent,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(accent),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(id = R.string.reaction_now),
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = onPanelAccent(accent),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            if (attempts.isNotEmpty()) {
                val rating = when (stats.rating) {
                    ReactionRating.EXCELLENT -> R.string.reaction_rating_excellent
                    ReactionRating.GOOD -> R.string.reaction_rating_good
                    ReactionRating.AVERAGE -> R.string.reaction_rating_average
                    ReactionRating.SLOW -> R.string.reaction_rating_slow
                    null -> null
                }
                if (rating != null) {
                    Text(
                        text = stringResource(id = R.string.reaction_rating_label, stringResource(id = rating)),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                OutlinedButton(
                    onClick = {
                        attempts.clear()
                        tooSoon = false
                        phase = ReactionPhase.IDLE
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = stringResource(id = R.string.reaction_restart))
                }
            }
        }
    }
}
