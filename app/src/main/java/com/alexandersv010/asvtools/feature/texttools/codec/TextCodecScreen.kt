package com.alexandersv010.asvtools.feature.texttools.codec

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.SwapVert
import com.alexandersv010.asvtools.core.ui.components.Button
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.feature.texttools.ChoiceChips
import com.alexandersv010.asvtools.feature.texttools.ErrorText
import com.alexandersv010.asvtools.feature.texttools.MonospaceInput
import com.alexandersv010.asvtools.feature.texttools.OutputCard
import com.alexandersv010.asvtools.feature.texttools.SectionLabel
import com.alexandersv010.asvtools.feature.texttools.TextToolScaffold
import com.alexandersv010.asvtools.feature.texttools.ToolIntro

private data class CodecOutcome(val value: String = "", val error: String? = null)

/** Base64 estándar/URL-safe y URL de componentes/query, con intercambio. */
@Composable
fun TextCodecScreen(onBack: () -> Unit) {
    var kind by rememberSaveable { mutableStateOf(CodecKind.BASE64) }
    var direction by rememberSaveable { mutableStateOf(CodecDirection.ENCODE) }
    var variant by rememberSaveable { mutableStateOf(Base64Variant.STANDARD) }
    var padding by rememberSaveable { mutableStateOf(true) }
    var scope by rememberSaveable { mutableStateOf(UrlScope.COMPONENT) }
    var input by rememberSaveable { mutableStateOf("") }

    val outcome = remember(input, kind, direction, variant, padding, scope) {
        if (input.isEmpty()) {
            CodecOutcome()
        } else {
            try {
                val value = when (kind) {
                    CodecKind.BASE64 -> when (direction) {
                        CodecDirection.ENCODE -> TextCodec.base64Encode(input, variant, padding)
                        CodecDirection.DECODE -> TextCodec.base64Decode(input, variant)
                    }

                    CodecKind.URL -> when (direction) {
                        CodecDirection.ENCODE -> TextCodec.urlEncode(input, scope)
                        CodecDirection.DECODE -> TextCodec.urlDecode(input, scope)
                    }
                }
                CodecOutcome(value = value)
            } catch (error: TextCodecException) {
                CodecOutcome(error = error.message)
            } catch (error: Exception) {
                CodecOutcome(error = error.message ?: "No se pudo procesar la entrada.")
            }
        }
    }

    TextToolScaffold(
        title = stringResource(id = R.string.text_tools_codec_title),
        onBack = onBack,
    ) {
        ToolIntro(stringResource(id = R.string.text_tools_codec_intro))

        ChoiceChips(
            labels = listOf("Base64", "URL"),
            selectedIndex = kind.ordinal,
            onSelected = { index -> kind = CodecKind.entries[index] },
        )
        ChoiceChips(
            labels = listOf(
                stringResource(id = R.string.text_tools_encode),
                stringResource(id = R.string.text_tools_decode),
            ),
            selectedIndex = direction.ordinal,
            onSelected = { index -> direction = CodecDirection.entries[index] },
        )

        if (kind == CodecKind.BASE64) {
            SectionLabel(stringResource(id = R.string.text_tools_codec_alphabet))
            ChoiceChips(
                labels = listOf(
                    stringResource(id = R.string.text_tools_codec_standard),
                    stringResource(id = R.string.text_tools_codec_url_safe),
                ),
                selectedIndex = variant.ordinal,
                onSelected = { index -> variant = Base64Variant.entries[index] },
            )
            if (direction == CodecDirection.ENCODE) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(id = R.string.text_tools_codec_padding),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Switch(checked = padding, onCheckedChange = { padding = it })
                }
            }
        } else {
            SectionLabel(stringResource(id = R.string.text_tools_codec_scope))
            ChoiceChips(
                labels = listOf(
                    stringResource(id = R.string.text_tools_codec_component),
                    stringResource(id = R.string.text_tools_codec_query),
                ),
                selectedIndex = scope.ordinal,
                onSelected = { index -> scope = UrlScope.entries[index] },
            )
        }

        MonospaceInput(
            value = input,
            onValueChange = { input = it },
            label = stringResource(id = R.string.text_tools_codec_input),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    outcome.value.takeIf { it.isNotEmpty() }?.let { value ->
                        input = value
                        direction = when (direction) {
                            CodecDirection.ENCODE -> CodecDirection.DECODE
                            CodecDirection.DECODE -> CodecDirection.ENCODE
                        }
                    }
                },
                enabled = outcome.value.isNotEmpty(),
            ) {
                Icon(imageVector = Icons.Outlined.SwapVert, contentDescription = null)
                Text(
                    text = stringResource(id = R.string.text_tools_swap),
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
            Button(
                onClick = { input = "" },
                enabled = input.isNotEmpty(),
            ) {
                Text(text = stringResource(id = R.string.text_tools_clear))
            }
        }

        outcome.error?.let { message -> ErrorText(text = message) }

        OutputCard(
            title = stringResource(id = R.string.text_tools_codec_output),
            text = outcome.value,
        )
    }
}
