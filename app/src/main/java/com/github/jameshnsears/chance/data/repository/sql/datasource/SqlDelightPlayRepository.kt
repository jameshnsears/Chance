package com.github.jameshnsears.chance.data.repository.sql.datasource

import com.github.jameshnsears.chance.data.repository.sql.asResultList
import com.github.jameshnsears.chance.data.repository.sql.local.ChanceDatabase
import com.github.jameshnsears.chance.data.repository.sql.mapper.save
import com.github.jameshnsears.chance.data.repository.sql.mapper.toDomain
import com.github.jameshnsears.chance.domain.Validator
import com.github.jameshnsears.chance.domain.error.toValidationFailure
import com.github.jameshnsears.chance.domain.importexport.RepositoryStateSnapshot
import com.github.jameshnsears.chance.domain.model.LockedPlay
import com.github.jameshnsears.chance.domain.model.Play
import com.github.jameshnsears.chance.domain.model.PlaySelectionData
import com.github.jameshnsears.chance.domain.repository.PlayRepository
import com.github.jameshnsears.chance.domain.runResult
import com.github.jameshnsears.chance.domain.validateAndRunResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow

class SqlDelightPlayRepository(
    private val chanceDatabase: ChanceDatabase,
    private val readDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val writeDispatcher: CoroutineDispatcher = readDispatcher,
) : PlayRepository {
    override fun getPlays(): Flow<Result<List<Play>>> =
        chanceDatabase.playQueries
            .getPlays()
            .asResultList(readDispatcher, "failed to get plays") { it.toDomain() }

    override suspend fun getPlaySelectionData(): Result<PlaySelectionData> =
        readDispatcher.runResult("failed to get play selection data") {
            chanceDatabase.transactionWithResult {
                val collections =
                    chanceDatabase.collectionQueries
                        .getAllCollections()
                        .executeAsList()
                        .map { it.toDomain() }
                val collectionSets =
                    chanceDatabase.collectionSetQueries
                        .getAllCollectionSets()
                        .executeAsList()
                        .map { it.toDomain() }
                val sets =
                    chanceDatabase.setQueries
                        .getAllSets()
                        .executeAsList()
                        .map { it.toDomain() }
                val elements =
                    chanceDatabase.elementQueries
                        .getAllElements()
                        .executeAsList()
                        .map { it.toDomain() }
                val currentDiscardedElements =
                    chanceDatabase.playQueries
                        .getCurrentDiscardedElements()
                        .executeAsList()
                val discardedElementUuids = currentDiscardedElements.map { it.elementUuid }.toSet()
                val discardCycleBySet = currentDiscardedElements.associate { it.setUuid to it.discarded }
                PlaySelectionData(
                    collections = collections,
                    collectionSets = collectionSets,
                    sets = sets,
                    elements = elements,
                    discardedElementUuids = discardedElementUuids,
                    discardCycleBySet = discardCycleBySet,
                )
            }
        }

    override suspend fun store(play: Play): Result<Unit> =
        writeDispatcher.validateAndRunResult(
            model = play,
            validator = Validator::validate,
            logMessagePrefix = "Play validation failed for uuid=${play.uuid}",
        ) {
            chanceDatabase.transaction {
                chanceDatabase.playQueries.save(play)
                val count = chanceDatabase.playQueries.countPlays().executeAsOne()
                if (count > RepositoryStateSnapshot.MAX_PLAYS) {
                    chanceDatabase.playQueries.deleteExcessPlays(RepositoryStateSnapshot.MAX_PLAYS.toLong())
                }
            }
        }

    override suspend fun store(plays: List<Play>): Result<Unit> =
        writeDispatcher.validateAndRunResult(
            model = plays,
            validator = Validator::validate,
            logMessagePrefix = "Play batch validation failed",
        ) {
            chanceDatabase.transaction {
                for (play in plays) {
                    chanceDatabase.playQueries.save(play)
                }
                val count = chanceDatabase.playQueries.countPlays().executeAsOne()
                if (count > RepositoryStateSnapshot.MAX_PLAYS) {
                    chanceDatabase.playQueries.deleteExcessPlays(RepositoryStateSnapshot.MAX_PLAYS.toLong())
                }
            }
        }

    override suspend fun restoreDiscardedElements(setUuid: String): Result<Unit> =
        writeDispatcher.runResult("failed to restore discarded elements for set $setUuid") {
            chanceDatabase.playQueries.restoreDiscardedElementsForSet(setUuid)
        }

    override suspend fun delete(play: Play): Result<Unit> =
        writeDispatcher.runResult("failed to delete play") {
            chanceDatabase.playQueries.deletePlay(play.uuid)
        }

    override suspend fun deleteByEpoch(epoch: Long): Result<Unit> =
        writeDispatcher.runResult("failed to delete plays for epoch $epoch") {
            chanceDatabase.playQueries.deletePlaysByEpoch(epoch)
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

        return writeDispatcher.validateAndRunResult(
            model = plays,
            validator = Validator::validate,
            logMessagePrefix = "Play replacement validation failed for epoch $epoch",
        ) {
            require(plays.all { it.epoch == epoch }) { "Replacement plays must use epoch $epoch" }
            chanceDatabase.transaction {
                chanceDatabase.playQueries.deletePlaysByEpoch(epoch)
                for (play in plays) {
                    chanceDatabase.playQueries.save(play)
                }
                for (lockedPlay in locksToCarryForward) {
                    chanceDatabase.lockedQueries.saveLocked(lockedPlay.playUuid, lockedPlay.displayIndex)
                }
                val count = chanceDatabase.playQueries.countPlays().executeAsOne()
                if (count > RepositoryStateSnapshot.MAX_PLAYS) {
                    chanceDatabase.playQueries.deleteExcessPlays(RepositoryStateSnapshot.MAX_PLAYS.toLong())
                }
            }
        }
    }

    override suspend fun clear(): Result<Unit> =
        writeDispatcher.runResult("failed to clear plays") {
            chanceDatabase.playQueries.clear()
        }
}
