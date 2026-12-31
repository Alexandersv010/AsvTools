package com.alexandersv010.asvtools.feature.device.secondhand

import kotlin.math.min

/** Valoración final del chequeo de segunda mano. */
enum class SecondHandGrade {
    EXCELLENT,
    GOOD,
    FAIR,
    CHECK,
}

/** Datos medidos en el chequeo del móvil. */
data class SecondHandInput(
    val writeMbps: Double,
    val readMbps: Double,
    val pixelsTested: Boolean,
    val pixelsOk: Boolean,
    val sensorCount: Int,
    val accelerometerOk: Boolean,
    val batteryHealthGood: Boolean,
    val batteryLevelPercent: Int,
    val cycleCount: Int?,
)

/** Informe con desglose de puntos sobre 100. */
data class SecondHandReport(
    val total: Int,
    val storageScore: Int,
    val pixelScore: Int,
    val sensorScore: Int,
    val batteryScore: Int,
    val grade: SecondHandGrade,
    val pendingPixelTest: Boolean,
)

/** Puntuación orientativa del chequeo de segunda mano. */
object SecondHandMath {

    fun storageScore(writeMbps: Double, readMbps: Double): Int {
        val write = writeMbps.coerceAtLeast(0.0)
        val read = readMbps.coerceAtLeast(0.0)
        val writePart = min(15.0, write / 100.0 * 15.0)
        val readPart = min(15.0, read / 300.0 * 15.0)
        return (writePart + readPart).toInt().coerceIn(0, 30)
    }

    fun pixelScore(tested: Boolean, ok: Boolean): Int = when {
        !tested -> 0
        ok -> 20
        else -> 0
    }

    fun sensorScore(sensorCount: Int, accelerometerOk: Boolean): Int {
        if (!accelerometerOk) return 0
        return min(20, 5 + (sensorCount.coerceAtLeast(0) * 3) / 2).coerceIn(0, 20)
    }

    fun batteryScore(
        healthGood: Boolean,
        levelPercent: Int,
        cycleCount: Int?,
    ): Int {
        var score = if (healthGood) 20 else 0
        if (levelPercent >= 20) score += 5
        score += when {
            cycleCount == null -> 3
            cycleCount <= 500 -> 5
            cycleCount <= 800 -> 2
            else -> 0
        }
        return score.coerceIn(0, 30)
    }

    fun grade(total: Int): SecondHandGrade = when {
        total >= 85 -> SecondHandGrade.EXCELLENT
        total >= 70 -> SecondHandGrade.GOOD
        total >= 50 -> SecondHandGrade.FAIR
        else -> SecondHandGrade.CHECK
    }

    fun evaluate(input: SecondHandInput): SecondHandReport {
        val storage = storageScore(input.writeMbps, input.readMbps)
        val pixels = pixelScore(input.pixelsTested, input.pixelsOk)
        val sensors = sensorScore(input.sensorCount, input.accelerometerOk)
        val battery = batteryScore(input.batteryHealthGood, input.batteryLevelPercent, input.cycleCount)
        val total = (storage + pixels + sensors + battery).coerceIn(0, 100)
        return SecondHandReport(
            total = total,
            storageScore = storage,
            pixelScore = pixels,
            sensorScore = sensors,
            batteryScore = battery,
            grade = grade(total),
            pendingPixelTest = !input.pixelsTested,
        )
    }
}
