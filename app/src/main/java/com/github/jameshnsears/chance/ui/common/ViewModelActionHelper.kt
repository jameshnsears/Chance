package com.github.jameshnsears.chance.ui.common

import com.github.jameshnsears.chance.domain.config.AppConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class ViewModelActionHelper<UiEvent>(
    private val scope: CoroutineScope,
) {
    val reloadTrigger = MutableStateFlow(value = 0)

    private val _isSaving = MutableStateFlow(value = false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _uiEvents = Channel<UiEvent>(Channel.BUFFERED)
    val uiEvents: Flow<UiEvent> = _uiEvents.receiveAsFlow()

    fun reload() {
        reloadTrigger.update { it + 1 }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    fun <T> stateIn(
        scope: CoroutineScope = this.scope,
        flowFactory: () -> Flow<Result<T>>,
    ): StateFlow<AsyncState<T>> =
        reloadTrigger
            .flatMapLatest { flowFactory().asAsyncState() }
            .stateIn(
                scope = scope,
                started = SharingStarted.WhileSubscribed(AppConfig.STATE_FLOW_SUBSCRIBE_TIMEOUT_MS),
                initialValue = AsyncState.Loading,
            )

    fun emitEvent(event: UiEvent) {
        scope.launch {
            _uiEvents.send(event)
        }
    }

    fun setSaving(saving: Boolean) {
        _isSaving.value = saving
    }

    fun launchWithSaving(block: suspend () -> Unit) {
        if (_isSaving.value) return

        scope.launch {
            _isSaving.value = true
            try {
                block()
            } finally {
                _isSaving.value = false
            }
        }
    }
}
