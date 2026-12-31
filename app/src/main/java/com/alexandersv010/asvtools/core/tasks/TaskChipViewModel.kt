package com.alexandersv010.asvtools.core.tasks

import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow

/** Expone solo las tareas activas para el chip de la cabecera de las herramientas. */
@HiltViewModel
class TaskChipViewModel @Inject constructor(
    taskManager: TaskManager,
) : ViewModel() {

    val tasks: StateFlow<List<RunningTask>> = taskManager.tasks
}
