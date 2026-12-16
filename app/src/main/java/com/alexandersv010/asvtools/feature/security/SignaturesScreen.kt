package com.alexandersv010.asvtools.feature.security

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Refresh
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupCard
import com.alexandersv010.asvtools.core.ui.components.SettingsGroupTitle
import com.alexandersv010.asvtools.core.ui.components.SettingsHint
import kotlinx.coroutines.launch

/**
 * Firmas repetidas y nombres parecidos.
 *
 * Primero las apps que comparten certificado (vienen del mismo desarrollador) y
 * después los pares con nombre muy parecido y firma distinta. Esos pares solo
 * se marcan «revisar»: no se afirma que haya fraude.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SignaturesScreen(
    uiState: SignaturesUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val copiedMessage = stringResource(id = R.string.security_signatures_copied)

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.security_signatures_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onRefresh) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = stringResource(id = R.string.security_audit_refresh),
                        )
                    }
                    IconButton(
                        onClick = {
                            clipboard.setText(AnnotatedString(pairsText(uiState.pairs)))
                            scope.launch { snackbarHostState.showSnackbar(copiedMessage) }
                        },
                        enabled = uiState.pairs.isNotEmpty(),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = stringResource(
                                id = R.string.security_signatures_copy,
                            ),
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
            verticalArrangement = Arrangement.spacedBy(Spacing.xs),
        ) {
            item(key = "signatures-rule") {
                SettingsHint(text = stringResource(id = R.string.security_signatures_rule))
                Text(
                    text = stringResource(
                        id = R.string.security_signatures_apps,
                        uiState.appsCount,
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.xs),
                )
            }

            if (uiState.loading) {
                item(key = "signatures-loading") {
                    Text(
                        text = stringResource(id = R.string.security_audit_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(Spacing.lg),
                    )
                }
            }

            item(key = "signatures-groups-title") {
                SettingsGroupTitle(
                    stringResource(
                        id = R.string.security_signatures_same,
                        uiState.groups.size,
                    ),
                )
            }

            if (uiState.groups.isEmpty()) {
                item(key = "signatures-groups-empty") {
                    SettingsGroupCard {
                        SettingsHint(stringResource(id = R.string.security_signatures_none))
                    }
                }
            } else {
                items(items = uiState.groups, key = { group -> group.sha256 }) { group ->
                    SignatureGroupCard(group)
                }
            }

            item(key = "signatures-pairs-title") {
                SettingsGroupTitle(
                    stringResource(
                        id = R.string.security_signatures_pairs,
                        uiState.pairs.size,
                    ),
                )
            }

            if (uiState.pairs.isEmpty()) {
                item(key = "signatures-pairs-empty") {
                    SettingsGroupCard {
                        SettingsHint(stringResource(id = R.string.security_signatures_no_pairs))
                    }
                }
            } else {
                items(
                    items = uiState.pairs,
                    key = { pair -> "${pair.first.packageName}|${pair.second.packageName}" },
                ) { pair ->
                    SimilarPairCard(pair)
                }
            }
        }
    }
}

@Composable
private fun SignatureGroupCard(group: SignatureGroup) {
    SettingsGroupCard {
        Column(modifier = Modifier.padding(Spacing.lg)) {
            Text(
                text = group.subject,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = group.sha256,
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            group.apps.forEach { app ->
                Text(
                    text = "· ${app.label} (${app.packageName})",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = Spacing.xs),
                )
            }
        }
    }
}

@Composable
private fun SimilarPairCard(pair: SimilarPair) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(Spacing.md)) {
            Row {
                Text(
                    text = pair.first.label,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(Spacing.sm))
                Text(
                    text = stringResource(
                        id = R.string.security_signatures_similarity,
                        pair.similarity,
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
            Text(
                text = pair.first.packageName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = pair.second.label,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = Spacing.xs),
            )
            Text(
                text = pair.second.packageName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(id = R.string.security_signatures_review),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.padding(top = Spacing.xs),
            )
        }
    }
}

/** Texto para compartir o pegar: un par por línea con sus paquetes. */
private fun pairsText(pairs: List<SimilarPair>): String =
    pairs.joinToString(separator = "\n") { pair ->
        "${pair.first.label} (${pair.first.packageName}) - " +
            "${pair.second.label} (${pair.second.packageName}): ${pair.similarity} %"
    }
