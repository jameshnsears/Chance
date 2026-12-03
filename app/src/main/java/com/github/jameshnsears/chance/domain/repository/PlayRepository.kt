package com.github.jameshnsears.chance.domain.repository

import com.github.jameshnsears.chance.domain.model.LockedPlay
import com.github.jameshnsears.chance.domain.model.Play
import com.github.jameshnsears.chance.domain.model.PlaySelectionData
import kotlinx.coroutines.flow.Flow

interface PlayRepository {
    fun getPlays(): Flow<Result<List<Play>>>

    suspend fun getPlaySelectionData(): Result<PlaySelectionData>

    suspend fun store(play: Play): Result<Unit>

    suspend fun store(plays: List<Play>): Result<Unit>

    suspend fun restoreDiscardedElements(setUuid: String): Result<Unit>

    suspend fun delete(play: Play): Result<Unit>

    suspend fun deleteByEpoch(epoch: Long): Result<Unit>

    suspend fun replaceByEpoch(
        epoch: Long,
        plays: List<Play>,
        locksToCarryForward: List<LockedPlay> = emptyList(),
    ): Result<Unit>

    suspend fun clear(): Result<Unit>
}
