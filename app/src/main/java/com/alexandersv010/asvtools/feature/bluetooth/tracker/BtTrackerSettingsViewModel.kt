package com.alexandersv010.asvtools.feature.bluetooth.tracker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.alexandersv010.asvtools.data.local.entity.BtIgnoredEntity
import com.alexandersv010.asvtools.data.repository.BtRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class BtTrackerSettingsViewModel @Inject constructor(
    private val repository: BtRepository,
) : ViewModel() {

    val ignored: StateFlow<List<BtIgnoredEntity>> = repository.observeIgnored()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = emptyList(),
        )

    fun remove(address: String) {
        viewModelScope.launch {
            repository.removeIgnored(address)
        }
    }
}
