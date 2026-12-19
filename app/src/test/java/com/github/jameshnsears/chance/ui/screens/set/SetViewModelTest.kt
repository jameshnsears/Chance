package com.github.jameshnsears.chance.ui.screens.set

import android.content.Context
import com.github.jameshnsears.chance.data.importexport.ImportExportService
import com.github.jameshnsears.chance.data.repository.RepositoryFactory
import com.github.jameshnsears.chance.data.repository.TestDatabase
import com.github.jameshnsears.chance.domain.error.toChanceError
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.ChanceSetWithImages
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.model.Image
import com.github.jameshnsears.chance.domain.model.Play
import com.github.jameshnsears.chance.domain.model.PlaySelectionData
import com.github.jameshnsears.chance.domain.model.Settings
import com.github.jameshnsears.chance.domain.repository.ImageRepository
import com.github.jameshnsears.chance.domain.repository.PlayRepository
import com.github.jameshnsears.chance.domain.repository.SetRepository
import com.github.jameshnsears.chance.domain.repository.SettingsRepository
import com.github.jameshnsears.chance.testing.MainDispatcherRule
import com.github.jameshnsears.chance.ui.common.AsyncState
import com.github.jameshnsears.chance.ui.screens.play.PlayViewModel
import com.github.jameshnsears.chance.ui.screens.play.settings.PlaySettingsViewModel
import com.github.jameshnsears.chance.ui.screens.set.edit.SetEditState
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert
import org.junit.Rule
import org.junit.Test
import java.util.UUID
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SetViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val importExportService = mockk<ImportExportService>(relaxed = true)
    private val settingsRepository = mockk<SettingsRepository>(relaxed = true)
    private val imageRepository = mockk<ImageRepository>(relaxed = true)

    @Test
    fun addSetPublishesToStateFlow() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = SetViewModel(repository(), importExportService, settingsRepository, imageRepository)

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            viewModel.onAddSetClicked("D8", 2)
            advanceUntilIdle()

            val state = assertIs<AsyncState.Success<List<ChanceSetWithImages>>>(viewModel.uiState.value)
            Assert.assertEquals(1, state.data.size)
            Assert.assertEquals("D8", state.data[0].chanceSet.title)
        }

    @Test
    fun addSetReloadsTheSetListAfterSaving() =
        runTest(mainDispatcherRule.testDispatcher) {
            val repository = mockk<SetRepository>(relaxed = true)
            val addedSet =
                ChanceSetWithImages(
                    chanceSet = ChanceSet(uuid = "added-set", title = "D8"),
                    images = emptyList(),
                    elements = emptyList(),
                )
            var queryCount = 0
            every { repository.getSetsWithImages() } answers {
                queryCount += 1
                flowOf(Result.success(if (queryCount == 1) emptyList() else listOf(addedSet)))
            }
            coEvery { repository.store(any<ChanceSet>(), any()) } returns Result.success(Unit)

            val viewModel = SetViewModel(repository, importExportService, settingsRepository, imageRepository)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }
            advanceUntilIdle()

            viewModel.onAddSetClicked("D8", 2)
            advanceUntilIdle()

            val state = assertIs<AsyncState.Success<List<ChanceSetWithImages>>>(viewModel.uiState.value)
            Assert.assertEquals(listOf(addedSet), state.data)
            Assert.assertEquals(2, queryCount)
        }

    @Test
    fun addNewSetIsPlacedAtTopAndShiftsExistingSets() =
        runTest(mainDispatcherRule.testDispatcher) {
            val repository = repository()
            repository.store(ChanceSet(uuid = "11111111-1111-1111-1111-111111111111", title = "First Set", displayIndex = 0))
            repository.store(ChanceSet(uuid = "22222222-2222-2222-2222-222222222222", title = "Second Set", displayIndex = 1))

            val viewModel = SetViewModel(repository, importExportService, settingsRepository, imageRepository)

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }
            advanceUntilIdle()

            viewModel.onAddSetClicked("Third Set", 2)
            advanceUntilIdle()

            val state = assertIs<AsyncState.Success<List<ChanceSetWithImages>>>(viewModel.uiState.value)
            Assert.assertEquals(3, state.data.size)
            Assert.assertEquals("Third Set", state.data[0].chanceSet.title)
            Assert.assertEquals(0, state.data[0].chanceSet.displayIndex)
            Assert.assertEquals("First Set", state.data[1].chanceSet.title)
            Assert.assertEquals(1, state.data[1].chanceSet.displayIndex)
            Assert.assertEquals("Second Set", state.data[2].chanceSet.title)
            Assert.assertEquals(2, state.data[2].chanceSet.displayIndex)
        }

    @Test
    fun addSetUpdatesAddedCount() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = SetViewModel(repository(), importExportService, settingsRepository, imageRepository)

            viewModel.onAddSetClicked("D8", 2)
            advanceUntilIdle()

            Assert.assertEquals(1, viewModel.setAddedCount.value)
            Assert.assertNotNull(viewModel.setAddedUuid.value)
        }

    @Test
    fun cloneSetStoresClonedSetAndElements() =
        runTest(mainDispatcherRule.testDispatcher) {
            val repository = repository()
            val set = ChanceSet(uuid = "11111111-1111-1111-1111-111111111111", title = "D6", turns = 3)
            val element = Element(uuid = "22222222-2222-2222-2222-222222222222", setUuid = set.uuid, value = 1, valueOverride = 1)
            repository.store(set)
            repository.store(element)

            val viewModel = SetViewModel(repository, importExportService, settingsRepository, imageRepository)

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }
            advanceUntilIdle()

            val stateWithImages = assertIs<AsyncState.Success<List<ChanceSetWithImages>>>(viewModel.uiState.value)
            viewModel.onCloneSetClicked(stateWithImages.data.single().chanceSet)
            advanceUntilIdle()

            val state = assertIs<AsyncState.Success<List<ChanceSetWithImages>>>(viewModel.uiState.value)
            Assert.assertEquals(2, state.data.size)
            Assert.assertTrue(
                state.data[1]
                    .chanceSet.title
                    .matches(Regex("^D6 \\d{2}:\\d{2}:\\d{2}\\.\\d{2}$")),
            )
            Assert.assertEquals(3, state.data[1].chanceSet.turns)
            val clonedSetUuid = state.data[1].chanceSet.uuid
            val elementsResult = repository.getElements(clonedSetUuid).first()
            val elements = elementsResult.getOrThrow()
            Assert.assertEquals(1, elements.size)
            Assert.assertEquals(1, elements[0].value)
        }

    @Test
    fun cloneSetUpdatesClonedCount() =
        runTest(mainDispatcherRule.testDispatcher) {
            val repository = repository()
            val set = ChanceSet(uuid = "11111111-1111-1111-1111-111111111111", title = "D6")
            repository.store(set)

            val viewModel = SetViewModel(repository, importExportService, settingsRepository, imageRepository)

            viewModel.onCloneSetClicked(set)
            advanceUntilIdle()

            Assert.assertEquals(1, viewModel.setClonedCount.value)
        }

    @Test
    fun rapidAddClicksStoreOnlyOnceWhileSaving() =
        runTest(mainDispatcherRule.testDispatcher) {
            val repository = mockk<SetRepository>(relaxed = true)
            every { repository.getSetsWithImages() } returns flowOf(Result.success(emptyList()))
            val storeStarted = CompletableDeferred<Unit>()
            val releaseStore = CompletableDeferred<Unit>()
            coEvery { repository.store(any<ChanceSet>(), any()) } coAnswers {
                storeStarted.complete(Unit)
                releaseStore.await()
                Result.success(Unit)
            }

            val viewModel = SetViewModel(repository, importExportService, settingsRepository, imageRepository)
            viewModel.onAddSetClicked("D8", 2)
            storeStarted.await()

            Assert.assertTrue(viewModel.isSaving.value)
            viewModel.onAddSetClicked("D8", 1)
            releaseStore.complete(Unit)
            advanceUntilIdle()

            coVerify(exactly = 1) { repository.store(any<ChanceSet>(), any()) }
            Assert.assertFalse(viewModel.isSaving.value)
        }

    @Test
    fun blankTitleIsNotStored() =
        runTest(mainDispatcherRule.testDispatcher) {
            val viewModel = SetViewModel(repository(), importExportService, settingsRepository, imageRepository)

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            viewModel.onAddSetClicked("   ", 2)
            advanceUntilIdle()

            val state = assertIs<AsyncState.Success<List<ChanceSetWithImages>>>(viewModel.uiState.value)
            Assert.assertEquals(0, state.data.size)
        }

    @Test
    fun deleteSetRemovesIt() =
        runTest(mainDispatcherRule.testDispatcher) {
            val repository = repository()
            repository.store(
                ChanceSet(uuid = "11111111-1111-1111-1111-111111111111", title = "D6"),
            )
            val viewModel = SetViewModel(repository, importExportService, settingsRepository, imageRepository)

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }
            advanceUntilIdle()

            val stateWithImages = assertIs<AsyncState.Success<List<ChanceSetWithImages>>>(viewModel.uiState.value)
            viewModel.onDeleteSetClicked(stateWithImages.data.single().chanceSet)
            advanceUntilIdle()

            val state = assertIs<AsyncState.Success<List<ChanceSetWithImages>>>(viewModel.uiState.value)
            Assert.assertEquals(0, state.data.size)
        }

    @Test
    fun deleteAllSetsWithImagesRemovesThemAll() =
        runTest(mainDispatcherRule.testDispatcher) {
            val repository = repository()
            val set1 = ChanceSet(uuid = "11111111-1111-1111-1111-111111111111", title = "D6")
            val set2 = ChanceSet(uuid = "22222222-2222-2222-2222-222222222222", title = "D8")
            repository.store(set1)
            repository.store(set2)

            val viewModel = SetViewModel(repository, importExportService, settingsRepository, imageRepository)

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }
            advanceUntilIdle()

            val state1 = assertIs<AsyncState.Success<List<ChanceSetWithImages>>>(viewModel.uiState.value)
            Assert.assertEquals(2, state1.data.size)

            viewModel.onDeleteSetClicked(state1.data[0].chanceSet)
            advanceUntilIdle()

            val state2 = assertIs<AsyncState.Success<List<ChanceSetWithImages>>>(viewModel.uiState.value)
            Assert.assertEquals(1, state2.data.size)

            viewModel.onDeleteSetClicked(state2.data[0].chanceSet)
            advanceUntilIdle()

            val state3 = assertIs<AsyncState.Success<List<ChanceSetWithImages>>>(viewModel.uiState.value)
            Assert.assertEquals(0, state3.data.size)
        }

    @Test
    fun getSetsErrorPublishesErrorToStateFlow() =
        runTest(mainDispatcherRule.testDispatcher) {
            val repository = mockk<SetRepository>(relaxed = true)
            val exception = Exception("getSets failure")
            every { repository.getSetsWithImages() } returns
                flowOf(
                    Result.failure(
                        com.github.jameshnsears.chance.domain.error
                            .ChanceErrorException(exception.toChanceError()),
                    ),
                )

            val viewModel = SetViewModel(repository, importExportService, settingsRepository, imageRepository)

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }
            advanceUntilIdle()

            val state = assertIs<AsyncState.Error>(viewModel.uiState.value)
            Assert.assertEquals(exception, state.error.throwable)
        }

    @Test
    fun addSetErrorSetsActionError() =
        runTest(mainDispatcherRule.testDispatcher) {
            val repository = mockk<SetRepository>(relaxed = true)
            every { repository.getSetsWithImages() } returns flowOf(Result.success(emptyList()))
            val exception = Exception("store failure")
            coEvery { repository.store(any<ChanceSet>(), any()) } returns
                Result.failure(
                    com.github.jameshnsears.chance.domain.error
                        .ChanceErrorException(exception.toChanceError()),
                )

            val viewModel = SetViewModel(repository, importExportService, settingsRepository, imageRepository)
            val uiEvents = mutableListOf<SetViewModel.SetsUiEvent>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiEvents.collect { event ->
                    uiEvents.add(event)
                }
            }

            viewModel.onAddSetClicked("D8", 2)
            advanceUntilIdle()

            val errorEvent = assertIs<SetViewModel.SetsUiEvent.Error>(uiEvents.first())
            Assert.assertEquals(exception, errorEvent.error.throwable)
        }

    @Test
    fun updateSetErrorSetsActionError() =
        runTest(mainDispatcherRule.testDispatcher) {
            val repository = mockk<SetRepository>(relaxed = true)
            val set = ChanceSet(uuid = "11111111-1111-1111-1111-111111111111", title = "D6")
            every { repository.getSetsWithImages() } returns flowOf(Result.success(listOf(ChanceSetWithImages(set, emptyList()))))
            every { repository.getElements(any<String>()) } returns flowOf(Result.success(emptyList()))
            val exception = Exception("update store failure")
            coEvery { repository.store(any<ChanceSet>(), any()) } returns
                Result.failure(
                    com.github.jameshnsears.chance.domain.error
                        .ChanceErrorException(exception.toChanceError()),
                )

            val viewModel = SetViewModel(repository, importExportService, settingsRepository, imageRepository)
            val uiEvents = mutableListOf<SetViewModel.SetsUiEvent>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiEvents.collect { event ->
                    uiEvents.add(event)
                }
            }

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }
            advanceUntilIdle()

            val state = assertIs<AsyncState.Success<List<ChanceSetWithImages>>>(viewModel.uiState.value)
            viewModel.onUpdateSetClicked(state.data.single().chanceSet)
            advanceUntilIdle()

            val errorEvent = assertIs<SetViewModel.SetsUiEvent.Error>(uiEvents.first())
            Assert.assertEquals(exception, errorEvent.error.throwable)
        }

    @Test
    fun deleteSetErrorSetsActionError() =
        runTest(mainDispatcherRule.testDispatcher) {
            val repository = mockk<SetRepository>(relaxed = true)
            val set = ChanceSet(uuid = "11111111-1111-1111-1111-111111111111", title = "D6")
            every { repository.getSetsWithImages() } returns flowOf(Result.success(listOf(ChanceSetWithImages(set, emptyList()))))
            val exception = Exception("delete failure")
            coEvery { repository.delete(any<ChanceSet>()) } returns
                Result.failure(
                    com.github.jameshnsears.chance.domain.error
                        .ChanceErrorException(exception.toChanceError()),
                )

            val viewModel = SetViewModel(repository, importExportService, settingsRepository, imageRepository)
            val uiEvents = mutableListOf<SetViewModel.SetsUiEvent>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiEvents.collect { event ->
                    uiEvents.add(event)
                }
            }

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }
            advanceUntilIdle()

            val state = assertIs<AsyncState.Success<List<ChanceSetWithImages>>>(viewModel.uiState.value)
            viewModel.onDeleteSetClicked(state.data.single().chanceSet)
            advanceUntilIdle()

            val errorEvent = assertIs<SetViewModel.SetsUiEvent.Error>(uiEvents.first())
            Assert.assertEquals(exception, errorEvent.error.throwable)
        }

    @Test
    fun addSetCreatesElementsAndAllowsRollAndEditRoundTrip() =
        runTest(mainDispatcherRule.testDispatcher) {
            val db = TestDatabase.createInMemory()
            val factory =
                RepositoryFactory.buildSqlDelight(
                    mockk<Context>(relaxed = true),
                    mainDispatcherRule.testDispatcher,
                    database = db,
                )
            val setRepo = factory.setRepository
            val playRepo = factory.playRepository

            val viewModel = SetViewModel(setRepo, importExportService, factory.settingsRepository, factory.imageRepository)
            val playViewModel = PlayViewModel(playRepo, setRepo, factory.collectionRepository, factory.settingsRepository)

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                playViewModel.uiState.collect {}
            }
            advanceUntilIdle()

            viewModel.onAddSetClicked("D6", 6)
            advanceUntilIdle()

            val sets = assertIs<AsyncState.Success<List<ChanceSetWithImages>>>(viewModel.uiState.value).data
            Assert.assertEquals(1, sets.size)
            val createdSet = sets[0].chanceSet
            Assert.assertEquals("D6", createdSet.title)
            Assert.assertEquals(1, createdSet.turns)

            val elementsResult = setRepo.getElements(createdSet.uuid).first()
            val elements = elementsResult.getOrThrow()
            Assert.assertEquals(6, elements.size)

            setRepo.store(createdSet.copy(selected = true))
            advanceUntilIdle()
            playViewModel.onAddPlayClicked()
            advanceUntilIdle()
            val plays = assertIs<AsyncState.Success<List<Play>>>(playViewModel.uiState.value).data
            Assert.assertEquals(1, plays.size)

            val updatedSet = createdSet.copy(title = "Super D6", turns = 8, selected = true)
            viewModel.onUpdateSetClicked(updatedSet)
            advanceUntilIdle()

            val updatedSets = assertIs<AsyncState.Success<List<ChanceSetWithImages>>>(viewModel.uiState.value).data
            Assert.assertEquals("Super D6", updatedSets[0].chanceSet.title)

            val updatedElementsResult = setRepo.getElements(createdSet.uuid).first()
            val updatedElements = updatedElementsResult.getOrThrow()
            Assert.assertEquals(8, updatedElements.size)

            playViewModel.onAllPlaysClicked()
            advanceUntilIdle()

            playViewModel.onAddPlayClicked()
            advanceUntilIdle()
            val playsAfterEdit = assertIs<AsyncState.Success<List<Play>>>(playViewModel.uiState.value).data
            Assert.assertEquals(8, playsAfterEdit.size)
        }

    @Test
    fun editSetPersistsValueOverrideDescriptionAndImage() =
        runTest(mainDispatcherRule.testDispatcher) {
            val chanceRepo =
                RepositoryFactory.buildSqlDelight(
                    mockk<Context>(relaxed = true),
                    mainDispatcherRule.testDispatcher,
                    database = TestDatabase.createInMemory(),
                )
            val repository = chanceRepo.setRepository
            val imageRepository = chanceRepo.imageRepository

            val imageUuid = "11111111-1111-1111-1111-111111111111"
            imageRepository.store(Image(uuid = imageUuid, svg = "<svg></svg>"))

            val viewModel = SetViewModel(repository, importExportService, settingsRepository, imageRepository)

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }
            advanceUntilIdle()

            viewModel.onAddSetClicked("D6", 2)
            advanceUntilIdle()

            val sets = assertIs<AsyncState.Success<List<ChanceSetWithImages>>>(viewModel.uiState.value).data
            val createdSet = sets[0].chanceSet

            val elementsResult = repository.getElements(createdSet.uuid).first()
            val elements = elementsResult.getOrThrow()
            Assert.assertEquals(2, elements.size)

            val updatedElements =
                elements.mapIndexed { index, element ->
                    if (index == 0) {
                        element.copy(
                            valueOverride = 42,
                            description = "Custom Description",
                            imageUuid = imageUuid,
                        )
                    } else {
                        element
                    }
                }

            viewModel.onUpdateSetClicked(createdSet, updatedElements)
            advanceUntilIdle()

            val reloadedResult = repository.getElements(createdSet.uuid).first()
            val reloadedElements = reloadedResult.getOrThrow()
            Assert.assertEquals(42, reloadedElements[0].valueOverride)
            Assert.assertEquals("Custom Description", reloadedElements[0].description)
            Assert.assertEquals(imageUuid, reloadedElements[0].imageUuid)
        }

    @Test
    fun updateSetDiscardOptionDoesNotRemoveElements() =
        runTest(mainDispatcherRule.testDispatcher) {
            val chanceRepo =
                RepositoryFactory.buildSqlDelight(
                    mockk<Context>(relaxed = true),
                    mainDispatcherRule.testDispatcher,
                    database = TestDatabase.createInMemory(),
                )
            val repository = chanceRepo.setRepository

            val viewModel = SetViewModel(repository, importExportService, settingsRepository, chanceRepo.imageRepository)

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }
            advanceUntilIdle()

            viewModel.onAddSetClicked("D6", 6)
            advanceUntilIdle()

            val sets = assertIs<AsyncState.Success<List<ChanceSetWithImages>>>(viewModel.uiState.value).data
            val createdSet = sets[0].chanceSet.copy(turns = 2, discard = true)

            val elementsResult = repository.getElements(createdSet.uuid).first()
            val elements = elementsResult.getOrThrow()
            Assert.assertEquals(6, elements.size)

            viewModel.onUpdateSetClicked(createdSet, elements)
            advanceUntilIdle()

            val reloadedSets = assertIs<AsyncState.Success<List<ChanceSetWithImages>>>(viewModel.uiState.value).data
            Assert.assertTrue(reloadedSets[0].chanceSet.discard)
            Assert.assertEquals(2, reloadedSets[0].chanceSet.turns)

            val reloadedElementsResult = repository.getElements(createdSet.uuid).first()
            val reloadedElements = reloadedElementsResult.getOrThrow()
            Assert.assertEquals(6, reloadedElements.size)
        }

    @Test
    fun persistReorderUpdatesRepositorySetPositions() =
        runTest(mainDispatcherRule.testDispatcher) {
            val repository = repository()
            val set1 = ChanceSet(uuid = "11111111-1111-1111-1111-111111111111", title = "D6", displayIndex = 0)
            val set2 = ChanceSet(uuid = "22222222-2222-2222-2222-222222222222", title = "D8", displayIndex = 1)
            repository.store(set1)
            repository.store(set2)

            val viewModel = SetViewModel(repository, importExportService, settingsRepository, imageRepository)

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }
            advanceUntilIdle()

            viewModel.onPersistReorder(listOf(set2, set1))
            advanceUntilIdle()

            val setsResult = repository.getSets().first()
            val sets = setsResult.getOrThrow()
            Assert.assertEquals(set2.uuid, sets[0].uuid)
            Assert.assertEquals(set1.uuid, sets[1].uuid)
        }

    @Test
    fun loadElementsForSetSuccess() =
        runTest(mainDispatcherRule.testDispatcher) {
            val repository = mockk<SetRepository>(relaxed = true)
            val elements = listOf(Element(uuid = "e1", setUuid = "s1", value = 1, valueOverride = 1))
            every { repository.getElements("s1") } returns flowOf(Result.success(elements))

            val viewModel = SetViewModel(repository, importExportService, settingsRepository, imageRepository)
            val result = viewModel.loadElementsForSet("s1")

            val successResult = result.getOrThrow()
            Assert.assertEquals(elements, successResult)
            Assert.assertEquals(elements, viewModel.selectedSetElements)
        }

    @Test
    fun loadElementsForSetTracksDiscardedElementsForSelectedSet() =
        runTest(mainDispatcherRule.testDispatcher) {
            val setRepository = mockk<SetRepository>(relaxed = true)
            val playRepository = mockk<PlayRepository>(relaxed = true)
            val elements =
                listOf(
                    Element(uuid = "e1", setUuid = "s1", value = 1, valueOverride = 1),
                    Element(uuid = "e2", setUuid = "s1", value = 2, valueOverride = 2),
                )
            every { setRepository.getElements("s1") } returns flowOf(Result.success(elements))
            coEvery { playRepository.getPlaySelectionData() } returns
                Result.success(
                    PlaySelectionData(
                        elements = elements + Element(uuid = "e3", setUuid = "s2", value = 1, valueOverride = 1),
                        discardedElementUuids = setOf("e1", "e3"),
                    ),
                )

            val viewModel =
                SetViewModel(
                    setRepository,
                    importExportService,
                    settingsRepository,
                    imageRepository,
                    playRepository,
                )

            viewModel.loadElementsForSet("s1")

            Assert.assertEquals(setOf("e1"), viewModel.selectedDiscardedElementUuids)
        }

    @Test
    fun automaticRestoreIsNotOverwrittenByInFlightDiscardRefresh() =
        runTest(mainDispatcherRule.testDispatcher) {
            val setUuid = "s1"
            val elements =
                listOf(
                    Element(uuid = "e1", setUuid = setUuid, value = 1, valueOverride = 1),
                    Element(uuid = "e2", setUuid = setUuid, value = 2, valueOverride = 2),
                )
            val setRepository = mockk<SetRepository>(relaxed = true)
            every { setRepository.getElements(setUuid) } returns flowOf(Result.success(elements))
            val playRepository = mockk<PlayRepository>()
            val plays = MutableSharedFlow<Result<List<Play>>>(replay = 1)
            every { playRepository.getPlays() } returns plays
            val selectionReadStarted = CompletableDeferred<Unit>()
            val releaseSelectionRead = CompletableDeferred<Result<PlaySelectionData>>()
            var blockSelectionRead = false
            coEvery { playRepository.getPlaySelectionData() } coAnswers {
                if (blockSelectionRead) {
                    selectionReadStarted.complete(Unit)
                    releaseSelectionRead.await()
                } else {
                    Result.success(PlaySelectionData(elements = elements, discardedElementUuids = setOf("e1")))
                }
            }

            val viewModel =
                SetViewModel(
                    setRepository,
                    importExportService,
                    settingsRepository,
                    imageRepository,
                    playRepository,
                )
            advanceUntilIdle()
            viewModel.loadElementsForSet(setUuid)
            Assert.assertEquals(setOf("e1"), viewModel.selectedDiscardedElementUuids)

            blockSelectionRead = true
            val newPlays =
                listOf(
                    Play(
                        uuid = "play-1",
                        epoch = 1,
                        turnIndex = 0,
                        explodeIndex = 0,
                        scoreAdjustment = 0,
                        score = 1,
                        discarded = 2,
                        elementUuid = "e2",
                    ),
                )
            plays.emit(Result.success(newPlays))
            runCurrent()
            selectionReadStarted.await()

            viewModel.onSetAutomaticallyRestored(setUuid)
            releaseSelectionRead.complete(
                Result.success(PlaySelectionData(elements = elements, discardedElementUuids = setOf("e2"))),
            )
            advanceUntilIdle()

            Assert.assertTrue(viewModel.selectedDiscardedElementUuids.isEmpty())
            Assert.assertEquals(
                elements.size,
                SetEditState(
                    ChanceSet(uuid = setUuid, title = "Set", turns = elements.size),
                    elements,
                    viewModel.selectedDiscardedElementUuids,
                ).availableElementCount,
            )
        }

    @Test
    fun loadElementsForSetErrorEmitsUiEvent() =
        runTest(mainDispatcherRule.testDispatcher) {
            val repository = mockk<SetRepository>(relaxed = true)
            val exception = Exception("getElements failure")
            every { repository.getElements("s1") } returns
                flowOf(
                    Result.failure(
                        com.github.jameshnsears.chance.domain.error
                            .ChanceErrorException(exception.toChanceError()),
                    ),
                )

            val viewModel = SetViewModel(repository, importExportService, settingsRepository, imageRepository)
            val uiEvents = mutableListOf<SetViewModel.SetsUiEvent>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiEvents.collect { event ->
                    uiEvents.add(event)
                }
            }

            val result = viewModel.loadElementsForSet("s1")
            advanceUntilIdle()

            assertTrue(result.isFailure)
            Assert.assertTrue(viewModel.selectedSetElements.isEmpty())
            val errorEvent = assertIs<SetViewModel.SetsUiEvent.Error>(uiEvents.first())
            Assert.assertEquals(exception, errorEvent.error.throwable)
        }

    @Test
    fun onUpdateSetClickedGetElementsErrorEmitsUiEvent() =
        runTest(mainDispatcherRule.testDispatcher) {
            val repository = mockk<SetRepository>(relaxed = true)
            val set = ChanceSet(uuid = "s1", title = "D6")
            val exception = Exception("getElements failure")
            every { repository.getElements("s1") } returns
                flowOf(
                    Result.failure(
                        com.github.jameshnsears.chance.domain.error
                            .ChanceErrorException(exception.toChanceError()),
                    ),
                )

            val viewModel = SetViewModel(repository, importExportService, settingsRepository, imageRepository)
            val uiEvents = mutableListOf<SetViewModel.SetsUiEvent>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiEvents.collect { event ->
                    uiEvents.add(event)
                }
            }

            viewModel.onUpdateSetClicked(set, elements = null)
            advanceUntilIdle()

            val errorEvent = assertIs<SetViewModel.SetsUiEvent.Error>(uiEvents.first())
            Assert.assertEquals(exception, errorEvent.error.throwable)
            coVerify(exactly = 0) { repository.store(any(), any()) }
        }

    @Test
    fun restoringSetMakesPreviouslyDiscardedElementsAvailable() =
        runTest(mainDispatcherRule.testDispatcher) {
            val factory =
                RepositoryFactory.buildSqlDelight(
                    mockk<Context>(relaxed = true),
                    mainDispatcherRule.testDispatcher,
                    database = TestDatabase.createInMemory(),
                )
            val setUuid = "11111111-1111-1111-1111-111111111111"
            val elements =
                (1..3).map { index ->
                    Element(
                        uuid = UUID.randomUUID().toString(),
                        setUuid = setUuid,
                        value = index,
                        valueOverride = index,
                    )
                }
            factory.setRepository.store(ChanceSet(uuid = setUuid, title = "D6", turns = 3, discard = true))
            elements.forEach { factory.setRepository.store(it) }
            factory.playRepository.store(
                elements.mapIndexed { index, element ->
                    Play(
                        uuid = UUID.randomUUID().toString(),
                        epoch = 1,
                        turnIndex = index,
                        explodeIndex = 0,
                        scoreAdjustment = 0,
                        score = element.valueOverride,
                        discarded = 1,
                        elementUuid = element.uuid,
                    )
                },
            )
            val viewModel =
                SetViewModel(
                    factory.setRepository,
                    importExportService,
                    factory.settingsRepository,
                    factory.imageRepository,
                    factory.playRepository,
                )

            viewModel.loadElementsForSet(setUuid)
            Assert.assertEquals(elements.map { it.uuid }.toSet(), viewModel.selectedDiscardedElementUuids)

            viewModel.onRestoreSetClicked(setUuid)
            advanceUntilIdle()

            Assert.assertTrue(viewModel.selectedDiscardedElementUuids.isEmpty())
            Assert.assertEquals(
                elements.size,
                SetEditState(
                    ChanceSet(uuid = setUuid, title = "D6", turns = 3, discard = true),
                    elements,
                    viewModel.selectedDiscardedElementUuids,
                ).availableElementCount,
            )
            Assert.assertTrue(
                factory.playRepository
                    .getPlaySelectionData()
                    .getOrThrow()
                    .discardedElementUuids
                    .isEmpty(),
            )
            Assert.assertTrue(
                factory.playRepository
                    .getPlays()
                    .first()
                    .getOrThrow()
                    .all { it.discarded == -1 },
            )
        }

    @Test
    fun setEditStatePreservesDuplicateElementValues() {
        val set = ChanceSet(uuid = "s1", title = "Set", turns = 2)
        val initialElements =
            listOf(
                Element(uuid = "e1", setUuid = "s1", value = 1, valueOverride = 1, description = "First 1"),
                Element(uuid = "e2", setUuid = "s1", value = 1, valueOverride = 2, description = "Second 1"),
            )
        val editState = SetEditState(set, initialElements)
        val resultingElements = editState.toElements()

        Assert.assertEquals(2, resultingElements.size)
        Assert.assertEquals("e1", resultingElements[0].uuid)
        Assert.assertEquals("First 1", resultingElements[0].description)
        Assert.assertEquals("e2", resultingElements[1].uuid)
        Assert.assertEquals("Second 1", resultingElements[1].description)
    }

    @Test
    fun setEditStateProvidesUniqueCurrentElementScoreValuesForExplodeRule() {
        val set = ChanceSet(uuid = "s1", title = "Set", turns = 3, explodeValue = 0)
        val initialElements =
            listOf(
                Element(uuid = "e1", setUuid = "s1", value = 1, valueOverride = 4),
                Element(uuid = "e2", setUuid = "s1", value = 2, valueOverride = -2),
                Element(uuid = "e3", setUuid = "s1", value = 3, valueOverride = 4),
            )
        val editState = SetEditState(set, initialElements)

        Assert.assertEquals("4", editState.explodeValue)
        Assert.assertEquals(listOf(-2, 4), editState.elementScoreValues)
        Assert.assertEquals(
            "-2",
            SetEditState(set.copy(explodeValue = -2), initialElements).explodeValue,
        )

        editState.elementStates[1].valueOverride = "7"
        Assert.assertEquals(listOf(4, 7), editState.elementScoreValues)
    }

    @Test
    fun setEditStateAvailableElementCountExcludesDiscardedElements() {
        val set = ChanceSet(uuid = "s1", title = "Set", turns = 4, discard = true)
        val initialElements =
            listOf(
                Element(uuid = "e1", setUuid = "s1", value = 1, valueOverride = 1),
                Element(uuid = "e2", setUuid = "s1", value = 2, valueOverride = 2),
                Element(uuid = "e3", setUuid = "s1", value = 3, valueOverride = 3),
                Element(uuid = "e4", setUuid = "s1", value = 4, valueOverride = 4),
            )
        val editState =
            SetEditState(
                set,
                initialElements,
                discardedElementUuids = setOf("e1", "e3"),
            )

        Assert.assertEquals(2, editState.availableElementCount)
        Assert.assertFalse(editState.isTurnsValid)

        editState.turns = "2"
        Assert.assertTrue(editState.isTurnsValid)
    }

    @Test
    fun setEditStateTreatsFullyDiscardedRecycledSetAsAutomaticallyRestored() {
        val set = ChanceSet(uuid = "s1", title = "Set", turns = 3, discard = true, recycle = true)
        val initialElements =
            (1..3).map { value ->
                Element(uuid = "e$value", setUuid = "s1", value = value, valueOverride = value)
            }

        val fullyDiscardedState =
            SetEditState(
                set,
                initialElements,
                discardedElementUuids = setOf("e1", "e2", "e3"),
            )

        Assert.assertEquals(3, fullyDiscardedState.availableElementCount)
        Assert.assertTrue(fullyDiscardedState.isTurnsValid)
        Assert.assertFalse(fullyDiscardedState.isSetDecommissioned)

        val partiallyDiscardedState =
            SetEditState(
                set,
                initialElements,
                discardedElementUuids = setOf("e1"),
            )

        Assert.assertEquals(2, partiallyDiscardedState.availableElementCount)
    }

    @Test
    fun setEditStateRestoreUpdatesAvailableElementCount() {
        val set = ChanceSet(uuid = "s1", title = "Set", turns = 3, discard = true)
        val initialElements =
            listOf(
                Element(uuid = "e1", setUuid = "s1", value = 1, valueOverride = 1),
                Element(uuid = "e2", setUuid = "s1", value = 2, valueOverride = 2),
                Element(uuid = "e3", setUuid = "s1", value = 3, valueOverride = 3),
            )
        val editState =
            SetEditState(
                set,
                initialElements,
                discardedElementUuids = setOf("e1", "e2"),
            )

        Assert.assertEquals(1, editState.availableElementCount)

        editState.restoreDiscardedElements()

        Assert.assertEquals(3, editState.availableElementCount)
        Assert.assertTrue(editState.discardedElementUuids.isEmpty())
    }

    @Test
    fun setEditStateDecommissionedSetUsesZeroTurns() {
        val set = ChanceSet(uuid = "s1", title = "Set", turns = 3, discard = true, recycle = false)
        val initialElements =
            listOf(
                Element(uuid = "e1", setUuid = "s1", value = 1, valueOverride = 1),
                Element(uuid = "e2", setUuid = "s1", value = 2, valueOverride = 2),
            )
        val editState =
            SetEditState(
                set,
                initialElements,
                discardedElementUuids = setOf("e1", "e2"),
            )

        Assert.assertEquals(0, editState.availableElementCount)
        Assert.assertTrue(editState.isSetDecommissioned)
        Assert.assertEquals("0", editState.turns)
        Assert.assertTrue(editState.isTurnsValid)

        editState.restoreDiscardedElements()

        Assert.assertEquals("3", editState.turns)
        Assert.assertEquals(2, editState.availableElementCount)
        Assert.assertFalse(editState.isSetDecommissioned)
    }

    @Test
    fun setEditStateCanSaveIsFalseWhenUnchanged() {
        val set = ChanceSet(uuid = "s1", title = "Set", turns = 2)
        val initialElements =
            listOf(
                Element(uuid = "e1", setUuid = "s1", value = 1, valueOverride = 1),
                Element(uuid = "e2", setUuid = "s1", value = 2, valueOverride = 2),
            )
        val editState = SetEditState(set, initialElements)
        Assert.assertFalse(editState.canSave(false))
    }

    @Test
    fun setEditStateCanSaveIsFalseForDefaultSet() {
        val set = ChanceSet(uuid = "s1", title = "Set", turns = 6)
        val initialElements =
            (1..6).map { i ->
                Element(uuid = "e$i", setUuid = "s1", value = i, valueOverride = i)
            }
        val editState = SetEditState(set, initialElements)
        Assert.assertFalse(editState.canSave(false))
    }

    @Test
    fun setEditStateCannotSaveWithInvalidScoreModifier() {
        val set = ChanceSet(uuid = "s1", title = "Set", turns = 2)
        val initialElements =
            (1..2).map { i ->
                Element(uuid = "e$i", setUuid = "s1", value = i, valueOverride = i)
            }
        val editState = SetEditState(set, initialElements)

        editState.modifyScoreValue = ""
        Assert.assertFalse(editState.canSave(false))

        editState.modifyScoreValue = "-"
        Assert.assertFalse(editState.canSave(false))

        editState.modifyScoreValue = "1001"
        Assert.assertFalse(editState.canSave(false))

        editState.modifyScoreValue = "5"
        Assert.assertTrue(editState.canSave(false))
    }

    private fun repository(): SetRepository =
        RepositoryFactory
            .buildSqlDelight(
                mockk<Context>(relaxed = true),
                mainDispatcherRule.testDispatcher,
                database = TestDatabase.createInMemory(),
            ).setRepository

    @Test
    fun onUpdateSettingPreservesHistory() =
        runTest(mainDispatcherRule.testDispatcher) {
            val db = TestDatabase.createInMemory()
            val factory =
                RepositoryFactory.buildSqlDelight(
                    mockk<Context>(relaxed = true),
                    mainDispatcherRule.testDispatcher,
                    database = db,
                )
            factory.settingsRepository.store(Settings(history = true, resize = 1.25f))

            val viewModel = SetViewModel(factory.setRepository, importExportService, factory.settingsRepository, factory.imageRepository)

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.settingsState.collect {}
            }
            advanceUntilIdle()

            val stateBefore = assertIs<AsyncState.Success<Settings?>>(viewModel.settingsState.value)
            Assert.assertEquals(true, stateBefore.data?.history)

            viewModel.onUpdateSetting { it.copy(resize = 3.0f) }
            advanceUntilIdle()

            val settingsAfter =
                factory.settingsRepository
                    .getSettings()
                    .first()
                    .getOrThrow()
            Assert.assertEquals(true, settingsAfter?.history)
            Assert.assertEquals(3.0f, settingsAfter?.resize)
        }

    @Test
    fun externalSettingChangesPreservedAcrossSubsequentUpdates() =
        runTest(mainDispatcherRule.testDispatcher) {
            val db = TestDatabase.createInMemory()
            val factory =
                RepositoryFactory.buildSqlDelight(
                    mockk<Context>(relaxed = true),
                    mainDispatcherRule.testDispatcher,
                    database = db,
                )
            factory.settingsRepository.store(Settings(history = false, resize = 1.0f))

            val setViewModel = SetViewModel(factory.setRepository, importExportService, factory.settingsRepository, factory.imageRepository)
            val playSettingsViewModel = PlaySettingsViewModel(factory.settingsRepository)

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                setViewModel.settingsState.collect {}
            }
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                playSettingsViewModel.uiState.collect {}
            }
            advanceUntilIdle()

            setViewModel.onUpdateSetting { it.copy(resize = 2.0f) }
            advanceUntilIdle()

            val settings1 =
                factory.settingsRepository
                    .getSettings()
                    .first()
                    .getOrThrow()
            Assert.assertEquals(2.0f, settings1?.resize)
            Assert.assertEquals(false, settings1?.history)

            playSettingsViewModel.onUpdateSetting { it.copy(history = true) }
            advanceUntilIdle()

            val settings2 =
                factory.settingsRepository
                    .getSettings()
                    .first()
                    .getOrThrow()
            Assert.assertEquals(true, settings2?.history)

            setViewModel.onUpdateSetting { it.copy(resize = 3.0f) }
            advanceUntilIdle()

            val settings3 =
                factory.settingsRepository
                    .getSettings()
                    .first()
                    .getOrThrow()
            Assert.assertEquals(3.0f, settings3?.resize)
            Assert.assertEquals(true, settings3?.history)
        }
}
