package com.github.jameshnsears.chance.data.repository.sql

import com.github.jameshnsears.chance.data.repository.TestDatabase
import com.github.jameshnsears.chance.data.repository.sql.datasource.SqlDelightCollectionRepository
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class SqlDelightCollectionRepositoryTest {
    @Test
    fun deleteCollectionRemovesOnlyThatCollection() =
        runTest {
            val repository = SqlDelightCollectionRepository(TestDatabase.createInMemory(), StandardTestDispatcher(testScheduler))
            val collection1 = ChanceCollection(uuid = UUID.randomUUID().toString(), name = "Collection 1")
            val collection2 = ChanceCollection(uuid = UUID.randomUUID().toString(), name = "Collection 2")

            repository.store(collection1)
            repository.store(collection2)
            advanceUntilIdle()

            assertEquals(Result.success(Unit), repository.delete(collection1))
            advanceUntilIdle()

            val collections = repository.getCollections().first().getOrThrow()
            assertEquals(listOf(collection2), collections)
        }

    @Test
    fun deleteTwoCollectionsLeavesOtherCollectionsUnchanged() =
        runTest {
            val repository = SqlDelightCollectionRepository(TestDatabase.createInMemory(), StandardTestDispatcher(testScheduler))
            val collections =
                listOf(
                    ChanceCollection(uuid = UUID.randomUUID().toString(), name = "Collection 1"),
                    ChanceCollection(uuid = UUID.randomUUID().toString(), name = "Collection 2"),
                    ChanceCollection(uuid = UUID.randomUUID().toString(), name = "Collection 3"),
                )

            collections.forEach { repository.store(it) }
            advanceUntilIdle()

            assertEquals(Result.success(Unit), repository.delete(collections[0]))
            assertEquals(Result.success(Unit), repository.delete(collections[1]))
            advanceUntilIdle()

            val remainingCollections = repository.getCollections().first().getOrThrow()
            assertEquals(listOf(collections[2]), remainingCollections)
        }

    @Test
    fun updateCollectionPositionsAppliesOrderAndDoesNotRestoreDeletedCollections() =
        runTest {
            val repository = SqlDelightCollectionRepository(TestDatabase.createInMemory(), StandardTestDispatcher(testScheduler))
            val collections =
                listOf(
                    ChanceCollection(uuid = UUID.randomUUID().toString(), name = "Collection 1", displayIndex = 0),
                    ChanceCollection(uuid = UUID.randomUUID().toString(), name = "Collection 2", displayIndex = 1),
                    ChanceCollection(uuid = UUID.randomUUID().toString(), name = "Collection 3", displayIndex = 2),
                )

            collections.forEach { repository.store(it) }
            advanceUntilIdle()

            assertEquals(Result.success(Unit), repository.updateCollectionPositions(listOf(collections[2], collections[0], collections[1])))
            advanceUntilIdle()

            val reorderedCollections = repository.getCollections().first().getOrThrow()
            assertEquals(listOf(collections[2].uuid, collections[0].uuid, collections[1].uuid), reorderedCollections.map { it.uuid })
            assertEquals(listOf(0, 1, 2), reorderedCollections.map { it.displayIndex })

            assertEquals(Result.success(Unit), repository.delete(collections[0]))
            advanceUntilIdle()

            assertEquals(Result.success(Unit), repository.updateCollectionPositions(reorderedCollections))
            advanceUntilIdle()

            val collectionsAfterStaleUpdate = repository.getCollections().first().getOrThrow()
            assertEquals(listOf(collections[2].uuid, collections[1].uuid), collectionsAfterStaleUpdate.map { it.uuid })
        }
}
