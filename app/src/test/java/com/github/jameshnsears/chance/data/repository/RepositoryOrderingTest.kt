package com.github.jameshnsears.chance.data.repository

import android.content.Context
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.CollectionSet
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.model.LockedPlay
import com.github.jameshnsears.chance.domain.model.Play
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class RepositoryOrderingTest {
    @Test
    fun elementsOrdering() =
        runTest {
            val setUuid = UUID.randomUUID().toString()
            val set = ChanceSet(uuid = setUuid, title = "D6")

            val element2 =
                Element(
                    uuid = UUID.randomUUID().toString(),
                    setUuid = setUuid,
                    value = 2,
                    valueOverride = 0,
                )
            val element1 =
                Element(
                    uuid = UUID.randomUUID().toString(),
                    setUuid = setUuid,
                    value = 1,
                    valueOverride = 0,
                )
            val element3 =
                Element(
                    uuid = UUID.randomUUID().toString(),
                    setUuid = setUuid,
                    value = 3,
                    valueOverride = 0,
                )

            val testData = listOf(element2, element1, element3)

            verifyOrdering(
                setup = { components ->
                    components.setRepository.store(set)
                    testData.forEach { components.setRepository.store(it) }
                },
                query = { components ->
                    val result = components.setRepository.getElements(setUuid).first()
                    if (result.isFailure) throw result.exceptionOrNull()!!.cause!!
                    result.getOrThrow()
                },
                expectedOrder = listOf(element1, element2, element3),
            )
        }

    @Test
    fun collectionsOrdering() =
        runTest {
            val collection2 = ChanceCollection(uuid = "22222222-2222-2222-2222-222222222222", name = "B", displayIndex = 2)
            val collection1 = ChanceCollection(uuid = "11111111-1111-1111-1111-111111111111", name = "A", displayIndex = 1)
            val collection3 = ChanceCollection(uuid = "33333333-3333-3333-3333-333333333333", name = "C", displayIndex = 3)
            val collection1b =
                ChanceCollection(uuid = "00000000-0000-0000-0000-000000000000", name = "A-same-index", displayIndex = 1)

            val testData = listOf(collection2, collection1, collection3, collection1b)

            verifyOrdering(
                setup = { components ->
                    testData.forEach { components.collectionRepository.store(it) }
                },
                query = { components ->
                    val result = components.collectionRepository.getCollections().first()
                    if (result.isFailure) throw result.exceptionOrNull()!!.cause!!
                    result.getOrThrow()
                },
                expectedOrder =
                    listOf(
                        collection1b,
                        collection1,
                        collection2,
                        collection3,
                    ),
            )
        }

    @Test
    fun setsOrdering() =
        runTest {
            val set2 =
                ChanceSet(
                    uuid = "22222222-2222-2222-2222-222222222222",
                    title = "B",
                    displayIndex = 2,
                )
            val set1 =
                ChanceSet(
                    uuid = "11111111-1111-1111-1111-111111111111",
                    title = "A",
                    displayIndex = 1,
                )
            val set3 =
                ChanceSet(
                    uuid = "33333333-3333-3333-3333-333333333333",
                    title = "C",
                    displayIndex = 3,
                )
            val set1b =
                ChanceSet(
                    uuid = "00000000-0000-0000-0000-000000000000",
                    title = "A-same-index",
                    displayIndex = 1,
                )

            val testData = listOf(set2, set1, set3, set1b)

            verifyOrdering(
                setup = { components ->
                    testData.forEach { components.setRepository.store(it) }
                },
                query = { components ->
                    val result = components.setRepository.getSets().first()
                    if (result.isFailure) throw result.exceptionOrNull()!!.cause!!
                    result.getOrThrow()
                },
                expectedOrder = listOf(set1b, set1, set2, set3),
            )
        }

    @Test
    fun addingSetAtTopShiftsExistingIndicesInBothRepositories() =
        runTest {
            val existingSets =
                listOf(
                    ChanceSet(uuid = "11111111-1111-1111-1111-111111111111", title = "First", displayIndex = 0),
                    ChanceSet(uuid = "22222222-2222-2222-2222-222222222222", title = "Second", displayIndex = 1),
                )
            val newSet = ChanceSet(uuid = "33333333-3333-3333-3333-333333333333", title = "New")

            verifyOrdering(
                setup = { components ->
                    existingSets.forEach { components.setRepository.store(it) }
                    components.setRepository.store(newSet)
                },
                query = { components ->
                    val result = components.setRepository.getSets().first()
                    if (result.isFailure) throw result.exceptionOrNull()!!.cause!!
                    result.getOrThrow()
                },
                expectedOrder =
                    listOf(
                        newSet,
                        existingSets[0].copy(displayIndex = 1),
                        existingSets[1].copy(displayIndex = 2),
                    ),
            )
        }

    @Test
    fun addingCollectionAtTopShiftsExistingIndicesInBothRepositories() =
        runTest {
            val existingCollections =
                listOf(
                    ChanceCollection(uuid = "11111111-1111-1111-1111-111111111111", name = "First", displayIndex = 0),
                    ChanceCollection(uuid = "22222222-2222-2222-2222-222222222222", name = "Second", displayIndex = 1),
                )
            val newCollection = ChanceCollection(uuid = "33333333-3333-3333-3333-333333333333", name = "New")

            verifyOrdering(
                setup = { components ->
                    existingCollections.forEach { components.collectionRepository.store(it) }
                    components.collectionRepository.store(newCollection)
                },
                query = { components ->
                    val result = components.collectionRepository.getCollections().first()
                    if (result.isFailure) throw result.exceptionOrNull()!!.cause!!
                    result.getOrThrow()
                },
                expectedOrder =
                    listOf(
                        newCollection,
                        existingCollections[0].copy(displayIndex = 1),
                        existingCollections[1].copy(displayIndex = 2),
                    ),
            )
        }

    @Test
    fun playsOrdering() =
        runTest {
            val setUuid = UUID.randomUUID().toString()
            val set = ChanceSet(uuid = setUuid, title = "D6")

            val elementUuid = "11111111-1111-1111-1111-111111111111"
            val element =
                Element(
                    uuid = elementUuid,
                    setUuid = setUuid,
                    value = 1,
                    valueOverride = 0,
                )

            val play2 =
                Play(
                    uuid = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb",
                    epoch = 2000,
                    turnIndex = 0,
                    explodeIndex = 0,
                    scoreAdjustment = 0,
                    score = 0,
                    elementUuid = elementUuid,
                )
            val play1 =
                Play(
                    uuid = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
                    epoch = 1000,
                    turnIndex = 0,
                    explodeIndex = 0,
                    scoreAdjustment = 0,
                    score = 0,
                    elementUuid = elementUuid,
                )
            val play3 =
                Play(
                    uuid = "cccccccc-cccc-cccc-cccc-cccccccccccc",
                    epoch = 3000,
                    turnIndex = 0,
                    explodeIndex = 0,
                    scoreAdjustment = 0,
                    score = 0,
                    elementUuid = elementUuid,
                )
            val play2b =
                Play(
                    uuid = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaa2",
                    epoch = 2000,
                    turnIndex = 0,
                    explodeIndex = 0,
                    scoreAdjustment = 0,
                    score = 0,
                    elementUuid = elementUuid,
                )

            val testData = listOf(play2, play1, play3, play2b)

            verifyOrdering(
                setup = { components ->
                    components.setRepository.store(set)
                    components.setRepository.store(element)
                    testData.forEach { components.playRepository.store(it) }
                },
                query = { components ->
                    val result = components.playRepository.getPlays().first()
                    if (result.isFailure) throw result.exceptionOrNull()!!.cause!!
                    result.getOrThrow()
                },
                expectedOrder = listOf(play3, play2, play2b, play1),
            )
        }

    @Test
    fun lockedOrdering() =
        runTest {
            val setUuid = UUID.randomUUID().toString()
            val set = ChanceSet(uuid = setUuid, title = "D6")
            val elementUuid = "11111111-1111-1111-1111-111111111111"
            val element =
                Element(
                    uuid = elementUuid,
                    setUuid = setUuid,
                    value = 1,
                    valueOverride = 0,
                )

            val play1 =
                Play(
                    uuid = "11111111-1111-1111-1111-111111111111",
                    epoch = 1000,
                    turnIndex = 0,
                    explodeIndex = 0,
                    scoreAdjustment = 0,
                    score = 0,
                    elementUuid = elementUuid,
                )
            val play2 =
                Play(
                    uuid = "22222222-2222-2222-2222-222222222222",
                    epoch = 1000,
                    turnIndex = 0,
                    explodeIndex = 0,
                    scoreAdjustment = 0,
                    score = 0,
                    elementUuid = elementUuid,
                )
            val play3 =
                Play(
                    uuid = "33333333-3333-3333-3333-333333333333",
                    epoch = 1000,
                    turnIndex = 0,
                    explodeIndex = 0,
                    scoreAdjustment = 0,
                    score = 0,
                    elementUuid = elementUuid,
                )

            val testData =
                listOf(
                    "22222222-2222-2222-2222-222222222222",
                    "11111111-1111-1111-1111-111111111111",
                    "33333333-3333-3333-3333-333333333333",
                )

            verifyOrdering(
                setup = { components ->
                    components.setRepository.store(set)
                    components.setRepository.store(element)
                    components.playRepository.store(play1)
                    components.playRepository.store(play2)
                    components.playRepository.store(play3)
                    testData.forEach { components.lockedPlayRepository.store(LockedPlay(it)) }
                },
                query = { components ->
                    val result = components.lockedPlayRepository.getLockedPlays().first()
                    if (result.isFailure) throw result.exceptionOrNull()!!.cause!!
                    result.getOrThrow().map { it.playUuid }
                },
                expectedOrder =
                    listOf(
                        "11111111-1111-1111-1111-111111111111",
                        "22222222-2222-2222-2222-222222222222",
                        "33333333-3333-3333-3333-333333333333",
                    ),
            )
        }

    @Test
    fun collectionSetsOrdering() =
        runTest {
            val c1 = ChanceCollection(uuid = "11111111-1111-1111-1111-111111111111", name = "A")
            val c2 = ChanceCollection(uuid = "22222222-2222-2222-2222-222222222222", name = "B")
            val s1 = ChanceSet(uuid = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa", title = "X")
            val s2 = ChanceSet(uuid = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb", title = "Y")

            val cs2 =
                CollectionSet(
                    collectionUuid = "11111111-1111-1111-1111-111111111111",
                    setUuid = "bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb",
                    instances = 2,
                )
            val cs1 =
                CollectionSet(
                    collectionUuid = "11111111-1111-1111-1111-111111111111",
                    setUuid = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
                    instances = 1,
                )
            val cs3 =
                CollectionSet(
                    collectionUuid = "22222222-2222-2222-2222-222222222222",
                    setUuid = "aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa",
                    instances = 1,
                )

            val testData = listOf(cs2, cs1, cs3)

            verifyOrdering(
                setup = { components ->
                    components.collectionRepository.store(c1)
                    components.collectionRepository.store(c2)
                    components.setRepository.store(s1)
                    components.setRepository.store(s2)
                    testData.forEach { components.collectionRepository.store(it) }
                },
                query = { components ->
                    val result = components.collectionRepository.getCollectionSets().first()
                    if (result.isFailure) throw result.exceptionOrNull()!!.cause!!
                    result.getOrThrow()
                },
                expectedOrder = listOf(cs1, cs2, cs3),
            )
        }

    private suspend fun <T> TestScope.verifyOrdering(
        setup: suspend (ChanceRepository) -> Unit,
        query: suspend (ChanceRepository) -> List<T>,
        expectedOrder: List<T>,
    ) {
        val ioDispatcher = StandardTestDispatcher(testScheduler)
        val sqlComponents =
            RepositoryFactory.buildSqlDelight(
                mockk<Context>(relaxed = true),
                ioDispatcher,
                database = TestDatabase.createInMemory(),
            )
        val previewComponents = RepositoryFactory.buildPreview()

        setup(sqlComponents)
        setup(previewComponents)
        advanceUntilIdle()

        val sqlResult = query(sqlComponents)
        val previewResult = query(previewComponents)

        assertEquals("SqlDelight result size mismatch", expectedOrder.size, sqlResult.size)
        assertEquals("Preview result size mismatch", expectedOrder.size, previewResult.size)

        assertEquals("SqlDelight ordering mismatch", expectedOrder, sqlResult)
        assertEquals("Preview ordering mismatch", expectedOrder, previewResult)
    }
}
