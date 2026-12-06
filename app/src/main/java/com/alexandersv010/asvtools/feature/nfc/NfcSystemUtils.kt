package com.alexandersv010.asvtools.feature.nfc

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.provider.Settings
import androidx.activity.ComponentActivity

/** Activity que aloja la composición; el reader mode y el foreground dispatch la necesitan. */
internal fun Context.findComponentActivity(): ComponentActivity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is ComponentActivity) return current
        current = current.baseContext
    }
    return current as? ComponentActivity
}

/** Abre los ajustes de NFC; si el dispositivo no los expone, los de conectividad. */
internal fun Context.openNfcSettings() {
    val nfcSettings = Intent(Settings.ACTION_NFC_SETTINGS)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val opened = runCatching { startActivity(nfcSettings) }.isSuccess

    if (!opened) {
        runCatching {
            startActivity(
                Intent(Settings.ACTION_WIRELESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }
}
