package com.alexandersv010.asvtools.feature.printers.gcode

import java.io.BufferedReader
import java.io.IOException
import java.io.InputStream
import java.io.InputStreamReader
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToLong
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Analizador de G-code en streaming.
 *
 * Lee el archivo línea a línea (nunca lo carga entero en memoria) y calcula:
 * tiempo (cabecera del slicer o estimación por movimientos G0/G1 con velocidad
 * F y aceleración aproximada), filamento, altura y número de capas, tamaño y
 * avisos de seguridad (comandos peligrosos, temperaturas fuera de rango, G28
 * fuera de volumen y archivo de otra impresora).
 */
object GcodeAnalyzer {

    private const val DEFAULT_FEED_RATE_MM_MIN = 1500.0
    private const val ACCELERATION_MM_S2 = 1000.0
    private const val NOZZLE_MIN_C = 150.0
    private const val NOZZLE_MAX_C = 300.0
    private const val BED_MIN_C = 0.0
    private const val BED_MAX_C = 120.0
    private const val VOLUME_TOLERANCE_MM = 0.5

    private val commandRegex = Regex("""^([GMgm])\s*(\d+)(?:\.\d+)?(.*)$""")
    private val leadingNumberRegex = Regex("""^[Nn]\d+\s*""")
    private val wordRegex = Regex("""([A-Za-z])\s*([-+]?\d*\.?\d+)""")
    private val axisRegex = Regex("""([XYZxyz])\s*([-+]?\d*\.?\d+)?""")

    private val dangerousCommands = mapOf(
        "M112" to "M112: parada de emergencia",
        "M500" to "M500: guarda ajustes en la EEPROM",
        "M501" to "M501: lee ajustes de la EEPROM",
        "M502" to "M502: restaura los ajustes de fábrica",
        "M503" to "M503: muestra los ajustes de la EEPROM",
        "M997" to "M997: actualiza el firmware de la placa",
        "M999" to "M999: reinicia la placa",
    )
    private val dangerousOrder = listOf("M112", "M500", "M501", "M502", "M503", "M997", "M999")

    suspend fun analyze(
        input: InputStream,
        fileName: String,
        fileSizeBytes: Long? = null,
        options: GcodeAnalysisOptions = GcodeAnalysisOptions(),
    ): GcodeAnalysis = withContext(Dispatchers.IO) {
        analyzeBlocking(input, fileName, fileSizeBytes, options)
    }

    fun analyzeBlocking(
        input: InputStream,
        fileName: String,
        fileSizeBytes: Long? = null,
        options: GcodeAnalysisOptions = GcodeAnalysisOptions(),
    ): GcodeAnalysis {
        var header = GcodeHeader()
        var linesRead = 0L
        var sawGcode = false
        var sawHeader = false

        var absoluteXyz = true
        var absoluteE = true
        var feedRate = 0.0
        var x = 0.0
        var y = 0.0
        var z = 0.0
        var ePos = 0.0
        var minX: Double? = null
        var maxX: Double? = null
        var minY: Double? = null
        var maxY: Double? = null
        var minZ: Double? = null
        var maxZ: Double? = null
        var firstLayerZ: Double? = null

        var filamentMm = 0.0
        var estimatedSeconds = 0.0
        var layerMarkerCount = 0
        var layerChangeCount = 0
        var maxLayerPlusOne = 0
        val dangerousCounts = linkedMapOf<String, Int>()
        var nozzleOutliers = 0
        var nozzleMinOutlier = Double.MAX_VALUE
        var nozzleMaxOutlier = -Double.MAX_VALUE
        var bedOutliers = 0
        var bedMinOutlier = Double.MAX_VALUE
        var bedMaxOutlier = -Double.MAX_VALUE
        var homingCount = 0
        var homingMessage: String? = null

        val reader = try {
            BufferedReader(InputStreamReader(input, Charsets.UTF_8), 64 * 1024)
        } catch (e: Exception) {
            throw GcodeException(GcodeError.UNREADABLE, e)
        }

        try {
            var firstLine = true
            while (true) {
                val rawLine = reader.readLine() ?: break
                linesRead++
                val line = if (firstLine) rawLine.removePrefix("\uFEFF") else rawLine
                firstLine = false
                val trimmed = line.trim()
                if (trimmed.isEmpty()) continue

                if (trimmed.startsWith(";")) {
                    if (GcodeHeaderParser.isHeaderMarker(trimmed)) sawHeader = true
                    GcodeHeaderParser.consume(trimmed, header)?.let { updated -> header = updated }

                    val lowerComment = trimmed.lowercase(Locale.ROOT)
                    if (lowerComment.startsWith(";layer:") || lowerComment.startsWith("; layer:")) {
                        layerMarkerCount++
                        val index = trimmed.substringAfter(':').trim().toIntOrNull()
                        if (index != null) {
                            maxLayerPlusOne = max(maxLayerPlusOne, index + 1)
                        }
                    } else if (lowerComment.contains("layer_change") || lowerComment.contains("layer change")) {
                        layerChangeCount++
                    }
                    continue
                }

                val codePart = trimmed.substringBefore(';').trim()
                if (codePart.isEmpty()) continue
                val code = leadingNumberRegex.replace(codePart, "")
                val match = commandRegex.matchEntire(code.trim())
                if (match == null) {
                    val comment = line.substringAfter(';', "")
                    if (comment.isNotEmpty() && GcodeHeaderParser.isHeaderMarker(comment)) {
                        sawHeader = true
                        GcodeHeaderParser.consume(comment, header)?.let { header = it }
                    }
                    continue
                }
                val letter = match.groupValues[1].uppercase(Locale.ROOT)
                val number = match.groupValues[2].toIntOrNull() ?: continue
                val rest = match.groupValues[3]
                val words = mutableMapOf<String, Double>()
                wordRegex.findAll(rest).forEach { word ->
                    val value = word.groupValues[2].toDoubleOrNull()
                    if (value != null) words[word.groupValues[1].uppercase(Locale.ROOT)] = value
                }
                sawGcode = true

                if (letter == "M") {
                    when (number) {
                        82 -> absoluteE = true
                        83 -> absoluteE = false
                        104, 109 -> {
                            val target = words["S"]
                            if (target != null && target != 0.0 &&
                                (target < NOZZLE_MIN_C || target > NOZZLE_MAX_C)
                            ) {
                                nozzleOutliers++
                                nozzleMinOutlier = minOf(nozzleMinOutlier, target)
                                nozzleMaxOutlier = maxOf(nozzleMaxOutlier, target)
                            }
                        }

                        140, 190 -> {
                            val target = words["S"]
                            if (target != null && target != 0.0 &&
                                (target < BED_MIN_C || target > BED_MAX_C)
                            ) {
                                bedOutliers++
                                bedMinOutlier = minOf(bedMinOutlier, target)
                                bedMaxOutlier = maxOf(bedMaxOutlier, target)
                            }
                        }
                    }
                    val codeName = "M$number"
                    if (codeName in dangerousCommands) {
                        dangerousCounts[codeName] = (dangerousCounts[codeName] ?: 0) + 1
                    }
                } else {
                    when (number) {
                        0, 1 -> {
                            words["F"]?.let { value ->
                                if (value > 0.0) feedRate = value
                            }
                            val oldX = x
                            val oldY = y
                            val oldZ = z
                            val xWord = words["X"]
                            val yWord = words["Y"]
                            val zWord = words["Z"]
                            val eWord = words["E"]

                            if (xWord != null) x = if (absoluteXyz) xWord else x + xWord
                            if (yWord != null) y = if (absoluteXyz) yWord else y + yWord
                            if (zWord != null) z = if (absoluteXyz) zWord else z + zWord

                            if (xWord != null) {
                                minX = if (minX == null) x else minOf(minX!!, x)
                                maxX = if (maxX == null) x else maxOf(maxX!!, x)
                            }
                            if (yWord != null) {
                                minY = if (minY == null) y else minOf(minY!!, y)
                                maxY = if (maxY == null) y else maxOf(maxY!!, y)
                            }
                            if (zWord != null) {
                                minZ = if (minZ == null) z else minOf(minZ!!, z)
                                maxZ = if (maxZ == null) z else maxOf(maxZ!!, z)
                                if (firstLayerZ == null && z > 0.0) firstLayerZ = z
                            }

                            var deltaE = 0.0
                            if (eWord != null) {
                                if (absoluteE) {
                                    deltaE = eWord - ePos
                                    ePos = eWord
                                } else {
                                    deltaE = eWord
                                    ePos += eWord
                                }
                                if (deltaE > 0.0) filamentMm += deltaE
                            }

                            val dx = x - oldX
                            val dy = y - oldY
                            val dz = z - oldZ
                            val travel = sqrt(dx * dx + dy * dy + dz * dz)
                            val movement = when {
                                travel > 0.0 -> travel
                                eWord != null && deltaE != 0.0 -> kotlin.math.abs(deltaE)
                                else -> 0.0
                            }
                            if (movement > 0.0) {
                                val effectiveFeed = if (feedRate > 0.0) {
                                    feedRate
                                } else {
                                    DEFAULT_FEED_RATE_MM_MIN
                                }
                                estimatedSeconds += FilamentMath.estimateMoveSeconds(
                                    distanceMm = movement,
                                    feedRateMmPerMin = effectiveFeed,
                                    accelerationMmPerSec2 = ACCELERATION_MM_S2,
                                )
                            }
                        }

                        28 -> {
                            axisRegex.findAll(rest).forEach { axisMatch ->
                                val axis = axisMatch.groupValues[1].uppercase(Locale.ROOT)
                                val value = axisMatch.groupValues[2].toDoubleOrNull() ?: return@forEach
                                val limit = when (axis) {
                                    "X" -> options.buildVolume.xMm
                                    "Y" -> options.buildVolume.yMm
                                    "Z" -> options.buildVolume.zMm
                                    else -> return@forEach
                                }
                                if (value < 0.0 || value > limit + VOLUME_TOLERANCE_MM) {
                                    homingCount++
                                    if (homingMessage == null) {
                                        homingMessage = "G28 $axis${formatNumber(value)}: fuera del volumen " +
                                            "(máx. $axis ${formatNumber(limit)} mm)"
                                    }
                                }
                            }
                        }

                        90 -> absoluteXyz = true
                        91 -> absoluteXyz = false
                        92 -> {
                            words["X"]?.let { x = it }
                            words["Y"]?.let { y = it }
                            words["Z"]?.let { z = it }
                            words["E"]?.let { ePos = it }
                        }
                    }
                }
            }
        } catch (e: IOException) {
            throw GcodeException(GcodeError.UNREADABLE, e)
        } finally {
            runCatching { reader.close() }
        }

        if (!sawGcode && !sawHeader) {
            throw GcodeException(GcodeError.NOT_GCODE)
        }

        val warnings = mutableListOf<GcodeWarning>()
        dangerousOrder.forEach { code ->
            val count = dangerousCounts[code] ?: return@forEach
            warnings += GcodeWarning(
                kind = GcodeWarningKind.DANGEROUS_COMMAND,
                message = dangerousCommands.getValue(code),
                count = count,
            )
        }
        if (nozzleOutliers > 0) {
            warnings += GcodeWarning(
                kind = GcodeWarningKind.TEMPERATURE_NOZZLE,
                message = "Temperatura de boquilla fuera de 150–300 °C: " +
                    outlierRange(nozzleMinOutlier, nozzleMaxOutlier) + " °C (M104/M109)",
                count = nozzleOutliers,
            )
        }
        if (bedOutliers > 0) {
            warnings += GcodeWarning(
                kind = GcodeWarningKind.TEMPERATURE_BED,
                message = "Temperatura de cama fuera de 0–120 °C: " +
                    outlierRange(bedMinOutlier, bedMaxOutlier) + " °C (M140/M190)",
                count = bedOutliers,
            )
        }
        if (homingCount > 0) {
            warnings += GcodeWarning(
                kind = GcodeWarningKind.HOMING_OUT_OF_RANGE,
                message = homingMessage ?: "G28 fuera del volumen configurado",
                count = homingCount,
            )
        }

        val sizeX = extent(minX, maxX)
        val sizeY = extent(minY, maxY)
        val sizeZ = extent(minZ, maxZ)
        if (options.checkVolume && (sizeX != null || sizeY != null || sizeZ != null)) {
            val volume = options.buildVolume
            val exceeds = (sizeX != null && sizeX > volume.xMm + VOLUME_TOLERANCE_MM) ||
                (sizeY != null && sizeY > volume.yMm + VOLUME_TOLERANCE_MM) ||
                (sizeZ != null && sizeZ > volume.zMm + VOLUME_TOLERANCE_MM)
            if (exceeds) {
                warnings += GcodeWarning(
                    kind = GcodeWarningKind.VOLUME_EXCEEDS_PROFILE,
                    message = "El archivo mide " +
                        "${formatNumber(sizeX ?: 0.0)}×${formatNumber(sizeY ?: 0.0)}×" +
                        "${formatNumber(sizeZ ?: 0.0)} mm y supera el volumen configurado (" +
                        "${formatNumber(volume.xMm)}×${formatNumber(volume.yMm)}×" +
                        "${formatNumber(volume.zMm)} mm).",
                )
            }
        }

        val sliceTime = header.timeSeconds?.takeIf { it > 0L }
        val timeSeconds = sliceTime ?: estimatedSeconds.roundToLong().coerceAtLeast(0L)
        val effectiveFilamentMm = if (filamentMm > 0.0) filamentMm else header.filamentUsedMm ?: 0.0
        val layerCount = header.layerCount ?: when {
            maxLayerPlusOne > 0 -> max(maxLayerPlusOne, layerMarkerCount)
            layerMarkerCount > 0 -> layerMarkerCount
            layerChangeCount > 0 -> layerChangeCount
            else -> null
        }

        return GcodeAnalysis(
            fileName = fileName,
            fileSizeBytes = fileSizeBytes,
            slicer = header.slicer,
            headerMaterial = header.material,
            headerNozzleMm = header.nozzleMm,
            timeSeconds = timeSeconds,
            timeFromSlicer = sliceTime != null,
            filamentMm = effectiveFilamentMm,
            filamentMeters = FilamentMath.meters(effectiveFilamentMm),
            filamentVolumeCm3 = FilamentMath.volumeCm3(effectiveFilamentMm, options.filamentDiameterMm),
            filamentGrams = FilamentMath.grams(
                effectiveFilamentMm,
                options.filamentDiameterMm,
                options.material.densityGCm3,
            ),
            layerHeightMm = header.layerHeightMm ?: firstLayerZ,
            layerCount = layerCount,
            sizeXmm = sizeX,
            sizeYmm = sizeY,
            sizeZmm = sizeZ,
            linesRead = linesRead,
            warnings = warnings,
        )
    }

    private fun extent(min: Double?, max: Double?): Double? =
        if (min != null && max != null) max - min else null

    private fun outlierRange(min: Double, max: Double): String =
        if (min == max) formatNumber(min) else "${formatNumber(min)}–${formatNumber(max)}"

    fun formatNumber(value: Double): String {
        val rounded = kotlin.math.round(value)
        return if (kotlin.math.abs(value - rounded) < 0.05) {
            String.format(Locale.US, "%.0f", value)
        } else {
            String.format(Locale.US, "%.1f", value)
        }
    }
}
