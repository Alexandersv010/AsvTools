package com.alexandersv010.asvtools.feature.wifi

import androidx.annotation.StringRes
import com.alexandersv010.asvtools.R

// Etiquetas visibles de los modelos WiFi. Viven en un único sitio para que la
// pantalla WiFi y el hub muestren exactamente los mismos textos.

@StringRes
internal fun WifiBand.labelRes(): Int = when (this) {
    WifiBand.GHZ_2_4 -> R.string.wifi_band_24
    WifiBand.GHZ_5 -> R.string.wifi_band_5
    WifiBand.GHZ_6 -> R.string.wifi_band_6
    WifiBand.UNKNOWN -> R.string.wifi_band_unknown
}

@StringRes
internal fun WifiSecurity.labelRes(): Int = when (this) {
    WifiSecurity.OPEN -> R.string.wifi_security_open
    WifiSecurity.WEP -> R.string.wifi_security_wep
    WifiSecurity.WPA -> R.string.wifi_security_wpa
    WifiSecurity.WPA2 -> R.string.wifi_security_wpa2
    WifiSecurity.WPA3 -> R.string.wifi_security_wpa3
    WifiSecurity.WPA2_WPA3 -> R.string.wifi_security_wpa2_wpa3
    WifiSecurity.UNKNOWN -> R.string.wifi_security_unknown
}

@StringRes
internal fun WifiStandard.labelRes(): Int = when (this) {
    WifiStandard.WIFI_4 -> R.string.wifi_standard_4
    WifiStandard.WIFI_5 -> R.string.wifi_standard_5
    WifiStandard.WIFI_6 -> R.string.wifi_standard_6
    WifiStandard.WIFI_7 -> R.string.wifi_standard_7
    WifiStandard.WIGIG -> R.string.wifi_standard_wigig
    WifiStandard.LEGACY -> R.string.wifi_standard_legacy
    WifiStandard.UNKNOWN -> R.string.wifi_standard_unknown
}

@StringRes
internal fun SignalQuality.labelRes(): Int = when (this) {
    SignalQuality.EXCELLENT -> R.string.wifi_quality_excellent
    SignalQuality.GOOD -> R.string.wifi_quality_good
    SignalQuality.FAIR -> R.string.wifi_quality_fair
    SignalQuality.WEAK -> R.string.wifi_quality_weak
}

@StringRes
internal fun WifiNotice.messageRes(): Int = when (this) {
    WifiNotice.PERMISSION_MISSING -> R.string.wifi_notice_permission
    WifiNotice.LOCATION_DISABLED -> R.string.wifi_notice_location_disabled
    WifiNotice.THROTTLED -> R.string.wifi_notice_throttled
    WifiNotice.EMPTY -> R.string.wifi_notice_empty
    WifiNotice.FAILED -> R.string.wifi_notice_failed
}

@StringRes
internal fun WifiFilter.labelRes(): Int = when (this) {
    WifiFilter.ALL -> R.string.wifi_filter_all
    WifiFilter.BAND_24 -> R.string.wifi_filter_24
    WifiFilter.BAND_5 -> R.string.wifi_filter_5
    WifiFilter.BAND_6 -> R.string.wifi_filter_6
    WifiFilter.SECURE -> R.string.wifi_filter_secure
    WifiFilter.OPEN -> R.string.wifi_filter_open
}

@StringRes
internal fun NetworkTransport.labelRes(): Int = when (this) {
    NetworkTransport.WIFI -> R.string.wifi_transport_wifi
    NetworkTransport.CELLULAR -> R.string.wifi_transport_cellular
    NetworkTransport.ETHERNET -> R.string.wifi_transport_ethernet
    NetworkTransport.OTHER -> R.string.wifi_transport_other
}
