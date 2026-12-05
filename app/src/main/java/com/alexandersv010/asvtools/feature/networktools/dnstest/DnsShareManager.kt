package com.alexandersv010.asvtools.feature.networktools.dnstest

import android.content.Context
import com.alexandersv010.asvtools.R
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

/** Genera el veredicto y el texto compartible del análisis DNS. */
@Singleton
class DnsShareManager @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    fun buildSummary(diagnosis: DnsDiagnosis): String {
        val fastest = diagnosis.fastest
            ?: return context.getString(R.string.dns_error_no_response)
        val current = diagnosis.current

        return when {
            current == null -> context.getString(
                R.string.dns_verdict_no_current,
                label(fastest.resolver),
                formatMs(fastest.averageMs),
            )

            current.averageMs == null -> context.getString(
                R.string.dns_verdict_current_failed,
                label(fastest.resolver),
                formatMs(fastest.averageMs),
            )

            fastest.resolver.id == current.resolver.id -> context.getString(
                R.string.dns_verdict_current_fastest,
                formatMs(current.averageMs),
            )

            else -> {
                val improvement = (current.averageMs ?: 0.0) - (fastest.averageMs ?: 0.0)
                context.getString(
                    R.string.dns_verdict_improve,
                    formatMs(current.averageMs),
                    label(fastest.resolver),
                    formatMs(fastest.averageMs),
                    formatMs(improvement),
                )
            }
        }
    }

    fun buildText(state: DnsTestUiState): String {
        val diagnosis = state.diagnosis ?: return ""
        val summary = state.summary ?: buildSummary(diagnosis)

        return buildString {
            appendLine(context.getString(R.string.dns_share_header))
            appendLine(summary)

            if (diagnosis.currentAmongSlowest) {
                appendLine(context.getString(R.string.dns_warning_slow))
            }

            when (val hijack = state.hijack) {
                is DnsHijackCheck.Suspicious -> {
                    val currentLabel = diagnosis.current?.let { result ->
                        label(result.resolver)
                    }.orEmpty()
                    appendLine(
                        context.getString(
                            R.string.dns_warning_hijack,
                            currentLabel,
                            hijack.systemAddresses.sorted().joinToString(", "),
                            hijack.controlAddresses.sorted().joinToString(", "),
                            hijack.domain,
                        ),
                    )
                }

                DnsHijackCheck.Clean,
                DnsHijackCheck.Unknown,
                -> Unit
            }

            appendLine()
            appendLine(context.getString(R.string.dns_results_title))

            state.results.forEachIndexed { index, result ->
                appendLine(
                    context.getString(
                        R.string.dns_share_line,
                        index + 1,
                        label(result.resolver),
                        result.resolver.endpointLabel,
                        formatMs(result.averageMs),
                        formatMs(result.minMs),
                        formatMs(result.p95Ms),
                        result.failures,
                        result.attempts,
                    ),
                )
            }
        }.trimEnd()
    }

    private fun label(resolver: DnsResolver): String =
        context.getString(resolver.labelRes, *resolver.labelArgs.toTypedArray())

    private fun formatMs(value: Double?): String =
        value?.let { millis ->
            String.format(Locale.getDefault(), "%.0f ms", millis)
        } ?: "—"

    private fun formatMs(value: Long?): String =
        value?.let { millis ->
            String.format(Locale.getDefault(), "%d ms", millis)
        } ?: "—"
}
