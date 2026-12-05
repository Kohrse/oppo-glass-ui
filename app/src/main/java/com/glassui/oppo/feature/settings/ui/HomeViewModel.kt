package com.glassui.oppo.feature.settings.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.glassui.oppo.app.AppContainer
import com.glassui.oppo.core.settings.GlassSettings
import com.glassui.oppo.core.settings.SettingsRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Holds UI state for the home screen. Survives rotation; contains no Android Views. */
class HomeViewModel(
    private val repository: SettingsRepository,
    val islandRunning: StateFlow<Boolean>,
) : ViewModel() {

    val settings: StateFlow<GlassSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GlassSettings())

    fun update(transform: (GlassSettings) -> GlassSettings) {
        viewModelScope.launch { repository.update(transform) }
    }

    companion object {
        fun factory(container: AppContainer) = viewModelFactory {
            initializer { HomeViewModel(container.settingsRepository, container.islandRunning) }
        }
    }
}
