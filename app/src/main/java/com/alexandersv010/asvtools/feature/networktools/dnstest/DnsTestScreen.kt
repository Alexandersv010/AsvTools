package com.alexandersv010.asvtools.feature.networktools.dnstest

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Dns
import androidx.compose.material.icons.outlined.Share
import com.alexandersv010.asvtools.core.ui.components.Button
import com.alexandersv010.asvtools.core.ui.components.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import com.alexandersv010.asvtools.core.ui.components.OutlinedButton
import com.alexandersv010.asvtools.core.ui.components.Scaffold
import androidx.compose.material3.Text
import com.alexandersv010.asvtools.core.ui.components.TextButton
import com.alexandersv010.asvtools.core.ui.components.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.alexandersv010.asvtools.R
import java.util.Locale

/**
 * Comprobador de DNS.
 *
 * Muestra el DNS configurado y su gateway, consulta a los resolutores y ordena
 * el resultado por latencia media. El resultado es momentáneo: no se guarda en
 * Room y se comparte como texto.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DnsTestScreen(
    uiState: DnsTestUiState,
    onBack: () -> Unit,
    onStart: () -> Unit,
    onCancel: () -> Unit,
    onShare: () -> Unit,
    onShareHandled: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shareTitle = stringResource(id = R.string.dns_share_subject)
    val shareDescription = stringResource(id = R.string.dns_share_a11y)
    val hasResult = uiState.diagnosis != null && uiState.phase == DnsTestPhase.FINISHED

    DnsShareEffect(
        shareText = uiState.shareText,
        title = shareTitle,
        onHandled = onShareHandled,
    )

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(id = R.string.dns_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = stringResource(id = R.string.action_back),
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = onShare,
                        enabled = hasResult,
                        modifier = Modifier.semantics {
                            contentDescription = shareDescription
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = null,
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
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (hasResult) {
                item(key = "dns-verdict") {
                    DnsVerdictCard(
                        uiState = uiState,
                        onShare = onShare,
                    )
                }
            }

            item(key = "dns-system") {
                DnsSystemCard(uiState = uiState)
            }

            if (!uiState.isRunning) {
                item(key = "dns-control") {
                    DnsControlCard(
                        phase = uiState.phase,
                        onStart = onStart,
                    )
                }
            }

            if (uiState.phase == DnsTestPhase.ANALYZING) {
                item(key = "dns-progress") {
                    DnsProgressCard(
                        uiState = uiState,
                        onCancel = onCancel,
                    )
                }
            }

            if (uiState.phase == DnsTestPhase.IDLE) {
                item(key = "dns-intro") {
                    DnsIntroCard()
                }
            }

            if (uiState.phase == DnsTestPhase.FAILED && uiState.error != null) {
                item(key = "dns-error") {
                    DnsErrorCard(error = uiState.error)
                }
            }

            if (uiState.phase == DnsTestPhase.CANCELLED) {
                item(key = "dns-cancelled") {
                    DnsBanner(
                        text = stringResource(id = R.string.dns_cancelled),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }

            if (hasResult) {
                item(key = "dns-results-title") {
                    Text(
                        text = stringResource(id = R.string.dns_results_title),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }

                if (uiState.results.isEmpty()) {
                    item(key = "dns-results-empty") {
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = stringResource(id = R.string.dns_results_empty),
                                modifier = Modifier.padding(16.dp),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                } else {
                    val fastestId = uiState.diagnosis?.fastest?.resolver?.id
                    val slowestId = uiState.diagnosis?.slowest?.resolver?.id
                    itemsIndexed(
                        items = uiState.results,
                        key = { _, result -> result.resolver.id },
                    ) { index, result ->
                        DnsResultCard(
                            rank = index + 1,
                            result = result,
                            isFastest = result.resolver.id == fastestId,
                            isSlowest = result.resolver.id == slowestId,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DnsSystemCard(uiState: DnsTestUiState) {
    val servers = uiState.systemInfo.servers

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.dns_system_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(8.dp))

            when {
                uiState.isLoadingSystem -> Text(
                    text = stringResource(id = R.string.dns_system_loading),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                servers.isEmpty() -> Text(
                    text = stringResource(id = R.string.dns_no_system_dns),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                else -> servers.forEachIndexed { index, server ->
                    if (index > 0) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    }
                    DnsSystemRow(resolver = server)
                }
            }

            if (!uiState.isLoadingSystem && servers.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                val gateway = uiState.systemInfo.gatewayIp
                Text(
                    text = if (gateway != null) {
                        stringResource(id = R.string.dns_router_detected, gateway)
                    } else {
                        stringResource(id = R.string.dns_no_router)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun DnsSystemRow(resolver: DnsResolver) {
    val badges = buildList {
        if (resolver.isCurrent) add(stringResource(id = R.string.dns_current_badge))
        if (resolver.isRouter) add(stringResource(id = R.string.dns_router_badge))
        if (resolver.isPrivate) add(stringResource(id = R.string.dns_private_badge))
    }
    val label = dnsResolverLabel(resolver)

    Column {
        Text(
            text = stringResource(
                id = R.string.dns_system_line,
                label,
                resolver.address,
            ),
            style = MaterialTheme.typography.bodyMedium,
            fontFamily = FontFamily.Monospace,
        )
        if (badges.isNotEmpty()) {
            Text(
                text = badges.joinToString(separator = " · "),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.secondary,
            )
        }
    }
}

@Composable
private fun DnsControlCard(
    phase: DnsTestPhase,
    onStart: () -> Unit,
) {
    val startDescription = stringResource(id = R.string.dns_start_a11y)

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Button(
                onClick = onStart,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = startDescription },
            ) {
                Icon(
                    imageVector = Icons.Outlined.Dns,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 8.dp),
                )
                Text(
                    text = stringResource(
                        id = if (phase == DnsTestPhase.IDLE) {
                            R.string.dns_start
                        } else {
                            R.string.dns_start_again
                        },
                    ),
                )
            }
        }
    }
}

@Composable
private fun DnsProgressCard(
    uiState: DnsTestUiState,
    onCancel: () -> Unit,
) {
    val progressDescription = stringResource(id = R.string.dns_progress_a11y)
    val cancelDescription = stringResource(id = R.string.dns_cancel_a11y)
    val progress = uiState.progress

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.dns_analyzing_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (progress.total > 0) {
                    stringResource(
                        id = R.string.dns_analyzing_body,
                        progress.completed,
                        progress.total,
                    )
                } else {
                    stringResource(id = R.string.dns_analyzing_preparing)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { progress.fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = progressDescription },
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics { contentDescription = cancelDescription },
            ) {
                Text(text = stringResource(id = R.string.dns_cancel))
            }
        }
    }
}

@Composable
private fun DnsIntroCard() {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = stringResource(id = R.string.dns_intro_title),
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(id = R.string.dns_intro_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DnsVerdictCard(
    uiState: DnsTestUiState,
    onShare: () -> Unit,
) {
    val diagnosis = uiState.diagnosis
    val shareDescription = stringResource(id = R.string.dns_share_a11y)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = stringResource(id = R.string.dns_verdict_title),
                    style = MaterialTheme.typography.titleMedium,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = uiState.summary.orEmpty(),
                    style = MaterialTheme.typography.bodyLarge,
                )

                if (diagnosis?.currentAmongSlowest == true) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(id = R.string.dns_warning_slow),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        when (val hijack = uiState.hijack) {
            is DnsHijackCheck.Suspicious -> {
                val currentLabel = diagnosis?.current?.let { result ->
                    dnsResolverLabel(result.resolver)
                }.orEmpty()
                DnsBanner(
                    text = stringResource(
                        id = R.string.dns_warning_hijack,
                        currentLabel,
                        hijack.systemAddresses.sorted().joinToString(", "),
                        hijack.controlAddresses.sorted().joinToString(", "),
                        hijack.domain,
                    ),
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                )
            }

            DnsHijackCheck.Clean,
            DnsHijackCheck.Unknown,
            -> Unit
        }

        TextButton(
            onClick = onShare,
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = shareDescription },
        ) {
            Icon(
                imageVector = Icons.Outlined.Share,
                contentDescription = null,
                modifier = Modifier.padding(end = 8.dp),
            )
            Text(text = stringResource(id = R.string.dns_share_action))
        }
    }
}

@Composable
private fun DnsResultCard(
    rank: Int,
    result: DnsResult,
    isFastest: Boolean,
    isSlowest: Boolean,
) {
    val resolver = result.resolver
    val badges = buildList {
        if (resolver.isCurrent) add(stringResource(id = R.string.dns_current_badge))
        if (isFastest) add(stringResource(id = R.string.dns_fastest_badge))
        if (isFastest) add(stringResource(id = R.string.dns_recommended_badge))
        if (isSlowest) add(stringResource(id = R.string.dns_slowest_badge))
        if (resolver.isRouter) add(stringResource(id = R.string.dns_router_badge))
        if (resolver.isPrivate) add(stringResource(id = R.string.dns_private_badge))
        if (resolver.transport == DnsResolverTransport.DOH) {
            add(stringResource(id = R.string.dns_doh_badge))
        }
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "$rank. ${dnsResolverLabel(resolver)}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = formatDnsMs(result.averageMs),
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = FontFamily.Monospace,
                )
            }

            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = resolver.endpointLabel,
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (badges.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = badges.joinToString(separator = " · "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            if (result.averageMs == null) {
                Text(
                    text = stringResource(id = R.string.dns_no_response),
                    style = MaterialTheme.typography.bodySmall,
                )
            } else {
                Text(
                    text = stringResource(
                        id = R.string.dns_metrics,
                        formatDnsMs(result.averageMs),
                        formatDnsMs(result.minMs),
                        formatDnsMs(result.p95Ms),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                )
            }

            Text(
                text = stringResource(
                    id = R.string.dns_failures,
                    result.failures,
                    result.attempts,
                ),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DnsErrorCard(error: DnsTestError) {
    DnsBanner(
        text = stringResource(id = error.messageRes()),
        containerColor = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        title = stringResource(id = R.string.dns_error_title),
    )
}

@Composable
private fun DnsBanner(
    text: String,
    containerColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    title: String? = null,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = containerColor,
            contentColor = contentColor,
        ),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (title != null) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                )
                Spacer(modifier = Modifier.height(4.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun DnsShareEffect(
    shareText: String?,
    title: String,
    onHandled: () -> Unit,
) {
    val context = LocalContext.current

    LaunchedEffect(shareText) {
        if (shareText.isNullOrBlank()) return@LaunchedEffect

        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
            putExtra(Intent.EXTRA_SUBJECT, title)
        }
        runCatching {
            context.startActivity(Intent.createChooser(send, title))
        }
        onHandled()
    }
}

@Composable
private fun dnsResolverLabel(resolver: DnsResolver): String =
    stringResource(resolver.labelRes, *resolver.labelArgs.toTypedArray())

private fun formatDnsMs(value: Double?): String =
    value?.let { millis -> String.format(Locale.getDefault(), "%.0f ms", millis) } ?: "—"

private fun formatDnsMs(value: Long?): String =
    value?.let { millis -> String.format(Locale.getDefault(), "%d ms", millis) } ?: "—"

private fun DnsTestError.messageRes(): Int = when (this) {
    DnsTestError.NO_NETWORK -> R.string.dns_error_no_network
    DnsTestError.NO_RESPONSE -> R.string.dns_error_no_response
    DnsTestError.UNEXPECTED -> R.string.dns_error_unexpected
}
