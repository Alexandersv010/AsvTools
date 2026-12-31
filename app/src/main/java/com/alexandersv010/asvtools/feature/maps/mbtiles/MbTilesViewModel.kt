package com.alexandersv010.asvtools.feature.maps.mbtiles

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Bundle
import android.os.Looper
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.feature.maps.coordinates.LatLon
import com.alexandersv010.asvtools.feature.maps.waypoints.CurrentLocationReader
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlin.math.log2
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Avisos breves de la pantalla MBTiles, sin textos de Android en el VM. */
enum class MbTilesNotice {
    IMPORT_OK,
    IMPORT_EMPTY,
    IMPORT_NOT_SQLITE,
    IMPORT_NO_TILES,
    IMPORT_FAILED,
    FILE_DELETED,
    LOCATION_UNAVAILABLE,
    NO_FILES,
}

/** Estado de la pantalla del mapa MBTiles. */
data class MbTilesUiState(
    val files: List<MbTilesFile> = emptyList(),
    val activeFile: String? = null,
    val info: MbTilesInfo = MbTilesInfo(),
    val center: MbTilePoint = MbTilePoint(latitude = 40.4168, longitude = -3.7038),
    val zoom: Double = MbTilesMath.DEFAULT_ZOOM,
    val tiles: Map<String, ImageBitmap> = emptyMap(),
    val hasLocationPermission: Boolean = false,
    val location: LatLon? = null,
    val hasCompass: Boolean = false,
    val headingDegrees: Float? = null,
    val isLoading: Boolean = false,
    val notice: MbTilesNotice? = null,
)

/**
 * ViewModel del mapa offline MBTiles.
 *
 * Lee las teselas del archivo activo con [MbTilesStore], mueve y amplía el
 * mapa con gestos y reutiliza la ubicación y la brújula igual que el mapa sin
 * conexión. Los sensores y el GPS solo se escuchan con la pantalla visible.
 */
@HiltViewModel
class MbTilesViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val store: MbTilesStore,
    private val locationReader: CurrentLocationReader,
) : ViewModel() {

    private val sensorManager = context.getSystemService(SensorManager::class.java)
    private val rotationSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometer = sensorManager?.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    private val locationManager = context.getSystemService(LocationManager::class.java)

    private val gravity = FloatArray(3)
    private val geomagnetic = FloatArray(3)
    private val rotationMatrix = FloatArray(9)
    private val orientation = FloatArray(3)
    private var gravityReady = false
    private var geomagneticReady = false

    private var started = false
    private val registeredProviders = mutableListOf<String>()
    private val requestedTiles = mutableSetOf<String>()
    private var tileJob: Job? = null
    private var pendingTileKeys: List<MbTileKey>? = null

    private val _uiState = MutableStateFlow(
        MbTilesUiState(
            hasLocationPermission = locationReader.hasPermission(),
            hasCompass = rotationSensor != null || (accelerometer != null && magnetometer != null),
        ),
    )
    val uiState: StateFlow<MbTilesUiState> = _uiState.asStateFlow()

    private val rotationListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            if (event.values.size < 3) return
            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
            SensorManager.getOrientation(rotationMatrix, orientation)
            publishHeading(orientation[0])
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    private val fallbackListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            when (event.sensor.type) {
                Sensor.TYPE_ACCELEROMETER -> {
                    lowPass(event.values, gravity, gravityReady)
                    gravityReady = true
                }

                Sensor.TYPE_MAGNETIC_FIELD -> {
                    lowPass(event.values, geomagnetic, geomagneticReady)
                    geomagneticReady = true
                }

                else -> return
            }
            if (!gravityReady || !geomagneticReady) return
            val hasMatrix = SensorManager.getRotationMatrix(
                rotationMatrix,
                null,
                gravity,
                geomagnetic,
            )
            if (!hasMatrix) return
            SensorManager.getOrientation(rotationMatrix, orientation)
            publishHeading(orientation[0])
        }

        override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
    }

    private val locationListener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            _uiState.update { state ->
                state.copy(location = LatLon(location.latitude, location.longitude))
            }
        }

        override fun onProviderDisabled(provider: String) = Unit

        override fun onProviderEnabled(provider: String) = Unit

        @Deprecated("Deprecated in Android")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
    }

    init {
        refreshFiles()
        locationReader.lastKnown()?.let { point ->
            _uiState.update { state ->
                state.copy(
                    location = point,
                    center = if (state.activeFile == null) {
                        MbTilePoint(point.latitude, point.longitude)
                    } else {
                        state.center
                    },
                )
            }
        }
    }

    private fun refreshFiles(selectActive: Boolean = true) {
        val files = store.listFiles()
        val active = store.activeFileName()?.takeIf { name -> files.any { it.name == name } }
            ?: files.firstOrNull()?.name?.also { name -> store.setActive(name) }
        val info = active?.let { name -> store.readInfo(name) } ?: MbTilesInfo()
        val previous = _uiState.value
        val center = when {
            active == null -> previous.center
            selectActive && info.center != null -> info.center
            selectActive -> previous.location?.let { point -> MbTilePoint(point.latitude, point.longitude) }
                ?: previous.center

            else -> previous.center
        }
        val zoom = if (selectActive) {
            MbTilesMath.clampZoom(
                info.centerZoom?.toDouble() ?: previous.zoom.coerceAtMost(15.0),
                info.minZoom,
                info.maxZoom,
            )
        } else {
            previous.zoom
        }
        _uiState.update { state ->
            state.copy(
                files = files,
                activeFile = active,
                info = info,
                center = MbTilesMath.clampLatitude(center.latitude).let { lat ->
                    MbTilePoint(lat, center.longitude.coerceIn(-180.0, 180.0))
                },
                zoom = zoom,
                tiles = if (selectActive) emptyMap() else state.tiles,
            )
        }
        requestedTiles.clear()
        pendingTileKeys = null
    }

    /** La pantalla entra en primer plano: ubicación y brújula. */
    fun onScreenVisible() {
        if (started) return
        started = true
        _uiState.update { it.copy(hasLocationPermission = locationReader.hasPermission()) }
        startLocation()
        startCompass()
        locationReader.lastKnown()?.let { point ->
            _uiState.update { state -> state.copy(location = point) }
        }
    }

    /** La pantalla deja de estar visible. */
    fun onScreenHidden() {
        if (!started) return
        started = false
        stopLocation()
        stopCompass()
    }

    fun refreshPermissions() {
        _uiState.update { it.copy(hasLocationPermission = locationReader.hasPermission()) }
        if (started) startLocation()
    }

    /** Carga un archivo `.mbtiles` desde la URI del selector. */
    fun importFile(uri: Uri) {
        if (_uiState.value.isLoading) return
        _uiState.update { it.copy(isLoading = true) }
        viewModelScope.launch {
            val result = store.import(uri, null)
            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    notice = when (result) {
                        is MbTilesImportResult.Success -> MbTilesNotice.IMPORT_OK
                        is MbTilesImportResult.Failure -> when (result.error) {
                            MbTilesImportError.EMPTY_FILE -> MbTilesNotice.IMPORT_EMPTY
                            MbTilesImportError.NOT_SQLITE -> MbTilesNotice.IMPORT_NOT_SQLITE
                            MbTilesImportError.NO_TILES -> MbTilesNotice.IMPORT_NO_TILES
                            MbTilesImportError.IO, MbTilesImportError.NONE -> MbTilesNotice.IMPORT_FAILED
                        }
                    },
                )
            }
            refreshFiles(selectActive = result is MbTilesImportResult.Success)
        }
    }

    fun selectFile(name: String) {
        store.setActive(name)
        refreshFiles(selectActive = true)
    }

    fun deleteActiveFile() {
        val name = _uiState.value.activeFile ?: return
        deleteFile(name)
    }

    fun deleteFile(name: String) {
        val wasActive = _uiState.value.activeFile == name
        store.delete(name)
        refreshFiles(selectActive = wasActive)
        if (_uiState.value.files.isEmpty()) {
            _uiState.update { state ->
                state.copy(notice = MbTilesNotice.FILE_DELETED, tiles = emptyMap(), info = MbTilesInfo())
            }
        } else {
            _uiState.update { state -> state.copy(notice = MbTilesNotice.FILE_DELETED) }
        }
    }

    fun onNoticeShown() {
        _uiState.update { it.copy(notice = null) }
    }

    fun panBy(dxLogical: Float, dyLogical: Float) {
        if (_uiState.value.activeFile == null) return
        _uiState.update { state ->
            state.copy(
                center = MbTilesMath.panCenter(
                    center = state.center,
                    zoom = state.zoom,
                    dx = dxLogical.toDouble(),
                    dy = dyLogical.toDouble(),
                ),
            )
        }
    }

    fun zoomBy(factor: Float) {
        if (_uiState.value.activeFile == null || factor <= 0f || !factor.isFinite()) return
        _uiState.update { state ->
            val next = MbTilesMath.clampZoom(
                state.zoom + log2(factor.toDouble()),
                state.info.minZoom,
                state.info.maxZoom,
            )
            state.copy(zoom = next)
        }
    }

    fun zoomIn() = zoomBy(2f)

    fun zoomOut() = zoomBy(0.5f)

    /** Centra el mapa en la última ubicación conocida. */
    fun centerOnLocation() {
        val location = _uiState.value.location
        if (location == null) {
            _uiState.update { it.copy(notice = MbTilesNotice.LOCATION_UNAVAILABLE) }
            return
        }
        _uiState.update { state ->
            state.copy(
                center = MbTilePoint(location.latitude, location.longitude),
                zoom = MbTilesMath.clampZoom(
                    maxOf(state.zoom, 12.0),
                    state.info.minZoom,
                    state.info.maxZoom,
                ),
            )
        }
    }

    /** Pide al almacén las teselas visibles que aún no estén cargadas. */
    fun requestTiles(keys: List<MbTileKey>) {
        if (tileJob?.isActive == true) {
            pendingTileKeys = keys
            return
        }
        val state = _uiState.value
        val name = state.activeFile ?: return
        val missing = keys.filter { key ->
            val id = MbTilesMath.tileKeyString(key)
            id !in state.tiles && id !in requestedTiles
        }
        if (missing.isEmpty()) return
        requestedTiles += missing.map { key -> MbTilesMath.tileKeyString(key) }
        tileJob = viewModelScope.launch {
            val loaded = withContext(Dispatchers.IO) {
                missing.mapNotNull { key ->
                    val id = MbTilesMath.tileKeyString(key)
                    val bitmap = store.readTile(name, key) ?: return@mapNotNull null
                    id to bitmap
                }
            }
            _uiState.update { current ->
                if (current.activeFile != name) return@update current
                val merged = LinkedHashMap(current.tiles)
                loaded.forEach { (id, bitmap) -> merged[id] = bitmap }
                val kept = if (merged.size > MAX_TILES) {
                    merged.entries.toList().takeLast(MAX_TILES).associate { entry -> entry.key to entry.value }
                } else {
                    merged
                }
                current.copy(tiles = kept)
            }
            missing.forEach { key -> requestedTiles.remove(MbTilesMath.tileKeyString(key)) }
            val pending = pendingTileKeys
            pendingTileKeys = null
            if (pending != null && _uiState.value.activeFile == name) requestTiles(pending)
        }
    }

    @SuppressLint("MissingPermission")
    private fun startLocation() {
        if (!locationReader.hasPermission()) {
            _uiState.update { it.copy(hasLocationPermission = false) }
            return
        }
        _uiState.update { it.copy(hasLocationPermission = true) }
        val manager = locationManager ?: return
        listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER).forEach { provider ->
            if (provider in registeredProviders) return@forEach
            val requested = runCatching {
                manager.requestLocationUpdates(
                    provider,
                    LOCATION_INTERVAL_MS,
                    LOCATION_MIN_DISTANCE_M,
                    locationListener,
                    Looper.getMainLooper(),
                )
            }.isSuccess
            if (requested) registeredProviders += provider
        }
    }

    private fun stopLocation() {
        val manager = locationManager ?: return
        registeredProviders.forEach { _ ->
            runCatching { manager.removeUpdates(locationListener) }
        }
        registeredProviders.clear()
    }

    private fun startCompass() {
        val manager = sensorManager ?: return
        when {
            rotationSensor != null ->
                manager.registerListener(rotationListener, rotationSensor, SensorManager.SENSOR_DELAY_GAME)

            accelerometer != null && magnetometer != null -> {
                manager.registerListener(fallbackListener, accelerometer, SensorManager.SENSOR_DELAY_GAME)
                manager.registerListener(fallbackListener, magnetometer, SensorManager.SENSOR_DELAY_GAME)
            }
        }
    }

    private fun stopCompass() {
        sensorManager?.unregisterListener(rotationListener)
        sensorManager?.unregisterListener(fallbackListener)
    }

    private fun publishHeading(radians: Float) {
        val degrees = ((Math.toDegrees(radians.toDouble()) % 360.0) + 360.0) % 360.0
        _uiState.update { state -> state.copy(headingDegrees = degrees.toFloat()) }
    }

    private fun lowPass(input: FloatArray, output: FloatArray, initialized: Boolean) {
        if (!initialized) {
            input.copyInto(output, endIndex = 3)
            return
        }
        for (index in 0 until 3) {
            output[index] += LOW_PASS_ALPHA * (input[index] - output[index])
        }
    }

    override fun onCleared() {
        onScreenHidden()
        tileJob?.cancel()
        super.onCleared()
    }

    private companion object {
        const val LOCATION_INTERVAL_MS = 2_000L
        const val LOCATION_MIN_DISTANCE_M = 1f
        const val LOW_PASS_ALPHA = 0.15f
        const val MAX_TILES = 160
    }
}
