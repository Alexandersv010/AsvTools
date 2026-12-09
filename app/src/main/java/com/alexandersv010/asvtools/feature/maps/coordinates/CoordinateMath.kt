package com.alexandersv010.asvtools.feature.maps.coordinates

import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.round
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/**
 * Conversión de coordenadas con matemáticas propias (WGS84).
 *
 * No toca Android ni Compose: las pruebas JVM cubren el parseo, el formato,
 * UTM y MGRS sin emulador. Todas las funciones devuelven [CoordParse.Err] con
 * un motivo concreto en vez de un resultado inventado.
 */

/** Motivo de un valor que no se puede convertir; la pantalla lo traduce. */
enum class CoordinateError {
    EMPTY,
    INVALID_NUMBER,
    INVALID_FORMAT,
    LATITUDE_RANGE,
    LONGITUDE_RANGE,
    MINUTES_RANGE,
    SECONDS_RANGE,
    HEMISPHERE_CONFLICT,
    WRONG_HEMISPHERE,
    INVALID_ZONE,
    INVALID_BAND,
    EASTING_RANGE,
    NORTHING_RANGE,
    OUTSIDE_UTM,
    INVALID_MGRS,
    MGRS_DIGITS,
    BAND_MISMATCH,
    ZONE_MISMATCH,
}

/** Resultado de una conversión: valor correcto o error explicable. */
sealed interface CoordParse<out T> {
    data class Ok<T>(val value: T) : CoordParse<T>
    data class Err(val error: CoordinateError) : CoordParse<Nothing>
}

/** Punto en grados decimales sobre WGS84. */
data class LatLon(val latitude: Double, val longitude: Double)

/** Coordenada UTM completa; la banda decide el hemisferio. */
data class UtmCoordinate(
    val zone: Int,
    val band: Char,
    val easting: Double,
    val northing: Double,
) {
    val isSouth: Boolean get() = band < 'N'
}

/** Precisión de salida de MGRS: metros y dígitos por eje. */
enum class MgrsPrecision(val meters: Int, val digits: Int) {
    ONE(1, 5),
    TEN(10, 4),
    HUNDRED(100, 3),
}

private enum class Axis(val limit: Double, val hemispheres: String) {
    LATITUDE(90.0, "NS"),
    LONGITUDE(180.0, "EW"),
}

private const val A = 6_378_137.0
private const val F = 1.0 / 298.257223563
private const val E2 = F * (2.0 - F)
private const val EP2 = E2 / (1.0 - E2)
private const val K0 = 0.9996
private const val FALSE_EASTING = 500_000.0
private const val FALSE_NORTHING = 10_000_000.0
private const val BANDS = "CDEFGHJKLMNPQRSTUVWX"
private const val COLUMN_ORIGINS = "AJSAJS"
private const val ROW_ORIGINS = "AFAFAF"

private fun <T> ok(value: T): CoordParse<T> = CoordParse.Ok(value)
private fun err(error: CoordinateError): CoordParse<Nothing> = CoordParse.Err(error)

private fun parseNumber(raw: String): Double? {
    val text = raw
        .trim()
        .replace("\u00A0", "")
        .replace(" ", "")
        .replace(',', '.')
    if (text.isEmpty()) return null
    return text.toDoubleOrNull()?.takeIf { it.isFinite() }
}

private fun parseAngle(raw: String, axis: Axis, parts: Int): CoordParse<Double> {
    if (raw.isBlank()) return err(CoordinateError.EMPTY)
    val text = raw.uppercase().replace('\u2212', '-')
    val hemispheres = text.filter { it in "NSEW" }
    if (hemispheres.length > 1) return err(CoordinateError.HEMISPHERE_CONFLICT)
    val hemisphere = hemispheres.firstOrNull()
    if (hemisphere != null && hemisphere !in axis.hemispheres) {
        return err(CoordinateError.WRONG_HEMISPHERE)
    }

    val numbers = Regex("""[-+]?\d+(?:[.,]\d+)?""")
        .findAll(text)
        .mapNotNull { it.value.replace(',', '.').toDoubleOrNull() }
        .toList()
    if (numbers.size != parts) return err(CoordinateError.INVALID_FORMAT)

    val first = numbers[0]
    val negative = first < 0 || hemisphere == 'S' || hemisphere == 'W'
    if (first < 0 && (hemisphere == 'S' || hemisphere == 'W')) {
        return err(CoordinateError.HEMISPHERE_CONFLICT)
    }

    val degrees = abs(first)
    val minutes = numbers[1]
    val seconds = if (parts == 3) numbers[2] else 0.0
    if (minutes < 0 || minutes >= 60) return err(CoordinateError.MINUTES_RANGE)
    if (seconds < 0 || seconds >= 60) return err(CoordinateError.SECONDS_RANGE)

    val value = degrees + minutes / 60.0 + seconds / 3600.0
    if (value > axis.limit) {
        return err(
            if (axis == Axis.LATITUDE) {
                CoordinateError.LATITUDE_RANGE
            } else {
                CoordinateError.LONGITUDE_RANGE
            },
        )
    }
    return ok(if (negative) -value else value)
}

/** Grados decimales: dos campos, coma o punto. */
fun parseDecimal(latText: String, lonText: String): CoordParse<LatLon> {
    if (latText.isBlank() && lonText.isBlank()) return err(CoordinateError.EMPTY)
    val latitude = parseNumber(latText) ?: return err(CoordinateError.INVALID_NUMBER)
    val longitude = parseNumber(lonText) ?: return err(CoordinateError.INVALID_NUMBER)
    if (latitude !in -90.0..90.0) return err(CoordinateError.LATITUDE_RANGE)
    if (longitude !in -180.0..180.0) return err(CoordinateError.LONGITUDE_RANGE)
    return ok(LatLon(latitude, longitude))
}

/** Grados, minutos y segundos; acepta símbolos y letra de hemisferio. */
fun parseDms(latText: String, lonText: String): CoordParse<LatLon> {
    val latitude = when (val parsed = parseAngle(latText, Axis.LATITUDE, 3)) {
        is CoordParse.Err -> return parsed
        is CoordParse.Ok -> parsed.value
    }
    val longitude = when (val parsed = parseAngle(lonText, Axis.LONGITUDE, 3)) {
        is CoordParse.Err -> return parsed
        is CoordParse.Ok -> parsed.value
    }
    return ok(LatLon(latitude, longitude))
}

/** Grados y minutos decimales; acepta símbolos y letra de hemisferio. */
fun parseDdm(latText: String, lonText: String): CoordParse<LatLon> {
    val latitude = when (val parsed = parseAngle(latText, Axis.LATITUDE, 2)) {
        is CoordParse.Err -> return parsed
        is CoordParse.Ok -> parsed.value
    }
    val longitude = when (val parsed = parseAngle(lonText, Axis.LONGITUDE, 2)) {
        is CoordParse.Err -> return parsed
        is CoordParse.Ok -> parsed.value
    }
    return ok(LatLon(latitude, longitude))
}

/** Zona y banda, este y norte escritos por el usuario. */
fun parseUtm(zoneBand: String, eastingText: String, northingText: String): CoordParse<UtmCoordinate> {
    val match = Regex("""^\s*(\d{1,2})\s*([A-Za-z])\s*$""").find(zoneBand)
        ?: return err(CoordinateError.INVALID_ZONE)
    val zone = match.groupValues[1].toIntOrNull() ?: return err(CoordinateError.INVALID_ZONE)
    if (zone !in 1..60) return err(CoordinateError.INVALID_ZONE)
    val band = match.groupValues[2].uppercase()[0]
    if (band !in BANDS) return err(CoordinateError.INVALID_BAND)

    val easting = parseNumber(eastingText) ?: return err(CoordinateError.INVALID_NUMBER)
    val northing = parseNumber(northingText) ?: return err(CoordinateError.INVALID_NUMBER)
    if (easting !in 100_000.0..900_000.0) return err(CoordinateError.EASTING_RANGE)
    if (northing !in 0.0..FALSE_NORTHING) return err(CoordinateError.NORTHING_RANGE)

    val utm = UtmCoordinate(zone, band, easting, northing)
    val check = toLatLon(utm)
    if (check is CoordParse.Err) return err(check.error)
    return ok(utm)
}

/** Zona y banda UTM a partir de latitud y longitud, con casos de Noruega y Svalbard. */
fun utmZoneFor(latitude: Double, longitude: Double): Int {
    var zone = floor((longitude + 180.0) / 6.0).toInt() + 1
    if (longitude >= 180.0) zone = 60
    zone = zone.coerceIn(1, 60)

    if (latitude >= 56.0 && latitude < 64.0 && longitude >= 3.0 && longitude < 12.0) {
        zone = 32
    }
    if (latitude >= 72.0 && latitude < 84.0) {
        zone = when {
            longitude >= 0.0 && longitude < 9.0 -> 31
            longitude >= 9.0 && longitude < 21.0 -> 33
            longitude >= 21.0 && longitude < 33.0 -> 35
            longitude >= 33.0 && longitude < 42.0 -> 37
            else -> zone
        }
    }
    return zone
}

/** Banda de latitud UTM (C-X, sin I ni O). */
fun utmBandFor(latitude: Double): Char {
    val index = floor((latitude + 80.0) / 8.0).toInt().coerceIn(0, BANDS.length - 1)
    return BANDS[index]
}

/** Latitud y longitud a UTM. Fuera de 80°S–84°N no hay UTM. */
fun toUtm(latLon: LatLon): CoordParse<UtmCoordinate> {
    val latitude = latLon.latitude
    val longitude = latLon.longitude
    if (!latitude.isFinite() || !longitude.isFinite()) {
        return err(CoordinateError.INVALID_NUMBER)
    }
    if (latitude !in -90.0..90.0) return err(CoordinateError.LATITUDE_RANGE)
    if (longitude !in -180.0..180.0) return err(CoordinateError.LONGITUDE_RANGE)
    if (latitude < -80.0 || latitude > 84.0) return err(CoordinateError.OUTSIDE_UTM)

    val zone = utmZoneFor(latitude, longitude)
    val band = utmBandFor(latitude)
    val latRad = Math.toRadians(latitude)
    val lonRad = Math.toRadians(longitude)
    val lonOrigin = (zone - 1) * 6.0 - 180.0 + 3.0
    val dLon = lonRad - Math.toRadians(lonOrigin)

    val sinLat = sin(latRad)
    val cosLat = cos(latRad)
    val tanLat = tan(latRad)
    val n = A / sqrt(1.0 - E2 * sinLat * sinLat)
    val t = tanLat * tanLat
    val c = EP2 * cosLat * cosLat
    val a = cosLat * dLon
    val m = A * (
        (1.0 - E2 / 4.0 - 3.0 * E2 * E2 / 64.0 - 5.0 * E2 * E2 * E2 / 256.0) * latRad -
            (3.0 * E2 / 8.0 + 3.0 * E2 * E2 / 32.0 + 45.0 * E2 * E2 * E2 / 1024.0) *
            sin(2.0 * latRad) +
            (15.0 * E2 * E2 / 256.0 + 45.0 * E2 * E2 * E2 / 1024.0) * sin(4.0 * latRad) -
            (35.0 * E2 * E2 * E2 / 3072.0) * sin(6.0 * latRad)
        )

    val easting = K0 * n * (
        a + (1.0 - t + c) * a * a * a / 6.0 +
            (5.0 - 18.0 * t + t * t + 72.0 * c - 58.0 * EP2) * a.pow(5) / 120.0
        ) + FALSE_EASTING
    var northing = K0 * (
        m + n * tanLat * (
            a * a / 2.0 +
                (5.0 - t + 9.0 * c + 4.0 * c * c) * a.pow(4) / 24.0 +
                (61.0 - 58.0 * t + t * t + 600.0 * c - 330.0 * EP2) * a.pow(6) / 720.0
            )
        )
    if (latitude < 0.0) northing += FALSE_NORTHING

    return ok(UtmCoordinate(zone, band, easting, northing))
}

/** UTM a latitud y longitud; valida zona, banda, rango y coherencia. */
fun toLatLon(utm: UtmCoordinate): CoordParse<LatLon> {
    if (utm.zone !in 1..60) return err(CoordinateError.INVALID_ZONE)
    if (utm.band !in BANDS) return err(CoordinateError.INVALID_BAND)
    if (!utm.easting.isFinite() || utm.easting !in 100_000.0..900_000.0) {
        return err(CoordinateError.EASTING_RANGE)
    }
    if (!utm.northing.isFinite() || utm.northing !in 0.0..FALSE_NORTHING) {
        return err(CoordinateError.NORTHING_RANGE)
    }

    val x = utm.easting - FALSE_EASTING
    val y = if (utm.isSouth) utm.northing - FALSE_NORTHING else utm.northing
    val e1 = (1.0 - sqrt(1.0 - E2)) / (1.0 + sqrt(1.0 - E2))
    val m = y / K0
    val mu = m / (A * (1.0 - E2 / 4.0 - 3.0 * E2 * E2 / 64.0 - 5.0 * E2 * E2 * E2 / 256.0))
    val phi1 = mu +
        (3.0 * e1 / 2.0 - 27.0 * e1.pow(3) / 32.0) * sin(2.0 * mu) +
        (21.0 * e1 * e1 / 16.0 - 55.0 * e1.pow(4) / 32.0) * sin(4.0 * mu) +
        (151.0 * e1.pow(3) / 96.0) * sin(6.0 * mu) +
        (1097.0 * e1.pow(4) / 512.0) * sin(8.0 * mu)

    val sinPhi = sin(phi1)
    val cosPhi = cos(phi1)
    val tanPhi = tan(phi1)
    val n1 = A / sqrt(1.0 - E2 * sinPhi * sinPhi)
    val t1 = tanPhi * tanPhi
    val c1 = EP2 * cosPhi * cosPhi
    val r1 = A * (1.0 - E2) / (1.0 - E2 * sinPhi * sinPhi).pow(1.5)
    val d = x / (n1 * K0)

    val latRad = phi1 - (n1 * tanPhi / r1) * (
        d * d / 2.0 -
            (5.0 + 3.0 * t1 + 10.0 * c1 - 4.0 * c1 * c1 - 9.0 * EP2) * d.pow(4) / 24.0 +
            (61.0 + 90.0 * t1 + 298.0 * c1 + 45.0 * t1 * t1 - 252.0 * EP2 - 3.0 * c1 * c1) *
            d.pow(6) / 720.0
        )
    val lonOrigin = (utm.zone - 1) * 6.0 - 180.0 + 3.0
    val longitude = lonOrigin + Math.toDegrees(
        (
            d - (1.0 + 2.0 * t1 + c1) * d.pow(3) / 6.0 +
                (5.0 - 2.0 * c1 + 28.0 * t1 - 3.0 * c1 * c1 + 8.0 * EP2 + 24.0 * t1 * t1) *
                d.pow(5) / 120.0
            ) / cosPhi,
    )

    val latitude = Math.toDegrees(latRad)
    if (latitude !in -80.0..84.0) return err(CoordinateError.OUTSIDE_UTM)
    if (longitude !in -180.0..180.0) return err(CoordinateError.LONGITUDE_RANGE)
    if (!bandMatches(utm.band, latitude)) return err(CoordinateError.BAND_MISMATCH)
    if (utmZoneFor(latitude, longitude) != utm.zone) return err(CoordinateError.ZONE_MISMATCH)
    return ok(LatLon(latitude, longitude))
}

private fun bandMatches(band: Char, latitude: Double): Boolean {
    val index = BANDS.indexOf(band)
    if (index < 0) return false
    val min = -80.0 + index * 8.0
    val max = if (band == 'X') 84.0 else min + 8.0
    return latitude >= min - 0.01 && latitude <= max + 0.01
}

/** Punto a texto MGRS con la precisión pedida (truncado, como el estándar). */
fun toMgrs(utm: UtmCoordinate, precision: MgrsPrecision): CoordParse<String> {
    if (utm.zone !in 1..60) return err(CoordinateError.INVALID_ZONE)
    if (utm.band !in BANDS) return err(CoordinateError.INVALID_BAND)
    if (!utm.easting.isFinite() || utm.easting !in 100_000.0..900_000.0) {
        return err(CoordinateError.EASTING_RANGE)
    }
    if (!utm.northing.isFinite() || utm.northing !in 0.0..FALSE_NORTHING) {
        return err(CoordinateError.NORTHING_RANGE)
    }

    val set = (utm.zone - 1) % 6
    val column = floor(utm.easting / 100_000.0).toInt()
    if (column !in 1..8) return err(CoordinateError.EASTING_RANGE)
    val row = floor(utm.northing / 100_000.0).toInt() % 20
    val columnLetter = advanceLetter(COLUMN_ORIGINS[set], column - 1, 'Z')
    val rowLetter = advanceLetter(ROW_ORIGINS[set], row, 'V')
    val scale = 10.0.pow(5 - precision.digits)
    val eastingDigits = ((utm.easting.toInt() % 100_000) / scale).toInt()
    val northingDigits = ((utm.northing.toInt() % 100_000) / scale).toInt()

    return ok(
        buildString {
            append(utm.zone)
            append(utm.band)
            append(columnLetter)
            append(rowLetter)
            append(eastingDigits.toString().padStart(precision.digits, '0'))
            append(northingDigits.toString().padStart(precision.digits, '0'))
        },
    )
}

/** MGRS a latitud y longitud; el punto devuelto es el centro de la cuadrícula. */
fun parseMgrs(raw: String): CoordParse<LatLon> {
    val text = raw.uppercase().replace(" ", "")
    if (text.isEmpty()) return err(CoordinateError.EMPTY)

    val zoneDigits = text.takeWhile { it.isDigit() }
    if (zoneDigits.isEmpty() || zoneDigits.length > 2) return err(CoordinateError.INVALID_MGRS)
    val rest = text.drop(zoneDigits.length)
    if (rest.length < 3) return err(CoordinateError.INVALID_MGRS)

    val zone = zoneDigits.toIntOrNull() ?: return err(CoordinateError.INVALID_ZONE)
    if (zone !in 1..60) return err(CoordinateError.INVALID_ZONE)
    val band = rest[0]
    if (band !in BANDS) return err(CoordinateError.INVALID_BAND)
    val columnLetter = rest[1]
    val rowLetter = rest[2]
    val digits = rest.drop(3)
    if (digits.length !in setOf(6, 8, 10) || !digits.all { it.isDigit() }) {
        return err(CoordinateError.MGRS_DIGITS)
    }

    val set = (zone - 1) % 6
    val columnIndex = letterIndex(COLUMN_ORIGINS[set], columnLetter, 'Z', 8)
        ?: return err(CoordinateError.INVALID_MGRS)
    val rowIndex = letterIndex(ROW_ORIGINS[set], rowLetter, 'V', 20)
        ?: return err(CoordinateError.INVALID_MGRS)

    val digitsPerAxis = digits.length / 2
    val scale = 10.0.pow(5 - digitsPerAxis)
    val eastingDigits = digits.take(digitsPerAxis).toInt()
    val northingDigits = digits.drop(digitsPerAxis).toInt()

    val easting = 100_000.0 + columnIndex * 100_000.0 +
        eastingDigits * scale + scale / 2.0
    var northing = rowIndex * 100_000.0
    val minimum = minNorthing(band)
    while (northing < minimum) northing += 2_000_000.0
    northing += northingDigits * scale + scale / 2.0
    if (northing > FALSE_NORTHING) return err(CoordinateError.NORTHING_RANGE)

    return toLatLon(UtmCoordinate(zone, band, easting, northing))
}

private fun advanceLetter(origin: Char, steps: Int, max: Char): Char {
    var current = origin
    repeat(steps) {
        do {
            current = if (current >= max) 'A' else current + 1
        } while (current == 'I' || current == 'O')
    }
    return current
}

private fun letterIndex(origin: Char, letter: Char, max: Char, count: Int): Int? {
    var current = origin
    for (index in 0 until count) {
        if (current == letter) return index
        do {
            current = if (current >= max) 'A' else current + 1
        } while (current == 'I' || current == 'O')
    }
    return null
}

private fun minNorthing(band: Char): Double = when (band) {
    'C' -> 1_100_000.0
    'D' -> 2_000_000.0
    'E' -> 2_800_000.0
    'F' -> 3_700_000.0
    'G' -> 4_600_000.0
    'H' -> 5_500_000.0
    'J' -> 6_400_000.0
    'K' -> 7_300_000.0
    'L' -> 8_200_000.0
    'M' -> 9_100_000.0
    'N' -> 0.0
    'P' -> 800_000.0
    'Q' -> 1_700_000.0
    'R' -> 2_600_000.0
    'S' -> 3_500_000.0
    'T' -> 4_400_000.0
    'U' -> 5_300_000.0
    'V' -> 6_200_000.0
    'W' -> 7_000_000.0
    'X' -> 7_900_000.0
    else -> 0.0
}

/** Texto decimal con seis decimales y punto, listo para copiar. */
fun formatDecimal(latLon: LatLon): String = String.format(
    Locale.US,
    "%.6f, %.6f",
    latLon.latitude,
    latLon.longitude,
)

/** Texto en grados, minutos y segundos con hemisferio. */
fun formatDms(latLon: LatLon): String =
    "${formatDmsValue(latLon.latitude, Axis.LATITUDE)}, ${formatDmsValue(latLon.longitude, Axis.LONGITUDE)}"

/** Texto en grados y minutos decimales con hemisferio. */
fun formatDdm(latLon: LatLon): String =
    "${formatDdmValue(latLon.latitude, Axis.LATITUDE)}, ${formatDdmValue(latLon.longitude, Axis.LONGITUDE)}"

/** Texto UTM con zona, banda, este y norte redondeados al metro. */
fun formatUtm(utm: UtmCoordinate): String = String.format(
    Locale.US,
    "%d%s %d %d",
    utm.zone,
    utm.band,
    round(utm.easting).toInt(),
    round(utm.northing).toInt(),
)

private fun formatDmsValue(value: Double, axis: Axis): String {
    val hemisphere = when {
        axis == Axis.LATITUDE && value >= 0.0 -> "N"
        axis == Axis.LATITUDE -> "S"
        value >= 0.0 -> "E"
        else -> "W"
    }
    val totalSeconds = abs(value) * 3600.0
    var degrees = floor(totalSeconds / 3600.0).toInt()
    var remainder = totalSeconds - degrees * 3600.0
    var minutes = floor(remainder / 60.0).toInt()
    var seconds = remainder - minutes * 60.0
    if (seconds >= 59.995) {
        seconds = 0.0
        minutes += 1
        if (minutes >= 60) {
            minutes = 0
            degrees += 1
        }
    }
    return String.format(Locale.US, "%d°%02d′%05.2f″ %s", degrees, minutes, seconds, hemisphere)
}

private fun formatDdmValue(value: Double, axis: Axis): String {
    val hemisphere = when {
        axis == Axis.LATITUDE && value >= 0.0 -> "N"
        axis == Axis.LATITUDE -> "S"
        value >= 0.0 -> "E"
        else -> "W"
    }
    val totalMinutes = abs(value) * 60.0
    var degrees = floor(totalMinutes / 60.0).toInt()
    var minutes = totalMinutes - degrees * 60.0
    if (minutes >= 59.99995) {
        minutes = 0.0
        degrees += 1
    }
    return String.format(Locale.US, "%d°%07.4f′ %s", degrees, minutes, hemisphere)
}
