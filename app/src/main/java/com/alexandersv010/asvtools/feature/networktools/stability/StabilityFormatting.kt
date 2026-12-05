package com.alexandersv010.asvtools.feature.networktools.stability

import androidx.annotation.StringRes
import com.alexandersv010.asvtools.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Fecha y hora cortas de una sesión, en el idioma del dispositivo. */
internal fun formatStabilityTimestamp(timestamp: Long): String =
    SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date(timestamp))

/** Latencia con unidad, o guion largo si no hay dato. */
internal fun formatStabilityMs(value: Long?): String =
    value?.let { latency -> "$latency ms" } ?: "—"

/** Media con unidad, o guion largo si no hay muestras con respuesta. */
internal fun formatStabilityAverageMs(value: Double?): String =
    value?.let { average -> String.format(Locale.getDefault(), "%.0f ms", average) } ?: "—"

/** Jitter con unidad, o guion largo si no se puede calcular. */
internal fun formatStabilityJitterMs(value: Double?): String =
    value?.let { jitter -> String.format(Locale.getDefault(), "%.1f ms", jitter) } ?: "—"

/** Porcentaje de pérdida con un decimal. */
internal fun formatStabilityLossPercent(value: Double): String =
    String.format(Locale.getDefault(), "%.1f %%", value)

/** Diferencia de media frente a la sesión anterior, en ms. */
internal fun formatStabilityAverageDelta(previous: Double?, current: Double?): String {
    if (previous == null || current == null) return "—"
    return String.format(Locale.getDefault(), "%+.0f ms", current - previous)
}

/** Diferencia de pérdida frente a la sesión anterior, en puntos porcentuales. */
internal fun formatStabilityLossDelta(previous: Double, current: Double): String =
    String.format(Locale.getDefault(), "%+.1f pp", current - previous)

/** Intervalo en segundos, para la etiqueta del detalle. */
internal fun formatStabilityIntervalSeconds(intervalMs: Long): Long =
    (intervalMs / 1_000L).coerceAtLeast(1L)

/** Convierte el nombre guardado en Room a la calidad de la UI. */
internal fun stabilityQualityOf(value: String): StabilityQuality? =
    StabilityQuality.entries.firstOrNull { quality -> quality.name == value }

/** Convierte el nombre guardado en Room al método de la UI. */
internal fun stabilityMethodOf(value: String): StabilityProbeMethod =
    StabilityProbeMethod.entries.firstOrNull { method -> method.name == value }
        ?: StabilityProbeMethod.NONE

@StringRes
internal fun StabilityQuality.labelRes(): Int = when (this) {
    StabilityQuality.EXCELLENT -> R.string.stability_quality_excellent
    StabilityQuality.GOOD -> R.string.stability_quality_good
    StabilityQuality.FAIR -> R.string.stability_quality_fair
    StabilityQuality.BAD -> R.string.stability_quality_bad
}

@StringRes
internal fun StabilityProbeMethod.labelRes(): Int = when (this) {
    StabilityProbeMethod.ICMP -> R.string.stability_method_icmp
    StabilityProbeMethod.TCP -> R.string.stability_method_tcp
    StabilityProbeMethod.MIXED -> R.string.stability_method_mixed
    StabilityProbeMethod.NONE -> R.string.stability_method_none
}
