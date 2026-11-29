package com.github.jameshnsears.chance.data.repository.sql

import android.content.Context
import android.content.res.AssetManager
import com.github.jameshnsears.chance.data.importexport.SqlRepositoryStateStore
import com.github.jameshnsears.chance.data.repository.ChanceRepository
import com.github.jameshnsears.chance.data.repository.RepositoryFactory
import com.github.jameshnsears.chance.data.repository.RepositoryStateImporter
import com.github.jameshnsears.chance.data.repository.TestDatabase
import com.github.jameshnsears.chance.data.repository.sql.datasource.SqlDelightCollectionRepository
import com.github.jameshnsears.chance.data.repository.sql.datasource.SqlDelightPlayRepository
import com.github.jameshnsears.chance.data.repository.sql.datasource.SqlDelightSetRepository
import com.github.jameshnsears.chance.data.repository.sql.local.ChanceDatabase
import com.github.jameshnsears.chance.domain.error.AppErrors
import com.github.jameshnsears.chance.domain.importexport.RepositoryStateSnapshot
import com.github.jameshnsears.chance.domain.importexport.RepositoryStateStore
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.CollectionSet
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.model.Image
import com.github.jameshnsears.chance.domain.model.Play
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

@OptIn(ExperimentalCoroutinesApi::class)
class SqlDelightCascadeTest {
    @Test
    fun setsWithImagesLoadsImageContentOnlyOnDemand() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val components =
                RepositoryFactory.buildSqlDelight(
                    mockk<Context>(relaxed = true),
                    testDispatcher,
                    database = TestDatabase.createInMemory(),
                )
            val set = ChanceSet(uuid = UUID.randomUUID().toString(), title = "Set")
            val image = Image(uuid = UUID.randomUUID().toString(), svg = "<svg/>")
            val element =
                Element(
                    uuid = UUID.randomUUID().toString(),
                    setUuid = set.uuid,
                    value = 1,
                    imageUuid = image.uuid,
                    valueOverride = 1,
                )

            components.imageRepository.store(image)
            components.setRepository.store(set, listOf(element))
            advanceUntilIdle()

            val setWithImages =
                components.setRepository
                    .getSetsWithImages()
                    .first()
                    .getOrThrow()
                    .single()
            assertEquals(listOf(Image(uuid = image.uuid, svg = null)), setWithImages.images)
            assertEquals(image, components.imageRepository.get(image.uuid).getOrThrow())
        }

    @Test
    fun setsWithImagesIncludesEmptySetsAndDeduplicatesSharedImages() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val components =
                RepositoryFactory.buildSqlDelight(
                    mockk<Context>(relaxed = true),
                    testDispatcher,
                    database = TestDatabase.createInMemory(),
                )
            val emptySet = ChanceSet(uuid = UUID.randomUUID().toString(), title = "Empty")
            val populatedSet = ChanceSet(uuid = UUID.randomUUID().toString(), title = "Populated", displayIndex = 1)
            val image = Image(uuid = UUID.randomUUID().toString(), svg = "<svg/>")
            val elements =
                listOf(1, 2).map { value ->
                    Element(
                        uuid = UUID.randomUUID().toString(),
                        setUuid = populatedSet.uuid,
                        value = value,
                        imageUuid = image.uuid,
                        valueOverride = value,
                    )
                }

            components.imageRepository.store(image)
            components.setRepository.store(emptySet)
            components.setRepository.store(populatedSet, elements)
            advanceUntilIdle()

            val setsWithImages =
                components.setRepository
                    .getSetsWithImages()
                    .first()
                    .getOrThrow()
            assertEquals(listOf(emptySet.uuid, populatedSet.uuid), setsWithImages.map { it.chanceSet.uuid })
            assertEquals(emptyList<Element>(), setsWithImages.first().elements)
            assertEquals(listOf(Image(uuid = image.uuid, svg = null)), setsWithImages.last().images)
            assertEquals(elements, setsWithImages.last().elements)
        }

    @Test
    fun deletingCollectionDeletesAllPlaysForItsEpochs() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val db = TestDatabase.createInMemory()
            val mockContext = mockk<Context>(relaxed = true)

            val setRepository = SqlDelightSetRepository(mockContext, db, mockk(relaxed = true), testDispatcher)
            val collectionRepository = SqlDelightCollectionRepository(db, testDispatcher)
            val playRepository = SqlDelightPlayRepository(db, testDispatcher)

            val set = ChanceSet(uuid = UUID.randomUUID().toString(), title = "Set")
            val element =
                Element(
                    uuid = UUID.randomUUID().toString(),
                    setUuid = set.uuid,
                    value = 1,
                    valueOverride = 0,
                )
            val collection1 = ChanceCollection(uuid = UUID.randomUUID().toString(), name = "Col 1")
            val collection2 = ChanceCollection(uuid = UUID.randomUUID().toString(), name = "Col 2")
            val play1 =
                Play(
                    uuid = UUID.randomUUID().toString(),
                    epoch = 1000L,
                    turnIndex = 0,
                    explodeIndex = 0,
                    scoreAdjustment = 0,
                    score = 5,
                    elementUuid = element.uuid,
                    collectionUuid = collection1.uuid,
                )
            val play2 =
                Play(
                    uuid = UUID.randomUUID().toString(),
                    epoch = 1000L,
                    turnIndex = 0,
                    explodeIndex = 0,
                    scoreAdjustment = 0,
                    score = 6,
                    elementUuid = element.uuid,
                    collectionUuid = collection2.uuid,
                )
            val play3 =
                Play(
                    uuid = UUID.randomUUID().toString(),
                    epoch = 2000L,
                    turnIndex = 0,
                    explodeIndex = 0,
                    scoreAdjustment = 0,
                    score = 7,
                    elementUuid = element.uuid,
                    collectionUuid = collection2.uuid,
                )
            val play4 =
                Play(
                    uuid = UUID.randomUUID().toString(),
                    epoch = 1000L,
                    turnIndex = 1,
                    explodeIndex = 0,
                    scoreAdjustment = 0,
                    score = 8,
                    elementUuid = element.uuid,
                    collectionUuid = null,
                )

            setRepository.store(set)
            setRepository.store(element)
            collectionRepository.store(collection1)
            collectionRepository.store(collection2)
            playRepository.store(play1)
            playRepository.store(play2)
            playRepository.store(play3)
            playRepository.store(play4)
            advanceUntilIdle()

            assertEquals(Result.success(Unit), collectionRepository.delete(collection1))
            advanceUntilIdle()

            val remainingCollections = collectionRepository.getCollections().first().getOrThrow()
            val remainingPlays = playRepository.getPlays().first().getOrThrow()
            assertEquals(listOf(collection2), remainingCollections)
            assertEquals(listOf(play3), remainingPlays)
        }

    @Test
    fun deleteAllSetsCascadesToCollectionsAndPlays() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val db = TestDatabase.createInMemory()
            val mockContext = mockk<Context>(relaxed = true)
            val mockStore = mockk<RepositoryStateStore>(relaxed = true)

            val setRepository = SqlDelightSetRepository(mockContext, db, mockStore, testDispatcher)
            val collectionRepository = SqlDelightCollectionRepository(db, testDispatcher)
            val playRepository = SqlDelightPlayRepository(db, testDispatcher)

            val set1 = ChanceSet(uuid = UUID.randomUUID().toString(), title = "Set 1")
            val set2 = ChanceSet(uuid = UUID.randomUUID().toString(), title = "Set 2")

            val element1 =
                Element(
                    uuid = UUID.randomUUID().toString(),
                    setUuid = set1.uuid,
                    value = 1,
                    valueOverride = 0,
                )
            val element2 =
                Element(
                    uuid = UUID.randomUUID().toString(),
                    setUuid = set2.uuid,
                    value = 2,
                    valueOverride = 0,
                )

            val collection1 = ChanceCollection(uuid = UUID.randomUUID().toString(), name = "Col 1")
            val collection2 = ChanceCollection(uuid = UUID.randomUUID().toString(), name = "Col 2")

            val play1 =
                Play(
                    uuid = UUID.randomUUID().toString(),
                    epoch = 1000L,
                    turnIndex = 0,
                    explodeIndex = 0,
                    scoreAdjustment = 0,
                    score = 5,
                    elementUuid = element1.uuid,
                    collectionUuid = collection1.uuid,
                )
            val play2 =
                Play(
                    uuid = UUID.randomUUID().toString(),
                    epoch = 2000L,
                    turnIndex = 0,
                    explodeIndex = 0,
                    scoreAdjustment = 0,
                    score = 6,
                    elementUuid = element2.uuid,
                    collectionUuid = collection2.uuid,
                )

            setRepository.store(set1)
            setRepository.store(set2)
            setRepository.store(element1)
            setRepository.store(element2)
            collectionRepository.store(collection1)
            collectionRepository.store(collection2)
            playRepository.store(play1)
            playRepository.store(play2)
            advanceUntilIdle()

            val initialSets = setRepository.getSets().first().getOrThrow()
            val initialCollections = collectionRepository.getCollections().first().getOrThrow()
            val initialPlays = playRepository.getPlays().first().getOrThrow()
            assertEquals(2, initialSets.size)
            assertEquals(2, initialCollections.size)
            assertEquals(2, initialPlays.size)

            setRepository.delete(set1)
            advanceUntilIdle()

            val afterFirstDeleteSets = setRepository.getSets().first().getOrThrow()
            val afterFirstDeleteCollections = collectionRepository.getCollections().first().getOrThrow()
            val afterFirstDeletePlays = playRepository.getPlays().first().getOrThrow()
            assertEquals(1, afterFirstDeleteSets.size)
            assertEquals(2, afterFirstDeleteCollections.size)
            assertEquals(1, afterFirstDeletePlays.size)

            setRepository.delete(set2)
            advanceUntilIdle()

            val finalSets = setRepository.getSets().first().getOrThrow()
            val finalCollections = collectionRepository.getCollections().first().getOrThrow()
            val finalPlays = playRepository.getPlays().first().getOrThrow()
            assertTrue(finalSets.isEmpty())
            assertTrue(finalCollections.isEmpty())
            assertTrue(finalPlays.isEmpty())
        }

    @Test
    fun deleteAllSetsEmptiesEntireDatabase() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val db = TestDatabase.createInMemory()
            val mockContext = mockk<Context>(relaxed = true)
            val components = RepositoryFactory.buildSqlDelight(mockContext, testDispatcher, database = db)

            val set = populateTestDatabase(components)
            components.setRepository.delete(set)
            advanceUntilIdle()

            assertDatabaseEmpty(components, db, set.uuid)
        }

    private suspend fun TestScope.populateTestDatabase(components: ChanceRepository): ChanceSet {
        val set = ChanceSet(uuid = UUID.randomUUID().toString(), title = "Set 1")
        val image = Image(uuid = UUID.randomUUID().toString(), svg = "<svg/>")
        val element =
            Element(
                uuid = UUID.randomUUID().toString(),
                setUuid = set.uuid,
                value = 1,
                imageUuid = image.uuid,
                valueOverride = 0,
            )
        val collection = ChanceCollection(uuid = UUID.randomUUID().toString(), name = "Col 1")
        val play =
            Play(
                uuid = UUID.randomUUID().toString(),
                epoch = 1000L,
                turnIndex = 0,
                explodeIndex = 0,
                scoreAdjustment = 0,
                score = 5,
                elementUuid = element.uuid,
                collectionUuid = collection.uuid,
            )

        components.setRepository.store(set)
        components.imageRepository.store(image)
        components.setRepository.store(element)
        components.collectionRepository.store(collection)
        components.playRepository.store(play)
        advanceUntilIdle()
        return set
    }

    private suspend fun assertDatabaseEmpty(
        components: ChanceRepository,
        db: ChanceDatabase,
        setUuid: String,
    ) {
        assertTrue(
            components.setRepository
                .getSets()
                .first()
                .getOrThrow()
                .isEmpty(),
        )
        assertTrue(
            components.setRepository
                .getElements(setUuid)
                .first()
                .getOrThrow()
                .isEmpty(),
        )
        assertTrue(
            components.collectionRepository
                .getCollections()
                .first()
                .getOrThrow()
                .isEmpty(),
        )
        assertTrue(
            components.playRepository
                .getPlays()
                .first()
                .getOrThrow()
                .isEmpty(),
        )
        assertTrue(
            db.imageQueries
                .getAllImages()
                .executeAsList()
                .isEmpty(),
        )
        assertTrue(
            db.elementQueries
                .getAllElements()
                .executeAsList()
                .isEmpty(),
        )
        assertTrue(
            db.collectionSetQueries
                .getAllCollectionSets()
                .executeAsList()
                .isEmpty(),
        )
        assertTrue(
            db.lockedQueries
                .getLocked()
                .executeAsList()
                .isEmpty(),
        )
    }

    @Suppress("LongMethod", "MaxLineLength")
    @Test
    fun deletingAllSetsPreventsReimportOnRestart() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val db = TestDatabase.createInMemory()
            val mockContext = mockk<Context>(relaxed = true)
            val store = SqlRepositoryStateStore(db, testDispatcher)
            val components = RepositoryFactory.buildSqlDelight(mockContext, testDispatcher, database = db)

            val set = populateTestDatabase(components)
            store.restoreRepositoryState(
                RepositoryStateSnapshot(
                    settings = null,
                    sets = listOf(set),
                    collections = emptyList(),
                    elements = emptyList(),
                    images = emptyList(),
                    lockedPlays = emptyList(),
                    plays = emptyList(),
                    collectionSets = emptyList(),
                ),
            )
            advanceUntilIdle()

            components.setRepository.delete(set)
            advanceUntilIdle()
            assertTrue(
                components.setRepository
                    .getSets()
                    .first()
                    .getOrThrow()
                    .isEmpty(),
            )

            val importer = RepositoryStateImporter(store)
            val assetManager = mockk<AssetManager>(relaxed = true)
            every { mockContext.assets } returns assetManager
            every { assetManager.open("sql-repository-state.json") } returns
                """{"version": 1, "settings": null, "sets": [{"uuid": "dummy", "title": "Dummy", "selected": false, "turns": 1, "explode": false, "displayIndex": 0}], "collections": [], "elements": [], "images": [], "locked": [], "plays": [], "collectionSets": []}"""
                    .trimIndent()
                    .byteInputStream()

            importer.importIfEmpty(mockContext, "sql-repository-state.json", "error")
            advanceUntilIdle()

            assertTrue(
                components.setRepository
                    .getSets()
                    .first()
                    .getOrThrow()
                    .isEmpty(),
            )
        }

    @Test
    fun deletingAllSetsPersistsEmptyStateOnRestart() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val db = TestDatabase.createInMemory()
            val mockContext = mockk<Context>(relaxed = true)
            val components = RepositoryFactory.buildSqlDelight(mockContext, testDispatcher, database = db)

            val set = populateTestDatabase(components)
            advanceUntilIdle()

            components.setRepository.delete(set)
            advanceUntilIdle()
            assertTrue(
                components.setRepository
                    .getSets()
                    .first()
                    .getOrThrow()
                    .isEmpty(),
            )

            val restartedComponents = RepositoryFactory.buildSqlDelight(mockContext, testDispatcher, database = db)
            RepositoryStateImporter(restartedComponents.repositoryStateStore).importIfEmpty(
                mockContext,
                "sql-repository-state.json",
                AppErrors.Log.LOAD_SQL_STATE_FAILED.toString(),
            )
            advanceUntilIdle()

            assertTrue(
                restartedComponents.setRepository
                    .getSets()
                    .first()
                    .getOrThrow()
                    .isEmpty(),
            )
        }

    @Test
    fun deletingAllSetsWithImagesFlowDoesNotReappear() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val db = TestDatabase.createInMemory()
            val mockContext = mockk<Context>(relaxed = true)
            val components = RepositoryFactory.buildSqlDelight(mockContext, testDispatcher, database = db)

            val set = populateTestDatabase(components)
            advanceUntilIdle()

            val setsBeforeDelete =
                components.setRepository
                    .getSetsWithImages()
                    .first()
                    .getOrThrow()
            assertEquals(1, setsBeforeDelete.size)
            assertEquals(1, setsBeforeDelete[0].images.size)

            components.setRepository.delete(set)
            advanceUntilIdle()

            val setsAfterDelete =
                components.setRepository
                    .getSetsWithImages()
                    .first()
                    .getOrThrow()
            assertTrue(setsAfterDelete.isEmpty())
        }

    @Test
    fun deletingMultipleSetsOneByOneLeavesEmptyDatabase() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val db = TestDatabase.createInMemory()
            val mockContext = mockk<Context>(relaxed = true)
            val components = RepositoryFactory.buildSqlDelight(mockContext, testDispatcher, database = db)

            val set1 = ChanceSet(uuid = UUID.randomUUID().toString(), title = "Set 1")
            val set2 = ChanceSet(uuid = UUID.randomUUID().toString(), title = "Set 2")
            val set3 = ChanceSet(uuid = UUID.randomUUID().toString(), title = "Set 3")

            components.setRepository.store(set1)
            components.setRepository.store(set2)
            components.setRepository.store(set3)
            advanceUntilIdle()

            assertEquals(
                3,
                components.setRepository
                    .getSets()
                    .first()
                    .getOrThrow()
                    .size,
            )

            components.setRepository.delete(set1)
            advanceUntilIdle()
            assertEquals(
                2,
                components.setRepository
                    .getSets()
                    .first()
                    .getOrThrow()
                    .size,
            )

            components.setRepository.delete(set2)
            advanceUntilIdle()
            assertEquals(
                1,
                components.setRepository
                    .getSets()
                    .first()
                    .getOrThrow()
                    .size,
            )

            components.setRepository.delete(set3)
            advanceUntilIdle()
            assertTrue(
                components.setRepository
                    .getSets()
                    .first()
                    .getOrThrow()
                    .isEmpty(),
            )
        }

    @Test
    fun deletingOneSetRemovesOnlyItsImages() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val db = TestDatabase.createInMemory()
            val mockContext = mockk<Context>(relaxed = true)
            val components = RepositoryFactory.buildSqlDelight(mockContext, testDispatcher, database = db)

            val set1 = ChanceSet(uuid = UUID.randomUUID().toString(), title = "Set 1")
            val set2 = ChanceSet(uuid = UUID.randomUUID().toString(), title = "Set 2")
            val image1 = Image(uuid = UUID.randomUUID().toString(), svg = "<svg id='1'/>")
            val image2 = Image(uuid = UUID.randomUUID().toString(), svg = "<svg id='2'/>")
            val element1 =
                Element(
                    uuid = UUID.randomUUID().toString(),
                    setUuid = set1.uuid,
                    value = 1,
                    imageUuid = image1.uuid,
                    valueOverride = 0,
                )
            val element2 =
                Element(
                    uuid = UUID.randomUUID().toString(),
                    setUuid = set2.uuid,
                    value = 2,
                    imageUuid = image2.uuid,
                    valueOverride = 0,
                )

            components.setRepository.store(set1)
            components.setRepository.store(set2)
            components.imageRepository.store(image1)
            components.imageRepository.store(image2)
            components.setRepository.store(element1)
            components.setRepository.store(element2)
            advanceUntilIdle()

            components.setRepository.delete(set1)
            advanceUntilIdle()

            assertEquals(
                "only the deleted set's image should be removed",
                listOf(image2.uuid),
                db.imageQueries
                    .getAllImages()
                    .executeAsList()
                    .map { it.uuid },
            )
            val setsAfterDelete =
                components.setRepository
                    .getSetsWithImages()
                    .first()
                    .getOrThrow()
            assertEquals(1, setsAfterDelete.size)
            assertEquals(listOf(image2.uuid), setsAfterDelete.single().images.map { it.uuid })
        }

    @Test
    fun staleReorderAfterDeleteDoesNotResurrectSet() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val db = TestDatabase.createInMemory()
            val mockContext = mockk<Context>(relaxed = true)
            val components = RepositoryFactory.buildSqlDelight(mockContext, testDispatcher, database = db)

            val set1 = ChanceSet(uuid = UUID.randomUUID().toString(), title = "Set 1", displayIndex = 0)
            val set2 = ChanceSet(uuid = UUID.randomUUID().toString(), title = "Set 2", displayIndex = 1)

            components.setRepository.store(set1)
            components.setRepository.store(set2)
            advanceUntilIdle()

            val staleSnapshot =
                components.setRepository
                    .getSets()
                    .first()
                    .getOrThrow()
            assertEquals(2, staleSnapshot.size)

            components.setRepository.delete(set1)
            advanceUntilIdle()
            assertEquals(
                1,
                components.setRepository
                    .getSets()
                    .first()
                    .getOrThrow()
                    .size,
            )

            components.setRepository.updateSetPositions(staleSnapshot)
            advanceUntilIdle()

            val setsAfterStaleReorder =
                components.setRepository
                    .getSets()
                    .first()
                    .getOrThrow()
            assertEquals("a stale reorder must not resurrect a deleted set", 1, setsAfterStaleReorder.size)
            assertEquals(set2.uuid, setsAfterStaleReorder.single().uuid)
        }

    @Test
    fun savingCollectionLeavesUnrelatedCollectionSetsUnchanged() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val db = TestDatabase.createInMemory()
            val mockContext = mockk<Context>(relaxed = true)

            val setRepository = SqlDelightSetRepository(mockContext, db, mockk(relaxed = true), testDispatcher)
            val collectionRepository = SqlDelightCollectionRepository(db, testDispatcher)

            val set1 = ChanceSet(uuid = UUID.randomUUID().toString(), title = "Set 1")
            val set2 = ChanceSet(uuid = UUID.randomUUID().toString(), title = "Set 2")
            setRepository.store(set1)
            setRepository.store(set2)

            val collection1 = ChanceCollection(uuid = UUID.randomUUID().toString(), name = "Col 1")
            val collection2 = ChanceCollection(uuid = UUID.randomUUID().toString(), name = "Col 2")
            collectionRepository.store(collection1)
            collectionRepository.store(collection2)

            val col2Set2 =
                CollectionSet(
                    collectionUuid = collection2.uuid,
                    setUuid = set2.uuid,
                    instances = 1,
                )
            collectionRepository.store(col2Set2)
            advanceUntilIdle()

            val col1Set1 =
                CollectionSet(
                    collectionUuid = collection1.uuid,
                    setUuid = set1.uuid,
                    instances = 1,
                )
            collectionRepository.store(collection1, listOf(col1Set1))
            advanceUntilIdle()

            val allCollectionSets = collectionRepository.getCollectionSets().first().getOrThrow()
            assertTrue(allCollectionSets.contains(col1Set1))
            assertTrue(allCollectionSets.contains(col2Set2))
            assertEquals(2, allCollectionSets.size)
        }

    @Test
    fun cloningSetShiftsOnlyLaterSetDisplayIndices() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val db = TestDatabase.createInMemory()
            val mockContext = mockk<Context>(relaxed = true)
            val mockStore = mockk<RepositoryStateStore>(relaxed = true)
            val setRepository = SqlDelightSetRepository(mockContext, db, mockStore, testDispatcher)
            val sets =
                listOf(
                    ChanceSet(uuid = UUID.randomUUID().toString(), title = "Set 0", displayIndex = 0),
                    ChanceSet(uuid = UUID.randomUUID().toString(), title = "Set 1", displayIndex = 1),
                    ChanceSet(uuid = UUID.randomUUID().toString(), title = "Set 2", displayIndex = 2),
                )

            sets.forEach { setRepository.store(it) }
            advanceUntilIdle()

            assertEquals(Result.success(Unit), setRepository.clone(sets[1]))
            advanceUntilIdle()

            val clonedSets = setRepository.getSets().first().getOrThrow()
            assertEquals(listOf(0, 1, 2, 3), clonedSets.map { it.displayIndex })
            assertEquals(0, clonedSets.single { it.uuid == sets[0].uuid }.displayIndex)
            assertEquals(1, clonedSets.single { it.uuid == sets[1].uuid }.displayIndex)
            assertEquals(3, clonedSets.single { it.uuid == sets[2].uuid }.displayIndex)
            assertEquals(2, clonedSets.single { it.uuid !in sets.map(ChanceSet::uuid) }.displayIndex)
        }

    @Test
    fun cloningCollectionLeavesUnrelatedCollectionSetsUnchanged() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val db = TestDatabase.createInMemory()
            val mockContext = mockk<Context>(relaxed = true)

            val setRepository = SqlDelightSetRepository(mockContext, db, mockk(relaxed = true), testDispatcher)
            val collectionRepository = SqlDelightCollectionRepository(db, testDispatcher)

            val set1 = ChanceSet(uuid = UUID.randomUUID().toString(), title = "Set 1")
            val set2 = ChanceSet(uuid = UUID.randomUUID().toString(), title = "Set 2")
            setRepository.store(set1)
            setRepository.store(set2)

            val collection1 = ChanceCollection(uuid = UUID.randomUUID().toString(), name = "Col 1", displayIndex = 0)
            val collection2 = ChanceCollection(uuid = UUID.randomUUID().toString(), name = "Col 2", displayIndex = 1)
            collectionRepository.store(collection1)
            collectionRepository.store(collection2)

            val col2Set2 =
                CollectionSet(
                    collectionUuid = collection2.uuid,
                    setUuid = set2.uuid,
                    instances = 1,
                )
            collectionRepository.store(col2Set2)
            advanceUntilIdle()

            val col1Set1 =
                CollectionSet(
                    collectionUuid = collection1.uuid,
                    setUuid = set1.uuid,
                    instances = 1,
                )
            collectionRepository.store(collection1, listOf(col1Set1))
            advanceUntilIdle()

            collectionRepository.clone(collection1)
            advanceUntilIdle()

            val clonedCollections = collectionRepository.getCollections().first().getOrThrow()
            assertEquals(listOf(0, 1, 2), clonedCollections.map { it.displayIndex })
            assertEquals(0, clonedCollections.single { it.uuid == collection1.uuid }.displayIndex)
            assertEquals(2, clonedCollections.single { it.uuid == collection2.uuid }.displayIndex)
            assertEquals(1, clonedCollections.single { it.uuid != collection1.uuid && it.uuid != collection2.uuid }.displayIndex)

            val allCollectionSets = collectionRepository.getCollectionSets().first().getOrThrow()
            assertTrue(allCollectionSets.contains(col1Set1))
            assertTrue(allCollectionSets.contains(col2Set2))
            assertEquals(3, allCollectionSets.size)
        }

    @Test
    fun measure10000PlaysQueryAndMappingCost() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val db = TestDatabase.createInMemory()
            val mockContext = mockk<Context>(relaxed = true)
            val components = RepositoryFactory.buildSqlDelight(mockContext, testDispatcher, database = db)

            val set = ChanceSet(uuid = UUID.randomUUID().toString(), title = "Set 1")
            val element =
                Element(
                    uuid = UUID.randomUUID().toString(),
                    setUuid = set.uuid,
                    value = 1,
                    valueOverride = 0,
                )
            components.setRepository.store(set)
            components.setRepository.store(element)
            advanceUntilIdle()

            val startTimeInsert = System.currentTimeMillis()
            for (i in 0 until 10000) {
                val play =
                    Play(
                        uuid = UUID.randomUUID().toString(),
                        epoch = 1000L + i,
                        turnIndex = 0,
                        explodeIndex = 0,
                        scoreAdjustment = 0,
                        score = i,
                        elementUuid = element.uuid,
                        collectionUuid = null,
                    )
                components.playRepository.store(play)
            }
            advanceUntilIdle()
            val insertDuration = System.currentTimeMillis() - startTimeInsert
            println("Insert 10000 plays duration: ${insertDuration}ms")

            val startTimeQuery = System.currentTimeMillis()
            val playsResult = components.playRepository.getPlays().first()
            val queryDuration = System.currentTimeMillis() - startTimeQuery
            println("Query and map 10000 plays duration: ${queryDuration}ms")

            assertTrue(playsResult.isSuccess)
            assertEquals(10000, playsResult.getOrThrow().size)
        }

    @Test
    fun failedBatchLeavesNoPartialCollectionRoll() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val db = TestDatabase.createInMemory()
            val mockContext = mockk<Context>(relaxed = true)
            val components = RepositoryFactory.buildSqlDelight(mockContext, testDispatcher, database = db)

            val set = ChanceSet(uuid = UUID.randomUUID().toString(), title = "Set 1")
            val element =
                Element(
                    uuid = UUID.randomUUID().toString(),
                    setUuid = set.uuid,
                    value = 1,
                    valueOverride = 0,
                )
            components.setRepository.store(set)
            components.setRepository.store(element)
            advanceUntilIdle()

            val validPlay =
                Play(
                    uuid = UUID.randomUUID().toString(),
                    epoch = 1000L,
                    turnIndex = 0,
                    explodeIndex = 0,
                    scoreAdjustment = 0,
                    score = 1,
                    elementUuid = element.uuid,
                    collectionUuid = null,
                )
            val invalidPlay =
                Play(
                    uuid = "invalid-uuid",
                    epoch = 1001L,
                    turnIndex = 0,
                    explodeIndex = 0,
                    scoreAdjustment = 0,
                    score = 1,
                    elementUuid = element.uuid,
                    collectionUuid = null,
                )

            val result = components.playRepository.store(listOf(validPlay, invalidPlay))
            assertTrue(result.isFailure)

            val playsResult = components.playRepository.getPlays().first()
            assertTrue(playsResult.isSuccess)
            assertTrue(playsResult.getOrThrow().isEmpty())
        }

    @Test
    fun batchRetentionEnforcedWhenCrossingLimit() =
        runTest {
            val testDispatcher = StandardTestDispatcher(testScheduler)
            val db = TestDatabase.createInMemory()
            val mockContext = mockk<Context>(relaxed = true)
            val components = RepositoryFactory.buildSqlDelight(mockContext, testDispatcher, database = db)

            val set = ChanceSet(uuid = UUID.randomUUID().toString(), title = "Set 1")
            val element =
                Element(
                    uuid = UUID.randomUUID().toString(),
                    setUuid = set.uuid,
                    value = 1,
                    valueOverride = 0,
                )
            components.setRepository.store(set)
            components.setRepository.store(element)
            advanceUntilIdle()

            val totalPlays = RepositoryStateSnapshot.MAX_PLAYS + 5
            val plays =
                (0 until totalPlays).map { i ->
                    Play(
                        uuid = UUID.randomUUID().toString(),
                        epoch = 1000L + i,
                        turnIndex = 0,
                        explodeIndex = 0,
                        scoreAdjustment = 0,
                        score = i,
                        elementUuid = element.uuid,
                        collectionUuid = null,
                    )
                }

            val result = components.playRepository.store(plays)
            assertTrue(result.isSuccess)

            val playsResult = components.playRepository.getPlays().first()
            assertTrue(playsResult.isSuccess)
            assertEquals(RepositoryStateSnapshot.MAX_PLAYS, playsResult.getOrThrow().size)
        }
}
