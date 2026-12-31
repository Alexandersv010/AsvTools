package com.alexandersv010.asvtools.feature.utilities.workshop

/** Rosca métrica de paso grueso con broca recomendada. */
data class MetricThread(
    val label: String,
    val diameterMm: Double,
    val pitchMm: Double,
    val tapDrillMm: Double,
    val clearanceDrillMm: Double,
)

/** Rosca Whitworth (BSW) con broca recomendada en milímetros. */
data class WhitworthThread(
    val label: String,
    val tpi: Int,
    val majorMm: Double,
    val tapDrillMm: Double,
)

/** Taco de pared por diámetro de broca y tornillo orientativo. */
data class WallPlug(
    val drillMm: Double,
    val screwLabel: String,
    val guideKg: Int,
    val use: String,
)

/** Tablas de taller offline: roscas, brocas y tacos. */
object WorkshopTablesMath {

    val metricThreads: List<MetricThread> = listOf(
        MetricThread("M3", 3.0, 0.50, 2.5, 3.4),
        MetricThread("M4", 4.0, 0.70, 3.3, 4.5),
        MetricThread("M5", 5.0, 0.80, 4.2, 5.5),
        MetricThread("M6", 6.0, 1.00, 5.0, 6.6),
        MetricThread("M8", 8.0, 1.25, 6.8, 9.0),
        MetricThread("M10", 10.0, 1.50, 8.5, 11.0),
        MetricThread("M12", 12.0, 1.75, 10.2, 13.0),
        MetricThread("M14", 14.0, 2.00, 12.0, 15.0),
        MetricThread("M16", 16.0, 2.00, 14.0, 17.0),
        MetricThread("M18", 18.0, 2.50, 15.5, 19.0),
        MetricThread("M20", 20.0, 2.50, 17.5, 21.0),
        MetricThread("M24", 24.0, 3.00, 21.0, 25.0),
    )

    val whitworthThreads: List<WhitworthThread> = listOf(
        WhitworthThread("1/8\"", 40, 3.18, 2.55),
        WhitworthThread("3/16\"", 24, 4.76, 3.70),
        WhitworthThread("1/4\"", 20, 6.35, 5.10),
        WhitworthThread("5/16\"", 18, 7.94, 6.50),
        WhitworthThread("3/8\"", 16, 9.53, 7.90),
        WhitworthThread("7/16\"", 14, 11.11, 9.50),
        WhitworthThread("1/2\"", 12, 12.70, 10.50),
        WhitworthThread("5/8\"", 11, 15.88, 13.50),
        WhitworthThread("3/4\"", 10, 19.05, 16.50),
        WhitworthThread("7/8\"", 9, 22.23, 19.50),
        WhitworthThread("1\"", 8, 25.40, 22.00),
    )

    val wallPlugs: List<WallPlug> = listOf(
        WallPlug(5.0, "3–4 mm", 5, "Cuadros pequeños y listones"),
        WallPlug(6.0, "4–5 mm", 12, "Estantes ligeros y espejos"),
        WallPlug(8.0, "5–6 mm", 25, "Muebles, armarios y estanterías"),
        WallPlug(10.0, "6–8 mm", 40, "Muebles pesados y televisores"),
        WallPlug(12.0, "8–10 mm", 60, "Cargas altas en ladrillo o hormigón"),
        WallPlug(14.0, "10–12 mm", 80, "Cargas muy altas; consulta ficha"),
    )

    /** Diámetro de broca recomendado para un taco concreto, si existe. */
    fun plugForDrill(drillMm: Double): WallPlug? =
        wallPlugs.firstOrNull { plug -> plug.drillMm == drillMm }

    /** Taco orientativo para un tornillo de diámetro dado (mm). */
    fun plugForScrew(screwMm: Double): WallPlug? = when {
        screwMm <= 0.0 -> null
        screwMm <= 3.5 -> wallPlugs[0]
        screwMm <= 4.5 -> wallPlugs[1]
        screwMm <= 6.0 -> wallPlugs[2]
        screwMm <= 7.5 -> wallPlugs[3]
        screwMm <= 9.0 -> wallPlugs[4]
        else -> wallPlugs[5]
    }

    fun filterMetric(query: String): List<MetricThread> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return metricThreads
        return metricThreads.filter { thread ->
            thread.label.lowercase().contains(q) ||
                thread.tapDrillMm.toString().contains(q) ||
                thread.diameterMm.toString().contains(q)
        }
    }

    fun filterWhitworth(query: String): List<WhitworthThread> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return whitworthThreads
        return whitworthThreads.filter { thread ->
            thread.label.lowercase().contains(q) ||
                thread.tapDrillMm.toString().contains(q) ||
                thread.tpi.toString().contains(q)
        }
    }

    fun filterPlugs(query: String): List<WallPlug> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return wallPlugs
        return wallPlugs.filter { plug ->
            plug.drillMm.toString().contains(q) ||
                plug.screwLabel.lowercase().contains(q) ||
                plug.use.lowercase().contains(q)
        }
    }
}
