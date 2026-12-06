package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.entity.QrScanEntity
import kotlinx.coroutines.flow.Flow

/** Repositorio del historial de códigos leídos. */
interface QrScanRepository {

    /** Lecturas de la más reciente a la más antigua. */
    fun observeScans(): Flow<List<QrScanEntity>>

    /** Guarda una lectura y devuelve su id. */
    suspend fun saveScan(scan: QrScanEntity): Long

    /** Borra todo el historial. */
    suspend fun deleteAll()
}
