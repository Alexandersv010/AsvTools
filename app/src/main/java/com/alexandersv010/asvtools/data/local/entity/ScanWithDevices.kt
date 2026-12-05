package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

/**
 * Un escaneo junto con sus dispositivos.
 *
 * Es la consulta que usará el analizador de red para mostrar un escaneo completo.
 */
data class ScanWithDevices(
    @Embedded val scan: ScanEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "scanId",
    )
    val devices: List<DeviceEntity>,
)
