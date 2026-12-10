package com.alexandersv010.asvtools.feature.networktools.wificoverage

import kotlinx.coroutines.flow.Flow

/** Repositorio del mapa de cobertura WiFi. */
interface WifiCoverageRepository {

    fun observeRooms(): Flow<List<CoverageRoom>>

    fun observeScans(): Flow<List<RoomScan>>

    suspend fun addRoom(name: String): Long

    /** Borra la habitación y sus medidas. */
    suspend fun deleteRoom(roomId: Long)

    /** Sustituye las medidas de una habitación por las nuevas. */
    suspend fun replaceRoomScans(roomId: Long, scans: List<RoomScan>)
}
