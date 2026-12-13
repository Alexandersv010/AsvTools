package com.alexandersv010.asvtools.feature.networkscan

import com.alexandersv010.asvtools.data.local.NetworkDeviceDao
import com.alexandersv010.asvtools.data.local.entity.NetworkDeviceEntity
import com.alexandersv010.asvtools.feature.networkscan.identify.SeenDeviceKey
import com.alexandersv010.asvtools.feature.networkscan.identify.deviceKey
import com.alexandersv010.asvtools.feature.networkscan.identify.newDeviceKeys
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow

/**
 * Memoria de los dispositivos vistos en cada red.
 *
 * Guarda una fila por red e IP, conserva el nombre puesto a mano y la primera
 * vez que se vio, y marca como nuevos los que no estaban en el escaneo
 * anterior de esa misma red.
 */
@Singleton
class DeviceMemoryRepository @Inject constructor(
    private val networkDeviceDao: NetworkDeviceDao,
) {

    /** Filas guardadas de una red. */
    fun observe(network: String): Flow<List<NetworkDeviceEntity>> =
        networkDeviceDao.observeDevices(network)

    /** Filas guardadas de una red, sin observar. */
    suspend fun devicesOf(network: String): List<NetworkDeviceEntity> =
        networkDeviceDao.devicesOf(network)

    /**
     * Guarda el resultado de un escaneo y devuelve las filas actualizadas.
     *
     * Los dispositivos que no estaban en la red pasan a `isNew = true`; los
     * demás pierden la marca. El nombre puesto a mano nunca se pierde.
     */
    suspend fun remember(
        network: String,
        devices: List<ScannedDevice>,
        now: Long,
    ): List<NetworkDeviceEntity> {
        val previous = networkDeviceDao.devicesOf(network)
        val previousByIp = previous.associateBy { device -> device.ip }
        val newKeys = newDeviceKeys(
            current = devices.map { device -> SeenDeviceKey(device.ip, device.mac) },
            previous = previous.map { device -> SeenDeviceKey(device.ip, device.mac) },
        )

        networkDeviceDao.clearNewFlags(network)

        val rows = devices.map { device ->
            val old = previousByIp[device.ip]
            NetworkDeviceEntity(
                id = old?.id ?: 0L,
                network = network,
                ip = device.ip,
                mac = device.mac,
                name = device.name ?: old?.name,
                customName = old?.customName,
                kind = device.kind.name,
                vendor = device.vendor ?: old?.vendor,
                reason = device.reason,
                firstSeen = old?.firstSeen ?: now,
                lastSeen = now,
                isNew = deviceKey(device.ip, device.mac) in newKeys,
            )
        }

        networkDeviceDao.upsertAll(rows)
        return networkDeviceDao.devicesOf(network)
    }

    /** Cambia el nombre puesto a mano; vacío lo borra. */
    suspend fun rename(id: Long, name: String?) {
        networkDeviceDao.rename(id, name?.takeIf { value -> value.isNotBlank() })
    }
}
