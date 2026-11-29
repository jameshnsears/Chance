package com.github.jameshnsears.chance.ui.screens.set

import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.github.jameshnsears.chance.data.importexport.ImportExportService
import com.github.jameshnsears.chance.domain.error.ChanceError
import com.github.jameshnsears.chance.domain.error.toChanceError
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.ChanceSetWithImages
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.model.Image
import com.github.jameshnsears.chance.domain.model.Settings
import com.github.jameshnsears.chance.domain.repository.ImageRepository
import com.github.jameshnsears.chance.domain.repository.PlayRepository
import com.github.jameshnsears.chance.domain.repository.SetRepository
import com.github.jameshnsears.chance.domain.repository.SettingsRepository
import com.github.jameshnsears.chance.ui.common.AsyncState
import com.github.jameshnsears.chance.ui.common.ViewModelActionHelper
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import timber.log.Timber
import java.util.UUID
import kotlin.time.Duration.Companion.milliseconds

class SetViewModel(
    private val setRepository: SetRepository,
    private val importExportService: ImportExportService,
    private val settingsRepository: SettingsRepository,
    val imageRepository: ImageRepository,
    private val playRepository: PlayRepository? = null,
) : ViewModel() {
    companion object {
        fun Factory(
            setRepository: SetRepository,
            settingsRepository: SettingsRepository,
            importExportService: ImportExportService,
            imageRepository: ImageRepository,
            playRepository: PlayRepository,
        ): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    SetViewModel(setRepository, importExportService, settingsRepository, imageRepository, playRepository)
                }
            }
    }

    sealed interface SetsUiEvent {
        data object Imported : SetsUiEvent

        data object DefaultsRestored : SetsUiEvent

        data object Exported : SetsUiEvent

        data class Error(
            val error: ChanceError,
        ) : SetsUiEvent
    }

    private val helper = ViewModelActionHelper<SetsUiEvent>(viewModelScope)

    val isSaving: StateFlow<Boolean> = helper.isSaving
    val uiEvents: Flow<SetsUiEvent> = helper.uiEvents

    private val _setAddedCount = MutableStateFlow(0)
    val setAddedCount: StateFlow<Int> = _setAddedCount.asStateFlow()

    private val _setAddedUuid = MutableStateFlow<String?>(null)
    val setAddedUuid: StateFlow<String?> = _setAddedUuid.asStateFlow()

    private val _setUpdatedCount = MutableStateFlow(0)
    val setUpdatedCount: StateFlow<Int> = _setUpdatedCount.asStateFlow()

    private val _setClonedCount = MutableStateFlow(0)
    val setClonedCount: StateFlow<Int> = _setClonedCount.asStateFlow()

    val settingsState: StateFlow<AsyncState<Settings?>> =
        helper.stateIn(viewModelScope) { settingsRepository.getSettings() }

    val uiState: StateFlow<AsyncState<List<ChanceSetWithImages>>> =
        helper.stateIn(viewModelScope) { setRepository.getSetsWithImages() }

    private val settingsUpdateChannel = MutableSharedFlow<Settings>(extraBufferCapacity = 64)
    private var pendingSettings: Settings? = null
    private val automaticallyRestoredSetPlaySnapshots = mutableMapOf<String, List<String>>()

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
                            helper.emitEvent(SetsUiEvent.Error(error.toChanceError()))
                        }
                    if (pendingSettings == settings) {
                        pendingSettings = null
                    }
                    helper.setSaving(false)
                }
        }

        playRepository?.let { repository ->
            viewModelScope.launch {
                repository.getPlays().collectLatest { result ->
                    result
                        .onSuccess { plays ->
                            val playUuids = plays.map { it.uuid }
                            automaticallyRestoredSetPlaySnapshots.entries.removeAll { (_, snapshot) -> snapshot != playUuids }
                            val setUuid = selectedSetElements.firstOrNull()?.setUuid ?: return@collectLatest
                            if (automaticallyRestoredSetPlaySnapshots[setUuid] == playUuids) {
                                selectedDiscardedElementUuids = emptySet()
                                return@collectLatest
                            }
                            val elementUuids =
                                selectedSetElements
                                    .filter { it.setUuid == setUuid }
                                    .mapTo(mutableSetOf()) { it.uuid }
                            repository
                                .getPlaySelectionData()
                                .onSuccess { selectionData ->
                                    selectedDiscardedElementUuids =
                                        if (automaticallyRestoredSetPlaySnapshots[setUuid] == playUuids) {
                                            emptySet()
                                        } else {
                                            selectionData.discardedElementUuids intersect elementUuids
                                        }
                                }.onFailure { error ->
                                    helper.emitEvent(SetsUiEvent.Error(error.toChanceError()))
                                }
                        }.onFailure { error ->
                            helper.emitEvent(SetsUiEvent.Error(error.toChanceError()))
                        }
                }
            }
        }
    }

    fun onUpdateSetting(updater: (Settings) -> Settings) {
        val currentState = settingsState.value as? AsyncState.Success<Settings?> ?: return
        val baseSettings = pendingSettings ?: currentState.data ?: Settings()
        val updatedSettings = updater(baseSettings)
        pendingSettings = updatedSettings
        settingsUpdateChannel.tryEmit(updatedSettings)
    }

    fun onAddSetClicked(
        title: String,
        elementCount: Int,
    ) {
        val trimmedTitle = title.trim()
        if (trimmedTitle.isEmpty()) return

        helper.launchWithSaving {
            val setUuid = UUID.randomUUID().toString()
            val set =
                ChanceSet(
                    uuid = setUuid,
                    title = trimmedTitle,
                    turns = 1,
                )
            val elements =
                (1..elementCount).map { i ->
                    Element(
                        uuid = UUID.randomUUID().toString(),
                        setUuid = setUuid,
                        value = i,
                        imageUuid = null,
                        description = null,
                        valueOverride = i,
                    )
                }
            setRepository
                .store(set, elements)
                .onSuccess {
                    helper.reload()
                    _setAddedUuid.value = setUuid
                    _setAddedCount.value += 1
                }.onFailure { helper.emitEvent(SetsUiEvent.Error(it.toChanceError())) }
        }
    }

    var selectedSetElements by mutableStateOf<List<Element>>(emptyList())
        private set
    var selectedDiscardedElementUuids by mutableStateOf<Set<String>>(emptySet())
        private set

    suspend fun loadElementsForSet(setUuid: String): Result<List<Element>> {
        val result = setRepository.getElements(setUuid).first()
        selectedDiscardedElementUuids = emptySet()
        result
            .onSuccess {
                selectedSetElements = it
                selectedDiscardedElementUuids =
                    if (isAutomaticallyRestored(setUuid)) {
                        emptySet()
                    } else {
                        playRepository
                            ?.getPlaySelectionData()
                            ?.getOrNull()
                            ?.let { selectionData ->
                                val setElementUuids =
                                    selectionData.elements
                                        .filter { element -> element.setUuid == setUuid }
                                        .map { element -> element.uuid }
                                        .toSet()
                                selectionData.discardedElementUuids intersect setElementUuids
                            }
                            ?: emptySet()
                    }
            }.onFailure {
                selectedSetElements = emptyList()
                helper.emitEvent(SetsUiEvent.Error(it.toChanceError()))
            }
        return result
    }

    suspend fun onSetAutomaticallyRestored(setUuid: String) {
        val repository =
            playRepository ?: run {
                helper.emitEvent(
                    SetsUiEvent.Error(
                        ChanceError.dataOperation(IllegalStateException("Play repository is unavailable")),
                    ),
                )
                return
            }
        val playUuids =
            repository
                .getPlays()
                .first()
                .getOrElse { error ->
                    helper.emitEvent(SetsUiEvent.Error(error.toChanceError()))
                    return
                }.map { it.uuid }
        automaticallyRestoredSetPlaySnapshots[setUuid] = playUuids
        if (selectedSetElements.any { it.setUuid == setUuid }) {
            selectedDiscardedElementUuids = emptySet()
        }
    }

    private suspend fun isAutomaticallyRestored(setUuid: String): Boolean {
        val restoredPlayUuids = automaticallyRestoredSetPlaySnapshots[setUuid]
        val repository = playRepository
        if (restoredPlayUuids == null || repository == null) return false

        val currentPlaysResult = repository.getPlays().first()
        val currentPlayUuids =
            currentPlaysResult
                .getOrElse { error ->
                    helper.emitEvent(SetsUiEvent.Error(error.toChanceError()))
                    null
                }?.map { it.uuid } ?: return false

        val matches = (restoredPlayUuids == currentPlayUuids)
        if (!matches) {
            automaticallyRestoredSetPlaySnapshots.remove(setUuid)
        }
        return matches
    }

    fun onUpdateSetClicked(
        set: ChanceSet,
        elements: List<Element>? = null,
        newImages: List<Image> = emptyList(),
    ) {
        helper.launchWithSaving {
            for (image in newImages) {
                imageRepository.store(image).onFailure {
                    helper.emitEvent(SetsUiEvent.Error(it.toChanceError()))
                    return@launchWithSaving
                }
            }

            val baseElements =
                if (!elements.isNullOrEmpty()) {
                    elements
                } else {
                    setRepository.getElements(set.uuid).first().getOrElse {
                        helper.emitEvent(SetsUiEvent.Error(it.toChanceError()))
                        return@launchWithSaving
                    }
                }

            val targetElements =
                if (!elements.isNullOrEmpty()) {
                    baseElements
                } else {
                    val elementMap = baseElements.associateBy { it.value }
                    (1..set.turns).map { value ->
                        elementMap[value] ?: Element(
                            uuid = UUID.randomUUID().toString(),
                            setUuid = set.uuid,
                            value = value,
                            imageUuid = null,
                            description = null,
                            valueOverride = value,
                        )
                    }
                }

            setRepository
                .store(set, targetElements)
                .onSuccess {
                    _setUpdatedCount.value += 1
                }.onFailure { helper.emitEvent(SetsUiEvent.Error(it.toChanceError())) }
        }
    }

    fun onRestoreSetClicked(setUuid: String) {
        val repository =
            playRepository ?: run {
                helper.emitEvent(
                    SetsUiEvent.Error(
                        ChanceError.dataOperation(IllegalStateException("Play repository is unavailable")),
                    ),
                )
                return
            }

        viewModelScope.launch {
            repository
                .restoreDiscardedElements(setUuid)
                .fold(
                    onSuccess = {
                        val restoredElementUuids =
                            selectedSetElements
                                .filter { it.setUuid == setUuid }
                                .map { it.uuid }
                                .toSet()
                        selectedDiscardedElementUuids = selectedDiscardedElementUuids - restoredElementUuids
                        val set =
                            setRepository
                                .getSets()
                                .first()
                                .getOrNull()
                                ?.firstOrNull { it.uuid == setUuid }
                        if (set != null && set.turns == 0) {
                            val restoredTurns =
                                set.turnsBeforeDecommission
                                    .takeIf { it > 0 }
                                    ?: setRepository
                                        .getElements(setUuid)
                                        .first()
                                        .getOrNull()
                                        ?.size
                                        ?.coerceAtLeast(1)
                            if (restoredTurns != null) {
                                setRepository
                                    .store(set.copy(turns = restoredTurns, turnsBeforeDecommission = 0))
                                    .onFailure { error ->
                                        helper.emitEvent(SetsUiEvent.Error(error.toChanceError()))
                                    }
                            }
                        }
                        Timber.d("Discarded elements restored for set $setUuid")
                    },
                    onFailure = { error ->
                        val chanceError = error.toChanceError()
                        Timber.e(chanceError.throwable, "Failed to restore discarded elements for set $setUuid")
                        helper.emitEvent(SetsUiEvent.Error(chanceError))
                    },
                )
        }
    }

    fun onDeleteSetClicked(set: ChanceSet) {
        viewModelScope.launch {
            setRepository
                .delete(set)
                .onFailure { helper.emitEvent(SetsUiEvent.Error(it.toChanceError())) }
        }
    }

    fun onCloneSetClicked(set: ChanceSet) {
        helper.launchWithSaving {
            setRepository
                .clone(set)
                .fold(
                    onSuccess = { _setClonedCount.value += 1 },
                    onFailure = { helper.emitEvent(SetsUiEvent.Error(it.toChanceError())) },
                )
        }
    }

    fun onPersistReorder(sets: List<ChanceSet>) {
        viewModelScope.launch {
            setRepository
                .updateSetPositions(sets)
                .onFailure { helper.emitEvent(SetsUiEvent.Error(it.toChanceError())) }
        }
    }

    fun onResetAppClicked() {
        helper.launchWithSaving {
            setRepository.reset().fold(
                onSuccess = {
                    helper.reload()
                    helper.emitEvent(SetsUiEvent.DefaultsRestored)
                },
                onFailure = {
                    helper.emitEvent(SetsUiEvent.Error(it.toChanceError()))
                },
            )
        }
    }

    fun onExportClicked(uri: Uri) {
        helper.launchWithSaving {
            importExportService.exportData(uri).fold(
                onSuccess = {
                    helper.emitEvent(SetsUiEvent.Exported)
                },
                onFailure = {
                    helper.emitEvent(SetsUiEvent.Error(it.toChanceError()))
                },
            )
        }
    }

    fun onImportClicked(uri: Uri) {
        helper.launchWithSaving {
            importExportService.importData(uri).fold(
                onSuccess = {
                    helper.reload()
                    helper.emitEvent(SetsUiEvent.Imported)
                },
                onFailure = {
                    helper.emitEvent(SetsUiEvent.Error(it.toChanceError()))
                },
            )
        }
    }
}
