package com.alexandersv010.asvtools.feature.texttools.password

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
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
import com.alexandersv010.asvtools.feature.texttools.ErrorText
import com.alexandersv010.asvtools.feature.texttools.OutputCard
import com.alexandersv010.asvtools.feature.texttools.SectionLabel
import com.alexandersv010.asvtools.feature.texttools.TextToolScaffold
import com.alexandersv010.asvtools.feature.texttools.ToolIntro
import com.alexandersv010.asvtools.feature.texttools.ToolSlider
import kotlin.math.roundToInt

private enum class PasswordMode { PASSWORD, PASSPHRASE }

/** Contraseñas y frases con SecureRandom, entropía y fortaleza. */
@Composable
fun PasswordScreen(onBack: () -> Unit) {
    var mode by rememberSaveable { mutableStateOf(PasswordMode.PASSWORD) }
    var length by rememberSaveable { mutableStateOf(20) }
    var uppercase by rememberSaveable { mutableStateOf(true) }
    var lowercase by rememberSaveable { mutableStateOf(true) }
    var digits by rememberSaveable { mutableStateOf(true) }
    var symbols by rememberSaveable { mutableStateOf(true) }
    var excludeAmbiguous by rememberSaveable { mutableStateOf(false) }
    var wordCount by rememberSaveable { mutableStateOf(4) }
    var seed by rememberSaveable { mutableStateOf(0) }

    val options = PasswordOptions(
        length = length,
        uppercase = uppercase,
        lowercase = lowercase,
        digits = digits,
        symbols = symbols,
        excludeAmbiguous = excludeAmbiguous,
    )
    val password = remember(
        seed,
        mode,
        length,
        uppercase,
        lowercase,
        digits,
        symbols,
        excludeAmbiguous,
        wordCount,
    ) {
        when (mode) {
            PasswordMode.PASSWORD -> PasswordTools.generate(options)
            PasswordMode.PASSPHRASE -> PasswordTools.passphrase(wordCount)
        }
    }
    val bits = when (mode) {
        PasswordMode.PASSWORD -> PasswordTools.entropyBits(options)
        PasswordMode.PASSPHRASE -> PasswordTools.passphraseEntropyBits(wordCount)
    }
    val strengthRes = when {
        bits < 40 -> R.string.text_tools_strength_weak
        bits < 60 -> R.string.text_tools_strength_fair
        bits < 80 -> R.string.text_tools_strength_strong
        else -> R.string.text_tools_strength_very_strong
    }

    TextToolScaffold(
        title = stringResource(id = R.string.text_tools_password_title),
        onBack = onBack,
    ) {
        ToolIntro(stringResource(id = R.string.text_tools_password_intro))

        ChoiceChips(
            labels = listOf(
                stringResource(id = R.string.text_tools_password_mode_password),
                stringResource(id = R.string.text_tools_password_mode_phrase),
            ),
            selectedIndex = mode.ordinal,
            onSelected = { index -> mode = PasswordMode.entries[index] },
        )

        if (mode == PasswordMode.PASSWORD) {
            ToolSlider(
                label = stringResource(id = R.string.text_tools_password_length),
                value = length,
                valueRange = PasswordTools.MIN_LENGTH..PasswordTools.MAX_LENGTH,
                onValueChange = { length = it },
            )

            SectionLabel(stringResource(id = R.string.text_tools_password_sets))
            ToggleRow(
                label = stringResource(id = R.string.text_tools_password_uppercase),
                checked = uppercase,
                onCheckedChange = { uppercase = it },
            )
            ToggleRow(
                label = stringResource(id = R.string.text_tools_password_lowercase),
                checked = lowercase,
                onCheckedChange = { lowercase = it },
            )
            ToggleRow(
                label = stringResource(id = R.string.text_tools_password_digits),
                checked = digits,
                onCheckedChange = { digits = it },
            )
            ToggleRow(
                label = stringResource(id = R.string.text_tools_password_symbols),
                checked = symbols,
                onCheckedChange = { symbols = it },
            )
            ToggleRow(
                label = stringResource(id = R.string.text_tools_password_exclude_ambiguous),
                checked = excludeAmbiguous,
                onCheckedChange = { excludeAmbiguous = it },
            )
        } else {
            ToolSlider(
                label = stringResource(id = R.string.text_tools_password_words),
                value = wordCount,
                valueRange = PasswordTools.MIN_WORDS..PasswordTools.MAX_WORDS,
                onValueChange = { wordCount = it },
            )
        }

        if (password.isEmpty()) {
            ErrorText(text = stringResource(id = R.string.text_tools_password_no_sets))
        }

        OutputCard(
            title = stringResource(id = R.string.text_tools_password_result),
            text = password,
        )

        if (password.isNotEmpty()) {
            Text(
                text = stringResource(
                    id = R.string.text_tools_strength_value,
                    stringResource(id = strengthRes),
                    bits.roundToInt(),
                ),
                style = MaterialTheme.typography.bodyMedium,
            )
            LinearProgressIndicator(
                progress = { (bits / 128.0).toFloat().coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth(),
            )
        }

        OutlinedButton(
            onClick = { seed += 1 },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = stringResource(id = R.string.text_tools_generate_another))
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
