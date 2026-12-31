package com.alexandersv010.asvtools.feature.networktools.ipleak

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

private const val IP_URL_1 = "https://api.ipify.org"
private const val IP_URL_2 = "https://ifconfig.me/ip"
private const val IP_URL_3 = "https://icanhazip.com"
private const val DOH_CLOUDFLARE = "https://cloudflare-dns.com/dns-query?name=example.com&type=A"
private const val DOH_GOOGLE = "https://dns.google/resolve?name=example.com&type=A"

/** Test de fuga de IP y DNS: compara IP pública, VPN y resolvers. */
@Composable
fun IpLeakTestScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val accent = panelAccent(ToolId.NETWORK_TOOLS)
    val scope = rememberCoroutineScope()
    var running by remember { mutableStateOf(false) }
    var report by remember { mutableStateOf<IpLeakReport?>(null) }

    fun startCheck() {
        if (running) return
        running = true
        scope.launch {
            report = withContext(Dispatchers.IO) { runIpLeakCheck(context.applicationContext) }
            running = false
        }
    }

    LaunchedEffect(Unit) { startCheck() }

    val statusRes = when (report?.status) {
        LeakStatus.VPN_OK -> R.string.ipleak_status_ok
        LeakStatus.NO_VPN -> R.string.ipleak_status_no_vpn
        LeakStatus.IP_MISMATCH -> R.string.ipleak_status_ip_mismatch
        LeakStatus.DNS_RISK -> R.string.ipleak_status_dns_risk
        LeakStatus.UNKNOWN, null -> R.string.ipleak_status_unknown
    }
    val detailRes = when (report?.status) {
        LeakStatus.VPN_OK -> R.string.ipleak_detail_ok
        LeakStatus.NO_VPN -> R.string.ipleak_detail_no_vpn
        LeakStatus.IP_MISMATCH -> R.string.ipleak_detail_ip_mismatch
        LeakStatus.DNS_RISK -> R.string.ipleak_detail_dns_risk
        LeakStatus.UNKNOWN, null -> R.string.ipleak_detail_unknown
    }
    val statusText = stringResource(id = statusRes)
    val detailText = stringResource(id = detailRes)
    val reportValue = report
    val copyText = if (reportValue != null && !running) {
        buildString {
            appendLine(stringResource(id = R.string.network_tool_ip_leak_title))
            appendLine("${stringResource(id = R.string.ipleak_result_label)}: $statusText")
            appendLine(detailText)
            appendLine(
                "${stringResource(id = R.string.ipleak_public_ip)}: " +
                    reportValue.publicIps.joinToString().ifEmpty { stringResource(id = R.string.ipleak_none) },
            )
            appendLine(
                "${stringResource(id = R.string.ipleak_system_dns)}: " +
                    reportValue.systemDns.joinToString().ifEmpty { stringResource(id = R.string.ipleak_none) },
            )
            appendLine(
                "${stringResource(id = R.string.ipleak_doh)}: " +
                    reportValue.dohAnswers.joinToString().ifEmpty { stringResource(id = R.string.ipleak_none) },
            )
        }.trim()
    } else {
        ""
    }

    AsvTaskScaffold(
        toolId = ToolId.NETWORK_TOOLS,
        title = stringResource(id = R.string.network_tool_ip_leak_title),
        onBack = onBack,
        modifier = modifier,
        favoriteKey = hubToolKey(ToolId.NETWORK_TOOLS, R.string.network_tool_ip_leak_title),
        bottomPanel = {
            AsvResultPanel(
                label = stringResource(id = R.string.ipleak_result_label),
                value = if (running) "…" else statusText,
                supporting = if (running) stringResource(id = R.string.ipleak_running) else detailText,
                accent = accent,
                copyText = copyText,
                primaryLabel = stringResource(id = R.string.ipleak_run),
                onPrimary = { startCheck() },
                primaryEnabled = !running,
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
            Text(
                text = stringResource(id = R.string.ipleak_intro),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Notice(text = stringResource(id = R.string.ipleak_hint))
            AsvPanelCard {
                DataRow(
                    label = stringResource(id = R.string.ipleak_public_ip),
                    value = reportValue?.publicIps?.joinToString("\n")
                        ?.ifEmpty { stringResource(id = R.string.ipleak_none) }
                        ?: stringResource(id = R.string.ipleak_none),
                )
                DataRow(
                    label = stringResource(id = R.string.ipleak_vpn),
                    value = when (reportValue?.vpnActive) {
                        true -> stringResource(id = R.string.ipleak_yes)
                        false -> stringResource(id = R.string.ipleak_no)
                        null -> stringResource(id = R.string.ipleak_none)
                    },
                )
                DataRow(
                    label = stringResource(id = R.string.ipleak_system_dns),
                    value = reportValue?.systemDns?.joinToString("\n")
                        ?.ifEmpty { stringResource(id = R.string.ipleak_none) }
                        ?: stringResource(id = R.string.ipleak_none),
                )
                DataRow(
                    label = stringResource(id = R.string.ipleak_doh),
                    value = reportValue?.dohAnswers?.joinToString("\n")
                        ?.ifEmpty { stringResource(id = R.string.ipleak_none) }
                        ?: stringResource(id = R.string.ipleak_none),
                )
            }
            Button(
                onClick = { startCheck() },
                enabled = !running,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(
                        id = if (running) R.string.ipleak_running else R.string.ipleak_run,
                    ),
                )
            }
        }
    }
}

private suspend fun runIpLeakCheck(context: Context): IpLeakReport {
    val publicIps = listOf(IP_URL_1, IP_URL_2, IP_URL_3).map { url ->
        runCatching { httpGet(url) }.getOrNull().let(IpLeakMath::normalizeIp)
    }
    val dohAnswers = listOf(DOH_CLOUDFLARE, DOH_GOOGLE).map { url ->
        runCatching { parseFirstDnsAnswer(httpGet(url)) }.getOrNull().let(IpLeakMath::normalizeIp)
    }
    val connectivity = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    val network = connectivity?.activeNetwork
    val capabilities = network?.let { connectivity.getNetworkCapabilities(it) }
    val vpnActive = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true
    val systemDns = connectivity?.getLinkProperties(network)
        ?.dnsServers
        ?.mapNotNull { address -> address.hostAddress }
        .orEmpty()
    return IpLeakMath.assess(
        rawPublicIps = publicIps,
        vpnActive = vpnActive,
        systemDns = systemDns,
        rawDohAnswers = dohAnswers,
    )
}

private fun httpGet(url: String): String {
    val connection = URL(url).openConnection() as HttpURLConnection
    return try {
        connection.connectTimeout = 6_000
        connection.readTimeout = 6_000
        connection.instanceFollowRedirects = true
        connection.setRequestProperty("User-Agent", "AsvTools/1.40")
        connection.setRequestProperty("Accept", "application/json, text/plain, */*")
        connection.inputStream.bufferedReader().use { reader -> reader.readText() }
    } finally {
        connection.disconnect()
    }
}

private fun parseFirstDnsAnswer(json: String): String? {
    val match = Regex("\"data\"\\s*:\\s*\"([^\"]+)\"").find(json) ?: return null
    return match.groupValues.getOrNull(1)
}
