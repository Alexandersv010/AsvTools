package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Un dispositivo que el usuario ha marcado como «Es mío».
 *
 * La dirección MAC es la clave. Se ignora durante el detector de rastreadores
 * y se conserva hasta que el usuario lo quite desde los ajustes de la
 * herramienta.
 */
@Entity(tableName = "bt_ignored")
data class BtIgnoredEntity(
    @PrimaryKey val address: String,
    val label: String,
    val createdAt: Long,
)
