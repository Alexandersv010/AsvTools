package com.alexandersv010.asvtools.feature.clients

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings

/** Qué pantalla se abrió al pulsar «Añadir cuenta». */
enum class AddAccountTarget {
    /** Pantalla de cuentas del sistema con el tipo `com.google`. */
    SYSTEM_ACCOUNTS,

    /** Selector de cuentas del sistema, sin tipo. */
    ADD_ACCOUNT_SETTINGS,

    /** Registro de Google en el navegador, último recurso. */
    BROWSER,
}

/**
 * Abre la pantalla del sistema para añadir una cuenta de Google.
 *
 * La app no crea la cuenta ni rellena el formulario: solo abre la pantalla.
 * Prueba el intent con `com.google`, luego el selector de cuentas y, si no hay
 * ninguno, el registro en el navegador. Devuelve lo que abrió o null si nada.
 */
object ClientAccountIntents {

    private const val GOOGLE_ACCOUNT_TYPE = "com.google"
    private const val SIGNUP_URL = "https://accounts.google.com/signup"

    fun openAddAccount(context: Context): AddAccountTarget? {
        val google = Intent(Settings.ACTION_ADD_ACCOUNT).apply {
            putExtra(Settings.EXTRA_ACCOUNT_TYPES, arrayListOf(GOOGLE_ACCOUNT_TYPE))
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (launch(context, google)) return AddAccountTarget.SYSTEM_ACCOUNTS

        val generic = Intent(Settings.ACTION_ADD_ACCOUNT).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (launch(context, generic)) return AddAccountTarget.ADD_ACCOUNT_SETTINGS

        val browser = Intent(Intent.ACTION_VIEW, Uri.parse(SIGNUP_URL)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (launch(context, browser)) AddAccountTarget.BROWSER else null
    }

    private fun launch(context: Context, intent: Intent): Boolean = try {
        context.startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}
