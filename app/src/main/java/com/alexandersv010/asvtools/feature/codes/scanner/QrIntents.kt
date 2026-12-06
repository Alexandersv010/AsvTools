package com.alexandersv010.asvtools.feature.codes.scanner

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import android.provider.Settings

/**
 * Acciones que se pueden lanzar desde la ficha de un código.
 *
 * Todas devuelven true si Android encontró una app para el intent. Ninguna pide
 * permisos: abrir el marcador, el editor de contactos, el compositor de SMS o
 * los ajustes de WiFi lo hace la app del sistema, no AsvTools.
 */
internal object QrIntents {

    fun openUrl(context: Context, url: String): Boolean =
        context.launch(Intent(Intent.ACTION_VIEW, Uri.parse(url)))

    fun addContact(context: Context, contact: QrContent.Contact): Boolean {
        val intent = Intent(ContactsContract.Intents.Insert.ACTION).apply {
            type = ContactsContract.RawContacts.CONTENT_TYPE
            contact.name?.let { putExtra(ContactsContract.Intents.Insert.NAME, it) }
            contact.phone?.let { putExtra(ContactsContract.Intents.Insert.PHONE, it) }
            contact.email?.let { putExtra(ContactsContract.Intents.Insert.EMAIL, it) }
        }
        return context.launch(intent)
    }

    fun sendEmail(context: Context, email: QrContent.Email): Boolean {
        val uri = Uri.parse("mailto:${Uri.encode(email.address)}").buildUpon().apply {
            email.subject?.let { appendQueryParameter("subject", it) }
        }.build()
        return context.launch(Intent(Intent.ACTION_SENDTO, uri))
    }

    fun dial(context: Context, number: String): Boolean =
        context.launch(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(number)}")))

    fun sendSms(context: Context, sms: QrContent.Sms): Boolean {
        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(sms.number)}"))
        sms.body?.let { intent.putExtra("sms_body", it) }
        return context.launch(intent)
    }

    fun openMap(context: Context, location: QrContent.Location): Boolean {
        val uri = when {
            location.latitude != null && location.longitude != null -> {
                val coordinates = "${location.latitude},${location.longitude}"
                Uri.parse("geo:$coordinates?q=$coordinates")
            }

            location.query != null -> Uri.parse("geo:0,0?q=${Uri.encode(location.query)}")
            else -> return false
        }
        return context.launch(Intent(Intent.ACTION_VIEW, uri))
    }

    fun openWifiSettings(context: Context): Boolean =
        context.launch(Intent(Settings.ACTION_WIFI_SETTINGS))

    fun openAppSettings(context: Context): Boolean = context.launch(
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        ),
    )

    fun share(context: Context, text: String, chooserTitle: String): Boolean {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        return context.launch(Intent.createChooser(send, chooserTitle))
    }

    fun shareImage(context: Context, uri: android.net.Uri, chooserTitle: String): Boolean {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return context.launch(Intent.createChooser(send, chooserTitle))
    }

    private fun Context.launch(intent: Intent): Boolean = try {
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}
