package com.github.jameshnsears.chance.domain.repository

import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.ChanceSetWithImages
import com.github.jameshnsears.chance.domain.model.Element
import kotlinx.coroutines.flow.Flow

interface SetRepository {
    fun getSets(): Flow<Result<List<ChanceSet>>>

    fun getSetsWithImages(): Flow<Result<List<ChanceSetWithImages>>>

    suspend fun store(set: ChanceSet): Result<Unit>

    suspend fun store(
        set: ChanceSet,
        elements: List<Element>,
    ): Result<Unit>

    suspend fun delete(set: ChanceSet): Result<Unit>

    suspend fun clone(set: ChanceSet): Result<Unit>

    fun getElements(setUuid: String): Flow<Result<List<Element>>>

    fun getElements(setUuids: List<String>): Flow<Result<List<Element>>>

    suspend fun store(element: Element): Result<Unit>

    suspend fun delete(element: Element): Result<Unit>

    suspend fun updateSetPositions(sets: List<ChanceSet>): Result<Unit>

    suspend fun reset(): Result<Unit>
}
