package com.alexandersv010.asvtools.feature.compass.route.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.alexandersv010.asvtools.R
import com.alexandersv010.asvtools.core.theme.onColor
import com.alexandersv010.asvtools.feature.compass.route.RouteMapPoint
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.io.File

/** Configura osmdroid una sola vez con caché privada y User-Agent propio. */
object OsmMapConfig {

    /** Política de uso de OSM: identifica la app y su paquete. */
    const val USER_AGENT = "AsvTools/1.8.0 (com.alexandersv010.asvtools)"

    private var configured = false

    fun ensureConfigured(context: Context) {
        if (configured) return
        synchronized(this) {
            if (configured) return
            val configuration = Configuration.getInstance()
            configuration.load(
                context.applicationContext,
                context.getSharedPreferences("osmdroid", Context.MODE_PRIVATE),
            )
            val baseDirectory = File(context.applicationContext.filesDir, "osmdroid")
            val tileDirectory = File(baseDirectory, "tiles")
            baseDirectory.mkdirs()
            tileDirectory.mkdirs()
            configuration.userAgentValue = USER_AGENT
            configuration.osmdroidBasePath = baseDirectory
            configuration.osmdroidTileCache = tileDirectory
            // Caché privada limitada: no se descargan áreas completas, solo
            // las teselas que el usuario va viendo.
            configuration.tileFileSystemCacheMaxBytes = 100L * 1024L * 1024L
            configuration.tileFileSystemCacheTrimBytes = 90L * 1024L * 1024L
            configured = true
        }
    }
}

/**
 * Mapa OpenStreetMap reutilizable.
 *
 * Dibuja la polilínea de la ruta y, si se pasa, la posición actual. La
 * atribución a OpenStreetMap queda siempre visible sobre el mapa.
 */
@Composable
fun RouteMap(
    points: List<RouteMapPoint>,
    current: RouteMapPoint?,
    modifier: Modifier = Modifier,
    centerRequest: Int = 0,
    fitPoints: Boolean = false,
) {
    val context = LocalContext.current
    val mapView = remember(context) {
        OsmMapConfig.ensureConfigured(context)
        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            setTilesScaledToDpi(true)
            setBuiltInZoomControls(false)
            controller.setZoom(3.0)
        }
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    var lastCenterRequest by remember { mutableIntStateOf(centerRequest) }
    var centeredOnce by remember { mutableStateOf(false) }
    var fittedOnce by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        mapView.onResume()
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onDetach()
        }
    }

    LaunchedEffect(current, centerRequest) {
        if (current != null && (centerRequest > lastCenterRequest || !centeredOnce)) {
            mapView.controller.animateTo(GeoPoint(current.latitude, current.longitude))
            mapView.controller.setZoom(16.0)
            lastCenterRequest = centerRequest
            centeredOnce = true
        }
    }

    LaunchedEffect(points.size, fitPoints) {
        if (fitPoints && points.isNotEmpty() && !fittedOnce) {
            if (points.size == 1) {
                mapView.controller.setCenter(
                    GeoPoint(points.first().latitude, points.first().longitude),
                )
                mapView.controller.setZoom(16.0)
            } else {
                val geoPoints = points.map { point -> GeoPoint(point.latitude, point.longitude) }
                mapView.zoomToBoundingBox(
                    BoundingBox.fromGeoPoints(geoPoints),
                    false,
                    56,
                )
            }
            fittedOnce = true
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { mapView },
            update = { view ->
                val polyline = view.overlays
                    .filterIsInstance<Polyline>()
                    .firstOrNull()
                    ?: Polyline(view).also { line ->
                        line.outlinePaint.color = 0xFF1976D2.toInt()
                        line.outlinePaint.strokeWidth = 7f
                        line.outlinePaint.isAntiAlias = true
                        view.overlays.add(0, line)
                    }
                polyline.setPoints(
                    points.map { point -> GeoPoint(point.latitude, point.longitude) },
                )

                val marker = view.overlays
                    .filterIsInstance<Marker>()
                    .firstOrNull()
                    ?: Marker(view).also { locationMarker ->
                        locationMarker.setAnchor(
                            Marker.ANCHOR_CENTER,
                            Marker.ANCHOR_BOTTOM,
                        )
                        locationMarker.icon = ContextCompat.getDrawable(
                            context,
                            R.drawable.ic_route_location,
                        )
                        locationMarker.setInfoWindow(null)
                        view.overlays.add(locationMarker)
                    }
                if (current == null) {
                    marker.isEnabled = false
                } else {
                    marker.isEnabled = true
                    marker.position = GeoPoint(current.latitude, current.longitude)
                }
                view.invalidate()
            },
            modifier = Modifier.fillMaxSize(),
        )

        Text(
            text = stringResource(id = R.string.route_map_attribution),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(8.dp)
                .background(Color.Black.copy(alpha = 0.62f))
                .padding(horizontal = 6.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = onColor(Color.Black),
        )
    }
}
