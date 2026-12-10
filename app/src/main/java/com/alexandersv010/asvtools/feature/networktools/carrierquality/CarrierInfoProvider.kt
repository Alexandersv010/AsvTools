package com.alexandersv010.asvtools.feature.networktools.carrierquality

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Datos de la red móvil actual. */
data class CarrierInfo(
    val operator: String,
    val roaming: Boolean,
    val networkType: String,
)

/**
 * Lee operador, roaming y tipo de red del sistema.
 *
 * `networkOperatorName` y `isNetworkRoaming` no necesitan permisos. El tipo de
 * red sí pide `READ_PHONE_STATE` en Android 11 y superiores: sin el permiso se
 * devuelve «Desconocida» y todo lo demás sigue funcionando.
 */
@Singleton
class CarrierInfoProvider @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    fun current(): CarrierInfo {
        val manager = context.getSystemService(TelephonyManager::class.java)
        val operator = CarrierQualityMath.normalizeOperator(
            runCatching { manager?.networkOperatorName }.getOrNull(),
        )
        val roaming = runCatching { manager?.isNetworkRoaming == true }.getOrDefault(false)
        val type = if (hasPhonePermission()) {
            runCatching { manager?.dataNetworkType ?: 0 }.getOrDefault(0)
        } else {
            0
        }

        return CarrierInfo(
            operator = operator,
            roaming = roaming,
            networkType = CarrierQualityMath.networkTypeLabel(type),
        )
    }

    /** Si la app puede leer el tipo de red (no hace falta para el operador). */
    fun hasPhonePermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.READ_PHONE_STATE,
        ) == PackageManager.PERMISSION_GRANTED
    }
}
