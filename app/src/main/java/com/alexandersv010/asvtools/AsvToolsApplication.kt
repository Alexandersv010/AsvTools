package com.alexandersv010.asvtools

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * Aplicación de AsvTools.
 *
 * Activa Hilt con [HiltAndroidApp] para que la inyección de dependencias esté
 * disponible en toda la app desde el primer arranque.
 */
@HiltAndroidApp
class AsvToolsApplication : Application()
