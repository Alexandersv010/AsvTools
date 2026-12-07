package com.alexandersv010.asvtools.feature.texttools.counter

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.feature.texttools.OutputCard
import com.alexandersv010.asvtools.feature.texttools.StatTile
import com.alexandersv010.asvtools.feature.texttools.TextToolScaffold
import com.alexandersv010.asvtools.feature.texttools.ToolIntro
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.Arrangement

/** Caracteres, palabras, líneas y tiempo de lectura en vivo. */
@Composable
fun TextCounterScreen(onBack: () -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val stats = remember(text) { TextStatsCounter.compute(text) }

    val readingTime = if (stats.readingSeconds == 0) {
        stringResource(id = R.string.text_tools_reading_empty)
    } else if (stats.readingSeconds < 60) {
        stringResource(id = R.string.text_tools_reading_under_min)
    } else {
        stringResource(
            id = R.string.text_tools_reading_time,
            stats.readingSeconds / 60,
            stats.readingSeconds % 60,
        )
    }

    val summary = buildString {
        appendLine("${stringResource(id = R.string.text_tools_counter_with_spaces)}: ${stats.charactersWithSpaces}")
        appendLine("${stringResource(id = R.string.text_tools_counter_without_spaces)}: ${stats.charactersWithoutSpaces}")
        appendLine("${stringResource(id = R.string.text_tools_counter_words)}: ${stats.words}")
        appendLine("${stringResource(id = R.string.text_tools_counter_lines)}: ${stats.lines}")
        append("${stringResource(id = R.string.text_tools_counter_reading)}: $readingTime")
    }

    TextToolScaffold(
        title = stringResource(id = R.string.text_tools_counter_title),
        onBack = onBack,
    ) {
        ToolIntro(stringResource(id = R.string.text_tools_counter_intro))

        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text(text = stringResource(id = R.string.text_tools_counter_input)) },
            modifier = Modifier.fillMaxWidth(),
            minLines = 8,
            maxLines = 20,
            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatTile(
                label = stringResource(id = R.string.text_tools_counter_with_spaces),
                value = stats.charactersWithSpaces.toString(),
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = stringResource(id = R.string.text_tools_counter_without_spaces),
                value = stats.charactersWithoutSpaces.toString(),
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            StatTile(
                label = stringResource(id = R.string.text_tools_counter_words),
                value = stats.words.toString(),
                modifier = Modifier.weight(1f),
            )
            StatTile(
                label = stringResource(id = R.string.text_tools_counter_lines),
                value = stats.lines.toString(),
                modifier = Modifier.weight(1f),
            )
        }
        StatTile(
            label = stringResource(id = R.string.text_tools_counter_reading),
            value = readingTime,
            modifier = Modifier.fillMaxWidth(),
        )

        OutputCard(
            title = stringResource(id = R.string.text_tools_counter_summary),
            text = summary,
        )
    }
}
