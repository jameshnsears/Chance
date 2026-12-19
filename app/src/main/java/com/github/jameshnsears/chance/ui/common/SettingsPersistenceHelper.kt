package com.github.jameshnsears.chance.ui.common

import com.github.jameshnsears.chance.domain.model.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

class SettingsPersistenceHelper(
    scope: CoroutineScope,
    private val settingsState: StateFlow<AsyncState<Settings?>>,
    private val store: suspend (Settings) -> Result<Unit>,
    private val setSaving: (Boolean) -> Unit,
    private val onFailure: (Throwable) -> Unit,
) {
    private val settingsUpdateChannel = MutableSharedFlow<Settings>(extraBufferCapacity = 64)
    private var pendingSettings: Settings? = null

    init {
        @OptIn(FlowPreview::class)
        scope.launch {
            settingsUpdateChannel
                .debounce(100.milliseconds)
                .collectLatest { settings ->
                    setSaving(true)
                    store(settings).onFailure { error ->
                        pendingSettings = null
                        onFailure(error)
                    }
                    if (pendingSettings == settings) {
                        pendingSettings = null
                    }
                    setSaving(false)
                }
        }
    }

    fun update(updater: (Settings) -> Settings) {
        val currentState = settingsState.value as? AsyncState.Success<Settings?> ?: return
        val baseSettings = pendingSettings ?: currentState.data ?: Settings()
        val updatedSettings = updater(baseSettings)
        pendingSettings = updatedSettings
        settingsUpdateChannel.tryEmit(updatedSettings)
    }
}
