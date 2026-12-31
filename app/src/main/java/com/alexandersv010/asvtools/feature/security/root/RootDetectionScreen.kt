package com.alexandersv010.asvtools.feature.security.root

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.theme.warningColor
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupCard
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupTitle
import com.alexandersv010.asvtools.core.ui.components.SettingsHint
import com.alexandersv010.asvtools.core.ui.components.TopAppBar

/**
 * Detección de root.
 *
 * Muestra si hay señales de root, el gestor probable, las pruebas encontradas
 * (paquetes, rutas y `su -v`) y una explicación en lenguaje llano de lo que
 * implica. La detección no es infalible: un root oculto puede no aparecer.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RootDetectionScreen(
    uiState: RootDetectionUiState,
    onBack: () -> Unit,
    onCheckAgain: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.root_title)) },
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
            item(key = "root-hint") {
                SettingsHint(text = stringResource(id = R.string.root_intro))
            }

            if (uiState.checking) {
                item(key = "root-checking") {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(Spacing.lg),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(Spacing.md))
                            Text(
                                text = stringResource(id = R.string.root_checking),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
            }

            val report = uiState.report
            if (!uiState.checking && report != null) {
                item(key = "root-verdict") {
                    RootVerdictCard(report = report)
                }

                item(key = "root-evidence") {
                    SettingsGroupTitle(stringResource(id = R.string.root_evidence_title))
                    SettingsGroupCard {
                        Column(modifier = Modifier.padding(Spacing.lg)) {
                            EvidenceBlock(
                                title = stringResource(id = R.string.root_packages_title),
                                value = if (report.foundPackages.isEmpty()) {
                                    stringResource(id = R.string.root_none_found)
                                } else {
                                    report.foundPackages.joinToString("\n")
                                },
                                found = report.foundPackages.isNotEmpty(),
                            )
                            EvidenceBlock(
                                title = stringResource(id = R.string.root_paths_title),
                                value = if (report.foundPaths.isEmpty()) {
                                    stringResource(id = R.string.root_none_found)
                                } else {
                                    report.foundPaths.joinToString("\n")
                                },
                                found = report.foundPaths.isNotEmpty(),
                                monospace = true,
                            )
                            EvidenceBlock(
                                title = stringResource(id = R.string.root_su_title),
                                value = when {
                                    report.suVersionOutput != null -> report.suVersionOutput
                                    report.suVersionTimedOut ->
                                        stringResource(id = R.string.root_su_timeout)
                                    report.suBinaryFound ->
                                        stringResource(id = R.string.root_su_no_output)
                                    else -> stringResource(id = R.string.root_su_missing)
                                },
                                found = report.suVersionOutput != null,
                                monospace = report.suVersionOutput != null,
                            )
                            EvidenceBlock(
                                title = stringResource(id = R.string.root_system_tags_title),
                                value = report.systemTags?.takeIf { it.isNotBlank() }
                                    ?: stringResource(id = R.string.root_unknown_value),
                                found = RootRules.isTestKeys(report.systemTags),
                            )
                            Text(
                                text = stringResource(
                                    id = R.string.root_checked_summary,
                                    report.checkedPackages,
                                    report.checkedPaths,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            if (!uiState.checking && report == null) {
                item(key = "root-failed") {
                    Text(
                        text = stringResource(id = R.string.root_failed),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }

            item(key = "root-again") {
                Button(
                    onClick = onCheckAgain,
                    enabled = !uiState.checking,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(id = R.string.root_check_again))
                }
            }

            item(key = "root-explain-title") {
                SettingsGroupTitle(stringResource(id = R.string.root_explain_title))
            }
            item(key = "root-explain-what") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(Spacing.lg)) {
                        Text(
                            text = stringResource(id = R.string.root_explain_what_title),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Spacer(modifier = Modifier.height(Spacing.xs))
                        Text(
                            text = stringResource(id = R.string.root_explain_what_body),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
            item(key = "root-explain-risks") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(Spacing.lg)) {
                        Text(
                            text = stringResource(id = R.string.root_explain_risks_title),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Spacer(modifier = Modifier.height(Spacing.xs))
                        Text(
                            text = stringResource(id = R.string.root_explain_risks_body),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
            item(key = "root-explain-hidden") {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(Spacing.lg)) {
                        Text(
                            text = stringResource(id = R.string.root_explain_hidden_title),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Spacer(modifier = Modifier.height(Spacing.xs))
                        Text(
                            text = stringResource(id = R.string.root_explain_hidden_body),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RootVerdictCard(report: RootReport) {
    val assessment = report.assessment
    val (titleRes, hintRes, color) = when (assessment.verdict) {
        RootVerdict.LIKELY_ROOTED -> Triple(
            R.string.root_verdict_likely,
            R.string.root_verdict_likely_hint,
            MaterialTheme.colorScheme.error,
        )
        RootVerdict.POSSIBLE -> Triple(
            R.string.root_verdict_possible,
            R.string.root_verdict_possible_hint,
            warningColor(),
        )
        RootVerdict.NO_SIGNS -> Triple(
            R.string.root_verdict_none,
            R.string.root_verdict_none_hint,
            MaterialTheme.colorScheme.tertiary,
        )
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(Spacing.lg)) {
            Text(
                text = stringResource(id = titleRes),
                style = MaterialTheme.typography.titleLarge,
                color = color,
            )
            Spacer(modifier = Modifier.height(Spacing.xs))
            Text(
                text = stringResource(id = hintRes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(Spacing.md))
            Text(
                text = stringResource(id = R.string.root_manager_label),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = assessment.managerLabel
                    ?: stringResource(id = R.string.root_manager_none),
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
private fun EvidenceBlock(
    title: String,
    value: String,
    found: Boolean,
    monospace: Boolean = false,
) {
    Column(modifier = Modifier.padding(bottom = Spacing.md)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = if (found) MaterialTheme.colorScheme.primary else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
        Spacer(modifier = Modifier.height(Spacing.xs))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontFamily = if (monospace) FontFamily.Monospace else null,
        )
    }
}
