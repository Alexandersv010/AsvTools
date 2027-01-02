package com.alexandersv010.asvtools.feature.networktools.captiveportal

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.Spacing
import com.alexandersv010.asvtools.core.tools.ToolId
import com.alexandersv010.asvtools.core.ui.components.AsvPanelCard
import com.alexandersv010.asvtools.core.ui.components.AsvResultPanel
import com.alexandersv010.asvtools.core.ui.components.AsvTaskScaffold
import com.alexandersv010.asvtools.core.ui.components.DataRow
import com.alexandersv010.asvtools.core.ui.components.Notice
import com.alexandersv010.asvtools.core.ui.components.hubToolKey
import com.alexandersv010.asvtools.core.ui.components.panelAccent
import java.util.Locale

/**
 * Comprobador de portal cautivo.
 *
 * Consulta la URL de detección del sistema, muestra código, contenido y si la
 * respuesta está redirigida o manipulada, y permite abrir el portal en el
 * navegador. Solo lectura: no cambia ajustes del sistema.
 */
@Composable
fun CaptivePortalScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: CaptivePortalViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val accent = panelAccent(ToolId.NETWORK_TOOLS)
    val context = LocalContext.current
    val analysis = uiState.analysis
    val system = uiState.system

    LifecycleEventEffect(event = Lifecycle.Event.ON_RESUME) {
        viewModel.onScreenVisible()
    }

    val verdictText = when {
        analysis == null -> stringResource(id = R.string.captive_portal_idle)
        else -> stringResource(id = verdictRes(analysis.verdict))
    }
    val supporting = when {
        uiState.isLoading -> stringResource(id = R.string.captive_portal_checking)
        analysis == null -> stringResource(id = R.string.captive_portal_supporting_idle)
        else -> stringResource(
            id = R.string.captive_portal_supporting,
            analysis.status?.toString() ?: "—",
            analysis.bodyBytes,
        )
    }
    val copyText = if (analysis == null) {
        ""
    } else {
        buildString {
            appendLine(stringResource(id = R.string.captive_portal_title))
            appendLine(
                "${stringResource(id = R.string.captive_portal_url_label)}: " +
                    (system?.url.orEmpty()),
            )
            appendLine("${stringResource(id = R.string.captive_portal_result_label)}: $verdictText")
            appendLine(
                "${stringResource(id = R.string.captive_portal_code)}: " +
                    (analysis.status?.let { status -> "HTTP $status" } ?: "—"),
            )
            analysis.location?.let { location ->
                appendLine("${stringResource(id = R.string.captive_portal_redirect_label)}: $location")
            }
            appendLine(
                "${stringResource(id = R.string.captive_portal_content_label)}: " +
                    analysis.bodyPreview.ifEmpty { stringResource(id = R.string.captive_portal_empty_body) },
            )
        }.trim()
    }

    fun openPortal(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        runCatching { context.startActivity(intent) }
            .onFailure { error ->
                if (error !is ActivityNotFoundException) return@onFailure
            }
    }

    AsvTaskScaffold(
        toolId = ToolId.NETWORK_TOOLS,
        title = stringResource(id = R.string.captive_portal_title),
        onBack = onBack,
        modifier = modifier,
        favoriteKey = hubToolKey(ToolId.NETWORK_TOOLS, R.string.network_tool_captive_portal_title),
        bottomPanel = {
            AsvResultPanel(
                label = stringResource(id = R.string.captive_portal_result_label),
                value = verdictText,
                supporting = supporting,
                accent = accent,
                copyText = copyText,
                primaryLabel = if (uiState.hasChecked) {
                    stringResource(id = R.string.captive_portal_recheck)
                } else {
                    stringResource(id = R.string.captive_portal_check)
                },
                onPrimary = viewModel::check,
                primaryEnabled = !uiState.isLoading,
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(horizontal = Spacing.lg, vertical = Spacing.xs),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
        ) {
            Notice(text = stringResource(id = R.string.captive_portal_intro))

            AsvPanelCard {
                Text(
                    text = stringResource(id = R.string.captive_portal_url_label),
                    style = MaterialTheme.typography.labelLarge,
                )
                Text(
                    text = system?.url ?: "—",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = FontFamily.Monospace,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                DataRow(
                    label = stringResource(id = R.string.captive_portal_source_label),
                    value = if (system?.fromSystem == true) {
                        stringResource(id = R.string.captive_portal_source_system)
                    } else {
                        stringResource(id = R.string.captive_portal_source_default)
                    },
                )
            }

            if (uiState.isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (analysis != null) {
                AsvPanelCard {
                    Text(
                        text = verdictText,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    DataRow(
                        label = stringResource(id = R.string.captive_portal_code),
                        value = analysis.status?.let { status -> "HTTP $status" } ?: "—",
                    )
                    analysis.reason?.takeIf { it.isNotBlank() }?.let { reason ->
                        DataRow(
                            label = stringResource(id = R.string.captive_portal_reason),
                            value = reason,
                        )
                    }
                    DataRow(
                        label = stringResource(id = R.string.captive_portal_content_type),
                        value = analysis.contentType ?: "—",
                    )
                    DataRow(
                        label = stringResource(id = R.string.captive_portal_content_size),
                        value = String.format(Locale.getDefault(), "%d B", analysis.bodyBytes),
                    )
                }

                analysis.location?.let { location ->
                    AsvPanelCard {
                        Text(
                            text = stringResource(id = R.string.captive_portal_redirect_label),
                            style = MaterialTheme.typography.labelLarge,
                        )
                        Text(
                            text = location,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontFamily = FontFamily.Monospace,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                AsvPanelCard {
                    Text(
                        text = stringResource(id = R.string.captive_portal_content_label),
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Text(
                        text = analysis.bodyPreview.ifEmpty {
                            stringResource(id = R.string.captive_portal_empty_body)
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = FontFamily.Monospace,
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (analysis.isPortal) {
                    val portalUrl = analysis.portalUrl ?: system?.url
                    if (portalUrl != null) {
                        OutlinedButton(
                            onClick = { openPortal(portalUrl) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(id = R.string.captive_portal_open_portal))
                        }
                    }
                }
            }

            Text(
                text = stringResource(id = R.string.captive_portal_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun verdictRes(verdict: PortalVerdict): Int = when (verdict) {
    PortalVerdict.OPEN -> R.string.captive_portal_verdict_open
    PortalVerdict.REDIRECTED -> R.string.captive_portal_verdict_redirected
    PortalVerdict.PORTAL -> R.string.captive_portal_verdict_portal
    PortalVerdict.MANIPULATED -> R.string.captive_portal_verdict_manipulated
    PortalVerdict.ERROR -> R.string.captive_portal_verdict_error
}
