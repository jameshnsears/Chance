package com.github.jameshnsears.chance.data.repository.sql.datasource

import com.github.jameshnsears.chance.data.repository.sql.asResultList
import com.github.jameshnsears.chance.data.repository.sql.local.ChanceDatabase
import com.github.jameshnsears.chance.domain.Validator
import com.github.jameshnsears.chance.domain.model.LockedPlay
import com.github.jameshnsears.chance.domain.repository.LockedPlayRepository
import com.github.jameshnsears.chance.domain.runResult
import com.github.jameshnsears.chance.domain.validateAndRunResult
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow

class SqlDelightLockedPlayRepository(
    private val chanceDatabase: ChanceDatabase,
    private val readDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val writeDispatcher: CoroutineDispatcher = readDispatcher,
) : LockedPlayRepository {
    override fun getLockedPlays(): Flow<Result<List<LockedPlay>>> =
        chanceDatabase.lockedQueries
            .getLocked()
            .asResultList(readDispatcher, "failed to get locked plays") {
                LockedPlay(it.playUuid, it.displayIndex)
            }

    override suspend fun store(lockedPlay: LockedPlay): Result<Unit> =
        writeDispatcher.validateAndRunResult(
            model = lockedPlay,
            validator = Validator::validate,
            logMessagePrefix = "LockedPlay validation failed for playUuid=${lockedPlay.playUuid}",
        ) {
            chanceDatabase.lockedQueries.saveLocked(lockedPlay.playUuid, lockedPlay.displayIndex)
        }

    override suspend fun delete(playUuid: String): Result<Unit> =
        writeDispatcher.runResult("failed to delete locked play") {
            chanceDatabase.lockedQueries.deleteLocked(playUuid)
        }
}
