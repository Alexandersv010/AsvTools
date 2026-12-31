package com.alexandersv010.asvtools.feature.system.battery

import java.util.Locale
import kotlin.math.abs

/** Tipo de aviso de carga. */
enum class BatteryAlertKind {
    HIGH_LEVEL,
    LOW_LEVEL,
    HIGH_TEMP,
}

/** Aviso guardado en local. [threshold] es % o °C según el tipo. */
data class BatteryAlert(
    val id: Long,
    val kind: BatteryAlertKind,
    val threshold: Double,
    val enabled: Boolean = true,
)

/** Lectura mínima de batería que necesitan los avisos. */
data class BatterySnapshot(
    val level: Int,
    val temperatureC: Double,
)

/** Resultado de evaluar los avisos con una lectura. */
data class BatteryAlertEvaluation(
    val triggered: List<BatteryAlert>,
    val nextLatched: Set<Long>,
)

/**
 * Reglas puras de los avisos de carga.
 *
 * Cada aviso se dispara una vez al cruzar su umbral y solo se vuelve a armar
 * cuando la batería retrocede unos márgenes (histéresis), para no repetir la
 * notificación en cada lectura.
 */
object BatteryAlertMath {

    const val MIN_PERCENT = 1
    const val MAX_PERCENT = 100
    const val MIN_TEMP_C = 20.0
    const val MAX_TEMP_C = 70.0
    const val LEVEL_REARM_MARGIN = 3
    const val TEMP_REARM_MARGIN = 2.0

    /** Umbral sugerido para un aviso nuevo de cada tipo. */
    fun defaultThreshold(kind: BatteryAlertKind): Double = when (kind) {
        BatteryAlertKind.HIGH_LEVEL -> 90.0
        BatteryAlertKind.LOW_LEVEL -> 20.0
        BatteryAlertKind.HIGH_TEMP -> 42.0
    }

    /**
     * Lee el umbral escrito a mano. En porcentaje exige entero entre 1 y 100;
     * en temperatura acepta decimales entre 20 y 70 °C, con coma o punto.
     */
    fun parseThreshold(kind: BatteryAlertKind, raw: String): Double? {
        val clean = raw.trim().replace(',', '.')
        if (clean.isEmpty()) return null
        val value = clean.toDoubleOrNull() ?: return null
        if (!value.isFinite()) return null
        return when (kind) {
            BatteryAlertKind.HIGH_LEVEL, BatteryAlertKind.LOW_LEVEL -> {
                if (value % 1.0 != 0.0) return null
                value.takeIf { it >= MIN_PERCENT && it <= MAX_PERCENT }
            }

            BatteryAlertKind.HIGH_TEMP -> value.takeIf {
                it >= MIN_TEMP_C && it <= MAX_TEMP_C && abs(it * 10 - (it * 10).toLong()) < 1e-9
            }
        }
    }

    /** Texto del umbral para editar: 90 o 42,5. */
    fun formatThreshold(kind: BatteryAlertKind, threshold: Double): String = when (kind) {
        BatteryAlertKind.HIGH_LEVEL, BatteryAlertKind.LOW_LEVEL -> threshold.toInt().toString()
        BatteryAlertKind.HIGH_TEMP -> {
            val text = String.format(Locale.US, "%.1f", threshold).trimEnd('0').trimEnd('.')
            text.replace('.', ',')
        }
    }

    fun evaluate(
        alerts: List<BatteryAlert>,
        snapshot: BatterySnapshot,
        latched: Set<Long>,
    ): BatteryAlertEvaluation {
        val triggered = mutableListOf<BatteryAlert>()
        val nextLatched = mutableSetOf<Long>()

        alerts.forEach { alert ->
            if (!alert.enabled) return@forEach

            val reached = when (alert.kind) {
                BatteryAlertKind.HIGH_LEVEL -> snapshot.level >= alert.threshold
                BatteryAlertKind.LOW_LEVEL -> snapshot.level <= alert.threshold
                BatteryAlertKind.HIGH_TEMP -> snapshot.temperatureC >= alert.threshold
            }
            val rearmed = when (alert.kind) {
                BatteryAlertKind.HIGH_LEVEL ->
                    snapshot.level <= alert.threshold - LEVEL_REARM_MARGIN
                BatteryAlertKind.LOW_LEVEL ->
                    snapshot.level >= alert.threshold + LEVEL_REARM_MARGIN
                BatteryAlertKind.HIGH_TEMP ->
                    snapshot.temperatureC <= alert.threshold - TEMP_REARM_MARGIN
            }

            if (reached) {
                nextLatched += alert.id
                if (alert.id !in latched) triggered += alert
            } else if (latched.contains(alert.id) && !rearmed) {
                nextLatched += alert.id
            }
        }

        return BatteryAlertEvaluation(
            triggered = triggered,
            nextLatched = nextLatched,
        )
    }
}
