package com.alexandersv010.asvtools.feature.networkscan

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.alexandersv010.asvtools.core.navigation.ScanComparisonRoute
import com.alexandersv010.asvtools.data.local.entity.ScanWithDevices
import com.alexandersv010.asvtools.data.repository.ScanComparison
import com.alexandersv010.asvtools.data.repository.ScanRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.withContext

/** Estado de la comparación de dos escaneos. */
data class ScanComparisonUiState(
    val isLoading: Boolean = true,
    val scans: List<ScanWithDevices> = emptyList(),
    val notEnoughScans: Boolean = false,
    val firstScanId: Long? = null,
    val secondScanId: Long? = null,
    val comparison: ScanComparison? = null,
    val isError: Boolean = false,
)

/**
 * ViewModel de la comparación.
 *
 * Por defecto compara el último escaneo con el anterior; el usuario puede
 * elegir otros dos. La comparación la hace la consulta del DAO a través del
 * repositorio.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ScanComparisonViewModel @Inject constructor(
    private val scanRepository: ScanRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<ScanComparisonRoute>()

    private val selectedFirstId = MutableStateFlow(route.firstScanId)
    private val selectedSecondId = MutableStateFlow(route.secondScanId)

    val uiState: StateFlow<ScanComparisonUiState> = combine(
        scanRepository.observeScans(),
        selectedFirstId,
        selectedSecondId,
    ) { scans, firstId, secondId ->
        Triple(scans, firstId, secondId)
    }
        .mapLatest { (scans, firstId, secondId) ->
            buildState(scans = scans, firstId = firstId, secondId = secondId)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = ScanComparisonUiState(),
        )

    fun onFirstScanSelected(scanId: Long) {
        selectedFirstId.value = scanId
    }

    fun onSecondScanSelected(scanId: Long) {
        selectedSecondId.value = scanId
    }

    private suspend fun buildState(
        scans: List<ScanWithDevices>,
        firstId: Long,
        secondId: Long,
    ): ScanComparisonUiState {
        if (scans.size < 2) {
            return ScanComparisonUiState(
                isLoading = false,
                scans = scans,
                notEnoughScans = true,
            )
        }

        val pair = resolvePair(scans = scans, firstId = firstId, secondId = secondId)
            ?: return ScanComparisonUiState(
                isLoading = false,
                scans = scans,
                notEnoughScans = true,
            )

        val comparison = try {
            withContext(Dispatchers.IO) {
                scanRepository.compareScans(firstScanId = pair.first, secondScanId = pair.second)
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            return ScanComparisonUiState(
                isLoading = false,
                scans = scans,
                firstScanId = pair.first,
                secondScanId = pair.second,
                isError = true,
            )
        }

        return ScanComparisonUiState(
            isLoading = false,
            scans = scans,
            firstScanId = pair.first,
            secondScanId = pair.second,
            comparison = comparison,
        )
    }

    /**
     * Elige la pareja de escaneos. Si no se indicó nada, usa el último y el
     * anterior (la lista llega ordenada del más reciente al más antiguo).
     */
    private fun resolvePair(
        scans: List<ScanWithDevices>,
        firstId: Long,
        secondId: Long,
    ): Pair<Long, Long>? {
        val ids = scans.map { scan -> scan.scan.id }

        val second = secondId.takeIf { candidate -> candidate in ids }
            ?: ids.firstOrNull()
            ?: return null
        val first = firstId.takeIf { candidate -> candidate in ids && candidate != second }
            ?: ids.firstOrNull { candidate -> candidate != second }
            ?: return null

        return first to second
    }
}
