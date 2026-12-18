package com.alexandersv010.asvtools.feature.texttools.converter

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AssistChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.ui.components.AsvCopyShareRow
import com.alexandersv010.asvtools.core.ui.components.AsvResultCard
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.feature.texttools.SectionLabel
import com.alexandersv010.asvtools.feature.texttools.TextToolScaffold
import com.alexandersv010.asvtools.feature.texttools.ToolIntro

/** Conversor de texto: mayúsculas, minúsculas, título, oración y más. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TextConverterScreen(onBack: () -> Unit) {
    var input by rememberSaveable { mutableStateOf("") }
    var result by rememberSaveable { mutableStateOf("") }
    val context = LocalContext.current
    val shareTitle = stringResource(id = R.string.text_tools_converter_share_chooser)

    TextToolScaffold(
        title = stringResource(id = R.string.text_tools_converter_title),
        onBack = onBack,
    ) {
        ToolIntro(stringResource(id = R.string.text_tools_converter_intro))

        OutlinedTextField(
            value = input,
            onValueChange = { value ->
                input = value
                result = ""
            },
            label = { Text(text = stringResource(id = R.string.text_tools_converter_input)) },
            modifier = Modifier.fillMaxWidth(),
            minLines = 6,
            maxLines = 14,
            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
        )

        SectionLabel(stringResource(id = R.string.text_tools_converter_actions))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TextConversion.entries.forEach { conversion ->
                val label = stringResource(id = conversionLabelRes(conversion))
                AssistChip(
                    onClick = {
                        val base = result.ifEmpty { input }
                        result = TextConverter.convert(base, conversion)
                    },
                    enabled = input.isNotEmpty() || result.isNotEmpty(),
                    label = { Text(text = label) },
                )
            }
        }

        OutlinedButton(
            onClick = {
                input = ""
                result = ""
            },
            enabled = input.isNotEmpty() || result.isNotEmpty(),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(id = R.string.text_tools_clear))
        }

        AsvResultCard(title = stringResource(id = R.string.text_tools_converter_output)) {
            OutlinedTextField(
                value = result,
                onValueChange = { value -> result = value },
                placeholder = { Text(text = stringResource(id = R.string.text_tools_output_empty)) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 5,
                maxLines = 12,
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
            )
            AsvCopyShareRow(
                text = result,
                onShare = {
                    shareText(context, result, shareTitle)
                },
            )
        }
    }
}

private fun conversionLabelRes(conversion: TextConversion): Int = when (conversion) {
    TextConversion.UPPERCASE -> R.string.text_tools_converter_uppercase
    TextConversion.LOWERCASE -> R.string.text_tools_converter_lowercase
    TextConversion.TITLE_CASE -> R.string.text_tools_converter_title_case
    TextConversion.SENTENCE_CASE -> R.string.text_tools_converter_sentence_case
    TextConversion.ALTERNATING_CASE -> R.string.text_tools_converter_alternating
    TextConversion.REVERSE -> R.string.text_tools_converter_reverse
    TextConversion.COLLAPSE_SPACES -> R.string.text_tools_converter_collapse_spaces
    TextConversion.REMOVE_ACCENTS -> R.string.text_tools_converter_remove_accents
}

private fun shareText(context: Context, text: String, chooserTitle: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching {
        context.startActivity(Intent.createChooser(send, chooserTitle))
    }
}
