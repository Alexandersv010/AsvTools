package com.alexandersv010.asvtools.feature.stl

/** Modelo generado que se pasa en memoria a «Reparar STL» sin tocar disco. */
data class StlHandoffModel(
    val fileName: String,
    val label: String,
    val mesh: TriangleMesh,
)

/**
 * Puente de un solo uso entre un generador y la pantalla de reparación.
 * Solo guarda una referencia temporal; no se persiste nada.
 */
object StlHandoff {
    @Volatile
    private var pending: StlHandoffModel? = null

    fun put(model: StlHandoffModel) {
        pending = model
    }

    fun take(): StlHandoffModel? {
        val model = pending
        pending = null
        return model
    }
}
