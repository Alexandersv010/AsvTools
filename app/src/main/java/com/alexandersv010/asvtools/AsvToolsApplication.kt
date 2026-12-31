package com.alexandersv010.asvtools

import android.app.Application
import com.alexandersv010.asvtools.core.tasks.TaskCoordinator
import com.alexandersv010.asvtools.core.tasks.TaskManager
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

/**
 * Aplicación de AsvTools.
 *
 * Activa Hilt con [HiltAndroidApp] y engancha el gestor de tareas a las
 * notificaciones y al servicio en primer plano.
 */
@HiltAndroidApp
class AsvToolsApplication : Application() {

    @Inject
    lateinit var taskManager: TaskManager

    @Inject
    lateinit var taskCoordinator: TaskCoordinator

    override fun onCreate() {
        super.onCreate()
        taskManager.attach(taskCoordinator)
    }
}
