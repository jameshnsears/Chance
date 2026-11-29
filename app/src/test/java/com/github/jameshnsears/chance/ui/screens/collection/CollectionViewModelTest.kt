package com.github.jameshnsears.chance.ui.screens.collection

import android.content.Context
import com.github.jameshnsears.chance.data.repository.RepositoryFactory
import com.github.jameshnsears.chance.data.repository.TestDatabase
import com.github.jameshnsears.chance.domain.error.toChanceError
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.CollectionSet
import com.github.jameshnsears.chance.domain.repository.CollectionRepository
import com.github.jameshnsears.chance.domain.repository.SetRepository
import com.github.jameshnsears.chance.testing.MainDispatcherRule
import com.github.jameshnsears.chance.ui.common.AsyncState
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertIs

@OptIn(ExperimentalCoroutinesApi::class)
class CollectionViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun cloneCollectionStoresClonedCollectionAndCollectionSets() =
        runTest(mainDispatcherRule.testDispatcher) {
            val components =
                RepositoryFactory.buildSqlDelight(
                    mockk<Context>(relaxed = true),
                    mainDispatcherRule.testDispatcher,
                    database = TestDatabase.createInMemory(),
                )
            val collectionRepo = components.collectionRepository
            val setRepo = components.setRepository

            val set = ChanceSet(uuid = "11111111-1111-1111-1111-111111111111", title = "D6")
            setRepo.store(set)

            val collection =
                ChanceCollection(uuid = "22222222-2222-2222-2222-222222222222", name = "Favorites")
            collectionRepo.store(collection)

            val collectionSet =
                CollectionSet(collectionUuid = collection.uuid, instances = 1, setUuid = set.uuid)
            collectionRepo.store(collectionSet)

            val viewModel = CollectionViewModel(collectionRepo, setRepo)

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }
            advanceUntilIdle()

            val state =
                assertIs<AsyncState.Success<List<ChanceCollection>>>(viewModel.uiState.value)
            viewModel.onCloneCollectionClicked(state.data.single())
            advanceUntilIdle()

            val updatedState =
                assertIs<AsyncState.Success<List<ChanceCollection>>>(viewModel.uiState.value)
            Assert.assertEquals(2, updatedState.data.size)
            Assert.assertTrue(updatedState.data[1].name.matches(Regex("^Favorites \\d{2}:\\d{2}:\\d{2}\\.\\d{2}$")))

            val clonedCollectionUuid = updatedState.data[1].uuid
            val collectionSetsResult = collectionRepo.getCollectionSets().first()
            val collectionSets =
                collectionSetsResult.getOrThrow()
            Assert.assertEquals(2, collectionSets.size)
            Assert.assertTrue(collectionSets.any { it.collectionUuid == clonedCollectionUuid && it.setUuid == set.uuid })
        }

    @Test
    fun addCollectionStoresCollectionAndCollectionSetsSuccessfully() =
        runTest(mainDispatcherRule.testDispatcher) {
            val components =
                RepositoryFactory.buildSqlDelight(
                    mockk<Context>(relaxed = true),
                    mainDispatcherRule.testDispatcher,
                    database = TestDatabase.createInMemory(),
                )
            val collectionRepo = components.collectionRepository
            val setRepo = components.setRepository

            val set = ChanceSet(uuid = "11111111-1111-1111-1111-111111111111", title = "D6")
            setRepo.store(set)

            val viewModel = CollectionViewModel(collectionRepo, setRepo)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }
            advanceUntilIdle()

            viewModel.onAddCollectionClicked(
                name = "New Collection",
                notes = "Test notes",
                setInstances = mapOf(set.uuid to 2),
            )
            advanceUntilIdle()

            Assert.assertEquals(1, viewModel.collectionAddedCount.value)
            val collections = collectionRepo.getCollections().first().getOrThrow()
            Assert.assertEquals(1, collections.size)
            Assert.assertEquals("New Collection", collections.single().name)
            Assert.assertEquals("Test notes", collections.single().notes)
            Assert.assertEquals(collections.single().uuid, viewModel.collectionAddedUuid.value)

            val collectionSets = collectionRepo.getCollectionSets().first().getOrThrow()
            Assert.assertEquals(1, collectionSets.size)
            Assert.assertEquals(collections.single().uuid, collectionSets.single().collectionUuid)
            Assert.assertEquals(2, collectionSets.single().instances)
            Assert.assertEquals(set.uuid, collectionSets.single().setUuid)
        }

    @Test
    fun addCollectionPlacesItAtTopAndShiftsExistingCollections() =
        runTest(mainDispatcherRule.testDispatcher) {
            val components =
                RepositoryFactory.buildSqlDelight(
                    mockk<Context>(relaxed = true),
                    mainDispatcherRule.testDispatcher,
                    database = TestDatabase.createInMemory(),
                )
            val collectionRepo = components.collectionRepository
            val setRepo = components.setRepository
            val set = ChanceSet(uuid = "11111111-1111-1111-1111-111111111111", title = "D6")
            val first = ChanceCollection(uuid = "22222222-2222-2222-2222-222222222222", name = "First", displayIndex = 0)
            val second = ChanceCollection(uuid = "33333333-3333-3333-3333-333333333333", name = "Second", displayIndex = 1)
            setRepo.store(set)
            collectionRepo.store(first)
            collectionRepo.store(second)

            val viewModel = CollectionViewModel(collectionRepo, setRepo)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }
            advanceUntilIdle()

            viewModel.onAddCollectionClicked(
                name = "New Collection",
                notes = null,
                setInstances = mapOf(set.uuid to 1),
            )
            advanceUntilIdle()

            val collections = collectionRepo.getCollections().first().getOrThrow()
            Assert.assertEquals(listOf("New Collection", "First", "Second"), collections.map { it.name })
            Assert.assertEquals(listOf(0, 1, 2), collections.map { it.displayIndex })
        }

    @Test
    fun updateCollectionFailsWhenStoreFails() =
        runTest(mainDispatcherRule.testDispatcher) {
            val collectionRepo = mockk<CollectionRepository>(relaxed = true)
            val setRepo = mockk<SetRepository>(relaxed = true)

            val collection = ChanceCollection(uuid = "22222222-2222-2222-2222-222222222222", name = "Favorites")
            val error = Exception("Database error").toChanceError()

            coEvery { collectionRepo.store(any<ChanceCollection>(), any<List<CollectionSet>>()) } returns
                Result.failure(
                    com.github.jameshnsears.chance.domain.error
                        .ChanceErrorException(error),
                )

            val viewModel = CollectionViewModel(collectionRepo, setRepo)
            val uiEvents = mutableListOf<CollectionViewModel.CollectionsUiEvent>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiEvents.collect { event ->
                    uiEvents.add(event)
                }
            }
            advanceUntilIdle()

            viewModel.onUpdateCollectionClicked(
                collection = collection,
                name = "Updated Favorites",
                notes = null,
                setInstances = mapOf("11111111-1111-1111-1111-111111111111" to 1),
            )
            advanceUntilIdle()

            val errorEvent = assertIs<CollectionViewModel.CollectionsUiEvent.Error>(uiEvents.last())
            Assert.assertEquals(error, errorEvent.error)
        }

    @Test
    fun errorIsDeliveredOnReturnWhenOperationFailsWhileRouteInactive() =
        runTest(mainDispatcherRule.testDispatcher) {
            val collectionRepo = mockk<CollectionRepository>(relaxed = true)
            val setRepo = mockk<SetRepository>(relaxed = true)

            val collection = ChanceCollection(uuid = "22222222-2222-2222-2222-222222222222", name = "Favorites")
            val error = Exception("Database error").toChanceError()
            coEvery { collectionRepo.store(any<ChanceCollection>(), any<List<CollectionSet>>()) } returns
                Result.failure(
                    com.github.jameshnsears.chance.domain.error
                        .ChanceErrorException(error),
                )

            val viewModel = CollectionViewModel(collectionRepo, setRepo)

            viewModel.onUpdateCollectionClicked(
                collection = collection,
                name = "Updated Favorites",
                notes = null,
                setInstances = mapOf("11111111-1111-1111-1111-111111111111" to 1),
            )
            advanceUntilIdle()

            val uiEvents = mutableListOf<CollectionViewModel.CollectionsUiEvent>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiEvents.collect { event ->
                    uiEvents.add(event)
                }
            }
            advanceUntilIdle()

            val errorEvent = assertIs<CollectionViewModel.CollectionsUiEvent.Error>(uiEvents.last())
            Assert.assertEquals(error, errorEvent.error)
        }

    @Test
    fun addCollectionFiltersOutNonPositiveSetInstances() =
        runTest(mainDispatcherRule.testDispatcher) {
            val components =
                RepositoryFactory.buildSqlDelight(
                    mockk<Context>(relaxed = true),
                    mainDispatcherRule.testDispatcher,
                    database = TestDatabase.createInMemory(),
                )
            val collectionRepo = components.collectionRepository
            val setRepo = components.setRepository

            val set1 = ChanceSet(uuid = "11111111-1111-1111-1111-111111111111", title = "D6")
            val set2 = ChanceSet(uuid = "22222222-2222-2222-2222-222222222222", title = "D20")
            val set3 = ChanceSet(uuid = "33333333-3333-3333-3333-333333333333", title = "D100")
            setRepo.store(set1)
            setRepo.store(set2)
            setRepo.store(set3)

            val viewModel = CollectionViewModel(collectionRepo, setRepo)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }
            advanceUntilIdle()

            viewModel.onAddCollectionClicked(
                name = "Filtered Collection",
                notes = null,
                setInstances =
                    mapOf(
                        set1.uuid to 2,
                        set2.uuid to 0,
                        set3.uuid to -1,
                    ),
            )
            advanceUntilIdle()

            val collectionSets = collectionRepo.getCollectionSets().first().getOrThrow()
            Assert.assertEquals(1, collectionSets.size)
            Assert.assertEquals(set1.uuid, collectionSets.single().setUuid)
            Assert.assertEquals(2, collectionSets.single().instances)
        }

    @Test
    fun updateCollectionWithEmptyMapClearsMemberships() =
        runTest(mainDispatcherRule.testDispatcher) {
            val components =
                RepositoryFactory.buildSqlDelight(
                    mockk<Context>(relaxed = true),
                    mainDispatcherRule.testDispatcher,
                    database = TestDatabase.createInMemory(),
                )
            val collectionRepo = components.collectionRepository
            val setRepo = components.setRepository

            val set = ChanceSet(uuid = "11111111-1111-1111-1111-111111111111", title = "D6")
            setRepo.store(set)

            val collection = ChanceCollection(uuid = "22222222-2222-2222-2222-222222222222", name = "Favorites")
            collectionRepo.store(collection)
            collectionRepo.store(CollectionSet(collectionUuid = collection.uuid, instances = 2, setUuid = set.uuid))

            val viewModel = CollectionViewModel(collectionRepo, setRepo)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }
            advanceUntilIdle()

            val initialSets = collectionRepo.getCollectionSets().first().getOrThrow()
            Assert.assertEquals(1, initialSets.size)

            viewModel.onUpdateCollectionClicked(
                collection = collection,
                name = "Favorites Updated",
                notes = null,
                setInstances = emptyMap(),
            )
            advanceUntilIdle()

            Assert.assertEquals(1, viewModel.collectionUpdatedCount.value)
            val updatedSets = collectionRepo.getCollectionSets().first().getOrThrow()
            Assert.assertTrue(updatedSets.isEmpty())
        }
}
