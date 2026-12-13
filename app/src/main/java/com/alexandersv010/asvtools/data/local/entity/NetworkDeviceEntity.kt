package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Dispositivo visto en una red, recordado entre escaneos.
 *
 * La red ([network]) es el SSID o «Ethernet». Se guarda una fila por IP y red;
 * al repetir el escaneo se actualiza la fila para conservar el nombre puesto a
 * mano y la primera vez que se vio. [isNew] marca los que no estaban en el
 * escaneo anterior de esa misma red.
 */
@Entity(
    tableName = "network_devices",
    indices = [Index(value = ["network"])],
)
data class NetworkDeviceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    /** SSID de la red o «Ethernet». */
    val network: String,
    val ip: String,
    /** MAC normalizada, o null si Android no la deja leer. */
    val mac: String?,
    /** Nombre detectado (UPnP o DNS inverso). */
    val name: String?,
    /** Nombre puesto a mano por el usuario; manda sobre el detectado. */
    val customName: String?,
    /** Tipo probable ([com.alexandersv010.asvtools.feature.networkscan.identify.DeviceKind]). */
    val kind: String,
    val vendor: String?,
    /** Motivo del tipo, en una línea. */
    val reason: String,
    val firstSeen: Long,
    val lastSeen: Long,
    val isNew: Boolean,
)
