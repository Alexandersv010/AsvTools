package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.WolDeviceDao
import com.alexandersv010.asvtools.data.local.entity.WolDeviceEntity
import com.alexandersv010.asvtools.feature.networktools.wol.WolDevice
import com.alexandersv010.asvtools.feature.networktools.wol.WolRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Implementación de [WolRepository] sobre Room. */
@Singleton
class RoomWolRepository @Inject constructor(
    private val dao: WolDeviceDao,
) : WolRepository {

    override fun observeDevices(): Flow<List<WolDevice>> =
        dao.observeAll().map { entities -> entities.map { entity -> entity.toDevice() } }

    override suspend fun save(device: WolDevice): Long {
        val now = System.currentTimeMillis()
        return if (device.id == 0L) {
            dao.insert(
                WolDeviceEntity(
                    name = device.name,
                    mac = device.mac,
                    broadcast = device.broadcast,
                    port = device.port,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
        } else {
            dao.update(
                WolDeviceEntity(
                    id = device.id,
                    name = device.name,
                    mac = device.mac,
                    broadcast = device.broadcast,
                    port = device.port,
                    createdAt = now,
                    updatedAt = now,
                ),
            )
            device.id
        }
    }

    override suspend fun delete(deviceId: Long) = dao.delete(deviceId)

    private fun WolDeviceEntity.toDevice(): WolDevice = WolDevice(
        id = id,
        name = name,
        mac = mac,
        broadcast = broadcast,
        port = port,
    )
}
