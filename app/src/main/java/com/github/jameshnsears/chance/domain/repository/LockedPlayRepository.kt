package com.github.jameshnsears.chance.domain.repository

import com.github.jameshnsears.chance.domain.model.LockedPlay
import kotlinx.coroutines.flow.Flow

interface LockedPlayRepository {
    fun getLockedPlays(): Flow<Result<List<LockedPlay>>>

    suspend fun store(lockedPlay: LockedPlay): Result<Unit>

    suspend fun delete(playUuid: String): Result<Unit>
}
