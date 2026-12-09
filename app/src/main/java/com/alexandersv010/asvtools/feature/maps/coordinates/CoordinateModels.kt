package com.alexandersv010.asvtools.feature.maps.coordinates

/** Pestañas del conversor: cada una acepta una representación distinta. */
enum class CoordinateMode { DECIMAL, DMS, DDM, UTM, MGRS }

/**
 * Todas las representaciones de un punto, ya formateadas.
 *
 * UTM y MGRS son nulos por encima de 84°N o por debajo de 80°S: en ese caso la
 * pantalla muestra las demás y explica el límite.
 */
data class CoordinateOutput(
    val latitude: Double,
    val longitude: Double,
    val decimal: String,
    val dms: String,
    val ddm: String,
    val utm: String?,
    val mgrs1m: String?,
    val mgrs10m: String?,
    val mgrs100m: String?,
)

/** Estado del conversor; los campos guardan el texto tal como se escribe. */
data class CoordinateUiState(
    val mode: CoordinateMode = CoordinateMode.DECIMAL,
    val decimalLat: String = "",
    val decimalLon: String = "",
    val dmsLat: String = "",
    val dmsLon: String = "",
    val ddmLat: String = "",
    val ddmLon: String = "",
    val utmZoneBand: String = "",
    val utmEasting: String = "",
    val utmNorthing: String = "",
    val mgrs: String = "",
    val output: CoordinateOutput? = null,
    val error: CoordinateError? = null,
    val utmNote: CoordinateError? = null,
)
