package com.alexandersv010.asvtools.core.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper

/**
 * Encuentra la Activity que contiene este contexto.
 *
 * Se usa para distinguir una rotación (la Activity se recrea) de pasar a segundo
 * plano (la Activity se para): en una rotación no se cancela el escaneo.
 */
internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
