package com.alexandersv010.asvtools.feature.networktools.bufferbloat

import androidx.annotation.StringRes
import com.alexandersv010.asvtools.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Latencia con unidad, o guion largo si no hay dato. */
internal fun formatBufferbloatMs(value: Double?): String =
    value?.let { latency -> String.format(Locale.getDefault(), "%.0f ms", latency) } ?: "—"

/** Aumento porcentual con un decimal. */
internal fun formatBufferbloatIncrease(value: Double?): String =
    value?.let { percent -> String.format(Locale.getDefault(), "%+.1f %%", percent) } ?: "—"

/** Fecha y hora cortas del resultado. */
internal fun formatBufferbloatTimestamp(timestamp: Long): String =
    SimpleDateFormat("dd MMM HH:mm", Locale.getDefault()).format(Date(timestamp))

/** Bytes de la carga en MB, para explicar por qué el resultado es fiable o no. */
internal fun formatBufferbloatBytes(bytes: Long): String =
    String.format(Locale.getDefault(), "%.1f MB", bytes / 1_000_000.0)

/** Convierte la nota guardada en Room a la nota de la UI. */
internal fun bufferbloatGradeOf(value: String): BufferbloatGrade? =
    BufferbloatGrade.entries.firstOrNull { grade -> grade.name == value }

@StringRes
internal fun BufferbloatGrade.labelRes(): Int = when (this) {
    BufferbloatGrade.A -> R.string.bufferbloat_grade_a
    BufferbloatGrade.B -> R.string.bufferbloat_grade_b
    BufferbloatGrade.C -> R.string.bufferbloat_grade_c
    BufferbloatGrade.D -> R.string.bufferbloat_grade_d
    BufferbloatGrade.E -> R.string.bufferbloat_grade_e
    BufferbloatGrade.F -> R.string.bufferbloat_grade_f
}

@StringRes
internal fun BufferbloatGrade.explanationRes(): Int = when (this) {
    BufferbloatGrade.A -> R.string.bufferbloat_explanation_a
    BufferbloatGrade.B -> R.string.bufferbloat_explanation_b
    BufferbloatGrade.C -> R.string.bufferbloat_explanation_c
    BufferbloatGrade.D -> R.string.bufferbloat_explanation_d
    BufferbloatGrade.E -> R.string.bufferbloat_explanation_e
    BufferbloatGrade.F -> R.string.bufferbloat_explanation_f
}

@StringRes
internal fun BufferbloatPhase.labelRes(): Int = when (this) {
    BufferbloatPhase.IDLE -> R.string.bufferbloat_phase_idle
    BufferbloatPhase.BASELINE -> R.string.bufferbloat_phase_baseline
    BufferbloatPhase.LOAD -> R.string.bufferbloat_phase_load
    BufferbloatPhase.RECOVERY -> R.string.bufferbloat_phase_recovery
    BufferbloatPhase.FINISHED -> R.string.bufferbloat_phase_finished
    BufferbloatPhase.CANCELLED -> R.string.bufferbloat_phase_cancelled
    BufferbloatPhase.FAILED -> R.string.bufferbloat_phase_failed
}

@StringRes
internal fun BufferbloatError.messageRes(): Int = when (this) {
    BufferbloatError.NO_NETWORK -> R.string.bufferbloat_error_no_network
    BufferbloatError.NO_LATENCY -> R.string.bufferbloat_error_no_latency
    BufferbloatError.UNEXPECTED -> R.string.bufferbloat_error_unexpected
}
