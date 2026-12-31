package com.alexandersv010.asvtools.feature.compass.sunmoon

import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.util.Locale
import java.util.TimeZone
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

/** Coordenada geográfica para los cálculos astronómicos. */
data class GeoPoint(
    val latitudeDeg: Double,
    val longitudeDeg: Double,
)

/** Posición horizontal de un astro: acimut desde el norte y elevación. */
data class HorizontalPosition(
    val azimuthDeg: Double,
    val elevationDeg: Double,
)

/** Salida y puesta del sol para un día UTC. */
data class SunRiseSet(
    val riseUtcMillis: Long?,
    val setUtcMillis: Long?,
    val polarDay: Boolean,
    val polarNight: Boolean,
) {
    val hasRiseAndSet: Boolean get() = riseUtcMillis != null && setUtcMillis != null
}

/** Posición eclíptica y ecuatorial de la luna. */
data class MoonEcliptic(
    val longitudeDeg: Double,
    val latitudeDeg: Double,
    val distanceKm: Double,
    val rightAscensionDeg: Double,
    val declinationDeg: Double,
)

/**
 * Cálculos astronómicos propios para el rumbo del sol y de la luna.
 *
 * El sol usa las fórmulas de baja precisión de la NOAA (posición aparente a
 * partir del día juliano). La luna usa las series truncadas de Meeus/Schlyter
 * con los términos principales de perturbación. Todo es Kotlin puro: no usa
 * red ni sensores, y las pruebas JVM comprueban fechas y lugares conocidos.
 */
object SunMoonMath {

    private const val DAY_MILLIS = 86_400_000.0
    private const val J2000 = 2451545.0
    private const val J2000_EPOCH_DAYS = 2451543.5
    private const val DEG_TO_RAD = Math.PI / 180.0
    private const val RAD_TO_DEG = 180.0 / Math.PI

    /** Refracción estándar de la salida y la puesta del sol. */
    private const val SUNRISE_ZENITH_DEG = 90.833

    /** Día juliano a partir de milisegundos Unix UTC. */
    fun julianDay(epochMillis: Long): Double =
        epochMillis / DAY_MILLIS + 2440587.5

    /** Normaliza un ángulo a [0, 360). */
    fun normalizeDegrees(degrees: Double): Double {
        val wrapped = degrees % 360.0
        return if (wrapped < 0.0) wrapped + 360.0 else wrapped
    }

    /** Acimut y elevación del sol para un instante y un lugar. */
    fun sunPosition(epochMillis: Long, latitudeDeg: Double, longitudeDeg: Double): HorizontalPosition {
        val jd = julianDay(epochMillis)
        val d = jd - J2000
        val meanLongitude = 280.459 + 0.98564736 * d
        val meanAnomaly = (357.529 + 0.98560028 * d) * DEG_TO_RAD
        val eclipticLongitude = meanLongitude +
            1.915 * sin(meanAnomaly) +
            0.020 * sin(2.0 * meanAnomaly)
        val obliquity = (23.439 - 0.00000036 * d) * DEG_TO_RAD

        val rightAscension = normalizeDegrees(
            atan2(cos(obliquity) * sin(eclipticLongitude * DEG_TO_RAD), cos(eclipticLongitude * DEG_TO_RAD)) *
                RAD_TO_DEG,
        )
        val declination = asin(sin(obliquity) * sin(eclipticLongitude * DEG_TO_RAD)) * RAD_TO_DEG

        return horizontal(epochMillis, latitudeDeg, longitudeDeg, rightAscension, declination)
    }

    /** Posición eclíptica, ecuatorial y distancia de la luna. */
    fun moonEcliptic(epochMillis: Long): MoonEcliptic {
        val d = julianDay(epochMillis) - J2000_EPOCH_DAYS

        val ascendingNode = normalizeDegrees(125.1228 - 0.0529538083 * d)
        val inclination = 5.1454
        val perihelion = normalizeDegrees(318.0634 + 0.1643573223 * d)
        val meanAnomaly = normalizeDegrees(115.3654 + 13.0649929509 * d)
        val eccentricity = 0.054900
        val semiMajorAxis = 60.2666

        // Ecuación de Kepler en grados (tres iteraciones bastan para la luna).
        val mRad = meanAnomaly * DEG_TO_RAD
        var eccentricAnomaly = meanAnomaly + eccentricity * RAD_TO_DEG * sin(mRad) *
            (1.0 + eccentricity * cos(mRad))
        repeat(3) {
            val eRad = eccentricAnomaly * DEG_TO_RAD
            val delta = (eccentricAnomaly - eccentricity * RAD_TO_DEG * sin(eRad) - meanAnomaly) /
                (1.0 - eccentricity * cos(eRad))
            eccentricAnomaly -= delta
        }
        val eRad = eccentricAnomaly * DEG_TO_RAD
        val xv = semiMajorAxis * (cos(eRad) - eccentricity)
        val yv = semiMajorAxis * sqrt(1.0 - eccentricity * eccentricity) * sin(eRad)
        val trueAnomaly = atan2(yv, xv)
        val radius = sqrt(xv * xv + yv * yv)

        val nRad = ascendingNode * DEG_TO_RAD
        val iRad = inclination * DEG_TO_RAD
        val u = trueAnomaly + perihelion * DEG_TO_RAD
        val xh = radius * (cos(nRad) * cos(u) - sin(nRad) * sin(u) * cos(iRad))
        val yh = radius * (sin(nRad) * cos(u) + cos(nRad) * sin(u) * cos(iRad))
        val zh = radius * sin(u) * sin(iRad)

        var longitude = atan2(yh, xh) * RAD_TO_DEG
        var latitude = atan2(zh, sqrt(xh * xh + yh * yh)) * RAD_TO_DEG

        // Perturbaciones principales (Meeus, capítulo 47, términos abreviados).
        val sunMeanLongitude = normalizeDegrees(280.460 + 0.9856474 * d)
        val sunMeanAnomaly = normalizeDegrees(357.528 + 0.9856003 * d)
        val moonMeanAnomaly = meanAnomaly
        val moonMeanLongitude = normalizeDegrees(ascendingNode + perihelion + meanAnomaly)
        val elongation = normalizeDegrees(moonMeanLongitude - sunMeanLongitude)
        val argumentLatitude = normalizeDegrees(moonMeanLongitude - ascendingNode)

        longitude += -1.274 * sinDeg(moonMeanAnomaly - 2.0 * elongation) +
            0.658 * sinDeg(2.0 * elongation) -
            0.186 * sinDeg(sunMeanAnomaly) -
            0.059 * sinDeg(2.0 * moonMeanAnomaly - 2.0 * elongation) -
            0.057 * sinDeg(moonMeanAnomaly - 2.0 * elongation + sunMeanAnomaly) +
            0.053 * sinDeg(moonMeanAnomaly + 2.0 * elongation) +
            0.046 * sinDeg(2.0 * elongation - sunMeanAnomaly) +
            0.041 * sinDeg(moonMeanAnomaly - sunMeanAnomaly) -
            0.035 * sinDeg(elongation) -
            0.031 * sinDeg(moonMeanAnomaly + sunMeanAnomaly) -
            0.015 * sinDeg(2.0 * argumentLatitude - 2.0 * elongation) +
            0.011 * sinDeg(moonMeanAnomaly - 4.0 * elongation)

        latitude += -0.173 * sinDeg(argumentLatitude - 2.0 * elongation) -
            0.055 * sinDeg(moonMeanAnomaly - argumentLatitude - 2.0 * elongation) -
            0.046 * sinDeg(moonMeanAnomaly + argumentLatitude - 2.0 * elongation) +
            0.033 * sinDeg(argumentLatitude + 2.0 * elongation) +
            0.017 * sinDeg(2.0 * moonMeanAnomaly + argumentLatitude)

        longitude = normalizeDegrees(longitude)
        latitude = latitude.coerceIn(-90.0, 90.0)

        // Distancia desde la Tierra con los términos principales de la serie
        // de Meeus (en km; la base es el semieje mayor medio de la órbita).
        val distanceKm = 385000.56 +
            -20905.355 * cosDeg(moonMeanAnomaly) -
            3699.111 * cosDeg(2.0 * elongation - moonMeanAnomaly) -
            2955.968 * cosDeg(2.0 * elongation) -
            569.925 * cosDeg(2.0 * moonMeanAnomaly) +
            48.888 * cosDeg(sunMeanAnomaly) -
            3.149 * cosDeg(2.0 * argumentLatitude) +
            246.158 * cosDeg(2.0 * moonMeanAnomaly - 2.0 * elongation) -
            152.138 * cosDeg(2.0 * elongation - moonMeanAnomaly - sunMeanAnomaly) -
            170.733 * cosDeg(2.0 * elongation + moonMeanAnomaly) -
            204.586 * cosDeg(2.0 * elongation - sunMeanAnomaly) -
            129.620 * cosDeg(sunMeanAnomaly - moonMeanAnomaly) +
            108.743 * cosDeg(elongation) +
            104.755 * cosDeg(sunMeanAnomaly + moonMeanAnomaly) +
            10.321 * cosDeg(2.0 * elongation - 2.0 * argumentLatitude) +
            79.661 * cosDeg(4.0 * elongation - moonMeanAnomaly)

        val lonRad = longitude * DEG_TO_RAD
        val latRad = latitude * DEG_TO_RAD
        val obliquity = (23.4393 - 0.0000003563 * d) * DEG_TO_RAD
        val x = cos(latRad) * cos(lonRad)
        val y = cos(latRad) * sin(lonRad)
        val z = sin(latRad)
        val yEq = y * cos(obliquity) - z * sin(obliquity)
        val zEq = y * sin(obliquity) + z * cos(obliquity)

        return MoonEcliptic(
            longitudeDeg = longitude,
            latitudeDeg = latitude,
            distanceKm = distanceKm,
            rightAscensionDeg = normalizeDegrees(atan2(yEq, x) * RAD_TO_DEG),
            declinationDeg = asin(zEq.coerceIn(-1.0, 1.0)) * RAD_TO_DEG,
        )
    }

    /** Acimut y elevación de la luna para un instante y un lugar. */
    fun moonPosition(epochMillis: Long, latitudeDeg: Double, longitudeDeg: Double): HorizontalPosition {
        val moon = moonEcliptic(epochMillis)
        return horizontal(
            epochMillis,
            latitudeDeg,
            longitudeDeg,
            moon.rightAscensionDeg,
            moon.declinationDeg,
        )
    }

    /**
     * Salida y puesta del sol del día UTC que contiene [epochMillis].
     *
     * Usa la aproximación de la NOAA con la ecuación del tiempo y la
     * declinación del día. En latitudes polares devuelve si hay sol de
     * medianoche o noche polar en vez de horas imposibles.
     */
    fun sunRiseSet(
        epochMillis: Long,
        latitudeDeg: Double,
        longitudeDeg: Double,
    ): SunRiseSet {
        val instant = Instant.ofEpochMilli(epochMillis).atZone(ZoneOffset.UTC)
        val dayStartMillis = instant.toLocalDate().atStartOfDay(ZoneOffset.UTC)
            .toInstant().toEpochMilli()
        val dayOfYear = instant.dayOfYear

        val gamma = 2.0 * Math.PI / 365.0 * (dayOfYear - 1)
        val eqTime = 229.18 * (
            0.000075 +
                0.001868 * cos(gamma) -
                0.032077 * sin(gamma) -
                0.014615 * cos(2.0 * gamma) -
                0.040849 * sin(2.0 * gamma)
            )
        val declination = 0.006918 -
            0.399912 * cos(gamma) +
            0.070257 * sin(gamma) -
            0.006758 * cos(2.0 * gamma) +
            0.000907 * sin(2.0 * gamma) -
            0.002697 * cos(3.0 * gamma) +
            0.00148 * sin(3.0 * gamma)

        val latRad = latitudeDeg.coerceIn(-89.8, 89.8) * DEG_TO_RAD
        val cosHourAngle = (
            cos(SUNRISE_ZENITH_DEG * DEG_TO_RAD) / (cos(latRad) * cos(declination)) -
                tan(latRad) * tan(declination)
            )

        if (cosHourAngle < -1.0) {
            return SunRiseSet(
                riseUtcMillis = null,
                setUtcMillis = null,
                polarDay = true,
                polarNight = false,
            )
        }
        if (cosHourAngle > 1.0) {
            return SunRiseSet(
                riseUtcMillis = null,
                setUtcMillis = null,
                polarDay = false,
                polarNight = true,
            )
        }

        val hourAngleDeg = acos(cosHourAngle) * RAD_TO_DEG
        val sunriseMinutes = 720.0 - 4.0 * (longitudeDeg + hourAngleDeg) - eqTime
        val sunsetMinutes = 720.0 - 4.0 * (longitudeDeg - hourAngleDeg) - eqTime

        return SunRiseSet(
            riseUtcMillis = dayStartMillis + (sunriseMinutes * 60_000.0).roundToLong(),
            setUtcMillis = dayStartMillis + (sunsetMinutes * 60_000.0).roundToLong(),
            polarDay = false,
            polarNight = false,
        )
    }

    /** Hora local `HH:mm` (24 h) o `h:mm a. m.` (12 h) de un instante. */
    fun formatLocalTime(
        epochMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault(),
        use24Hour: Boolean = true,
    ): String {
        val zoned = Instant.ofEpochMilli(epochMillis).atZone(zoneIdOf(timeZone))
        return if (use24Hour) {
            String.format(Locale.ROOT, "%02d:%02d", zoned.hour, zoned.minute)
        } else {
            val hour12 = when (val hour = zoned.hour % 12) {
                0 -> 12
                else -> hour
            }
            val suffix = if (zoned.hour < 12) "a. m." else "p. m."
            String.format(Locale.ROOT, "%d:%02d %s", hour12, zoned.minute, suffix)
        }
    }

    /** Etiqueta corta de dirección (N, NE, E, SE, S, SO, O, NO). */
    fun cardinalDirection(azimuthDeg: Double): String {
        val directions = listOf("N", "NE", "E", "SE", "S", "SO", "O", "NO")
        val index = (((normalizeDegrees(azimuthDeg) + 22.5) / 45.0).toInt()) % directions.size
        return directions[index]
    }

    /** Acimut con un decimal y coma decimal, en grados. */
    fun formatAzimuth(azimuthDeg: Double): String =
        String.format(Locale.ROOT, "%.1f", normalizeDegrees(azimuthDeg)).replace('.', ',') + "°"

    /** Elevación con un decimal y signo, en grados. */
    fun formatElevation(elevationDeg: Double): String {
        val value = elevationDeg.coerceIn(-90.0, 90.0)
        val text = String.format(Locale.ROOT, "%.1f", value).replace('.', ',')
        return if (value > 0.0) "+$text°" else "$text°"
    }

    /** Altura sobre el horizonte: true si el astro está por encima. */
    fun isAboveHorizon(elevationDeg: Double): Boolean = elevationDeg > 0.0

    private fun horizontal(
        epochMillis: Long,
        latitudeDeg: Double,
        longitudeDeg: Double,
        rightAscensionDeg: Double,
        declinationDeg: Double,
    ): HorizontalPosition {
        val jd = julianDay(epochMillis)
        val gmst = normalizeDegrees(280.46061837 + 360.98564736629 * (jd - J2000))
        val hourAngle = normalizeDegrees(gmst + longitudeDeg - rightAscensionDeg) * DEG_TO_RAD
        val latRad = latitudeDeg.coerceIn(-89.9999, 89.9999) * DEG_TO_RAD
        val decRad = declinationDeg * DEG_TO_RAD

        val sinAltitude = (sin(latRad) * sin(decRad) +
            cos(latRad) * cos(decRad) * cos(hourAngle)).coerceIn(-1.0, 1.0)
        val elevation = asin(sinAltitude) * RAD_TO_DEG

        val azimuth = atan2(
            -sin(hourAngle),
            cos(latRad) * tan(decRad) - sin(latRad) * cos(hourAngle),
        ) * RAD_TO_DEG

        return HorizontalPosition(
            azimuthDeg = normalizeDegrees(azimuth),
            elevationDeg = elevation,
        )
    }

    private fun sinDeg(degrees: Double): Double = sin(degrees * DEG_TO_RAD)

    private fun cosDeg(degrees: Double): Double = cos(degrees * DEG_TO_RAD)

    private fun zoneIdOf(timeZone: TimeZone): ZoneId = timeZone.toZoneId()

    /** Grados desde el norte con [floor] estable para valores negativos. */
    @Suppress("unused")
    private fun floorDegrees(value: Double): Double = floor(value)
}
