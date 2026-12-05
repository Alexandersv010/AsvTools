package com.alexandersv010.asvtools.data.local.entity

/**
 * Presencia de una IP en dos escaneos comparados.
 *
 * [inFirst] indica que estaba en el primer escaneo y [inSecond] que estaba en el
 * segundo. Con estas tres combinaciones se calculan los nuevos, los desaparecidos
 * y los que siguen en ambos.
 */
data class DevicePresence(
    val ip: String,
    val inFirst: Boolean,
    val inSecond: Boolean,
)
