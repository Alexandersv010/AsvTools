package com.alexandersv010.asvtools.feature.security

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentPaste
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupCard
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupTitle
import com.alexandersv010.asvtools.core.ui.components.SettingsHint

/**
 * Analizar enlace.
 *
 * El análisis local funciona sin red y no abre el enlace. La reputación es
 * opcional: se activa en los ajustes y se consulta solo al pulsar el botón.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinkScreen(
    uiState: LinkUiState,
    onBack: () -> Unit,
    onUrlChange: (String) -> Unit,
    onAnalyze: () -> Unit,
    onCheckReputation: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    val report = uiState.report

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.link_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = Spacing.lg,
                top = Spacing.sm,
                end = Spacing.lg,
                bottom = Spacing.xl,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        ) {
            item(key = "link-hint") {
                SettingsHint(text = stringResource(id = R.string.link_hint))
            }

            item(key = "link-field") {
                Column {
                    OutlinedTextField(
                        value = uiState.url,
                        onValueChange = onUrlChange,
                        singleLine = true,
                        label = { Text(stringResource(id = R.string.link_field)) },
                        trailingIcon = {
                            IconButton(
                                onClick = {
                                    clipboard.getText()?.text?.let { text -> onUrlChange(text) }
                                },
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentPaste,
                                    contentDescription = stringResource(id = R.string.link_paste),
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(Spacing.sm))
                    Button(
                        onClick = onAnalyze,
                        enabled = uiState.url.isNotBlank(),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(stringResource(id = R.string.link_analyze))
                    }
                }
            }

            if (report == null) {
                item(key = "link-empty") {
                    SettingsHint(text = stringResource(id = R.string.link_empty))
                }
            } else {
                item(key = "link-result") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(Spacing.lg)) {
                            Text(
                                text = stringResource(
                                    id = R.string.link_score,
                                    report.score,
                                    riskLevelText(report.level),
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                color = riskColor(report.level),
                            )
                            report.host?.let { host ->
                                Text(
                                    text = host,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontFamily = FontFamily.Monospace,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Spacer(modifier = Modifier.height(Spacing.sm))
                            RiskBar(score = report.score, level = report.level)
                        }
                    }
                }

                item(key = "link-findings") {
                    SettingsGroupTitle(
                        stringResource(id = R.string.link_findings, report.findings.size),
                    )
                    if (report.findings.isEmpty()) {
                        SettingsGroupCard {
                            SettingsHint(text = stringResource(id = R.string.link_no_findings))
                        }
                    } else {
                        SettingsGroupCard {
                            report.findings.forEach { finding ->
                                Column(
                                    modifier = Modifier.padding(
                                        horizontal = Spacing.lg,
                                        vertical = Spacing.xs,
                                    ),
                                ) {
                                    Text(
                                        text = finding.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                    Text(
                                        text = severityText(finding.issue.severity),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = severityColor(finding.issue.severity),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "link-reputation") {
                SettingsGroupTitle(stringResource(id = R.string.link_reputation))
                SettingsGroupCard {
                    if (!uiState.reputationEnabled) {
                        SettingsHint(
                            text = stringResource(id = R.string.link_reputation_off),
                        )
                    } else {
                        TextButton(
                            onClick = onCheckReputation,
                            enabled = report != null && !uiState.checkingReputation,
                            modifier = Modifier.padding(horizontal = Spacing.sm),
                        ) {
                            Text(
                                stringResource(
                                    id = if (uiState.checkingReputation) {
                                        R.string.link_checking
                                    } else {
                                        R.string.link_check_reputation
                                    },
                                ),
                            )
                        }
                        reputationText(uiState.reputation)?.let { text ->
                            SettingsHint(text = text)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun severityText(severity: LinkSeverity): String = when (severity) {
    LinkSeverity.INFO -> stringResource(id = R.string.link_severity_info)
    LinkSeverity.WARNING -> stringResource(id = R.string.link_severity_warning)
    LinkSeverity.HIGH -> stringResource(id = R.string.link_severity_high)
}

@Composable
internal fun severityColor(severity: LinkSeverity) = when (severity) {
    LinkSeverity.INFO -> MaterialTheme.colorScheme.onSurfaceVariant
    LinkSeverity.WARNING -> MaterialTheme.colorScheme.tertiary
    LinkSeverity.HIGH -> MaterialTheme.colorScheme.error
}

/** Texto de la consulta de reputación, o null si todavía no hay respuesta. */
@Composable
internal fun reputationText(outcome: ReputationOutcome?): String? {
    if (outcome == null) return null
    return when {
        outcome.limited -> stringResource(
            id = R.string.link_reputation_limited,
            REPUTATION_PER_MINUTE,
            REPUTATION_PER_DAY,
        )

        outcome.failed -> stringResource(id = R.string.link_reputation_failed)
        outcome.malicious -> stringResource(
            id = R.string.link_reputation_bad,
            outcome.source ?: "la lista",
        )

        outcome.flagged > 0 -> stringResource(
            id = R.string.link_reputation_vt,
            outcome.flagged,
            outcome.total,
            outcome.date ?: stringResource(id = R.string.link_no_date),
        )

        outcome.total > 0 -> stringResource(
            id = R.string.link_reputation_vt_clean,
            outcome.total,
            outcome.date ?: stringResource(id = R.string.link_no_date),
        )

        else -> stringResource(id = R.string.link_reputation_none)
    }
}
