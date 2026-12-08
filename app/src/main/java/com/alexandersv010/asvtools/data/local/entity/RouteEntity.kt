package com.alexandersv010.asvtools.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Resumen de una ruta grabada.
 *
 * Mientras la ruta está en curso, [endedAt] es null y los totales se van
 * actualizando con cada punto aceptado. Al terminar se guardan también la
 * duración total y las estadísticas completas calculadas con el tiempo entre
 * puntos.
 *
 * Las columnas añadidas en la versión 13 llevan `defaultValue = "0"` para que
 * la migración 12 → 13 pueda usar `ALTER TABLE ... DEFAULT 0` y Room valide el
 * esquema sin regenerar la tabla (los puntos no se tocan).
 */
@Entity(tableName = "routes")
data class RouteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    /** Nombre visible en el historial. */
    val name: String,
    /** Inicio de la grabación en epoch millis. */
    val startedAt: Long,
    /** Fin de la grabación; null mientras la ruta sigue activa. */
    val endedAt: Long?,
    /** Duración total desde el inicio hasta el fin, en milisegundos. */
    val durationMs: Long,
    /** Distancia acumulada en metros. */
    val distanceMeters: Double,
    /** Desnivel positivo acumulado en metros. */
    val elevationGainMeters: Double,
    /** Velocidad máxima observada en m/s. */
    val maxSpeedMps: Double,
    /** Velocidad media de la ruta en m/s. */
    val averageSpeedMps: Double,
    /** Número de puntos GPS guardados. */
    val pointCount: Int,
    /** Tiempo en movimiento, sin pausas ni huecos sin señal. */
    @ColumnInfo(defaultValue = "0") val movingDurationMs: Long = 0L,
    /** Mejor ritmo: velocidad del kilómetro más rápido (0 si no llega a 1 km). */
    @ColumnInfo(defaultValue = "0") val bestPaceMps: Double = 0.0,
    /** Velocidad del último tramo, en m/s. */
    @ColumnInfo(defaultValue = "0") val currentSpeedMps: Double = 0.0,
    /** Desnivel negativo acumulado en metros. */
    @ColumnInfo(defaultValue = "0") val elevationLossMeters: Double = 0.0,
    /** Altitud mínima registrada; null si ningún fix traía altitud. */
    val minAltitudeMeters: Double? = null,
    /** Altitud máxima registrada; null si ningún fix traía altitud. */
    val maxAltitudeMeters: Double? = null,
    /** Precisión media de los puntos aceptados, en metros. */
    @ColumnInfo(defaultValue = "0") val averageAccuracyMeters: Double = 0.0,
    /** Tiempo sin señal por encima del margen normal, en milisegundos. */
    @ColumnInfo(defaultValue = "0") val signalLostMs: Long = 0L,
    /** Porcentaje (0–1) del tiempo entre puntos sin señal. */
    @ColumnInfo(defaultValue = "0") val signalLostPercent: Double = 0.0,
)
