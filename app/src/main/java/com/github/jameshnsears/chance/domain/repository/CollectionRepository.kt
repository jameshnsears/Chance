package com.github.jameshnsears.chance.domain.repository

import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.model.CollectionSet
import kotlinx.coroutines.flow.Flow

interface CollectionRepository {
    fun getCollections(): Flow<Result<List<ChanceCollection>>>

    suspend fun store(collection: ChanceCollection): Result<Unit>

    suspend fun store(
        collection: ChanceCollection,
        collectionSets: List<CollectionSet>,
    ): Result<Unit>

    suspend fun delete(collection: ChanceCollection): Result<Unit>

    suspend fun clone(collection: ChanceCollection): Result<Unit>

    fun getCollectionSets(): Flow<Result<List<CollectionSet>>>

    suspend fun store(collectionSet: CollectionSet): Result<Unit>

    suspend fun delete(collectionSet: CollectionSet): Result<Unit>

    suspend fun updateCollectionPositions(collections: List<ChanceCollection>): Result<Unit>
}
