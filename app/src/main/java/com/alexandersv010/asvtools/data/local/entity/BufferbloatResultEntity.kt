package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Resultado de un test de bufferbloat.
 *
 * Guarda la fecha, el host de latencia, el servidor usado para saturar, las
 * medias de reposo y carga, el percentil simple, el aumento, la nota y si la
 * carga fue suficiente para considerar el resultado fiable.
 */
@Entity(tableName = "bufferbloat_results")
data class BufferbloatResultEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    /** Momento del test en epoch millis. */
    val timestamp: Long,
    /** Host contra el que se midió la latencia. */
    val host: String,
    /** Servidor usado para las descargas de carga. */
    val loadServer: String,
    /** Media de latencia en reposo, en ms. */
    val baselineMs: Double,
    /** Media de latencia bajo carga, en ms. */
    val loadedMs: Double,
    /** Media de latencia en la recuperación, o null si no hubo muestras. */
    val recoveryMs: Double?,
    /** Percentil 95 simple de la latencia en reposo. */
    val baselineP95Ms: Double,
    /** Percentil 95 simple de la latencia bajo carga. */
    val loadedP95Ms: Double,
    /** Aumento absoluto bajo carga: cargada − reposo. */
    val deltaMs: Double,
    /** Aumento porcentual frente al reposo. */
    val increasePercent: Double,
    /** Nota A–F. */
    val grade: String,
    /** Si se descargó al menos el mínimo para considerar fiable la carga. */
    val reliable: Boolean,
    /** Bytes descargados durante la fase de carga. */
    val loadBytes: Long,
    /** Muestras válidas en reposo. */
    val baselineSamples: Int,
    /** Muestras válidas bajo carga. */
    val loadedSamples: Int,
)
