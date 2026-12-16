package com.alexandersv010.asvtools.feature.texttools.lorem

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.feature.texttools.ChoiceChips
import com.alexandersv010.asvtools.feature.texttools.OutputCard
import com.alexandersv010.asvtools.feature.texttools.TextToolScaffold
import com.alexandersv010.asvtools.feature.texttools.ToolIntro
import com.alexandersv010.asvtools.feature.texttools.ToolSlider

/** Lorem ipsum configurable por párrafos, frases o palabras. */
@Composable
fun LoremScreen(onBack: () -> Unit) {
    var unit by rememberSaveable { mutableStateOf(LoremUnit.PARAGRAPHS) }
    var count by rememberSaveable { mutableStateOf(3) }
    var startClassic by rememberSaveable { mutableStateOf(true) }
    var seed by rememberSaveable { mutableStateOf(0) }

    val text = remember(seed, unit, count, startClassic) {
        LoremIpsum.generate(unit, count, startClassic)
    }

    TextToolScaffold(
        title = stringResource(id = R.string.text_tools_lorem_title),
        onBack = onBack,
    ) {
        ToolIntro(stringResource(id = R.string.text_tools_lorem_intro))

        ChoiceChips(
            labels = listOf(
                stringResource(id = R.string.text_tools_lorem_paragraphs),
                stringResource(id = R.string.text_tools_lorem_sentences),
                stringResource(id = R.string.text_tools_lorem_words),
            ),
            selectedIndex = unit.ordinal,
            onSelected = { index ->
                val next = LoremUnit.entries[index]
                count = count.coerceIn(LoremIpsum.minFor(next), LoremIpsum.maxFor(next))
                unit = next
            },
        )

        ToolSlider(
            label = stringResource(id = R.string.text_tools_lorem_count),
            value = count,
            valueRange = LoremIpsum.minFor(unit)..LoremIpsum.maxFor(unit),
            onValueChange = { count = it },
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(id = R.string.text_tools_lorem_start_classic),
                style = MaterialTheme.typography.bodyMedium,
            )
            Switch(checked = startClassic, onCheckedChange = { startClassic = it })
        }

        OutputCard(
            title = stringResource(id = R.string.text_tools_lorem_output),
            text = text,
        )

        OutlinedButton(
            onClick = { seed += 1 },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(id = R.string.text_tools_generate_another))
        }
    }
}
