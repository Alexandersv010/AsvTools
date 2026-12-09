package com.alexandersv010.asvtools.feature.maps.offline

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import com.alexandersv010.asvtools.feature.maps.coordinates.LatLon
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Overlay

/** Flecha que sale de la ubicación actual y apunta al waypoint elegido. */
class WaypointArrowOverlay(context: Context) : Overlay() {

    var from: LatLon? = null
    var bearingDegrees: Float = 0f
    var headingDegrees: Float = 0f
    var showArrow: Boolean = false

    private val density = context.resources.displayMetrics.density
    private val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF1976D2.toInt()
        style = Paint.Style.FILL
    }
    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 2f * density
    }
    private val path = Path()

    override fun draw(canvas: Canvas, mapView: MapView, shadow: Boolean) {
        if (!showArrow) return
        val origin = from ?: return
        val pixels = mapView.projection.toPixels(
            GeoPoint(origin.latitude, origin.longitude),
            null,
        )
        val x = pixels.x.toFloat()
        val y = pixels.y.toFloat()
        val tip = 46f * density
        val halfWidth = 16f * density
        val notch = 12f * density

        path.reset()
        path.moveTo(x, y - tip)
        path.lineTo(x - halfWidth, y + notch)
        path.lineTo(x, y + 2f * density)
        path.lineTo(x + halfWidth, y + notch)
        path.close()

        canvas.save()
        canvas.rotate(bearingDegrees - headingDegrees, x, y)
        canvas.drawPath(path, arrowPaint)
        canvas.drawPath(path, outlinePaint)
        canvas.restore()
    }
}

/** Dibuja la línea o el polígono de la medida y sus puntos. */
class MapMeasureOverlay(context: Context) : Overlay() {

    private val density = context.resources.displayMetrics.density

    var points: List<LatLon> = emptyList()
    var mode: MapMeasureMode = MapMeasureMode.NONE

    private val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF1976D2.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 6f * density
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x331976D2
        style = Paint.Style.FILL
    }
    private val pointPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }
    private val pointStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF1976D2.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 3f * density
    }

    override fun draw(canvas: Canvas, mapView: MapView, shadow: Boolean) {
        if (mode == MapMeasureMode.NONE || points.isEmpty()) return
        val pixels = points.map { point ->
            mapView.projection.toPixels(GeoPoint(point.latitude, point.longitude), null)
        }
        val path = Path()
        val first = pixels.first()
        path.moveTo(first.x.toFloat(), first.y.toFloat())
        pixels.drop(1).forEach { pixel ->
            path.lineTo(pixel.x.toFloat(), pixel.y.toFloat())
        }
        if (mode == MapMeasureMode.AREA && pixels.size >= 3) {
            path.close()
            canvas.drawPath(path, fillPaint)
        }
        canvas.drawPath(path, linePaint)
        pixels.forEach { pixel ->
            val x = pixel.x.toFloat()
            val y = pixel.y.toFloat()
            canvas.drawCircle(x, y, 7f * density, pointPaint)
            canvas.drawCircle(x, y, 7f * density, pointStrokePaint)
        }
    }
}
