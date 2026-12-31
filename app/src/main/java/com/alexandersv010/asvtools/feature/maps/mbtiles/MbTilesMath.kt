package com.alexandersv010.asvtools.feature.maps.mbtiles

import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sinh
import kotlin.math.tan

/** Clave de una tesela en el esquema XYZ (y desde el norte). */
data class MbTileKey(
    val zoom: Int,
    val x: Int,
    val y: Int,
)

/** Un punto latitud/longitud sin depender de Android. */
data class MbTilePoint(
    val latitude: Double,
    val longitude: Double,
)

/** Límites geográficos de un archivo MBTiles (`bounds`). */
data class MbTileBounds(
    val minLon: Double,
    val minLat: Double,
    val maxLon: Double,
    val maxLat: Double,
)

/** Metadatos que interesan de la tabla `metadata` de un MBTiles. */
data class MbTilesInfo(
    val format: String = "png",
    val minZoom: Int = 0,
    val maxZoom: Int = 20,
    val bounds: MbTileBounds? = null,
    val center: MbTilePoint? = null,
    val centerZoom: Int? = null,
    val title: String = "",
    val description: String = "",
    val attribution: String = "",
)

/**
 * Matemática pura del mapa MBTiles.
 *
 * Convierte entre latitud/longitud y teselas XYZ, adapta la fila TMS que usa
 * MBTiles, mueve el centro con el arrastre, calcula qué teselas se ven y
 * limpia el nombre del archivo. Todo probado en JVM, sin Android.
 */
object MbTilesMath {

    const val MAX_LATITUDE = 85.05112878
    const val TILE_SIZE = 256.0
    const val DEFAULT_ZOOM = 2.0
    const val MIN_ZOOM = 0
    const val MAX_ZOOM = 20
    private const val MAX_VISIBLE_TILES = 240
    private const val MAX_FILE_NAME = 80

    fun clampLatitude(lat: Double): Double = lat.coerceIn(-MAX_LATITUDE, MAX_LATITUDE)

    fun clampZoom(
        zoom: Double,
        minZoom: Int = MIN_ZOOM,
        maxZoom: Int = MAX_ZOOM,
    ): Double {
        if (!zoom.isFinite()) return DEFAULT_ZOOM
        val low = minZoom.coerceIn(MIN_ZOOM, MAX_ZOOM)
        val high = maxZoom.coerceIn(low, MAX_ZOOM)
        return zoom.coerceIn(low.toDouble(), high.toDouble())
    }

    fun tileCount(zoom: Int): Int = 1 shl zoom.coerceIn(MIN_ZOOM, 22)

    /** Tesela X (columna) que contiene la longitud a ese zoom. */
    fun lonToTileX(longitude: Double, zoom: Int): Int {
        val count = tileCount(zoom)
        val normalized = (longitude.coerceIn(-180.0, 180.0) + 180.0) / 360.0
        return floor(normalized * count).toInt().coerceIn(0, count - 1)
    }

    /** Tesela Y en esquema XYZ (desde el norte) que contiene la latitud. */
    fun latToTileY(latitude: Double, zoom: Int): Int {
        val count = tileCount(zoom)
        val radians = Math.toRadians(clampLatitude(latitude))
        val value = (1.0 - ln(tan(radians) + 1.0 / cos(radians)) / PI) / 2.0 * count
        return floor(value).toInt().coerceIn(0, count - 1)
    }

    fun tileXToLon(x: Int, zoom: Int): Double {
        val count = tileCount(zoom)
        return (x + 0.5) / count * 360.0 - 180.0
    }

    fun tileYToLat(y: Int, zoom: Int): Double {
        val count = tileCount(zoom)
        val normalized = (y + 0.5) / count
        return Math.toDegrees(atan(sinh(PI * (1.0 - 2.0 * normalized))))
    }

    /** Fila tal como la guarda MBTiles (TMS, desde el sur). */
    fun tmsRow(y: Int, zoom: Int): Int {
        val count = tileCount(zoom)
        return count - 1 - y.coerceIn(0, count - 1)
    }

    /** Convierte la fila TMS de la base de datos a Y XYZ. */
    fun xyzRow(row: Int, zoom: Int): Int {
        val count = tileCount(zoom)
        return count - 1 - row.coerceIn(0, count - 1)
    }

    fun tileKeyString(key: MbTileKey): String = "${key.zoom}/${key.x}/${key.y}"

    /** Lado del mundo en unidades de 256 por tesela. */
    fun worldSize(zoom: Double): Double = TILE_SIZE * 2.0.pow(zoom)

    fun worldX(longitude: Double, zoom: Double): Double =
        (longitude.coerceIn(-180.0, 180.0) + 180.0) / 360.0 * worldSize(zoom)

    fun worldY(latitude: Double, zoom: Double): Double {
        val radians = Math.toRadians(clampLatitude(latitude))
        val normalized = (1.0 - ln(tan(radians) + 1.0 / cos(radians)) / PI) / 2.0
        return normalized * worldSize(zoom)
    }

    fun lonFromWorldX(x: Double, zoom: Double): Double =
        (x / worldSize(zoom)) * 360.0 - 180.0

    fun latFromWorldY(y: Double, zoom: Double): Double {
        val normalized = (y / worldSize(zoom)).coerceIn(0.0, 1.0)
        return Math.toDegrees(atan(sinh(PI * (1.0 - 2.0 * normalized))))
    }

    /** Mueve el centro según el arrastre del dedo en píxeles lógicos. */
    fun panCenter(
        center: MbTilePoint,
        zoom: Double,
        dx: Double,
        dy: Double,
    ): MbTilePoint {
        val centerX = worldX(center.longitude, zoom) - dx
        val centerY = worldY(center.latitude, zoom) - dy
        val clampedY = centerY.coerceIn(0.0, worldSize(zoom))
        return MbTilePoint(
            latitude = latFromWorldY(clampedY, zoom),
            longitude = lonFromWorldX(centerX, zoom),
        )
    }

    /**
     * Teselas visibles alrededor del centro para un lienzo de [width] x [height]
     * unidades lógicas (píxeles divididos por la densidad).
     */
    fun visibleTileKeys(
        center: MbTilePoint,
        zoom: Double,
        width: Double,
        height: Double,
    ): List<MbTileKey> {
        if (width <= 0.0 || height <= 0.0 || !zoom.isFinite()) return emptyList()
        val tileZoom = floor(zoom).toInt().coerceIn(MIN_ZOOM, MAX_ZOOM)
        val count = tileCount(tileZoom)
        val tilePx = TILE_SIZE * 2.0.pow(zoom - tileZoom)
        val centerX = worldX(center.longitude, zoom)
        val centerY = worldY(center.latitude, zoom)
        val left = floor((centerX - width / 2.0) / tilePx).toInt()
        val right = floor((centerX + width / 2.0) / tilePx).toInt()
        val top = floor((centerY - height / 2.0) / tilePx).toInt()
        val bottom = floor((centerY + height / 2.0) / tilePx).toInt()
        val keys = ArrayList<MbTileKey>()
        for (x in left..right) {
            if (x !in 0 until count) continue
            for (y in top..bottom) {
                if (y !in 0 until count) continue
                keys += MbTileKey(tileZoom, x, y)
                if (keys.size >= MAX_VISIBLE_TILES) return keys
            }
        }
        return keys
    }

    /** Deja un nombre de archivo seguro y con extensión `.mbtiles`. */
    fun sanitizeFileName(raw: String?): String {
        val base = raw.orEmpty()
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .trim()
        val cleaned = base.map { char ->
            if (char.isLetterOrDigit() || char == '.' || char == '_' || char == '-' || char == ' ') {
                char
            } else {
                '_'
            }
        }.joinToString("").trim().trimStart('.')
        val fallback = if (cleaned.isEmpty()) "mapa.mbtiles" else cleaned
        val withExtension = if (fallback.endsWith(".mbtiles", ignoreCase = true)) {
            fallback
        } else {
            "$fallback.mbtiles"
        }
        return if (withExtension.length <= MAX_FILE_NAME) {
            withExtension
        } else {
            val stem = withExtension.dropLast(".mbtiles".length).take(MAX_FILE_NAME - ".mbtiles".length)
            "$stem.mbtiles"
        }
    }

    fun isMbTilesName(name: String): Boolean = name.endsWith(".mbtiles", ignoreCase = true)

    /** Lee `bounds` con el formato `oeste,sur,este,norte`. */
    fun parseBounds(raw: String?): MbTileBounds? {
        val parts = raw.orEmpty().split(',').map { part -> part.trim().toDoubleOrNull() }
        if (parts.size != 4 || parts.any { it == null }) return null
        val (minLon, minLat, maxLon, maxLat) = parts.filterNotNull()
        if (minLon !in -180.0..180.0 || maxLon !in -180.0..180.0) return null
        if (minLat !in -90.0..90.0 || maxLat !in -90.0..90.0) return null
        if (minLon > maxLon || minLat > maxLat) return null
        return MbTileBounds(minLon, minLat, maxLon, maxLat)
    }

    /** Lee `center` con el formato `longitud,latitud,zoom` (orden MBTiles). */
    fun parseCenter(raw: String?): Pair<MbTilePoint, Int>? {
        val parts = raw.orEmpty().split(',').map { part -> part.trim().toDoubleOrNull() }
        if (parts.size != 3 || parts.any { it == null }) return null
        val (lon, lat, zoom) = parts.filterNotNull()
        if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
        return MbTilePoint(latitude = lat, longitude = lon) to
            zoom.toInt().coerceIn(MIN_ZOOM, MAX_ZOOM)
    }

    /** Tamaño legible para la lista de archivos. */
    fun formatSize(bytes: Long): String {
        if (bytes < 0L) return "—"
        val kb = 1024.0
        return when {
            bytes < kb -> "$bytes B"
            bytes < kb * kb -> String.format(java.util.Locale.US, "%.0f KB", bytes / kb)
            bytes < kb * kb * kb -> String.format(java.util.Locale.US, "%.1f MB", bytes / (kb * kb))
                .replace('.', ',')

            else -> String.format(java.util.Locale.US, "%.2f GB", bytes / (kb * kb * kb))
                .replace('.', ',')
        }
    }
}
