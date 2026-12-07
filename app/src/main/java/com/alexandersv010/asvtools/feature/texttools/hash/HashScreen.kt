package com.alexandersv010.asvtools.feature.texttools.hash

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
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.feature.texttools.ChoiceChips
import com.alexandersv010.asvtools.feature.texttools.MonospaceInput
import com.alexandersv010.asvtools.feature.texttools.OutputCard
import com.alexandersv010.asvtools.feature.texttools.SectionLabel
import com.alexandersv010.asvtools.feature.texttools.TextToolScaffold
import com.alexandersv010.asvtools.feature.texttools.ToolIntro

/** MD5, SHA-1, SHA-256, SHA-512 y HMAC-SHA256 sobre UTF-8. */
@Composable
fun HashScreen(onBack: () -> Unit) {
    var input by rememberSaveable { mutableStateOf("") }
    var algorithm by rememberSaveable { mutableStateOf(HashAlgorithm.SHA256) }
    var format by rememberSaveable { mutableStateOf(HashFormat.HEX) }
    var hmacKey by rememberSaveable { mutableStateOf("") }

    val digest = remember(input, algorithm, format) {
        HashTools.digest(algorithm, input, format)
    }
    val hmac = remember(input, hmacKey, format) {
        HashTools.hmacSha256(hmacKey, input, format)
    }

    TextToolScaffold(
        title = stringResource(id = R.string.text_tools_hash_title),
        onBack = onBack,
    ) {
        ToolIntro(stringResource(id = R.string.text_tools_hash_intro))

        MonospaceInput(
            value = input,
            onValueChange = { input = it },
            label = stringResource(id = R.string.text_tools_hash_input),
        )

        SectionLabel(stringResource(id = R.string.text_tools_hash_algorithm))
        ChoiceChips(
            labels = listOf("MD5", "SHA-1", "SHA-256", "SHA-512"),
            selectedIndex = algorithm.ordinal,
            onSelected = { index -> algorithm = HashAlgorithm.entries[index] },
        )

        SectionLabel(stringResource(id = R.string.text_tools_hash_format))
        ChoiceChips(
            labels = listOf(
                stringResource(id = R.string.text_tools_hex),
                stringResource(id = R.string.text_tools_base64),
            ),
            selectedIndex = format.ordinal,
            onSelected = { index -> format = HashFormat.entries[index] },
        )

        OutputCard(
            title = when (algorithm) {
                HashAlgorithm.MD5 -> "MD5"
                HashAlgorithm.SHA1 -> "SHA-1"
                HashAlgorithm.SHA256 -> "SHA-256"
                HashAlgorithm.SHA512 -> "SHA-512"
            },
            text = digest,
        )

        SectionLabel("HMAC-SHA256")
        OutlinedTextField(
            value = hmacKey,
            onValueChange = { hmacKey = it },
            label = { Text(text = stringResource(id = R.string.text_tools_hmac_key)) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
        )
        Text(
            text = stringResource(id = R.string.text_tools_hmac_hint),
            style = androidx.compose.material3.MaterialTheme.typography.bodySmall,
            color = androidx.compose.material3.MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (hmac != null) {
            OutputCard(title = "HMAC-SHA256", text = hmac)
        }
    }
}
