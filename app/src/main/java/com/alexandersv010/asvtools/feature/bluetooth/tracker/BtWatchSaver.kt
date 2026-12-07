package com.alexandersv010.asvtools.feature.bluetooth.tracker

import com.alexandersv010.asvtools.data.local.entity.BtWatchSessionEntity
import com.alexandersv010.asvtools.data.repository.BtRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Guarda las sesiones de vigilancia fuera del ciclo de vida del ViewModel:
 * al volver de la pantalla, `viewModelScope` se cancelaría antes de escribir.
 */
@Singleton
class BtWatchSaver @Inject constructor(
    private val repository: BtRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun save(sessions: List<BtWatchSessionEntity>) {
        if (sessions.isEmpty()) return
        scope.launch {
            runCatching { repository.saveWatchSessions(sessions) }
                .onFailure { error -> error.printStackTrace() }
        }
    }
}
