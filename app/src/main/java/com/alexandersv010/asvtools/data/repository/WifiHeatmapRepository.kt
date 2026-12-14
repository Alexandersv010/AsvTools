package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.WifiHeatPointDao
import com.alexandersv010.asvtools.data.local.entity.WifiHeatPointEntity
import com.alexandersv010.asvtools.feature.utilities.heatmap.HeatPoint
import com.alexandersv010.asvtools.feature.utilities.heatmap.WifiHeatmapMath
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/** Repositorio de los puntos del mapa de calor WiFi. */
interface WifiHeatmapRepository {

    fun observeAll(): Flow<List<HeatPoint>>

    suspend fun add(label: String, cellX: Int, cellY: Int, rssiDbm: Int): Long

    suspend fun delete(pointId: Long)

    suspend fun clear()
}

/** Implementación sobre Room. */
@Singleton
class RoomWifiHeatmapRepository @Inject constructor(
    private val dao: WifiHeatPointDao,
) : WifiHeatmapRepository {

    override fun observeAll(): Flow<List<HeatPoint>> = dao.observeAll().map { rows ->
        rows.map { row ->
            HeatPoint(
                id = row.id,
                label = row.label,
                cellX = row.cellX,
                cellY = row.cellY,
                rssiDbm = row.rssiDbm,
                measuredAt = row.measuredAt,
            )
        }
    }

    override suspend fun add(
        label: String,
        cellX: Int,
        cellY: Int,
        rssiDbm: Int,
    ): Long = withContext(Dispatchers.IO) {
        dao.insert(
            WifiHeatPointEntity(
                label = WifiHeatmapMath.cleanLabel(label),
                cellX = cellX,
                cellY = cellY,
                rssiDbm = WifiHeatmapMath.clampRssi(rssiDbm),
                measuredAt = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun delete(pointId: Long) = withContext(Dispatchers.IO) {
        dao.deleteById(pointId)
    }

    override suspend fun clear() = withContext(Dispatchers.IO) {
        dao.deleteAll()
    }
}
