package com.github.jameshnsears.chance.ui.screens.play.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.github.jameshnsears.chance.domain.error.ChanceError
import com.github.jameshnsears.chance.domain.error.toChanceError
import com.github.jameshnsears.chance.domain.model.Settings
import com.github.jameshnsears.chance.domain.repository.SettingsRepository
import com.github.jameshnsears.chance.ui.common.AsyncState
import com.github.jameshnsears.chance.ui.common.ViewModelActionHelper
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

class PlaySettingsViewModel(
    private val settingsRepository: SettingsRepository,
) : ViewModel() {
    companion object {
        fun Factory(settingsRepository: SettingsRepository): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    PlaySettingsViewModel(settingsRepository)
                }
            }
    }

    sealed interface PlaySettingsUiEvent {
        data class Error(
            val error: ChanceError,
        ) : PlaySettingsUiEvent
    }

    private val helper = ViewModelActionHelper<PlaySettingsUiEvent>(viewModelScope)

    val isSaving: StateFlow<Boolean> = helper.isSaving
    val uiEvents: Flow<PlaySettingsUiEvent> = helper.uiEvents

    val uiState: StateFlow<AsyncState<Settings?>> =
        helper.stateIn(viewModelScope) { settingsRepository.getSettings() }

    private val settingsUpdateChannel = MutableSharedFlow<Settings>(extraBufferCapacity = 64)
    private var pendingSettings: Settings? = null

    init {
        @OptIn(FlowPreview::class)
        viewModelScope.launch {
            settingsUpdateChannel
                .debounce(200.milliseconds)
                .collectLatest { settings ->
                    helper.setSaving(true)
                    settingsRepository
                        .store(settings)
                        .onFailure { error ->
                            pendingSettings = null
                            helper.emitEvent(PlaySettingsUiEvent.Error(error.toChanceError()))
                        }
                    if (pendingSettings == settings) {
                        pendingSettings = null
                    }
                    helper.setSaving(false)
                }
        }
    }

    fun onUpdateSetting(updater: (Settings) -> Settings) {
        val currentState = uiState.value as? AsyncState.Success<Settings?> ?: return
        val baseSettings = pendingSettings ?: currentState.data ?: Settings()
        val updatedSettings = updater(baseSettings)
        pendingSettings = updatedSettings
        settingsUpdateChannel.tryEmit(updatedSettings)
    }
}
