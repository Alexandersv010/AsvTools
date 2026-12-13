package com.alexandersv010.asvtools.feature.security

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.alexandersv010.asvtools.core.navigation.AppDetailRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Estado de la ficha de una app. */
data class AppDetailUiState(
    val loading: Boolean = true,
    val app: InstalledAppInfo? = null,
    /** Apps para elegir cuando la ficha se abre sin paquete. */
    val pickable: List<InstalledAppInfo> = emptyList(),
    val query: String = "",
    val notFound: Boolean = false,
)

/**
 * Ficha de una app instalada.
 *
 * Con un paquete en la ruta enseña sus datos. Sin paquete (la entrada del hub)
 * enseña un buscador para elegir la app.
 */
@HiltViewModel
class AppDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: PackageAuditRepository,
) : ViewModel() {

    private val packageName: String = savedStateHandle.toRoute<AppDetailRoute>().packageName

    private val mutableUiState = MutableStateFlow(AppDetailUiState())
    val uiState: StateFlow<AppDetailUiState> = mutableUiState.asStateFlow()

    private var allApps: List<InstalledAppInfo> = emptyList()

    init {
        load()
    }

    private fun load() {
        viewModelScope.launch {
            val apps = repository.apps()
            allApps = apps
            if (packageName.isBlank()) {
                mutableUiState.update { state ->
                    state.copy(loading = false, pickable = apps.take(PICK_LIMIT))
                }
                return@launch
            }
            val app = apps.firstOrNull { entry -> entry.packageName == packageName }
            mutableUiState.update { state ->
                state.copy(loading = false, app = app, notFound = app == null)
            }
        }
    }

    fun setQuery(value: String) {
        mutableUiState.update { state ->
            state.copy(
                query = value,
                pickable = if (value.isBlank()) {
                    allApps.take(PICK_LIMIT)
                } else {
                    filterAuditApps(allApps, value, RiskFilter.ALL).take(PICK_LIMIT)
                },
            )
        }
    }

    private companion object {
        const val PICK_LIMIT = 60
    }
}
