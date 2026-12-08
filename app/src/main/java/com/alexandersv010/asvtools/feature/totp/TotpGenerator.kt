package com.alexandersv010.asvtools.feature.totp

import java.nio.ByteBuffer
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * Generador de códigos TOTP según la RFC 6238 (y su base, la RFC 4226).
 *
 * Usa `javax.crypto.Mac`, que es parte de Android y de la JVM: el código no
 * depende de ninguna librería externa. Todo el cálculo es local.
 */
object TotpGenerator {

    /** Código de un instante concreto, ya formateado con sus ceros a la izquierda. */
    fun generate(
        secret: ByteArray,
        epochSeconds: Long,
        config: TotpConfig,
    ): String = hotp(
        secret = secret,
        counter = epochSeconds / config.period,
        config = config,
    )

    /** Truncamiento dinámico de la RFC 4226 sobre el contador indicado. */
    fun hotp(secret: ByteArray, counter: Long, config: TotpConfig): String {
        val mac = Mac.getInstance(config.algorithm.macName)
        mac.init(SecretKeySpec(secret, config.algorithm.macName))
        val hash = mac.doFinal(ByteBuffer.allocate(8).putLong(counter).array())

        val offset = hash[hash.size - 1].toInt() and 0x0F
        val binary = ((hash[offset].toInt() and 0x7F) shl 24) or
            ((hash[offset + 1].toInt() and 0xFF) shl 16) or
            ((hash[offset + 2].toInt() and 0xFF) shl 8) or
            (hash[offset + 3].toInt() and 0xFF)

        var modulus = 1L
        repeat(config.digits) { modulus *= 10L }

        return (binary.toLong() % modulus).toString().padStart(config.digits, '0')
    }

    /** Contador del periodo actual. */
    fun counterFor(epochSeconds: Long, period: Int): Long = epochSeconds / period

    /**
     * Segundos que quedan del periodo actual, de 1 a [period].
     *
     * En el borde exacto devuelve el periodo entero: el código recién emitido
     * tiene por delante su ventana completa.
     */
    fun secondsRemaining(epochMillis: Long, period: Int): Int {
        val seconds = epochMillis / 1000L
        val remainder = (seconds % period).toInt()
        return if (remainder == 0) period else period - remainder
    }

    /** Fracción consumida del periodo, para la barra de progreso. */
    fun periodProgress(epochMillis: Long, period: Int): Float {
        val seconds = epochMillis / 1000L
        return ((seconds % period).toDouble() / period).toFloat().coerceIn(0f, 1f)
    }
}
