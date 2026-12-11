package com.alexandersv010.asvtools.feature.device.battery

import java.util.Locale

/**
 * Lectura y formato de la batería.
 *
 * Android no publica la capacidad de diseño ni los ciclos en todas las
 * versiones. Estas funciones separan lo que existe de lo que no, para que la
 * pantalla no invente valores.
 */

/** Salud de la batería tal como la publica el intent pegajoso. */
enum class BatteryHealth { GOOD, OVERHEAT, DEAD, OVER_VOLTAGE, COLD, UNSPECIFIED, UNKNOWN }

/** Convierte `BatteryManager.EXTRA_HEALTH` a un valor tipado. */
fun batteryHealth(extra: Int): BatteryHealth = when (extra) {
    2 -> BatteryHealth.GOOD
    3 -> BatteryHealth.OVERHEAT
    4 -> BatteryHealth.DEAD
    5 -> BatteryHealth.OVER_VOLTAGE
    7 -> BatteryHealth.COLD
    1 -> BatteryHealth.UNKNOWN
    else -> BatteryHealth.UNSPECIFIED
}

/** Texto en español de la salud. */
fun batteryHealthLabel(health: BatteryHealth): String = when (health) {
    BatteryHealth.GOOD -> "Buena"
    BatteryHealth.OVERHEAT -> "Sobrecalentada"
    BatteryHealth.DEAD -> "Agotada"
    BatteryHealth.OVER_VOLTAGE -> "Voltaje alto"
    BatteryHealth.COLD -> "Fría"
    BatteryHealth.UNSPECIFIED -> "Sin especificar"
    BatteryHealth.UNKNOWN -> "Desconocida"
}

/**
 * Capacidad total estimada a partir del contador de carga y el nivel.
 *
 * No es la capacidad de diseño: Android no la expone. Devuelve null si no hay
 * datos suficientes o el nivel es 0.
 */
fun estimatedFullCapacityMah(chargeCounterUah: Long, levelPercent: Int): Int? {
    if (chargeCounterUah <= 0L || levelPercent <= 0) return null
    val microAmpHours = chargeCounterUah
    val full = (microAmpHours.toDouble() * 100.0 / levelPercent) / 1_000.0
    if (full.isNaN() || full <= 0.0 || full > 30_000.0) return null
    return full.toInt()
}

/** Los ciclos de batería solo se publican desde Android 14 (API 34). */
fun isCycleCountAvailable(sdkInt: Int): Boolean = sdkInt >= 34

/** Ciclos si el sistema los da; -1 o 0 significan que no hay dato. */
fun cycleCountOrNull(extra: Int): Int? = extra.takeIf { it > 0 }

/** Temperatura en décimas de grado a grados. */
fun temperatureCelsius(tenths: Int): Float = tenths / 10f

/** Texto de temperatura con un decimal. */
fun formatTemperature(celsius: Float): String =
    String.format(Locale("es", "ES"), "%.1f °C", celsius)

/** Voltaje en milivoltios a voltios. */
fun formatVoltage(millivolts: Int): String =
    if (millivolts <= 0) "No disponible" else String.format(Locale("es", "ES"), "%.2f V", millivolts / 1_000.0)

/** Corriente en microamperios a miliamperios; null si es 0 o absurda. */
fun currentMilliAmps(microAmps: Long): Float? {
    if (microAmps == 0L || microAmps > 20_000_000L || microAmps < -20_000_000L) return null
    return microAmps / 1_000f
}

/** Nivel que se puede pintar en una gráfica. */
fun clampLevel(level: Int): Int = level.coerceIn(0, 100)

/** Estado de carga a texto. */
fun chargingStatusLabel(status: Int): String = when (status) {
    2 -> "Cargando"
    3 -> "Descargando"
    4 -> "No carga"
    5 -> "Completa"
    else -> "Desconocido"
}

/** Aviso de qué falta y por qué, para no dejar campos vacíos sin explicación. */
fun batteryMissingDataNotice(sdkInt: Int): String = buildString {
    append("La capacidad de diseño no está disponible en Android: solo se puede estimar con el contador de carga.")
    if (!isCycleCountAvailable(sdkInt)) {
        append(" Los ciclos de batería necesitan Android 14 o superior.")
    }
    append(" La salud y la temperatura dependen de que el fabricante las publique.")
}
