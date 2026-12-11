package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.NfcTagDao
import com.alexandersv010.asvtools.data.local.NetworkAlertsDao
import com.alexandersv010.asvtools.data.local.PressureReadingDao
import com.alexandersv010.asvtools.data.local.QrGeneratedDao
import com.alexandersv010.asvtools.data.local.QrScanDao
import com.alexandersv010.asvtools.data.local.RouteDao
import com.alexandersv010.asvtools.data.local.ScanDao
import com.alexandersv010.asvtools.data.local.SpeedTestDao
import com.alexandersv010.asvtools.data.local.ToolHistoryDao
import com.alexandersv010.asvtools.data.local.entity.ToolHistoryEntity
import com.alexandersv010.asvtools.feature.system.history.HistoryEntry
import com.alexandersv010.asvtools.feature.system.history.HistorySource
import com.alexandersv010.asvtools.feature.system.history.ToolHistoryKind
import com.alexandersv010.asvtools.feature.system.history.knownDeviceEntry
import com.alexandersv010.asvtools.feature.system.history.nfcEntry
import com.alexandersv010.asvtools.feature.system.history.pressureEntry
import com.alexandersv010.asvtools.feature.system.history.qrGeneratedEntry
import com.alexandersv010.asvtools.feature.system.history.qrScanEntry
import com.alexandersv010.asvtools.feature.system.history.routeEntry
import com.alexandersv010.asvtools.feature.system.history.scanEntry
import com.alexandersv010.asvtools.feature.system.history.speedTestEntry
import com.alexandersv010.asvtools.feature.system.history.toolHistoryEntry
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/** Historial global: últimas entradas de cada herramienta. */
interface GlobalHistoryRepository {

    fun observeEntries(): Flow<List<HistoryEntry>>

    suspend fun add(
        kind: ToolHistoryKind,
        title: String,
        subtitle: String,
        toolId: String?,
    )

    suspend fun delete(entry: HistoryEntry)

    suspend fun clearAll()
}

/**
 * Junta las tablas que ya existen con el registro `tool_history`.
 *
 * Cada fuente aporta sus 20 entradas más recientes; la pantalla filtra y
 * agrupa. Nada sale del móvil y no se guardan datos personales nuevos.
 */
@Singleton
class RoomGlobalHistoryRepository @Inject constructor(
    private val scanDao: ScanDao,
    private val networkAlertsDao: NetworkAlertsDao,
    private val qrScanDao: QrScanDao,
    private val qrGeneratedDao: QrGeneratedDao,
    private val nfcTagDao: NfcTagDao,
    private val routeDao: RouteDao,
    private val pressureReadingDao: PressureReadingDao,
    private val speedTestDao: SpeedTestDao,
    private val toolHistoryDao: ToolHistoryDao,
) : GlobalHistoryRepository {

    override fun observeEntries(): Flow<List<HistoryEntry>> {
        val sources: List<Flow<List<HistoryEntry>>> = listOf(
            scanDao.observeRecentScans().map { rows -> rows.map(::scanEntry) },
            networkAlertsDao.observeDevices().map { rows ->
                rows.sortedByDescending { device -> device.lastSeen }
                    .take(RECENT_PER_SOURCE)
                    .map(::knownDeviceEntry)
            },
            qrScanDao.observeRecent().map { rows -> rows.map(::qrScanEntry) },
            qrGeneratedDao.observeGenerated().map { rows ->
                rows.take(RECENT_PER_SOURCE).map(::qrGeneratedEntry)
            },
            nfcTagDao.observeTags().map { rows ->
                rows.take(RECENT_PER_SOURCE).map(::nfcEntry)
            },
            routeDao.observeRoutes().map { rows ->
                rows.take(RECENT_PER_SOURCE).map(::routeEntry)
            },
            pressureReadingDao.observeAll().map { rows ->
                rows.take(RECENT_PER_SOURCE).map(::pressureEntry)
            },
            speedTestDao.observeRecent().map { rows -> rows.map(::speedTestEntry) },
            toolHistoryDao.observeRecent().map { rows -> rows.map(::toolHistoryEntry) },
        )

        return combine(sources) { values ->
            values.asSequence()
                .flatten()
                .sortedByDescending { entry -> entry.timestamp }
                .take(MAX_ENTRIES)
                .toList()
        }
    }

    override suspend fun add(
        kind: ToolHistoryKind,
        title: String,
        subtitle: String,
        toolId: String?,
    ) {
        toolHistoryDao.insert(
            ToolHistoryEntity(
                kind = kind.storageKey,
                title = title,
                subtitle = subtitle,
                timestamp = System.currentTimeMillis(),
                toolId = toolId,
            ),
        )
    }

    override suspend fun delete(entry: HistoryEntry) {
        when (entry.source) {
            HistorySource.SCAN -> scanDao.deleteScan(entry.sourceId)
            HistorySource.KNOWN_DEVICE -> {
                entry.sourceKey?.let { key -> networkAlertsDao.forget(key) }
            }

            HistorySource.QR_SCAN -> qrScanDao.deleteById(entry.sourceId)
            HistorySource.QR_GENERATED -> qrGeneratedDao.deleteById(entry.sourceId)
            HistorySource.NFC -> nfcTagDao.deleteTag(entry.sourceId)
            HistorySource.ROUTE -> routeDao.deleteRoute(entry.sourceId)
            HistorySource.PRESSURE -> pressureReadingDao.delete(entry.sourceId)
            HistorySource.SPEED_TEST -> speedTestDao.deleteById(entry.sourceId)
            HistorySource.TOOL_HISTORY -> toolHistoryDao.deleteById(entry.sourceId)
        }
    }

    override suspend fun clearAll() {
        scanDao.deleteAllScans()
        networkAlertsDao.forgetAll()
        qrScanDao.deleteAll()
        nfcTagDao.deleteAll()
        routeDao.deleteAllRoutes()
        pressureReadingDao.deleteAll()
        speedTestDao.deleteAll()
        toolHistoryDao.deleteAll()
        // Los QR generados guardados como PNG no se borran del almacenamiento;
        // solo desaparecen del historial de la app.
        qrGeneratedDao.deleteAllGenerated()
    }

    private companion object {
        const val RECENT_PER_SOURCE = 20
        const val MAX_ENTRIES = 300
    }
}
