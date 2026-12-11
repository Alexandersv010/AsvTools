package com.alexandersv010.asvtools.feature.device

import java.util.Locale
import kotlin.math.abs

/**
 * Formato de los datos del diagnóstico.
 *
 * Todo es lógica pura para poder probarlo sin Android: bytes, frecuencias,
 * porcentajes y textos de versión.
 */

/** Bytes legibles con unidad binaria: B, kB, MB, GB o TB. */
fun formatDeviceBytes(bytes: Long): String {
    val value = abs(bytes).toDouble()
    return when {
        value >= 1_099_511_627_776.0 ->
            String.format(Locale("es", "ES"), "%.1f TB", bytes / 1_099_511_627_776.0)

        value >= 1_073_741_824.0 ->
            String.format(Locale("es", "ES"), "%.1f GB", bytes / 1_073_741_824.0)

        value >= 1_048_576.0 ->
            String.format(Locale("es", "ES"), "%.1f MB", bytes / 1_048_576.0)

        value >= 1_024.0 ->
            String.format(Locale("es", "ES"), "%.0f kB", bytes / 1_024.0)

        else -> "$bytes B"
    }
}

/** Porcentaje redondeado y limitado a 0..100. */
fun percentOf(part: Long, total: Long): Int {
    if (total <= 0L) return 0
    return ((part.toDouble() / total) * 100.0).toInt().coerceIn(0, 100)
}

/** Fracción usada de 0 a 1, para barras. */
fun usedFraction(total: Long, free: Long): Float {
    if (total <= 0L) return 0f
    val used = (total - free).coerceAtLeast(0L)
    return (used.toDouble() / total).toFloat().coerceIn(0f, 1f)
}

/** Frecuencia en kHz a texto: «2,4 GHz» o «1800 MHz». */
fun formatFrequencyMhz(kiloHertz: Int): String {
    if (kiloHertz <= 0) return "No disponible"
    val mhz = kiloHertz / 1_000.0
    return if (mhz >= 1_000.0) {
        String.format(Locale("es", "ES"), "%.1f GHz", mhz / 1_000.0)
    } else {
        String.format(Locale("es", "ES"), "%.0f MHz", mhz)
    }
}

/** Resolución de pantalla en píxeles. */
fun formatResolution(widthPx: Int, heightPx: Int): String =
    if (widthPx <= 0 || heightPx <= 0) "No disponible" else "$widthPx × $heightPx px"

/** Densidad de pantalla: «420 dpi (xxhdpi)». */
fun formatDensity(dpi: Int): String {
    val bucket = when {
        dpi <= 0 -> return "No disponible"
        dpi <= 140 -> "ldpi"
        dpi <= 200 -> "mdpi"
        dpi <= 280 -> "hdpi"
        dpi <= 400 -> "xhdpi"
        dpi <= 560 -> "xxhdpi"
        else -> "xxxhdpi"
    }
    return "$dpi dpi ($bucket)"
}

/** Versión de Android con su nivel de API. */
fun formatAndroidVersion(release: String, sdk: Int): String =
    if (release.isBlank()) "Android (API $sdk)" else "Android $release (API $sdk)"

/** Texto de un dato que el sistema no expone en esta versión. */
fun unavailable(reason: String = "el sistema no lo expone"): String = "No disponible: $reason"

/** Tamaño del APK con aviso de que solo cuenta el APK base. */
fun formatApkSize(bytes: Long): String =
    if (bytes <= 0L) "No disponible" else formatDeviceBytes(bytes)

/** Milisegundos con dos decimales, para el benchmark. */
fun formatMillis(millis: Long): String =
    if (millis < 1_000L) "$millis ms" else String.format(Locale("es", "ES"), "%.2f s", millis / 1_000.0)

/** Operaciones por segundo legibles: «12,4 M ops/s». */
fun formatOpsPerSecond(opsPerSecond: Double): String = when {
    opsPerSecond >= 1_000_000_000.0 ->
        String.format(Locale("es", "ES"), "%.2f G ops/s", opsPerSecond / 1_000_000_000.0)

    opsPerSecond >= 1_000_000.0 ->
        String.format(Locale("es", "ES"), "%.1f M ops/s", opsPerSecond / 1_000_000.0)

    opsPerSecond >= 1_000.0 ->
        String.format(Locale("es", "ES"), "%.1f k ops/s", opsPerSecond / 1_000.0)

    else -> String.format(Locale("es", "ES"), "%.0f ops/s", opsPerSecond)
}
