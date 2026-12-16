package com.alexandersv010.asvtools.feature.wifi

import com.alexandersv010.asvtools.feature.networkscan.OuiLookup

/** Marca del router o del punto de acceso según los 3 primeros bytes de su MAC. */
sealed interface RouterBrand {
    /** OUI normalizada como "AA:BB:CC"; null si el BSSID no está disponible. */
    val oui: String?

    /** Android no entrega un BSSID real (vacío, 02:00… o 00:00…). */
    data object Unavailable : RouterBrand {
        override val oui: String? = null
    }

    /** La OUI está en la tabla local. */
    data class Known(val vendor: String, override val oui: String) : RouterBrand

    /** La OUI no está en la tabla local, pero el BSSID sí es válido. */
    data class Unknown(override val oui: String) : RouterBrand
}

/**
 * Deducir la marca del router a partir del BSSID y del fabricante ya consultado.
 *
 * Android puede devolver `02:00:00:00:00:00` o una cadena vacía cuando oculta
 * el BSSID por permisos o restricciones de la versión. Esos valores no son una
 * MAC real: se marcan como no disponibles en vez de buscar un fabricante falso.
 */
internal fun routerBrandFor(bssid: String?, vendor: String?): RouterBrand {
    val oui = OuiLookup.formatOui(bssid) ?: return RouterBrand.Unavailable
    if (oui == UNKNOWN_BSSID_OUI || oui == ZERO_BSSID_OUI) return RouterBrand.Unavailable
    if (vendor.isNullOrBlank()) return RouterBrand.Unknown(oui)
    return RouterBrand.Known(vendor = vendor.trim(), oui = oui)
}

/** Prefijo de la MAC que Android usa cuando oculta el BSSID real. */
private const val UNKNOWN_BSSID_OUI = "02:00:00"

/** Prefijo de una MAC todo ceros: tampoco es un BSSID real. */
private const val ZERO_BSSID_OUI = "00:00:00"
