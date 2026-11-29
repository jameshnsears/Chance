package com.github.jameshnsears.chance.data.importexport

import com.github.jameshnsears.chance.data.repository.sql.local.ChanceDatabase
import com.github.jameshnsears.chance.data.repository.sql.mapper.save
import com.github.jameshnsears.chance.data.repository.sql.mapper.toDomain
import com.github.jameshnsears.chance.domain.Validator
import com.github.jameshnsears.chance.domain.error.ChanceError
import com.github.jameshnsears.chance.domain.error.ChanceErrorException
import com.github.jameshnsears.chance.domain.importexport.RepositoryStateSnapshot
import com.github.jameshnsears.chance.domain.importexport.RepositoryStateStore
import com.github.jameshnsears.chance.domain.model.LockedPlay
import com.github.jameshnsears.chance.domain.runResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import timber.log.Timber

class SqlRepositoryStateStore(
    private val chanceDatabase: ChanceDatabase,
    private val readDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val writeDispatcher: CoroutineDispatcher = readDispatcher,
) : RepositoryStateStore {
    override suspend fun hasInitialImportDone(): Result<Boolean> =
        readDispatcher
            .runResult("failed to get initial import done") {
                chanceDatabase.initializationQueries
                    .getInitialImportDone()
                    .executeAsOneOrNull() ?: false
            }

    override suspend fun getRepositoryState(): Result<RepositoryStateSnapshot> =
        readDispatcher.runResult("failed to get repository state") {
            chanceDatabase.transactionWithResult {
                val state =
                    RepositoryStateSnapshot(
                        version = RepositoryStateSnapshot.CURRENT_VERSION,
                        epoch = System.currentTimeMillis(),
                        settings =
                            chanceDatabase.settingQueries
                                .getSetting()
                                .executeAsOneOrNull()
                                ?.toDomain(),
                        sets =
                            chanceDatabase.setQueries
                                .getAllSets()
                                .executeAsList()
                                .map { it.toDomain() },
                        collections =
                            chanceDatabase.collectionQueries
                                .getAllCollections()
                                .executeAsList()
                                .map { it.toDomain() },
                        elements =
                            chanceDatabase.elementQueries
                                .getAllElements()
                                .executeAsList()
                                .map { it.toDomain() },
                        images =
                            chanceDatabase.imageQueries
                                .getAllImages()
                                .executeAsList()
                                .map { it.toDomain() },
                        lockedPlays =
                            chanceDatabase.lockedQueries
                                .getLocked()
                                .executeAsList()
                                .map { LockedPlay(it.playUuid, it.displayIndex) },
                        plays =
                            chanceDatabase.playQueries
                                .getPlays()
                                .executeAsList()
                                .map { it.toDomain() },
                        collectionSets =
                            chanceDatabase.collectionSetQueries
                                .getAllCollectionSets()
                                .executeAsList()
                                .map { it.toDomain() },
                    )
                Timber.d(
                    "Captured repository state: " +
                        "%d sets, %d elements, %d images, %d collections, %d collectionSets, %d plays, %d locked",
                    state.sets.size,
                    state.elements.size,
                    state.images.size,
                    state.collections.size,
                    state.collectionSets.size,
                    state.plays.size,
                    state.lockedPlays.size,
                )
                state
            }
        }

    override suspend fun restoreRepositoryState(state: RepositoryStateSnapshot): Result<Unit> {
        val errors = Validator.validate(state)
        if (errors.isNotEmpty()) {
            return Result.failure(ChanceErrorException(ChanceError.validation(errors)))
        }

        return writeDispatcher.runResult("failed to restore repository state") {
            Timber.d(
                "Restoring repository state: " +
                    "%d sets, %d elements, %d images, %d collections, %d collectionSets, %d plays, %d locked",
                state.sets.size,
                state.elements.size,
                state.images.size,
                state.collections.size,
                state.collectionSets.size,
                state.plays.size,
                state.lockedPlays.size,
            )

            chanceDatabase.transaction {
                chanceDatabase.playQueries.clear()
                chanceDatabase.collectionSetQueries.clear()
                chanceDatabase.lockedQueries.clear()
                chanceDatabase.elementQueries.clear()
                chanceDatabase.collectionQueries.clear()
                chanceDatabase.setQueries.clear()
                chanceDatabase.imageQueries.clear()
                chanceDatabase.settingQueries.clearSetting()

                chanceDatabase.initializationQueries.setInitialImportDone(true)

                state.settings?.let {
                    chanceDatabase.settingQueries.save(it)
                }
                state.images.forEach {
                    chanceDatabase.imageQueries.save(it)
                }
                state.sets.forEach {
                    chanceDatabase.setQueries.save(it)
                }
                state.elements.forEach {
                    chanceDatabase.elementQueries.save(it)
                }
                state.collections.forEach {
                    chanceDatabase.collectionQueries.save(it)
                }
                state.collectionSets.forEach {
                    chanceDatabase.collectionSetQueries.save(it)
                }
                state.plays.forEach {
                    chanceDatabase.playQueries.save(it)
                }
                state.lockedPlays.forEach {
                    chanceDatabase.lockedQueries.saveLocked(it.playUuid, it.displayIndex)
                }
            }
            Timber.i("repository state restored successfully")
        }
    }
}
