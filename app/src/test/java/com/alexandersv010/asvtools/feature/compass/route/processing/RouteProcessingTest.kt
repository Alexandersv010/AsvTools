package com.alexandersv010.asvtools.feature.compass.route.processing

import java.io.File
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas JVM puras de la pieza 3: generadores GPX/CSV, estadísticas, filtro de
 * Kalman y nombres de archivo. No usan Android ni Room.
 */
class RouteProcessingTest {

    /** Ruta recta sintética: [count] puntos separados [stepMeters] y 1 s. */
    private fun straightRoute(
        count: Int,
        stepMeters: Double = 10.0,
        startAltitude: Double = 500.0,
        altitudeStep: Double = 1.0,
    ): List<RouteSample> {
        val startLatitude = 40.0
        val deltaLatitude = stepMeters / METERS_PER_DEGREE_LATITUDE
        return (0 until count).map { index ->
            RouteSample(
                latitude = startLatitude + deltaLatitude * index,
                longitude = -3.0,
                altitude = startAltitude + altitudeStep * index,
                accuracy = 4.0,
                timestamp = 1_700_000_000_000L + index * 1_000L,
            )
        }
    }

    @Test
    fun `gpx tiene un trkpt por punto y extensiones`() {
        val samples = straightRoute(count = 6)

        val gpx = RouteExportFormat.GPX.buildContent("Ruta de prueba & vuelta", samples)
        val file = File.createTempFile("asvtools-route-", ".gpx")
        file.writeText(gpx, Charsets.UTF_8)
        val written = file.readText(Charsets.UTF_8)

        assertTrue(written.startsWith("<?xml version=\"1.0\" encoding=\"UTF-8\"?>"))
        assertTrue(written.contains("version=\"1.1\""))
        assertTrue(written.contains("<name>Ruta de prueba &amp; vuelta</name>"))
        assertEquals(6, Regex("<trkpt ").findAll(written).count())
        assertEquals(6, Regex("<ele>").findAll(written).count())
        assertEquals(6, Regex("<asv:speed>").findAll(written).count())
        assertEquals(6, Regex("<asv:accuracy>").findAll(written).count())
        assertTrue(written.trimEnd().endsWith("</gpx>"))
    }

    @Test
    fun `csv tiene cabecera y una fila por punto`() {
        val samples = straightRoute(count = 5)

        val csv = RouteExportFormat.CSV.buildContent("Ruta", samples)
        val file = File.createTempFile("asvtools-route-", ".csv")
        file.writeText(csv, Charsets.UTF_8)
        val lines = file.readText(Charsets.UTF_8).trimEnd().lines()

        assertEquals("timestamp,latitud,longitud,altitud,velocidad,precisión", lines.first())
        assertEquals(6, lines.size)
        lines.drop(1).forEach { line ->
            assertEquals(6, line.split(',').size)
        }
        // Velocidad calculada con el tiempo entre puntos: 10 m en 1 s.
        // La primera fila de datos (lines[1]) aún no tiene tramo anterior.
        assertEquals(0.0, lines[1].split(',')[4].toDouble(), 0.01)
        assertEquals(10.0, lines[2].split(',')[4].toDouble(), 0.2)
    }

    @Test
    fun `estadisticas usan el tiempo entre puntos`() {
        val samples = straightRoute(count = 6)
        val step = distanceBetweenMeters(
            samples[0].latitude,
            samples[0].longitude,
            samples[1].latitude,
            samples[1].longitude,
        )

        val stats = RouteStatisticsCalculator.calculate(samples, totalDurationMs = 5_000L)

        assertEquals(6, stats.pointCount)
        assertEquals(5 * step, stats.distanceMeters, 0.5)
        assertEquals(5_000L, stats.movingDurationMs)
        assertEquals(step, stats.maxSpeedMps, 0.1)
        assertEquals(step, stats.currentSpeedMps, 0.1)
        assertEquals(step, stats.averageSpeedMps, 0.1)
        assertEquals(5 * 1.0, stats.elevationGainMeters, 0.001)
        assertEquals(0.0, stats.elevationLossMeters, 0.001)
        assertEquals(500.0, stats.minAltitudeMeters!!, 0.001)
        assertEquals(505.0, stats.maxAltitudeMeters!!, 0.001)
        assertEquals(4.0, stats.averageAccuracyMeters, 0.001)
        assertEquals(0L, stats.signalLostMs)
        assertEquals(0.0, stats.bestPaceMps, 0.001)
    }

    @Test
    fun `el mejor ritmo sale del kilometro mas rapido`() {
        // 130 puntos de ~10 m (1,29 km) con un kilómetro seguido a paso constante.
        val samples = straightRoute(count = 130)
        val stats = RouteStatisticsCalculator.calculate(samples, totalDurationMs = 129_000L)
        assertTrue(stats.bestPaceMps > 9.0)
        assertTrue(stats.bestPaceMps <= 10.2)
    }

    @Test
    fun `hay tiempo sin senal cuando el hueco pasa de diez segundos`() {
        val samples = straightRoute(count = 4).toMutableList()
        // El tercer punto llega 30 s después: 20 s por encima del margen.
        samples[2] = samples[2].copy(timestamp = samples[1].timestamp + 30_000L)
        samples[3] = samples[3].copy(timestamp = samples[2].timestamp + 1_000L)

        val stats = RouteStatisticsCalculator.calculate(samples, totalDurationMs = 32_000L)

        assertEquals(20_000L, stats.signalLostMs)
        assertTrue(stats.signalLostPercent > 0.0)
        assertTrue(stats.signalLostPercent < 1.0)
    }

    @Test
    fun `el filtro descarta precision mala y saltos imposibles`() {
        val filter = KalmanRouteFilter()
        val baseTime = 1_700_000_000_000L

        assertNull(filter.update(40.0, -3.0, 600.0, accuracy = 80.0, timestamp = baseTime))

        val first = filter.update(40.0, -3.0, 600.0, accuracy = 5.0, timestamp = baseTime)
        assertNotNull(first)

        // 500 m en 1 s: salto imposible.
        assertNull(filter.update(40.0045, -3.0, 600.0, accuracy = 5.0, timestamp = baseTime + 1_000L))

        // 2 m en 1 s: se acepta y se suaviza.
        val accepted = filter.update(40.000018, -3.0, 600.5, accuracy = 5.0, timestamp = baseTime + 1_000L)
        assertNotNull(accepted)
        assertTrue(abs(accepted!!.latitude - 40.000018) < 0.0001)
        assertEquals(600.5, accepted.altitude!!, 1.0)
    }

    @Test
    fun `con el filtro apagado se guarda el punto crudo`() {
        val filter = KalmanRouteFilter()
        filter.smoothingEnabled = false
        val baseTime = 1_700_000_000_000L

        filter.update(40.0, -3.0, 600.0, accuracy = 5.0, timestamp = baseTime)
        val raw = filter.update(
            40.00009,
            -3.0,
            601.0,
            accuracy = 5.0,
            timestamp = baseTime + 1_000L,
        )

        assertNotNull(raw)
        assertEquals(40.00009, raw!!.latitude, 1e-9)
        assertEquals(601.0, raw.altitude!!, 1e-9)
        // La puerta de calidad sigue activa aunque el suavizado esté apagado.
        assertNull(
            filter.update(41.0, -3.0, 601.0, accuracy = 5.0, timestamp = baseTime + 2_000L),
        )
    }

    @Test
    fun `el nombre del archivo usa la fecha y la extension`() {
        val gpxName = RouteExportNames.fileName(1_700_000_000_000L, "gpx")
        val csvName = RouteExportNames.fileName(1_700_000_000_000L, "csv")

        assertTrue(Regex("AsvTools-ruta-\\d{8}-\\d{4}\\.gpx").matches(gpxName))
        assertTrue(Regex("AsvTools-ruta-\\d{8}-\\d{4}\\.csv").matches(csvName))
    }
}
