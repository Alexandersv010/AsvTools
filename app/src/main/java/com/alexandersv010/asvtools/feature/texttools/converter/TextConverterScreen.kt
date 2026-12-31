package com.alexandersv010.asvtools.feature.texttools.converter

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.core.ui.components.AsvModeChips
import com.alexandersv010.asvtools.core.ui.components.AsvOptionsCard
import com.alexandersv010.asvtools.core.ui.components.AsvPanelActions
import com.alexandersv010.asvtools.core.ui.components.AsvPanelCard
import com.alexandersv010.asvtools.core.ui.components.AsvPanelDivider
import com.alexandersv010.asvtools.core.ui.components.AsvPanelLabel
import com.alexandersv010.asvtools.core.ui.components.AsvPanelScaffold
import com.alexandersv010.asvtools.core.ui.components.AsvResultPanel
import com.alexandersv010.asvtools.core.ui.components.AsvSwitchRow
import com.alexandersv010.asvtools.core.ui.components.hubToolKey
import com.alexandersv010.asvtools.core.ui.components.panelAccent

private val converterChipModes = listOf(
    TextConversion.UPPERCASE,
    TextConversion.LOWERCASE,
    TextConversion.TITLE_CASE,
    TextConversion.SENTENCE_CASE,
    TextConversion.ALTERNATING_CASE,
    TextConversion.REVERSE,
)

/** Conversor de texto: un panel único con chips de modo y opciones. */
@Composable
fun TextConverterScreen(
    onBack: () -> Unit,
    onOpenSettings: () -> Unit = {},
) {
    var input by rememberSaveable { mutableStateOf("") }
    var result by rememberSaveable { mutableStateOf("") }
    var activeIndex by rememberSaveable { mutableIntStateOf(-1) }
    var stripAccents by rememberSaveable { mutableStateOf(false) }
    var collapseExtraSpaces by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val shareTitle = stringResource(id = R.string.text_tools_converter_share_chooser)
    val accent = panelAccent(ToolId.TEXT_TOOLS)
    val inputFocus = remember { FocusRequester() }

    AsvPanelScaffold(
        toolId = ToolId.TEXT_TOOLS,
        title = stringResource(id = R.string.text_tools_converter_title),
        onBack = onBack,
        onOpenSettings = onOpenSettings,
        favoriteKey = hubToolKey(ToolId.TEXT_TOOLS, R.string.text_tools_converter_title),
        bottomPanel = {
            AsvResultPanel(
                label = stringResource(id = R.string.panel_result),
                value = result,
                accent = accent,
                copyText = result,
                onClear = {
                    input = ""
                    result = ""
                    activeIndex = -1
                    stripAccents = false
                    collapseExtraSpaces = false
                },
                onShare = {
                    shareText(context, result, shareTitle)
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            AsvModeChips(
                labels = converterChipModes.map { mode ->
                    stringResource(id = conversionLabelRes(mode))
                },
                selectedIndex = activeIndex,
                accent = accent,
                enabled = input.isNotEmpty() || result.isNotEmpty(),
                onSelected = { index ->
                    val conversion = converterChipModes[index]
                    val base = result.ifEmpty { input }
                    result = TextConverter.applyOptions(
                        text = TextConverter.convert(base, conversion),
                        stripAccents = stripAccents,
                        collapseSpaces = collapseExtraSpaces,
                    )
                    activeIndex = index
                },
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AsvPanelCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AsvPanelLabel(
                            text = stringResource(id = R.string.panel_input),
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = { inputFocus.requestFocus() },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = stringResource(id = R.string.panel_edit_input),
                                tint = accent,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    BasicTextField(
                        value = input,
                        onValueChange = { value ->
                            input = value
                            result = ""
                            activeIndex = -1
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 28.dp)
                            .focusRequester(inputFocus),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(accent),
                        decorationBox = { inner ->
                            Box {
                                if (input.isEmpty()) {
                                    Text(
                                        text = stringResource(
                                            id = R.string.text_tools_converter_input,
                                        ),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                inner()
                            }
                        },
                    )
                    AsvPanelDivider()
                    AsvPanelLabel(
                        text = stringResource(id = R.string.panel_result),
                        accent = accent,
                    )
                    BasicTextField(
                        value = result,
                        onValueChange = { value -> result = value },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 76.dp),
                        textStyle = MaterialTheme.typography.titleLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold,
                        ),
                        cursorBrush = SolidColor(accent),
                        decorationBox = { inner ->
                            Box {
                                if (result.isEmpty()) {
                                    Text(
                                        text = stringResource(id = R.string.text_tools_output_empty),
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                inner()
                            }
                        },
                    )
                }

                AsvOptionsCard {
                    AsvSwitchRow(
                        label = stringResource(id = R.string.text_tools_converter_remove_accents),
                        checked = stripAccents,
                        onCheckedChange = { checked ->
                            stripAccents = checked
                            if (checked) {
                                val base = result.ifEmpty { input }
                                if (base.isNotEmpty()) {
                                    result = TextConverter.applyOptions(
                                        text = base,
                                        stripAccents = true,
                                        collapseSpaces = collapseExtraSpaces,
                                    )
                                }
                            }
                        },
                        accent = accent,
                    )
                    AsvSwitchRow(
                        label = stringResource(
                            id = R.string.text_tools_converter_remove_extra_spaces,
                        ),
                        checked = collapseExtraSpaces,
                        onCheckedChange = { checked ->
                            collapseExtraSpaces = checked
                            if (checked) {
                                val base = result.ifEmpty { input }
                                if (base.isNotEmpty()) {
                                    result = TextConverter.applyOptions(
                                        text = base,
                                        stripAccents = stripAccents,
                                        collapseSpaces = true,
                                    )
                                }
                            }
                        },
                        accent = accent,
                    )
                }
            }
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
