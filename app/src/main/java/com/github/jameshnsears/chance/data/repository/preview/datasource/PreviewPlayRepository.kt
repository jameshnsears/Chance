package com.github.jameshnsears.chance.data.repository.preview.datasource

import com.github.jameshnsears.chance.data.repository.preview.PreviewRepositoryState
import com.github.jameshnsears.chance.domain.Validator
import com.github.jameshnsears.chance.domain.asRepositoryResult
import com.github.jameshnsears.chance.domain.error.toValidationFailure
import com.github.jameshnsears.chance.domain.importexport.RepositoryStateSnapshot
import com.github.jameshnsears.chance.domain.model.LockedPlay
import com.github.jameshnsears.chance.domain.model.Play
import com.github.jameshnsears.chance.domain.model.PlaySelectionData
import com.github.jameshnsears.chance.domain.repository.PlayRepository
import com.github.jameshnsears.chance.domain.suspendCancellableResult
import com.github.jameshnsears.chance.domain.validateAndRunResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

internal class PreviewPlayRepository(
    private val stateFlow: MutableStateFlow<PreviewRepositoryState>,
) : PlayRepository {
    override fun getPlays(): Flow<Result<List<Play>>> =
        stateFlow
            .map { it.plays }
            .distinctUntilChanged()
            .map { plays ->
                plays.sortedWith(compareByDescending<Play> { it.epoch }.thenByDescending { it.uuid })
            }.asRepositoryResult()

    override suspend fun getPlaySelectionData(): Result<PlaySelectionData> =
        suspendCancellableResult("failed to get play selection data") {
            val current = stateFlow.value
            val elementsByUuid = current.elements.associateBy { it.uuid }
            val discardCycleBySet =
                current.plays
                    .filter { it.discarded > 0 }
                    .mapNotNull { play ->
                        elementsByUuid[play.elementUuid]?.setUuid?.let { it to play.discarded }
                    }.groupBy({ it.first }, { it.second })
                    .mapValues { (_, cycles) -> cycles.max() }
            val discardedElementUuids =
                current.plays
                    .filter { play ->
                        val setUuid = elementsByUuid[play.elementUuid]?.setUuid
                        setUuid != null && play.discarded > 0 && play.discarded == discardCycleBySet[setUuid]
                    }.map { it.elementUuid }
                    .toSet()
            PlaySelectionData(
                collections = current.collections.sortedWith(compareBy({ it.displayIndex }, { it.uuid })),
                collectionSets = current.collectionSets.sortedWith(compareBy({ it.collectionUuid }, { it.instances })),
                sets = current.sets.sortedWith(compareBy({ it.displayIndex }, { it.uuid })),
                elements = current.elements.sortedWith(compareBy({ it.setUuid }, { it.value }, { it.uuid })),
                discardedElementUuids = discardedElementUuids,
                discardCycleBySet = discardCycleBySet,
            )
        }

    override suspend fun store(play: Play): Result<Unit> =
        validateAndRunResult(
            model = play,
            validator = Validator::validate,
            logMessagePrefix = "Play validation failed for uuid=${play.uuid}",
        ) {
            stateFlow.update { current ->
                val updatedPlays =
                    (current.plays.filterNot { it.uuid == play.uuid } + play)
                        .sortedWith(compareByDescending<Play> { it.epoch }.thenByDescending { it.uuid })
                        .take(RepositoryStateSnapshot.MAX_PLAYS)
                current.copy(plays = updatedPlays)
            }
        }

    override suspend fun store(plays: List<Play>): Result<Unit> =
        validateAndRunResult(
            model = plays,
            validator = Validator::validate,
            logMessagePrefix = "Play batch validation failed",
        ) {
            stateFlow.update { current ->
                val updatedPlays =
                    (current.plays.filterNot { existing -> plays.any { it.uuid == existing.uuid } } + plays)
                        .sortedWith(compareByDescending<Play> { it.epoch }.thenByDescending { it.uuid })
                        .take(RepositoryStateSnapshot.MAX_PLAYS)
                current.copy(plays = updatedPlays)
            }
        }

    override suspend fun restoreDiscardedElements(setUuid: String): Result<Unit> =
        suspendCancellableResult("failed to restore discarded elements for set $setUuid") {
            stateFlow.update { current ->
                val elementUuids =
                    current.elements
                        .filter { it.setUuid == setUuid }
                        .map { it.uuid }
                        .toSet()
                current.copy(
                    plays =
                        current.plays.map { play ->
                            if (play.elementUuid in elementUuids && play.discarded > 0) {
                                play.copy(discarded = -play.discarded)
                            } else {
                                play
                            }
                        },
                )
            }
        }

    override suspend fun delete(play: Play): Result<Unit> =
        suspendCancellableResult("failed to delete play") {
            stateFlow.update { current ->
                current.copy(
                    plays = current.plays.filterNot { it.uuid == play.uuid },
                    lockedPlays = current.lockedPlays.filterNot { it.playUuid == play.uuid },
                )
            }
        }

    override suspend fun deleteByEpoch(epoch: Long): Result<Unit> =
        suspendCancellableResult("failed to delete plays for epoch $epoch") {
            stateFlow.update { current ->
                val deletedUuids =
                    current.plays
                        .filter { it.epoch == epoch }
                        .map { it.uuid }
                        .toSet()
                current.copy(
                    plays = current.plays.filterNot { it.epoch == epoch },
                    lockedPlays = current.lockedPlays.filterNot { it.playUuid in deletedUuids },
                )
            }
        }

    override suspend fun replaceByEpoch(
        epoch: Long,
        plays: List<Play>,
        locksToCarryForward: List<LockedPlay>,
    ): Result<Unit> {
        val lockValidationErrors = locksToCarryForward.flatMap { Validator.validate(it) }
        val lockValidationFailure =
            lockValidationErrors.toValidationFailure<Unit>("Play replacement lock validation failed")
        if (lockValidationFailure != null) return lockValidationFailure

        return validateAndRunResult(
            model = plays,
            validator = Validator::validate,
            logMessagePrefix = "Play replacement validation failed for epoch $epoch",
        ) {
            require(plays.all { it.epoch == epoch }) { "Replacement plays must use epoch $epoch" }
            stateFlow.update { current ->
                val replacedUuids =
                    current.plays
                        .filter { it.epoch == epoch }
                        .mapTo(mutableSetOf()) { it.uuid }
                val updatedPlays =
                    (current.plays.filterNot { it.epoch == epoch } + plays)
                        .sortedWith(compareByDescending<Play> { it.epoch }.thenByDescending { it.uuid })
                        .take(RepositoryStateSnapshot.MAX_PLAYS)
                val updatedLocks =
                    current.lockedPlays
                        .filterNot { it.playUuid in replacedUuids } + locksToCarryForward
                current.copy(
                    plays = updatedPlays,
                    lockedPlays = updatedLocks,
                )
            }
        }
    }

    override suspend fun clear(): Result<Unit> =
        suspendCancellableResult("failed to clear plays") {
            stateFlow.update { current ->
                current.copy(
                    plays = emptyList(),
                    lockedPlays = emptyList(),
                )
            }
        }
}
