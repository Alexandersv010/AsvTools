package com.alexandersv010.asvtools.feature.calc.materials

import kotlin.math.ceil

/** Modos de la calculadora de materiales de obra. */
enum class MaterialsMode {
    PAINT,
    TILES,
    FLOOR,
    CONCRETE,
}

data class PaintResult(
    val liters: Double,
    val cans: Int,
    val canLiters: Double,
)

data class TilesResult(
    val tiles: Int,
    val boxes: Int,
    val rawTiles: Double,
    val piecesPerBox: Int,
)

data class FloorResult(
    val areaWithWasteM2: Double,
    val boxes: Int,
    val coveragePerBoxM2: Double,
)

data class ConcreteResult(
    val volumeM3: Double,
    val volumeWithWasteM3: Double,
    val sacks: Int,
    val sackYieldLiters: Double,
)

/** Cálculos de pintura, baldosas, suelo y hormigón con valores editables. */
object MaterialsMath {

    fun paint(
        areaM2: Double,
        coats: Double,
        yieldM2PerLiter: Double,
        canLiters: Double,
    ): PaintResult? {
        if (!areaM2.isFinite() || !coats.isFinite() || !yieldM2PerLiter.isFinite() || !canLiters.isFinite()) return null
        if (areaM2 <= 0.0 || coats <= 0.0 || yieldM2PerLiter <= 0.0 || canLiters <= 0.0) return null
        val liters = areaM2 * coats / yieldM2PerLiter
        val cans = ceil(liters / canLiters - 1e-9).toInt().coerceAtLeast(1)
        return PaintResult(liters = liters, cans = cans, canLiters = canLiters)
    }

    fun tiles(
        areaM2: Double,
        tileLengthCm: Double,
        tileWidthCm: Double,
        wastePercent: Double,
        piecesPerBox: Int,
    ): TilesResult? {
        if (!areaM2.isFinite() || !tileLengthCm.isFinite() || !tileWidthCm.isFinite() || !wastePercent.isFinite()) return null
        if (areaM2 <= 0.0 || tileLengthCm <= 0.0 || tileWidthCm <= 0.0 || wastePercent < 0.0 || piecesPerBox <= 0) return null
        val tileAreaM2 = (tileLengthCm / 100.0) * (tileWidthCm / 100.0)
        val rawTiles = areaM2 / tileAreaM2
        val total = ceil(rawTiles * (1.0 + wastePercent / 100.0) - 1e-9).toInt().coerceAtLeast(1)
        val boxes = ceil(total.toDouble() / piecesPerBox - 1e-9).toInt().coerceAtLeast(1)
        return TilesResult(
            tiles = total,
            boxes = boxes,
            rawTiles = rawTiles,
            piecesPerBox = piecesPerBox,
        )
    }

    fun floor(
        areaM2: Double,
        coveragePerBoxM2: Double,
        wastePercent: Double,
    ): FloorResult? {
        if (!areaM2.isFinite() || !coveragePerBoxM2.isFinite() || !wastePercent.isFinite()) return null
        if (areaM2 <= 0.0 || coveragePerBoxM2 <= 0.0 || wastePercent < 0.0) return null
        val withWaste = areaM2 * (1.0 + wastePercent / 100.0)
        val boxes = ceil(withWaste / coveragePerBoxM2 - 1e-9).toInt().coerceAtLeast(1)
        return FloorResult(
            areaWithWasteM2 = withWaste,
            boxes = boxes,
            coveragePerBoxM2 = coveragePerBoxM2,
        )
    }

    fun concrete(
        lengthM: Double,
        widthM: Double,
        thicknessCm: Double,
        wastePercent: Double,
        sackYieldLiters: Double,
    ): ConcreteResult? {
        if (!lengthM.isFinite() || !widthM.isFinite() || !thicknessCm.isFinite() ||
            !wastePercent.isFinite() || !sackYieldLiters.isFinite()
        ) return null
        if (lengthM <= 0.0 || widthM <= 0.0 || thicknessCm <= 0.0 || wastePercent < 0.0 || sackYieldLiters <= 0.0) return null
        val volume = lengthM * widthM * (thicknessCm / 100.0)
        val withWaste = volume * (1.0 + wastePercent / 100.0)
        val sacks = ceil(withWaste / (sackYieldLiters / 1_000.0) - 1e-9).toInt().coerceAtLeast(1)
        return ConcreteResult(
            volumeM3 = volume,
            volumeWithWasteM3 = withWaste,
            sacks = sacks,
            sackYieldLiters = sackYieldLiters,
        )
    }

    /** Acepta coma o punto decimal; devuelve null si el texto no es un número. */
    fun parseNumber(raw: String): Double? =
        raw.trim().replace(',', '.').toDoubleOrNull()?.takeIf { value -> value.isFinite() }
}
