package com.alexandersv010.asvtools.feature.security

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.export.CsvExportEffects
import com.alexandersv010.asvtools.core.export.CsvExportUiState
import com.alexandersv010.asvtools.core.theme.Radius
import com.alexandersv010.asvtools.core.theme.Spacing

/**
 * Auditoría de apps instaladas.
 *
 * Cabecera con el resumen, buscador, filtros y una tarjeta por app ordenada por
 * riesgo. La barra enseña la puntuación y el motivo principal. Todo se lee en
 * el móvil.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecurityAuditScreen(
    uiState: SecurityAuditUiState,
    exportState: CsvExportUiState,
    onBack: () -> Unit,
    onQuery: (String) -> Unit,
    onFilter: (RiskFilter) -> Unit,
    onRefresh: () -> Unit,
    onOpenApp: (String) -> Unit,
    onExportCsv: () -> Unit,
    onExportHandled: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    CsvExportEffects(
        exportState = exportState,
        snackbarHostState = snackbarHostState,
        onHandled = onExportHandled,
    )

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.security_audit_title)) },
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
                    IconButton(onClick = onExportCsv) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = stringResource(id = R.string.security_audit_export),
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = Spacing.lg),
        ) {
            OutlinedTextField(
                value = uiState.query,
                onValueChange = onQuery,
                singleLine = true,
                label = { Text(stringResource(id = R.string.security_audit_search)) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                trailingIcon = {
                    if (uiState.query.isNotEmpty()) {
                        IconButton(onClick = { onQuery("") }) {
                            Icon(Icons.Filled.Clear, contentDescription = null)
                        }
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = Spacing.sm),
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = Spacing.sm),
                horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                RiskFilter.entries.forEach { filter ->
                    FilterChip(
                        selected = uiState.filter == filter,
                        onClick = { onFilter(filter) },
                        label = { Text(stringResource(id = filter.labelRes())) },
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = Spacing.xl),
                verticalArrangement = Arrangement.spacedBy(Spacing.sm),
            ) {
                item(key = "audit-summary") {
                    SummaryCard(uiState)
                }

                uiState.lastQuery?.let { last ->
                    item(key = "audit-last") {
                        Text(
                            text = stringResource(
                                id = R.string.security_audit_last,
                                last.resumen,
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                item(key = "audit-rules") {
                    Text(
                        text = stringResource(id = R.string.security_audit_rules),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                when {
                    uiState.loading -> item(key = "audit-loading") {
                        Text(
                            text = stringResource(id = R.string.security_audit_loading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = Spacing.lg),
                        )
                    }

                    uiState.failed -> item(key = "audit-failed") {
                        Text(
                            text = stringResource(id = R.string.security_audit_failed),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(vertical = Spacing.lg),
                        )
                    }

                    uiState.apps.isEmpty() -> item(key = "audit-empty") {
                        Text(
                            text = stringResource(id = R.string.security_audit_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = Spacing.lg),
                        )
                    }

                    else -> items(items = uiState.apps, key = { app -> app.packageName }) { app ->
                        AuditAppCard(app = app, onClick = { onOpenApp(app.packageName) })
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(uiState: SecurityAuditUiState) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(Spacing.md)) {
            Text(
                text = stringResource(
                    id = R.string.security_audit_summary,
                    uiState.summary.total,
                    uiState.summary.highRisk,
                    uiState.summary.sideloaded,
                ),
                style = MaterialTheme.typography.titleSmall,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuditAppCard(app: InstalledAppInfo, onClick: () -> Unit) {
    val riskText = stringResource(id = R.string.security_risk, app.risk.score)
    val reasonText = app.risk.mainReason?.let { reason -> riskReasonText(reason) }
        ?: stringResource(id = R.string.security_no_reasons)
    val versionText = app.versionName.ifBlank { stringResource(R.string.security_no_version) }
    val installerText = app.installer?.takeIf { !app.sideloaded }
        ?: stringResource(id = R.string.security_outside_store)
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(Spacing.md)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(Spacing.sm))
                Text(
                    text = stringResource(
                        id = R.string.security_risk_level,
                        riskLevelText(app.risk.level),
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    color = riskColor(app.risk.level),
                )
            }
            Text(
                text = app.packageName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(Spacing.sm))
            RiskBar(score = app.risk.score, level = app.risk.level)
            Spacer(modifier = Modifier.height(Spacing.xs))
            Text(
                text = "$riskText · $reasonText",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "$versionText · $installerText",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Barra fina de riesgo: el color cambia con el nivel. */
@Composable
internal fun RiskBar(
    score: Int,
    level: RiskLevel,
    modifier: Modifier = Modifier,
) {
    val fraction = (score / 100f).coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(Radius.small))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction)
                .fillMaxHeight()
                .clip(RoundedCornerShape(Radius.small))
                .background(riskColor(level)),
        )
    }
}

@Composable
internal fun riskColor(level: RiskLevel) = when (level) {
    RiskLevel.HIGH -> MaterialTheme.colorScheme.error
    RiskLevel.MEDIUM -> MaterialTheme.colorScheme.tertiary
    RiskLevel.LOW -> MaterialTheme.colorScheme.primary
}

private fun RiskFilter.labelRes(): Int = when (this) {
    RiskFilter.ALL -> R.string.security_filter_all
    RiskFilter.HIGH -> R.string.security_filter_high
    RiskFilter.MEDIUM -> R.string.security_filter_medium
    RiskFilter.SIDELOADED -> R.string.security_filter_sideloaded
    RiskFilter.ACCESSIBILITY -> R.string.security_filter_accessibility
}
