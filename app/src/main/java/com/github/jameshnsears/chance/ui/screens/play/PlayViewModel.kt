package com.github.jameshnsears.chance.ui.screens.play

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.github.jameshnsears.chance.domain.error.ChanceError
import com.github.jameshnsears.chance.domain.error.toChanceError
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.ChanceSetWithImages
import com.github.jameshnsears.chance.domain.model.LockedPlay
import com.github.jameshnsears.chance.domain.model.Play
import com.github.jameshnsears.chance.domain.model.PlaySelectionData
import com.github.jameshnsears.chance.domain.model.Settings
import com.github.jameshnsears.chance.domain.repository.CollectionRepository
import com.github.jameshnsears.chance.domain.repository.LockedPlayRepository
import com.github.jameshnsears.chance.domain.repository.PlayRepository
import com.github.jameshnsears.chance.domain.repository.SetRepository
import com.github.jameshnsears.chance.domain.repository.SettingsRepository
import com.github.jameshnsears.chance.domain.usecase.GeneratePlayUseCase
import com.github.jameshnsears.chance.ui.common.AsyncState
import com.github.jameshnsears.chance.ui.common.ViewModelActionHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import timber.log.Timber
import java.security.SecureRandom
import java.util.UUID

class PlayViewModel(
    private val playRepository: PlayRepository,
    private val setRepository: SetRepository,
    private val collectionRepository: CollectionRepository,
    private val settingsRepository: SettingsRepository,
    secureRandom: SecureRandom = SecureRandom(),
    private val lockedPlayRepository: LockedPlayRepository? = null,
    private val generatePlayUseCase: GeneratePlayUseCase = GeneratePlayUseCase(secureRandom),
) : ViewModel() {
    companion object {
        fun Factory(
            playRepository: PlayRepository,
            setRepository: SetRepository,
            collectionRepository: CollectionRepository,
            settingsRepository: SettingsRepository,
            secureRandom: SecureRandom = SecureRandom(),
            lockedPlayRepository: LockedPlayRepository? = null,
        ): ViewModelProvider.Factory =
            viewModelFactory {
                initializer {
                    PlayViewModel(
                        playRepository,
                        setRepository,
                        collectionRepository,
                        settingsRepository,
                        secureRandom,
                        lockedPlayRepository,
                    )
                }
            }
    }

    sealed interface PlaysUiEvent {
        data class Error(
            val error: ChanceError,
        ) : PlaysUiEvent

        data object PlaysUpdated : PlaysUiEvent

        data class SetExhausted(
            val setTitle: String,
        ) : PlaysUiEvent

        data class SetRestored(
            val setUuid: String,
            val setTitle: String,
        ) : PlaysUiEvent
    }

    private val helper = ViewModelActionHelper<PlaysUiEvent>(viewModelScope)

    val isSaving: StateFlow<Boolean> = helper.isSaving
    val uiEvents: Flow<PlaysUiEvent> = helper.uiEvents

    val settingsState: StateFlow<AsyncState<Settings?>> =
        helper.stateIn(viewModelScope) { settingsRepository.getSettings() }

    val uiState: StateFlow<AsyncState<List<Play>>> =
        helper.stateIn(viewModelScope) { playRepository.getPlays() }

    val setsState: StateFlow<AsyncState<List<ChanceSet>>> =
        helper.stateIn(viewModelScope) { setRepository.getSets() }

    val setsWithImagesState: StateFlow<AsyncState<List<ChanceSetWithImages>>> =
        helper.stateIn(viewModelScope) { setRepository.getSetsWithImages() }

    val collectionsState: StateFlow<AsyncState<List<ChanceCollection>>> =
        helper.stateIn(viewModelScope) { collectionRepository.getCollections() }

    val lockedPlayState: StateFlow<AsyncState<List<LockedPlay>>> =
        helper.stateIn(viewModelScope) {
            lockedPlayRepository?.getLockedPlays() ?: flowOf(Result.success(emptyList()))
        }

    fun onToggleSetSelected(chanceSet: ChanceSet) {
        helper.launchWithSaving {
            Timber.d("onToggleSetSelected: ${chanceSet.uuid}, selected: ${!chanceSet.selected}")
            val updatedSet = chanceSet.copy(selected = !chanceSet.selected)
            setRepository
                .store(updatedSet)
                .fold(
                    onSuccess = {
                        Timber.d("Set selected toggled: ${updatedSet.uuid}")
                    },
                    onFailure = { error ->
                        val chanceError = error.toChanceError()
                        Timber.e(chanceError.throwable, "Failed to toggle set selected")
                        helper.emitEvent(PlaysUiEvent.Error(chanceError))
                    },
                )
        }
    }

    fun onToggleCollectionSelected(chanceCollection: ChanceCollection) {
        helper.launchWithSaving {
            Timber.d("onToggleCollectionSelected: ${chanceCollection.uuid}, selected: ${!chanceCollection.selected}")
            val updatedCollection = chanceCollection.copy(selected = !chanceCollection.selected)
            collectionRepository
                .store(updatedCollection)
                .fold(
                    onSuccess = {
                        Timber.d("Collection selected toggled: ${updatedCollection.uuid}")
                    },
                    onFailure = { error ->
                        val chanceError = error.toChanceError()
                        Timber.e(chanceError.throwable, "Failed to toggle collection selected")
                        helper.emitEvent(PlaysUiEvent.Error(chanceError))
                    },
                )
        }
    }

    fun onTogglePlayLocked(
        playUuid: String,
        displayIndex: Int,
    ) {
        val repository = lockedPlayRepository ?: return
        helper.launchWithSaving {
            val lockedPlays =
                repository.getLockedPlays().first().getOrElse { error ->
                    val chanceError = error.toChanceError()
                    Timber.e(chanceError.throwable, "Failed to get locked plays")
                    helper.emitEvent(PlaysUiEvent.Error(chanceError))
                    return@launchWithSaving
                }
            val plays =
                playRepository.getPlays().first().getOrElse { error ->
                    val chanceError = error.toChanceError()
                    Timber.e(chanceError.throwable, "Failed to get plays before toggling a result lock")
                    helper.emitEvent(PlaysUiEvent.Error(chanceError))
                    return@launchWithSaving
                }
            val latestEpoch = plays.maxOfOrNull { it.epoch }
            val latestPlayUuids =
                if (latestEpoch == null) {
                    emptySet()
                } else {
                    plays.filter { it.epoch == latestEpoch }.mapTo(mutableSetOf()) { it.uuid }
                }
            val selectionData =
                playRepository.getPlaySelectionData().getOrElse { error ->
                    val chanceError = error.toChanceError()
                    Timber.e(chanceError.throwable, "Failed to get set data before toggling a result lock")
                    helper.emitEvent(PlaysUiEvent.Error(chanceError))
                    return@launchWithSaving
                }
            lockedPlays
                .filter { it.playUuid !in latestPlayUuids }
                .forEach { staleLock ->
                    repository.delete(staleLock.playUuid).onFailure { error ->
                        val chanceError = error.toChanceError()
                        Timber.e(chanceError.throwable, "Failed to delete stale play lock")
                        helper.emitEvent(PlaysUiEvent.Error(chanceError))
                    }
                }
            if (playUuid !in latestPlayUuids) {
                Timber.d("Play cannot be locked because it is not in the latest playrow")
                return@launchWithSaving
            }
            val play = plays.firstOrNull { it.uuid == playUuid }
            if (play == null) {
                val error = ChanceError.dataOperation(IllegalStateException("Play not found: $playUuid"))
                Timber.e(error.throwable, "Failed to find play before locking a result")
                helper.emitEvent(PlaysUiEvent.Error(error))
                return@launchWithSaving
            }
            if (!isPlayLockable(play, plays, latestEpoch, selectionData, lockedPlays.mapTo(mutableSetOf()) { it.playUuid })) {
                return@launchWithSaving
            }
            val lockedPlayUuids = lockedPlays.mapTo(mutableSetOf()) { it.playUuid }
            val result =
                if (playUuid in lockedPlayUuids) {
                    repository.delete(playUuid)
                } else {
                    repository.store(LockedPlay(playUuid, displayIndex))
                }
            var lockRemoved = false
            result.fold(
                onSuccess = {
                    lockRemoved = playUuid in lockedPlayUuids
                    Timber.d("Play lock toggled: $playUuid, locked: ${playUuid !in lockedPlayUuids}")
                },
                onFailure = { error ->
                    val chanceError = error.toChanceError()
                    Timber.e(chanceError.throwable, "Failed to toggle play lock")
                    helper.emitEvent(PlaysUiEvent.Error(chanceError))
                },
            )
            if (lockRemoved) {
                reapplyDiscardStateAfterUnlock()
            }
        }
    }

    fun onInversePlayLocked(displayIndexByPlayUuid: Map<String, Int>) {
        val repository = lockedPlayRepository ?: return
        helper.launchWithSaving {
            val lockedPlays =
                repository.getLockedPlays().first().getOrElse { error ->
                    val chanceError = error.toChanceError()
                    Timber.e(chanceError.throwable, "Failed to get locked plays before inversing result locks")
                    helper.emitEvent(PlaysUiEvent.Error(chanceError))
                    return@launchWithSaving
                }
            val plays =
                playRepository.getPlays().first().getOrElse { error ->
                    val chanceError = error.toChanceError()
                    Timber.e(chanceError.throwable, "Failed to get plays before inversing result locks")
                    helper.emitEvent(PlaysUiEvent.Error(chanceError))
                    return@launchWithSaving
                }
            val latestEpoch = plays.maxOfOrNull { it.epoch }
            val latestPlays =
                if (latestEpoch == null) {
                    emptyList()
                } else {
                    plays.filter { it.epoch == latestEpoch }
                }
            val latestPlayUuids = latestPlays.mapTo(mutableSetOf()) { it.uuid }
            val selectionData =
                playRepository.getPlaySelectionData().getOrElse { error ->
                    val chanceError = error.toChanceError()
                    Timber.e(chanceError.throwable, "Failed to get set data before inversing result locks")
                    helper.emitEvent(PlaysUiEvent.Error(chanceError))
                    return@launchWithSaving
                }

            lockedPlays
                .filter { it.playUuid !in latestPlayUuids }
                .forEach { staleLock ->
                    repository.delete(staleLock.playUuid).onFailure { error ->
                        val chanceError = error.toChanceError()
                        Timber.e(chanceError.throwable, "Failed to delete stale play lock")
                        helper.emitEvent(PlaysUiEvent.Error(chanceError))
                    }
                }

            val lockedPlayUuids = lockedPlays.mapTo(mutableSetOf()) { it.playUuid }
            var lockRemoved = false
            for (play in latestPlays) {
                if (play.uuid in lockedPlayUuids) {
                    repository.delete(play.uuid).fold(
                        onSuccess = { lockRemoved = true },
                        onFailure = { error ->
                            val chanceError = error.toChanceError()
                            Timber.e(chanceError.throwable, "Failed to unlock play during inverse lock")
                            helper.emitEvent(PlaysUiEvent.Error(chanceError))
                        },
                    )
                } else if (isPlayLockable(play, plays, latestEpoch, selectionData, emptySet())) {
                    repository.store(LockedPlay(play.uuid, displayIndexByPlayUuid[play.uuid])).onFailure { error ->
                        val chanceError = error.toChanceError()
                        Timber.e(chanceError.throwable, "Failed to lock play during inverse lock")
                        helper.emitEvent(PlaysUiEvent.Error(chanceError))
                    }
                }
            }
            if (lockRemoved) {
                reapplyDiscardStateAfterUnlock()
            }
        }
    }

    private fun isPlayLockable(
        play: Play,
        plays: List<Play>,
        latestEpoch: Long?,
        selectionData: PlaySelectionData,
        lockedPlayUuids: Set<String>,
    ): Boolean {
        val setUuidByElementUuid = selectionData.elements.associate { it.uuid to it.setUuid }
        val stoppedSetUuids =
            latestEpoch
                ?.let { decommissionedDiscardSetsByEpoch(plays, selectionData.sets, selectionData.elements)[it] }
                .orEmpty()
        val recycledSetUuids =
            latestEpoch
                ?.let { recycleBoundarySetsByEpoch(plays, selectionData.sets, selectionData.elements)[it] }
                .orEmpty()
        val playSetUuid = setUuidByElementUuid[play.elementUuid]
        val isSetDecommissionedOrRestored = playSetUuid?.let { it in stoppedSetUuids || it in recycledSetUuids } == true
        if (isSetDecommissionedOrRestored) {
            Timber.d("Play cannot be locked because its set is decommissioned or restored in this playrow")
        }
        val isSingleResult = play.uuid !in lockedPlayUuids && plays.count { it.epoch == play.epoch } < 2
        if (isSingleResult) {
            Timber.d("Play cannot be locked when it is the only result in its roll")
        }
        return !isSetDecommissionedOrRestored && !isSingleResult
    }

    private suspend fun reapplyDiscardStateAfterUnlock() {
        val selectionData = playRepository.getPlaySelectionData().getOrNull()
        if (selectionData == null) {
            Timber.e("Failed to get play selection data after unlocking a result")
            return
        }
        val plays = playRepository.getPlays().first().getOrNull()
        if (plays == null) {
            Timber.e("Failed to get plays after unlocking a result")
            return
        }
        val latestEpoch = plays.maxOfOrNull { it.epoch } ?: return
        val setsByUuid = selectionData.sets.associateBy { it.uuid }
        val setUuidByElementUuid = selectionData.elements.associate { it.uuid to it.setUuid }
        val currentPlayRow = plays.filter { it.epoch == latestEpoch }
        val latestPlays =
            currentPlayRow.map { play ->
                val chanceSet =
                    setUuidByElementUuid[play.elementUuid]
                        ?.let(setsByUuid::get)
                if (chanceSet?.discard != true) {
                    play
                } else {
                    play.copy(discarded = selectionData.discardCycleBySet[chanceSet.uuid] ?: 1)
                }
            }
        if (latestPlays != currentPlayRow) {
            playRepository.store(latestPlays).onFailure { throwable ->
                val error = throwable.toChanceError()
                Timber.e(error.throwable, "Failed to discard playrow after unlocking a result")
                helper.emitEvent(PlaysUiEvent.Error(error))
            }
        }
    }

    fun onAddPlayClicked() {
        helper.launchWithSaving {
            Timber.d("onAddPlayClicked")
            val selectionData =
                playRepository.getPlaySelectionData().getOrElse { throwable ->
                    val error = throwable.toChanceError()
                    Timber.e(error.throwable, "Failed to get play selection data")
                    helper.emitEvent(PlaysUiEvent.Error(error))
                    return@launchWithSaving
                }
            val settings =
                settingsRepository.getSettings().first().getOrElse { throwable ->
                    val error = throwable.toChanceError()
                    Timber.e(error.throwable, "Failed to get settings before generating plays")
                    helper.emitEvent(PlaysUiEvent.Error(error))
                    return@launchWithSaving
                } ?: Settings()

            val storedLockedPlays =
                lockedPlayRepository
                    ?.getLockedPlays()
                    ?.first()
                    ?.getOrElse { throwable ->
                        val error = throwable.toChanceError()
                        Timber.e(error.throwable, "Failed to get locked plays")
                        helper.emitEvent(PlaysUiEvent.Error(error))
                        return@launchWithSaving
                    }.orEmpty()
            val existingPlays =
                if (storedLockedPlays.isEmpty()) {
                    emptyList()
                } else {
                    playRepository
                        .getPlays()
                        .first()
                        .getOrElse { throwable ->
                            val error = throwable.toChanceError()
                            Timber.e(error.throwable, "Failed to get plays to carry locked results forward")
                            helper.emitEvent(PlaysUiEvent.Error(error))
                            return@launchWithSaving
                        }
                }
            val lockedPlays = filterValidLockedPlays(storedLockedPlays, existingPlays, selectionData)
            val lockedPlayUuids = lockedPlays.map { it.playUuid }
            val replacementLockedPlayUuids = filterReplacementLockedPlayUuids(lockedPlayUuids, existingPlays)
            val lockedPlaysForReplacement = existingPlays.filter { it.uuid in replacementLockedPlayUuids }
            val lockedDisplayIndices = lockedPlays.associate { it.playUuid to it.displayIndex }
            val replacementEpoch =
                if (replacementLockedPlayUuids.isNotEmpty()) {
                    existingPlays.maxOfOrNull { it.epoch }
                } else {
                    null
                }

            val epoch = replacementEpoch ?: System.currentTimeMillis()
            val generatedBatch =
                generatePlayUseCase(selectionData, epoch)
                    .getOrElse { throwable ->
                        val error = ChanceError.dataOperation(throwable)
                        Timber.w(error.throwable, "Failed to generate plays")
                        helper.emitEvent(PlaysUiEvent.Error(error))
                        return@launchWithSaving
                    }
            val plays =
                if (settings.shuffleSets) {
                    generatedBatch.plays
                } else {
                    sortPlaysBySetDisplayIndex(generatedBatch.plays, selectionData)
                }
            val carryForward =
                carryForwardLockedPlays(
                    generatedPlays = plays,
                    lockedPlays = lockedPlaysForReplacement,
                    lockedDisplayIndices = lockedDisplayIndices,
                    setUuidByElementUuid = selectionData.elements.associate { it.uuid to it.setUuid },
                    epoch = epoch,
                )
            val clearsLockForSingleReplayResult = replacementEpoch != null && carryForward.plays.size == 1
            val clearsLocksAtRecycleBoundary =
                replacementLockedPlayUuids.isEmpty() && generatedBatch.recycledSetTitlesByUuid.isNotEmpty()
            val locksToCarryForward =
                if (clearsLockForSingleReplayResult) {
                    emptyList()
                } else {
                    carryForward.lockMoves.map { lockMove ->
                        LockedPlay(lockMove.newPlayUuid, lockMove.displayIndex)
                    }
                }
            if (carryForward.plays.isNotEmpty() && storePlays(carryForward.plays, replacementEpoch, locksToCarryForward)) {
                helper.emitEvent(PlaysUiEvent.PlaysUpdated)
                if (clearsLocksAtRecycleBoundary) {
                    if (carryForward.lockMoves.isNotEmpty()) {
                        lockedPlays.forEach { lockedPlay ->
                            lockedPlayRepository
                                ?.delete(lockedPlay.playUuid)
                                ?.onFailure { throwable ->
                                    val error = throwable.toChanceError()
                                    Timber.e(error.throwable, "Failed to clear a lock at a recycle boundary")
                                    helper.emitEvent(PlaysUiEvent.Error(error))
                                }
                        }
                    }
                }
                if (replacementLockedPlayUuids.isEmpty()) {
                    generatedBatch.exhaustedSetTitles.forEach { setTitle ->
                        helper.emitEvent(PlaysUiEvent.SetExhausted(setTitle))
                    }
                    generatedBatch.recycledSetTitlesByUuid.forEach { (setUuid, setTitle) ->
                        helper.emitEvent(PlaysUiEvent.SetRestored(setUuid, setTitle))
                    }
                }
            }
        }
    }

    private suspend fun filterValidLockedPlays(
        storedLockedPlays: List<LockedPlay>,
        existingPlays: List<Play>,
        selectionData: PlaySelectionData,
    ): List<LockedPlay> {
        val latestExistingEpoch = existingPlays.maxOfOrNull { it.epoch }
        val recycleBoundarySetUuids =
            latestExistingEpoch
                ?.let { epoch ->
                    recycleBoundarySetsByEpoch(existingPlays, selectionData.sets, selectionData.elements)[epoch]
                }.orEmpty()
        if (recycleBoundarySetUuids.isEmpty()) return storedLockedPlays

        val latestExistingPlayUuids = existingPlays.filter { it.epoch == latestExistingEpoch }.mapTo(mutableSetOf()) { it.uuid }
        val playByUuid = existingPlays.associateBy { it.uuid }
        val setUuidByElementUuid = selectionData.elements.associate { it.uuid to it.setUuid }
        val lockUuidsToClear =
            storedLockedPlays
                .filter { lockedPlay ->
                    val lockedSourcePlay = playByUuid[lockedPlay.playUuid]
                    lockedPlay.playUuid !in latestExistingPlayUuids ||
                        lockedSourcePlay
                            ?.let { setUuidByElementUuid[it.elementUuid] }
                            ?.let(recycleBoundarySetUuids::contains) == true
                }.mapTo(mutableSetOf()) { it.playUuid }

        lockUuidsToClear.forEach { playUuid ->
            lockedPlayRepository
                ?.delete(playUuid)
                ?.onFailure { throwable ->
                    val error = throwable.toChanceError()
                    Timber.e(error.throwable, "Failed to clear a lock from a restored set or stale play")
                    helper.emitEvent(PlaysUiEvent.Error(error))
                }
        }
        return storedLockedPlays.filterNot { it.playUuid in lockUuidsToClear }
    }

    private suspend fun filterReplacementLockedPlayUuids(
        lockedPlayUuids: List<String>,
        existingPlays: List<Play>,
    ): List<String> {
        if (lockedPlayUuids.isEmpty()) return emptyList()

        val latestEpoch = existingPlays.maxOfOrNull { it.epoch }
        val latestPlays = if (latestEpoch == null) emptyList() else existingPlays.filter { it.epoch == latestEpoch }
        val allLatestPlaysLocked = latestPlays.isNotEmpty() && latestPlays.all { it.uuid in lockedPlayUuids }

        return if (allLatestPlaysLocked) {
            for (playUuid in lockedPlayUuids) {
                lockedPlayRepository
                    ?.delete(playUuid)
                    ?.onFailure { throwable ->
                        val error = throwable.toChanceError()
                        Timber.e(error.throwable, "Failed to clear play lock before new play")
                        helper.emitEvent(PlaysUiEvent.Error(error))
                    }
            }
            emptyList()
        } else {
            lockedPlayUuids
        }
    }

    private suspend fun storePlays(
        plays: List<Play>,
        replacementEpoch: Long?,
        locksToCarryForward: List<LockedPlay>,
    ): Boolean {
        val result =
            replacementEpoch?.let {
                playRepository.replaceByEpoch(it, plays, locksToCarryForward)
            } ?: playRepository.store(plays)
        return result.fold(
            onSuccess = {
                Timber.d("Plays stored: ${plays.size} plays, replaced epoch: $replacementEpoch")
                true
            },
            onFailure = { error ->
                val chanceError = error.toChanceError()
                Timber.e(chanceError.throwable, "Failed to store plays batch")
                helper.emitEvent(PlaysUiEvent.Error(chanceError))
                false
            },
        )
    }

    fun onUndoPlayClicked() {
        helper.launchWithSaving {
            Timber.d("onUndoPlayClicked")
            val playsResult = playRepository.getPlays().first()
            playsResult.fold(
                onSuccess = { plays ->
                    plays.firstOrNull()?.let { play ->
                        playRepository
                            .deleteByEpoch(play.epoch)
                            .fold(
                                onSuccess = {
                                    Timber.d("Plays deleted for epoch: ${play.epoch}")
                                },
                                onFailure = { error ->
                                    val chanceError = error.toChanceError()
                                    Timber.e(chanceError.throwable, "Failed to delete play")
                                    helper.emitEvent(PlaysUiEvent.Error(chanceError))
                                },
                            )
                    }
                },
                onFailure = { error ->
                    val chanceError = error.toChanceError()
                    Timber.e(chanceError.throwable, "Failed to get plays")
                    helper.emitEvent(PlaysUiEvent.Error(chanceError))
                },
            )
        }
    }

    fun onAllPlaysClicked() {
        helper.launchWithSaving {
            Timber.d("onAllPlaysClicked")
            playRepository
                .clear()
                .fold(
                    onSuccess = {
                        Timber.d("All plays cleared")
                    },
                    onFailure = { error ->
                        val chanceError = error.toChanceError()
                        Timber.e(chanceError.throwable, "Failed to clear plays")
                        helper.emitEvent(PlaysUiEvent.Error(chanceError))
                    },
                )
        }
    }
}

private fun sortPlaysBySetDisplayIndex(
    plays: List<Play>,
    selectionData: PlaySelectionData,
): List<Play> {
    val setDisplayIndexByUuid = selectionData.sets.associate { it.uuid to it.displayIndex }
    val setOrderByElementUuid =
        selectionData.elements.associate { element ->
            element.uuid to ((setDisplayIndexByUuid[element.setUuid] ?: Int.MAX_VALUE) to element.setUuid)
        }
    return plays.sortedWith(
        compareBy<Play> { setOrderByElementUuid[it.elementUuid]?.first ?: Int.MAX_VALUE }
            .thenBy { setOrderByElementUuid[it.elementUuid]?.second.orEmpty() },
    )
}

internal data class LockedPlayCarryForward(
    val plays: List<Play>,
    val lockMoves: List<LockedPlayMove>,
)

internal data class LockedPlayMove(
    val oldPlayUuid: String,
    val newPlayUuid: String,
    val displayIndex: Int?,
)

internal fun carryForwardLockedPlays(
    generatedPlays: List<Play>,
    lockedPlays: List<Play>,
    lockedDisplayIndices: Map<String, Int?>,
    setUuidByElementUuid: Map<String, String>,
    epoch: Long,
): LockedPlayCarryForward {
    val plays = generatedPlays.toMutableList()
    val usedGeneratedIndices = mutableSetOf<Int>()
    val lockMoves = mutableListOf<LockedPlayMove>()

    lockedPlays.forEach { lockedPlay ->
        val lockedSetUuid = setUuidByElementUuid[lockedPlay.elementUuid]
        val generatedIndex =
            lockedSetUuid?.let { setUuid ->
                plays.indices.firstOrNull { index ->
                    index !in usedGeneratedIndices &&
                        setUuidByElementUuid[plays[index].elementUuid] == setUuid &&
                        plays[index].collectionUuid == lockedPlay.collectionUuid &&
                        plays[index].turnIndex == lockedPlay.turnIndex &&
                        plays[index].explodeIndex == lockedPlay.explodeIndex
                }
            }
        val carriedPlay = lockedPlay.copy(uuid = UUID.randomUUID().toString(), epoch = epoch)
        if (generatedIndex == null) {
            plays.add(carriedPlay)
        } else {
            plays[generatedIndex] = carriedPlay
            usedGeneratedIndices.add(generatedIndex)
        }
        lockMoves.add(
            LockedPlayMove(
                oldPlayUuid = lockedPlay.uuid,
                newPlayUuid = carriedPlay.uuid,
                displayIndex = lockedDisplayIndices[lockedPlay.uuid],
            ),
        )
    }

    return LockedPlayCarryForward(plays, lockMoves)
}
