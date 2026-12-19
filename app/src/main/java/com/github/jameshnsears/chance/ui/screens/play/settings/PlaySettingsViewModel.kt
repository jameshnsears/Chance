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
import com.github.jameshnsears.chance.ui.common.SettingsPersistenceHelper
import com.github.jameshnsears.chance.ui.common.ViewModelActionHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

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

    private val settingsPersistence =
        SettingsPersistenceHelper(
            viewModelScope,
            uiState,
            settingsRepository::store,
            helper::setSaving,
        ) { error ->
            helper.emitEvent(PlaySettingsUiEvent.Error(error.toChanceError()))
        }

    fun onUpdateSetting(updater: (Settings) -> Settings) {
        settingsPersistence.update(updater)
    }
}
