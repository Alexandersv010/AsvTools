package com.alexandersv010.asvtools.feature.texttools.uuid

import androidx.compose.foundation.layout.fillMaxWidth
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
                else -> 2
            },
            onSelected = { index -> count = when (index) {
                0 -> 1
                1 -> 5
                else -> 10
            } },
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
