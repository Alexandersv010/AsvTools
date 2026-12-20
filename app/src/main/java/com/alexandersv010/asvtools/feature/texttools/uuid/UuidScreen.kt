package com.alexandersv010.asvtools.feature.texttools.uuid

import androidx.compose.foundation.layout.fillMaxWidth
import com.alexandersv010.asvtools.core.ui.components.FreeValueField
import com.alexandersv010.asvtools.core.ui.components.FreeValueRules
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.feature.texttools.ChoiceChips
import com.alexandersv010.asvtools.feature.texttools.OutputCard
import com.alexandersv010.asvtools.feature.texttools.TextToolScaffold
import com.alexandersv010.asvtools.feature.texttools.ToolIntro
import java.util.UUID

/** UUID v4, uno o varios, con copia conjunta. */
@Composable
fun UuidScreen(onBack: () -> Unit) {
    var count by rememberSaveable { mutableStateOf(1) }
    var countText by rememberSaveable { mutableStateOf("1") }
    var seed by rememberSaveable { mutableStateOf(0) }

    val uuids = remember(seed, count) {
        List(count) { UUID.randomUUID().toString() }
    }

    TextToolScaffold(
        title = stringResource(id = R.string.text_tools_uuid_title),
        onBack = onBack,
    ) {
        ToolIntro(stringResource(id = R.string.text_tools_uuid_intro))

        ChoiceChips(
            labels = listOf("1", "5", "10"),
            selectedIndex = when (count) {
                1 -> 0
                5 -> 1
                10 -> 2
                else -> -1
            },
            onSelected = { index ->
                count = when (index) {
                    0 -> 1
                    1 -> 5
                    else -> 10
                }
                countText = count.toString()
            },
        )
        FreeValueField(
            value = countText,
            onValueChange = { text ->
                countText = text
                FreeValueRules.parseInteger(text, 1, 100)?.let { count = it }
            },
            label = stringResource(id = R.string.free_uuid_count_label),
            errorText = if (
                countText.isNotBlank() && FreeValueRules.parseInteger(countText, 1, 100) == null
            ) {
                stringResource(id = R.string.free_value_integer_range, 1, 100)
            } else {
                null
            },
        )

        OutputCard(
            title = stringResource(id = R.string.text_tools_uuid_output),
            text = uuids.joinToString("\n"),
        )

        OutlinedButton(
            onClick = { seed += 1 },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(id = R.string.text_tools_generate_another))
        }
    }
}
