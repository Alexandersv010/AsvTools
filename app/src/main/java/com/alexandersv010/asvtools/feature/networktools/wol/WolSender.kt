package com.alexandersv010.asvtools.feature.networktools.wol

import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Envía el paquete mágico por UDP a la difusión de la red.
 *
 * Solo funciona en la red local: el paquete se difunde y no sale a internet.
 * No se necesitan permisos ni cuentas.
 */
@Singleton
class WolSender @Inject constructor() {

    /**
     * Envía el paquete al puerto del equipo y, si se pide, también al 7.
     *
     * Devuelve false si la MAC no vale o si el socket falla.
     */
    suspend fun send(
        mac: String,
        broadcast: String,
        port: Int,
        alsoPort7: Boolean,
    ): Boolean = withContext(Dispatchers.IO) {
        val packet = WolMath.magicPacket(mac) ?: return@withContext false

        runCatching {
            DatagramSocket().use { socket ->
                socket.broadcast = true
                val address = InetAddress.getByName(broadcast)
                val ports = buildList {
                    add(WolMath.safePort(port))
                    if (alsoPort7 && WolMath.ALTERNATE_PORT !in this) {
                        add(WolMath.ALTERNATE_PORT)
                    }
                }

                ports.forEach { targetPort ->
                    socket.send(DatagramPacket(packet, packet.size, address, targetPort))
                }
            }
        }.isSuccess
    }
}
