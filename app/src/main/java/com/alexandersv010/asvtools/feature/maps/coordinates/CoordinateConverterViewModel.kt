package com.alexandersv010.asvtools.feature.maps.coordinates

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * ViewModel del conversor de coordenadas.
 *
 * Toda la conversión pasa por [CoordinateMath]; aquí solo se guarda el texto y
 * se decide si ya hay datos suficientes para calcular.
 */
@HiltViewModel
class CoordinateConverterViewModel @Inject constructor() : ViewModel() {

    private val _uiState = MutableStateFlow(CoordinateUiState())
    val uiState: StateFlow<CoordinateUiState> = _uiState.asStateFlow()

    fun onModeSelected(mode: CoordinateMode) = update { it.copy(mode = mode) }

    fun onDecimalLatChanged(value: String) = update { it.copy(decimalLat = value) }

    fun onDecimalLonChanged(value: String) = update { it.copy(decimalLon = value) }

    fun onDmsLatChanged(value: String) = update { it.copy(dmsLat = value) }

    fun onDmsLonChanged(value: String) = update { it.copy(dmsLon = value) }

    fun onDdmLatChanged(value: String) = update { it.copy(ddmLat = value) }

    fun onDdmLonChanged(value: String) = update { it.copy(ddmLon = value) }

    fun onUtmZoneBandChanged(value: String) = update { it.copy(utmZoneBand = value) }

    fun onUtmEastingChanged(value: String) = update { it.copy(utmEasting = value) }

    fun onUtmNorthingChanged(value: String) = update { it.copy(utmNorthing = value) }

    fun onMgrsChanged(value: String) = update { it.copy(mgrs = value) }

    private fun update(transform: (CoordinateUiState) -> CoordinateUiState) {
        _uiState.update { transform(it).recalculated() }
    }
}

private fun CoordinateUiState.recalculated(): CoordinateUiState {
    val complete = when (mode) {
        CoordinateMode.DECIMAL -> decimalLat.isNotBlank() && decimalLon.isNotBlank()
        CoordinateMode.DMS -> dmsLat.isNotBlank() && dmsLon.isNotBlank()
        CoordinateMode.DDM -> ddmLat.isNotBlank() && ddmLon.isNotBlank()
        CoordinateMode.UTM -> utmZoneBand.isNotBlank() &&
            utmEasting.isNotBlank() && utmNorthing.isNotBlank()
        CoordinateMode.MGRS -> mgrs.isNotBlank()
    }
    if (!complete) return copy(output = null, error = null, utmNote = null)

    val parsed: CoordParse<LatLon> = when (mode) {
        CoordinateMode.DECIMAL -> parseDecimal(decimalLat, decimalLon)
        CoordinateMode.DMS -> parseDms(dmsLat, dmsLon)
        CoordinateMode.DDM -> parseDdm(ddmLat, ddmLon)
        CoordinateMode.UTM -> {
            val utm = parseUtm(utmZoneBand, utmEasting, utmNorthing)
            when (utm) {
                is CoordParse.Err -> utm
                is CoordParse.Ok -> toLatLon(utm.value)
            }
        }
        CoordinateMode.MGRS -> parseMgrs(mgrs)
    }
    if (parsed is CoordParse.Err) {
        return copy(output = null, error = parsed.error, utmNote = null)
    }

    val latLon = when (parsed) {
        is CoordParse.Err -> return copy(output = null, error = parsed.error, utmNote = null)
        is CoordParse.Ok -> parsed.value
    }
    val base = CoordinateOutput(
        latitude = latLon.latitude,
        longitude = latLon.longitude,
        decimal = formatDecimal(latLon),
        dms = formatDms(latLon),
        ddm = formatDdm(latLon),
        utm = null,
        mgrs1m = null,
        mgrs10m = null,
        mgrs100m = null,
    )

    val coordinate = when (val utm = toUtm(latLon)) {
        is CoordParse.Err -> return copy(output = base, error = null, utmNote = utm.error)
        is CoordParse.Ok -> utm.value
    }
    @Suppress("UNCHECKED_CAST")
    fun mgrs(precision: MgrsPrecision): String? {
        val result = toMgrs(coordinate, precision)
        return if (result is CoordParse.Ok) (result as CoordParse.Ok<String>).value else null
    }

    return copy(
        output = base.copy(
            utm = formatUtm(coordinate),
            mgrs1m = mgrs(MgrsPrecision.ONE),
            mgrs10m = mgrs(MgrsPrecision.TEN),
            mgrs100m = mgrs(MgrsPrecision.HUNDRED),
        ),
        error = null,
        utmNote = null,
    )
}
