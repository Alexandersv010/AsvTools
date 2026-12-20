package com.alexandersv010.asvtools.feature.texttools.json

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.FreeValueField
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.feature.texttools.ChoiceChips
import com.alexandersv010.asvtools.feature.texttools.MonospaceInput
import com.alexandersv010.asvtools.feature.texttools.OutputCard
import com.alexandersv010.asvtools.feature.texttools.SectionLabel
import com.alexandersv010.asvtools.feature.texttools.TextToolScaffold
import com.alexandersv010.asvtools.feature.texttools.ToolIntro

/** Formatea, minifica y valida JSON con la posición del error. */
@Composable
fun JsonScreen(onBack: () -> Unit) {
    var input by rememberSaveable { mutableStateOf("") }
    var indent by rememberSaveable { mutableStateOf(2) }
    var indentText by rememberSaveable { mutableStateOf("2") }
    var output by rememberSaveable { mutableStateOf("") }
    var message by rememberSaveable { mutableStateOf<String?>(null) }
    var messageIsError by rememberSaveable { mutableStateOf(false) }

    fun apply(action: (String) -> String, success: String) {
        val error = JsonTools.validate(input)
        if (error != null) {
            message = error
            messageIsError = true
            return
        }
        output = runCatching { action(input) }.getOrElse { failure ->
            message = failure.message ?: "No se pudo procesar el JSON."
            messageIsError = true
            return
        }
        message = success
        messageIsError = false
    }

    TextToolScaffold(
        title = stringResource(id = R.string.text_tools_json_title),
        onBack = onBack,
    ) {
        ToolIntro(stringResource(id = R.string.text_tools_json_intro))

        MonospaceInput(
            value = input,
            onValueChange = {
                input = it
                message = null
            },
            label = stringResource(id = R.string.text_tools_json_input),
            minLines = 8,
            maxLines = 18,
        )

        SectionLabel(stringResource(id = R.string.text_tools_json_indent))
        ChoiceChips(
            labels = listOf("2", "4"),
            selectedIndex = when (indent) {
                2 -> 0
                4 -> 1
                else -> -1
            },
            onSelected = { index ->
                indent = if (index == 0) 2 else 4
                indentText = indent.toString()
            },
        )
        FreeValueField(
            value = indentText,
            onValueChange = { text ->
                indentText = text
                JsonTools.parseIndent(text)?.let { indent = it }
            },
            label = stringResource(id = R.string.free_json_indent_label),
            errorText = if (
                indentText.isNotBlank() && JsonTools.parseIndent(indentText) == null
            ) {
                stringResource(
                    id = R.string.free_value_integer_range,
                    JsonTools.MIN_INDENT,
                    JsonTools.MAX_INDENT,
                )
            } else {
                null
            },
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    apply(
                        action = { json ->
                            JsonTools.pretty(json, JsonTools.parseIndent(indentText) ?: indent)
                        },
                        success = "JSON formateado.",
                    )
                },
                enabled = input.isNotBlank() && JsonTools.parseIndent(indentText) != null,
            ) {
                Text(text = stringResource(id = R.string.text_tools_json_format))
            }
            OutlinedButton(
                onClick = {
                    apply(
                        action = { json -> JsonTools.minify(json) },
                        success = "JSON minificado.",
                    )
                },
                enabled = input.isNotBlank(),
            ) {
                Text(text = stringResource(id = R.string.text_tools_json_minify))
            }
            TextButton(
                onClick = {
                    val error = JsonTools.validate(input)
                    message = error ?: "JSON válido."
                    messageIsError = error != null
                },
                enabled = input.isNotBlank(),
            ) {
                Text(text = stringResource(id = R.string.text_tools_json_validate))
            }
        }

        message?.let { text ->
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = if (messageIsError) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                },
            )
        }

        OutputCard(
            title = stringResource(id = R.string.text_tools_json_output),
            text = output,
        )
    }
}
