package com.alexandersv010.asvtools.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Una cuenta de cliente dada de alta desde «Altas y cuentas de clientes».
 *
 * La contraseña nunca se guarda en claro: [contrasenaCifrada] son los bytes de
 * AES-GCM en Base64 y [iv] el vector de inicialización, con la clave en el
 * Android Keystore. [estado] guarda el token estable (`PENDIENTE`, `CREADA` o
 * `ENTREGADA`) y [estadoCambiadoEn] la fecha del último cambio de estado.
 */
@Entity(
    tableName = "client_accounts",
    indices = [
        Index(value = ["estado"]),
        Index(value = ["creadoEn"]),
    ],
)
data class ClientAccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val cliente: String,
    val correo: String,
    val etiqueta: String,
    val estado: String,
    val notas: String,
    val contrasenaCifrada: String,
    val iv: String,
    val creadoEn: Long,
    val estadoCambiadoEn: Long,
)
