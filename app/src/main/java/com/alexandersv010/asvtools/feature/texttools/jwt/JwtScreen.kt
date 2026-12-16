package com.alexandersv010.asvtools.feature.texttools.jwt

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedCard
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
import com.alexandersv010.asvtools.feature.texttools.ErrorText
import com.alexandersv010.asvtools.feature.texttools.MonospaceInput
import com.alexandersv010.asvtools.feature.texttools.OutputCard
import com.alexandersv010.asvtools.feature.texttools.SectionLabel
import com.alexandersv010.asvtools.feature.texttools.TextToolScaffold
import com.alexandersv010.asvtools.feature.texttools.ToolIntro
import com.alexandersv010.asvtools.feature.texttools.WarningCard

/** Decodifica cabecera y payload de un JWT; nunca comprueba la firma. */
@Composable
fun JwtScreen(onBack: () -> Unit) {
    var token by rememberSaveable { mutableStateOf("") }

    val result = remember(token) {
        if (token.isBlank()) null else runCatching { JwtTools.decode(token) }
    }
    val decoded = result?.getOrNull()
    val error = result?.exceptionOrNull()?.message

    TextToolScaffold(
        title = stringResource(id = R.string.text_tools_jwt_title),
        onBack = onBack,
    ) {
        ToolIntro(stringResource(id = R.string.text_tools_jwt_intro))
        WarningCard(text = stringResource(id = R.string.text_tools_jwt_signature_warning))

        MonospaceInput(
            value = token,
            onValueChange = { token = it },
            label = stringResource(id = R.string.text_tools_jwt_input),
        )

        error?.let { message -> ErrorText(text = message) }

        decoded?.let { jwt ->
            OutputCard(
                title = stringResource(id = R.string.text_tools_jwt_header),
                text = jwt.header,
            )
            OutputCard(
                title = stringResource(id = R.string.text_tools_jwt_payload),
                text = jwt.payload,
            )

            SectionLabel(stringResource(id = R.string.text_tools_jwt_dates))
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp)) {
                    if (jwt.claims.isEmpty()) {
                        Text(
                            text = stringResource(id = R.string.text_tools_jwt_no_dates),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        jwt.claims.forEachIndexed { index, claim ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = claim.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    modifier = Modifier.weight(0.25f),
                                )
                                Column(modifier = Modifier.weight(0.75f)) {
                                    Text(
                                        text = claim.readable,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    Text(
                                        text = stringResource(
                                            id = R.string.text_tools_jwt_raw,
                                            claim.raw,
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            if (index != jwt.claims.lastIndex) {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                            }
                        }
                    }

                    if (jwt.expired != null) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        Text(
                            text = stringResource(
                                id = if (jwt.expired) {
                                    R.string.text_tools_jwt_expired
                                } else {
                                    R.string.text_tools_jwt_not_expired
                                },
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            color = if (jwt.expired) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                        )
                    }
                }
            }
        }
    }
}
