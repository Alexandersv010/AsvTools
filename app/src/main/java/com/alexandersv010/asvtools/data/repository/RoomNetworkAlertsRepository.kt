package com.alexandersv010.asvtools.data.repository

import com.alexandersv010.asvtools.data.local.NetworkAlertsDao
import com.alexandersv010.asvtools.data.local.entity.KnownNetworkDeviceEntity
import com.alexandersv010.asvtools.data.local.entity.NetworkSightingEntity
import com.alexandersv010.asvtools.feature.networktools.alerts.DeviceSighting
import com.alexandersv010.asvtools.feature.networktools.alerts.KnownDevice
import com.alexandersv010.asvtools.feature.networkscan.DeviceType
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Implementación de [NetworkAlertsRepository] sobre Room. */
@Singleton
class RoomNetworkAlertsRepository @Inject constructor(
    private val dao: NetworkAlertsDao,
) : NetworkAlertsRepository {

    override fun observeDevices(): Flow<List<KnownDevice>> =
        dao.observeDevices().map { entities -> entities.map { entity -> entity.toKnownDevice() } }

    override suspend fun record(devices: List<KnownDevice>, sightings: List<DeviceSighting>) {
        dao.record(
            devices = devices.map { device -> device.toEntity() },
            sightings = sightings.map { sighting ->
                NetworkSightingEntity(
                    deviceKey = sighting.key,
                    ip = sighting.ip,
                    seenAt = sighting.seenAt,
                )
            },
        )
    }

    override suspend fun markAllKnown() = dao.markAllKnown()

    override suspend fun markKnown(key: String) = dao.markKnown(key)

    override suspend fun forget(key: String) = dao.forget(key)

    override suspend fun forgetAll() = dao.forgetAll()

    private fun KnownNetworkDeviceEntity.toKnownDevice(): KnownDevice = KnownDevice(
        key = deviceKey,
        name = name,
        ip = ip,
        mac = mac,
        vendor = vendor,
        deviceType = DeviceType.fromStorageValue(deviceType),
        firstSeen = firstSeen,
        lastSeen = lastSeen,
        seenCount = seenCount,
        isKnown = isKnown,
    )

    private fun KnownDevice.toEntity(): KnownNetworkDeviceEntity = KnownNetworkDeviceEntity(
        deviceKey = key,
        name = name,
        ip = ip,
        mac = mac,
        vendor = vendor,
        deviceType = deviceType.storageValue,
        firstSeen = firstSeen,
        lastSeen = lastSeen,
        seenCount = seenCount,
        isKnown = isKnown,
    )
}
