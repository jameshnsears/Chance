package com.github.jameshnsears.chance.ui.screens.play

import android.content.Context
import com.github.jameshnsears.chance.data.importexport.ImportExportService
import com.github.jameshnsears.chance.data.repository.ChanceRepository
import com.github.jameshnsears.chance.data.repository.RepositoryFactory
import com.github.jameshnsears.chance.data.repository.TestDatabase
import com.github.jameshnsears.chance.domain.error.ChanceError
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.CollectionSet
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.model.LockedPlay
import com.github.jameshnsears.chance.domain.model.Play
import com.github.jameshnsears.chance.domain.model.PlaySelectionData
import com.github.jameshnsears.chance.domain.model.Settings
import com.github.jameshnsears.chance.domain.repository.CollectionRepository
import com.github.jameshnsears.chance.domain.repository.PlayRepository
import com.github.jameshnsears.chance.domain.repository.SetRepository
import com.github.jameshnsears.chance.domain.repository.SettingsRepository
import com.github.jameshnsears.chance.testing.MainDispatcherRule
import com.github.jameshnsears.chance.testing.TimberRule
import com.github.jameshnsears.chance.ui.common.AsyncState
import com.github.jameshnsears.chance.ui.screens.set.SetViewModel
import com.github.jameshnsears.chance.ui.screens.set.edit.SetEditState
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.UUID
import kotlin.test.assertIs

@OptIn(ExperimentalCoroutinesApi::class)
class PlayViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val timberRule = TimberRule()

    private val collectionRepository = mockk<CollectionRepository>(relaxed = true)
    private val settingsRepository =
        mockk<SettingsRepository>(relaxed = true).apply {
            every { getSettings() } returns flowOf(Result.success(Settings()))
        }

    private fun repositories(): ChanceRepository =
        RepositoryFactory.buildSqlDelight(
            mockk<Context>(relaxed = true),
            mainDispatcherRule.testDispatcher,
            database = TestDatabase.createInMemory(),
        )

    @Test
    fun uiStateInitialStateIsEmpty() =
        runTest(mainDispatcherRule.testDispatcher) {
            val factory = repositories()
            val viewModel = PlayViewModel(factory.playRepository, factory.setRepository, factory.collectionRepository, factory.settingsRepository)

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            advanceUntilIdle()

            val state = assertIs<AsyncState.Success<List<Play>>>(viewModel.uiState.value)
            assertTrue(state.data.isEmpty())
        }

    @Test
    fun uiStateIsNotEmptyAfterAddingPlay() =
        runTest(mainDispatcherRule.testDispatcher) {
            val factory = repositories()
            val viewModel = PlayViewModel(factory.playRepository, factory.setRepository, factory.collectionRepository, factory.settingsRepository)

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            advanceUntilIdle()

            val initial = assertIs<AsyncState.Success<List<Play>>>(viewModel.uiState.value)
            assertTrue(initial.data.isEmpty())

            val setUuid = UUID.randomUUID().toString()
            val elementUuid = UUID.randomUUID().toString()
            val set = ChanceSet(uuid = setUuid, title = "D6", selected = true, modifyScoreValue = 2)
            val element = Element(uuid = elementUuid, setUuid = setUuid, value = 1, valueOverride = 3)
            factory.setRepository.store(set)
            factory.setRepository.store(element)

            viewModel.onAddPlayClicked()
            advanceUntilIdle()

            val updated = assertIs<AsyncState.Success<List<Play>>>(viewModel.uiState.value)
            assertEquals(1, updated.data.size)
            assertEquals(5, updated.data.first().score)
            assertEquals(2, updated.data.first().scoreAdjustment)
            assertEquals(elementUuid, updated.data.first().elementUuid)
        }

    @Test
    fun lockedPlayIsCarriedForwardAndRemainsLockedAfterReplay() =
        runTest(mainDispatcherRule.testDispatcher) {
            val factory = repositories()
            val viewModel =
                PlayViewModel(
                    factory.playRepository,
                    factory.setRepository,
                    factory.collectionRepository,
                    factory.settingsRepository,
                    lockedPlayRepository = factory.lockedPlayRepository,
                )
            val setUuid = UUID.randomUUID().toString()
            factory.setRepository.store(ChanceSet(uuid = setUuid, title = "Two turns", selected = true, turns = 2))
            repeat(3) { index ->
                val elementUuid = UUID.randomUUID().toString()
                factory.setRepository.store(
                    Element(uuid = elementUuid, setUuid = setUuid, value = index + 1, valueOverride = index + 1),
                )
            }
            advanceUntilIdle()

            viewModel.onAddPlayClicked()
            advanceUntilIdle()
            val firstRoll =
                factory.playRepository
                    .getPlays()
                    .first()
                    .getOrThrow()
            val lockedPlay = firstRoll.first { it.turnIndex == 0 }

            viewModel.onTogglePlayLocked(lockedPlay.uuid, displayIndex = 1)
            advanceUntilIdle()
            assertEquals(
                listOf(LockedPlay(lockedPlay.uuid, displayIndex = 1)),
                factory.lockedPlayRepository
                    .getLockedPlays()
                    .first()
                    .getOrThrow(),
            )

            viewModel.onAddPlayClicked()
            advanceUntilIdle()

            val replay =
                factory.playRepository
                    .getPlays()
                    .first()
                    .getOrThrow()
            val latestEpoch = replay.maxOf { it.epoch }
            val latestRoll = replay.filter { it.epoch == latestEpoch }
            assertEquals(firstRoll.first().epoch, latestEpoch)
            assertEquals(2, replay.size)
            assertEquals(2, latestRoll.size)
            assertEquals(lockedPlay.elementUuid, latestRoll.single { it.turnIndex == 0 }.elementUuid)
            val carriedPlay = latestRoll.single { it.turnIndex == 0 }
            assertEquals(
                listOf(LockedPlay(carriedPlay.uuid, displayIndex = 1)),
                factory.lockedPlayRepository
                    .getLockedPlays()
                    .first()
                    .getOrThrow(),
            )
            assertTrue(carriedPlay.uuid != lockedPlay.uuid)

            viewModel.onTogglePlayLocked(carriedPlay.uuid, displayIndex = 1)
            advanceUntilIdle()
            assertTrue(
                factory.lockedPlayRepository
                    .getLockedPlays()
                    .first()
                    .getOrThrow()
                    .isEmpty(),
            )
        }

    @Test
    fun replayingToSingleResultRemovesTheLock() =
        runTest(mainDispatcherRule.testDispatcher) {
            val factory = repositories()
            val viewModel =
                PlayViewModel(
                    factory.playRepository,
                    factory.setRepository,
                    factory.collectionRepository,
                    factory.settingsRepository,
                    lockedPlayRepository = factory.lockedPlayRepository,
                )
            val setUuid = UUID.randomUUID().toString()
            factory.setRepository.store(
                ChanceSet(
                    uuid = setUuid,
                    title = "Non-recycling discard set",
                    selected = true,
                    turns = 2,
                    discard = true,
                    recycle = false,
                ),
            )
            repeat(3) { index ->
                val elementUuid = UUID.randomUUID().toString()
                factory.setRepository.store(
                    Element(uuid = elementUuid, setUuid = setUuid, value = index + 1, valueOverride = index + 1),
                )
            }
            advanceUntilIdle()

            viewModel.onAddPlayClicked()
            advanceUntilIdle()
            val firstRoll =
                factory.playRepository
                    .getPlays()
                    .first()
                    .getOrThrow()
            val firstEpoch = firstRoll.maxOf { it.epoch }
            val firstResult = firstRoll.single { it.epoch == firstEpoch && it.turnIndex == 0 }

            viewModel.onTogglePlayLocked(firstResult.uuid, displayIndex = 0)
            advanceUntilIdle()
            assertEquals(
                listOf(LockedPlay(firstResult.uuid, displayIndex = 0)),
                factory.lockedPlayRepository
                    .getLockedPlays()
                    .first()
                    .getOrThrow(),
            )

            viewModel.onAddPlayClicked()
            advanceUntilIdle()

            val replay =
                factory.playRepository
                    .getPlays()
                    .first()
                    .getOrThrow()
            assertEquals(1, replay.count { it.epoch == firstEpoch })
            assertTrue(
                factory.lockedPlayRepository
                    .getLockedPlays()
                    .first()
                    .getOrThrow()
                    .isEmpty(),
            )
        }

    @Test
    fun allLockedResultsCreateNewPlayInsteadOfReplay() =
        runTest(mainDispatcherRule.testDispatcher) {
            val factory = repositories()
            val viewModel =
                PlayViewModel(
                    factory.playRepository,
                    factory.setRepository,
                    factory.collectionRepository,
                    factory.settingsRepository,
                    lockedPlayRepository = factory.lockedPlayRepository,
                )
            val setUuid = UUID.randomUUID().toString()
            factory.setRepository.store(ChanceSet(uuid = setUuid, title = "Two turns", selected = true, turns = 2))
            repeat(2) { index ->
                val elementUuid = UUID.randomUUID().toString()
                factory.setRepository.store(
                    Element(uuid = elementUuid, setUuid = setUuid, value = index + 1, valueOverride = index + 1),
                )
            }
            advanceUntilIdle()

            viewModel.onAddPlayClicked()
            advanceUntilIdle()
            val allFirstPlays =
                factory.playRepository
                    .getPlays()
                    .first()
                    .getOrThrow()
            val firstEpoch = allFirstPlays.maxOf { it.epoch }
            val firstRoll = allFirstPlays.filter { it.epoch == firstEpoch }

            firstRoll.forEach { play ->
                viewModel.onTogglePlayLocked(play.uuid, displayIndex = 0)
                advanceUntilIdle()
            }
            assertEquals(
                firstRoll.map { it.uuid }.toSet(),
                factory.lockedPlayRepository
                    .getLockedPlays()
                    .first()
                    .getOrThrow()
                    .map { it.playUuid }
                    .toSet(),
            )

            viewModel.onAddPlayClicked()
            advanceUntilIdle()

            val allPlays =
                factory.playRepository
                    .getPlays()
                    .first()
                    .getOrThrow()
            val latestEpoch = allPlays.maxOf { it.epoch }
            assertTrue(latestEpoch != firstEpoch)
            assertEquals(2, allPlays.count { it.epoch == latestEpoch })
            assertTrue(
                factory.lockedPlayRepository
                    .getLockedPlays()
                    .first()
                    .getOrThrow()
                    .isEmpty(),
            )
        }

    @Test
    fun inverseLockUnlocksCurrentLocksAndLocksOtherLatestResults() =
        runTest(mainDispatcherRule.testDispatcher) {
            val factory = repositories()
            val viewModel =
                PlayViewModel(
                    factory.playRepository,
                    factory.setRepository,
                    factory.collectionRepository,
                    factory.settingsRepository,
                    lockedPlayRepository = factory.lockedPlayRepository,
                )
            val setUuid = UUID.randomUUID().toString()
            factory.setRepository.store(
                ChanceSet(
                    uuid = setUuid,
                    title = "Two results",
                    selected = true,
                    turns = 2,
                ),
            )
            repeat(2) { index ->
                val elementUuid = UUID.randomUUID().toString()
                factory.setRepository.store(
                    Element(
                        uuid = elementUuid,
                        setUuid = setUuid,
                        value = index + 1,
                        valueOverride = index + 1,
                    ),
                )
            }
            advanceUntilIdle()

            viewModel.onAddPlayClicked()
            advanceUntilIdle()
            val latestRoll =
                factory.playRepository
                    .getPlays()
                    .first()
                    .getOrThrow()
                    .let { plays -> plays.filter { it.epoch == plays.maxOf(Play::epoch) } }
            assertEquals(2, latestRoll.size)

            val first = latestRoll.first()
            val second = latestRoll.last()
            viewModel.onTogglePlayLocked(first.uuid, displayIndex = 0)
            advanceUntilIdle()
            assertEquals(
                listOf(LockedPlay(first.uuid, displayIndex = 0)),
                factory.lockedPlayRepository
                    .getLockedPlays()
                    .first()
                    .getOrThrow(),
            )

            viewModel.onInversePlayLocked(
                mapOf(
                    first.uuid to 0,
                    second.uuid to 1,
                ),
            )
            advanceUntilIdle()

            assertEquals(
                listOf(LockedPlay(second.uuid, displayIndex = 1)),
                factory.lockedPlayRepository
                    .getLockedPlays()
                    .first()
                    .getOrThrow(),
            )
        }

    @Test
    fun allLockedFreshPlayStillEmitsDiscardExhaustionEvent() =
        runTest(mainDispatcherRule.testDispatcher) {
            val factory = repositories()
            val viewModel =
                PlayViewModel(
                    factory.playRepository,
                    factory.setRepository,
                    factory.collectionRepository,
                    factory.settingsRepository,
                    lockedPlayRepository = factory.lockedPlayRepository,
                )
            val events = mutableListOf<PlayViewModel.PlaysUiEvent>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiEvents.collect(events::add)
            }
            val setUuid = UUID.randomUUID().toString()
            factory.setRepository.store(
                ChanceSet(
                    uuid = setUuid,
                    title = "Three cards",
                    selected = true,
                    turns = 2,
                    discard = true,
                    recycle = false,
                ),
            )
            repeat(3) { index ->
                val elementUuid = UUID.randomUUID().toString()
                factory.setRepository.store(
                    Element(uuid = elementUuid, setUuid = setUuid, value = index + 1, valueOverride = index + 1),
                )
            }
            advanceUntilIdle()

            viewModel.onAddPlayClicked()
            advanceUntilIdle()
            val firstRoll =
                factory.playRepository
                    .getPlays()
                    .first()
                    .getOrThrow()
            firstRoll.forEach { play ->
                viewModel.onTogglePlayLocked(play.uuid, displayIndex = 0)
                advanceUntilIdle()
            }

            events.clear()
            viewModel.onAddPlayClicked()
            advanceUntilIdle()

            assertTrue(
                "Expected fresh-play exhaustion event, got $events",
                events.contains(PlayViewModel.PlaysUiEvent.SetExhausted("Three cards")),
            )
        }

    @Test
    fun replayingLockedDiscardSetMarksNewResultAsDiscardedAndUnlockingDiscardsEveryResult() =
        runTest(mainDispatcherRule.testDispatcher) {
            val factory = repositories()
            val viewModel =
                PlayViewModel(
                    factory.playRepository,
                    factory.setRepository,
                    factory.collectionRepository,
                    factory.settingsRepository,
                    lockedPlayRepository = factory.lockedPlayRepository,
                )
            val setUuid = UUID.randomUUID().toString()
            factory.setRepository.store(
                ChanceSet(
                    uuid = setUuid,
                    title = "Recycling set",
                    selected = true,
                    turns = 2,
                    discard = true,
                    recycle = true,
                ),
            )
            repeat(4) { index ->
                val elementUuid = UUID.randomUUID().toString()
                factory.setRepository.store(
                    Element(uuid = elementUuid, setUuid = setUuid, value = index + 1, valueOverride = index + 1),
                )
            }
            advanceUntilIdle()

            viewModel.onAddPlayClicked()
            advanceUntilIdle()
            val initialPlays =
                factory.playRepository
                    .getPlays()
                    .first()
                    .getOrThrow()
            assertTrue(initialPlays.all { it.discarded > 0 })

            val lockedPlay = initialPlays.first()
            viewModel.onTogglePlayLocked(lockedPlay.uuid, displayIndex = 0)
            advanceUntilIdle()

            viewModel.onAddPlayClicked()
            advanceUntilIdle()

            val latestEpoch =
                factory.playRepository
                    .getPlays()
                    .first()
                    .getOrThrow()
                    .maxOf { it.epoch }
            val allPlays =
                factory.playRepository
                    .getPlays()
                    .first()
                    .getOrThrow()
            val replayPlays =
                allPlays
                    .filter { it.epoch == latestEpoch }
            val carriedLockedPlay = replayPlays.single { it.elementUuid == lockedPlay.elementUuid }
            assertEquals(2, replayPlays.size)
            assertTrue(
                factory.lockedPlayRepository
                    .getLockedPlays()
                    .first()
                    .getOrThrow()
                    .any { it.playUuid == carriedLockedPlay.uuid },
            )
            assertEquals(lockedPlay.discarded, carriedLockedPlay.discarded)
            assertTrue(replayPlays.all { it.discarded > 0 })
            assertEquals(
                replayPlays.map { it.elementUuid }.toSet(),
                factory.playRepository
                    .getPlaySelectionData()
                    .getOrThrow()
                    .discardedElementUuids,
            )

            viewModel.onTogglePlayLocked(carriedLockedPlay.uuid, displayIndex = 0)
            advanceUntilIdle()

            val unlockedReplayPlays =
                factory.playRepository
                    .getPlays()
                    .first()
                    .getOrThrow()
                    .filter { it.epoch == latestEpoch }
            assertTrue(unlockedReplayPlays.all { it.discarded > 0 })
            assertEquals(
                unlockedReplayPlays.map { it.elementUuid }.toSet(),
                factory.playRepository
                    .getPlaySelectionData()
                    .getOrThrow()
                    .discardedElementUuids,
            )
            assertTrue(
                factory.lockedPlayRepository
                    .getLockedPlays()
                    .first()
                    .getOrThrow()
                    .isEmpty(),
            )
        }

    @Test
    fun oldPlayRowCannotBeLockedAndItsStaleLockIsDeleted() =
        runTest(mainDispatcherRule.testDispatcher) {
            val factory = repositories()
            val viewModel =
                PlayViewModel(
                    factory.playRepository,
                    factory.setRepository,
                    factory.collectionRepository,
                    factory.settingsRepository,
                    lockedPlayRepository = factory.lockedPlayRepository,
                )
            val setUuid = UUID.randomUUID().toString()
            val oldElementUuid = UUID.randomUUID().toString()
            val latestElementUuid = UUID.randomUUID().toString()
            factory.setRepository.store(ChanceSet(uuid = setUuid, title = "Two rows", selected = true))
            factory.setRepository.store(Element(uuid = oldElementUuid, setUuid = setUuid, value = 1, valueOverride = 1))
            factory.setRepository.store(Element(uuid = latestElementUuid, setUuid = setUuid, value = 2, valueOverride = 2))
            advanceUntilIdle()

            val oldPlay = Play(UUID.randomUUID().toString(), 1L, 0, 0, 0, 1, elementUuid = oldElementUuid)
            val latestPlay = Play(UUID.randomUUID().toString(), 2L, 0, 0, 0, 2, elementUuid = latestElementUuid)
            factory.playRepository.store(listOf(oldPlay, latestPlay)).getOrThrow()
            factory.lockedPlayRepository.store(LockedPlay(oldPlay.uuid, displayIndex = 0)).getOrThrow()

            viewModel.onTogglePlayLocked(oldPlay.uuid, displayIndex = 0)
            advanceUntilIdle()

            assertTrue(
                factory.lockedPlayRepository
                    .getLockedPlays()
                    .first()
                    .getOrThrow()
                    .isEmpty(),
            )
        }

    @Test
    fun cannotLockTheOnlyPlayedElement() =
        runTest(mainDispatcherRule.testDispatcher) {
            val factory = repositories()
            val viewModel =
                PlayViewModel(
                    factory.playRepository,
                    factory.setRepository,
                    factory.collectionRepository,
                    factory.settingsRepository,
                    lockedPlayRepository = factory.lockedPlayRepository,
                )
            val setUuid = UUID.randomUUID().toString()
            val elementUuid = UUID.randomUUID().toString()
            factory.setRepository.store(ChanceSet(uuid = setUuid, title = "Single", selected = true))
            factory.setRepository.store(Element(uuid = elementUuid, setUuid = setUuid, value = 1, valueOverride = 1))
            advanceUntilIdle()

            viewModel.onAddPlayClicked()
            advanceUntilIdle()
            val play =
                factory.playRepository
                    .getPlays()
                    .first()
                    .getOrThrow()
                    .single()

            viewModel.onTogglePlayLocked(play.uuid, displayIndex = 0)
            advanceUntilIdle()

            assertTrue(
                factory.lockedPlayRepository
                    .getLockedPlays()
                    .first()
                    .getOrThrow()
                    .isEmpty(),
            )
        }

    @Test
    fun discardedElementsAreNotRepeatedAndExhaustionDecommissionsTheSet() =
        runTest(mainDispatcherRule.testDispatcher) {
            val factory = repositories()
            val viewModel = PlayViewModel(factory.playRepository, factory.setRepository, factory.collectionRepository, factory.settingsRepository)
            val events = mutableListOf<PlayViewModel.PlaysUiEvent>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiEvents.collect(events::add)
            }

            val setUuid = UUID.randomUUID().toString()
            val elementUuids = setOf(UUID.randomUUID().toString(), UUID.randomUUID().toString())
            factory.setRepository.store(ChanceSet(uuid = setUuid, title = "Two cards", selected = true, discard = true, recycle = false))
            elementUuids.forEachIndexed { index, elementUuid ->
                factory.setRepository.store(Element(uuid = elementUuid, setUuid = setUuid, value = index + 1, valueOverride = index + 1))
            }
            advanceUntilIdle()

            viewModel.onAddPlayClicked()
            advanceUntilIdle()
            viewModel.onAddPlayClicked()
            advanceUntilIdle()

            val exhaustedPlays =
                factory.playRepository
                    .getPlays()
                    .first()
                    .getOrThrow()
            assertEquals(elementUuids, exhaustedPlays.map { it.elementUuid }.toSet())
            assertTrue(exhaustedPlays.all { it.discarded == 1 })
            assertTrue(events.contains(PlayViewModel.PlaysUiEvent.SetExhausted("Two cards")))

            viewModel.onAddPlayClicked()
            advanceUntilIdle()

            assertEquals(
                2,
                factory.playRepository
                    .getPlays()
                    .first()
                    .getOrThrow()
                    .size,
            )
            assertEquals(1, events.count { it == PlayViewModel.PlaysUiEvent.SetExhausted("Two cards") })
        }

    @Test
    fun decommissionedSetCannotBeLockedWhileOtherSetCanBeLocked() =
        runTest(mainDispatcherRule.testDispatcher) {
            val factory = repositories()
            val viewModel =
                PlayViewModel(
                    factory.playRepository,
                    factory.setRepository,
                    factory.collectionRepository,
                    factory.settingsRepository,
                    lockedPlayRepository = factory.lockedPlayRepository,
                )
            val setUuid = UUID.randomUUID().toString()
            val otherSetUuid = UUID.randomUUID().toString()
            val decommissionedElementUuids = mutableSetOf<String>()
            factory.setRepository.store(
                ChanceSet(
                    uuid = setUuid,
                    title = "Two cards",
                    selected = true,
                    turns = 2,
                    discard = true,
                    recycle = false,
                ),
            )
            repeat(2) { index ->
                val elementUuid = UUID.randomUUID().toString()
                decommissionedElementUuids.add(elementUuid)
                factory.setRepository.store(
                    Element(
                        uuid = elementUuid,
                        setUuid = setUuid,
                        value = index + 1,
                        valueOverride = index + 1,
                    ),
                )
            }
            factory.setRepository.store(
                ChanceSet(uuid = otherSetUuid, title = "Other set", selected = true),
            )
            factory.setRepository.store(
                Element(
                    uuid = UUID.randomUUID().toString(),
                    setUuid = otherSetUuid,
                    value = 3,
                    valueOverride = 3,
                ),
            )
            advanceUntilIdle()

            viewModel.onAddPlayClicked()
            advanceUntilIdle()
            val plays =
                factory.playRepository
                    .getPlays()
                    .first()
                    .getOrThrow()
            assertEquals(3, plays.size)
            assertTrue(plays.filter { it.elementUuid in decommissionedElementUuids }.all { it.discarded > 0 })

            val decommissionedPlay = plays.first { it.elementUuid in decommissionedElementUuids }
            val otherSetPlay = plays.first { it.elementUuid !in decommissionedElementUuids }
            viewModel.onTogglePlayLocked(decommissionedPlay.uuid, displayIndex = 0)
            advanceUntilIdle()
            assertTrue(
                factory.lockedPlayRepository
                    .getLockedPlays()
                    .first()
                    .getOrThrow()
                    .isEmpty(),
            )

            viewModel.onTogglePlayLocked(otherSetPlay.uuid, displayIndex = 1)
            advanceUntilIdle()
            assertEquals(
                listOf(LockedPlay(otherSetPlay.uuid, displayIndex = 1)),
                factory.lockedPlayRepository
                    .getLockedPlays()
                    .first()
                    .getOrThrow(),
            )
        }

    @Test
    fun restoredSetCannotBeLockedWhileOtherSetCanBeLocked() =
        runTest(mainDispatcherRule.testDispatcher) {
            val factory = repositories()
            val viewModel =
                PlayViewModel(
                    factory.playRepository,
                    factory.setRepository,
                    factory.collectionRepository,
                    factory.settingsRepository,
                    lockedPlayRepository = factory.lockedPlayRepository,
                )
            val restoredSetUuid = UUID.randomUUID().toString()
            val otherSetUuid = UUID.randomUUID().toString()
            val restoredElementUuids = mutableSetOf<String>()
            factory.setRepository.store(
                ChanceSet(
                    uuid = restoredSetUuid,
                    title = "Recycling cards",
                    selected = true,
                    turns = 2,
                    discard = true,
                    recycle = true,
                ),
            )
            repeat(2) { index ->
                val elementUuid = UUID.randomUUID().toString()
                restoredElementUuids.add(elementUuid)
                factory.setRepository.store(
                    Element(
                        uuid = elementUuid,
                        setUuid = restoredSetUuid,
                        value = index + 1,
                        valueOverride = index + 1,
                    ),
                )
            }
            factory.setRepository.store(
                ChanceSet(uuid = otherSetUuid, title = "Other set", selected = true),
            )
            factory.setRepository.store(
                Element(
                    uuid = UUID.randomUUID().toString(),
                    setUuid = otherSetUuid,
                    value = 3,
                    valueOverride = 3,
                ),
            )
            advanceUntilIdle()

            viewModel.onAddPlayClicked()
            advanceUntilIdle()
            val plays =
                factory.playRepository
                    .getPlays()
                    .first()
                    .getOrThrow()
            assertEquals(3, plays.size)
            assertTrue(plays.filter { it.elementUuid in restoredElementUuids }.all { it.discarded > 0 })

            val restoredSetPlay = plays.first { it.elementUuid in restoredElementUuids }
            val otherSetPlay = plays.first { it.elementUuid !in restoredElementUuids }
            viewModel.onTogglePlayLocked(restoredSetPlay.uuid, displayIndex = 0)
            advanceUntilIdle()
            assertTrue(
                factory.lockedPlayRepository
                    .getLockedPlays()
                    .first()
                    .getOrThrow()
                    .isEmpty(),
            )

            viewModel.onTogglePlayLocked(otherSetPlay.uuid, displayIndex = 1)
            advanceUntilIdle()
            assertEquals(
                listOf(LockedPlay(otherSetPlay.uuid, displayIndex = 1)),
                factory.lockedPlayRepository
                    .getLockedPlays()
                    .first()
                    .getOrThrow(),
            )

            viewModel.onAddPlayClicked()
            advanceUntilIdle()
            val replayPlays =
                factory.playRepository
                    .getPlays()
                    .first()
                    .getOrThrow()
            val replayedOtherSetPlay = replayPlays.single { it.elementUuid == otherSetPlay.elementUuid }
            assertTrue(replayedOtherSetPlay.uuid != otherSetPlay.uuid)
            assertEquals(
                listOf(LockedPlay(replayedOtherSetPlay.uuid, displayIndex = 1)),
                factory.lockedPlayRepository
                    .getLockedPlays()
                    .first()
                    .getOrThrow(),
            )
        }

    @Test
    fun explodingDiscardSetExhaustsAndResetsOneHundredTimes() =
        runTest(mainDispatcherRule.testDispatcher) {
            val factory = repositories()
            val viewModel = PlayViewModel(factory.playRepository, factory.setRepository, factory.collectionRepository, factory.settingsRepository)
            val setUuid = UUID.randomUUID().toString()
            val elements =
                (1..6).map { value ->
                    Element(
                        uuid = UUID.randomUUID().toString(),
                        setUuid = setUuid,
                        value = value,
                        valueOverride = value,
                    )
                }
            val elementUuids = elements.map { it.uuid }.toSet()
            factory.setRepository.store(
                ChanceSet(
                    uuid = setUuid,
                    title = "Exploding set",
                    selected = true,
                    turns = 1,
                    explode = true,
                    explodeWhen = ">",
                    explodeValue = 1,
                    discard = true,
                    recycle = false,
                ),
            )
            elements.forEach { factory.setRepository.store(it) }
            advanceUntilIdle()

            repeat(100) {
                val previousPlayUuids =
                    factory.playRepository
                        .getPlays()
                        .first()
                        .getOrThrow()
                        .mapTo(mutableSetOf()) { it.uuid }
                var discardedElementUuids =
                    factory.playRepository
                        .getPlaySelectionData()
                        .getOrThrow()
                        .discardedElementUuids
                var attempts = 0

                while (!discardedElementUuids.containsAll(elementUuids) && attempts < elements.size) {
                    viewModel.onAddPlayClicked()
                    advanceUntilIdle()
                    discardedElementUuids =
                        factory.playRepository
                            .getPlaySelectionData()
                            .getOrThrow()
                            .discardedElementUuids
                    attempts++
                }

                assertEquals(elementUuids, discardedElementUuids)
                val playsThisCycle =
                    factory.playRepository
                        .getPlays()
                        .first()
                        .getOrThrow()
                        .filterNot { it.uuid in previousPlayUuids }
                assertEquals(elementUuids, playsThisCycle.map { it.elementUuid }.toSet())
                assertEquals(elements.size, playsThisCycle.size)
                assertTrue(playsThisCycle.any { it.explodeIndex > 0 })
                assertTrue(playsThisCycle.all { it.explodeIndex in 0 until elements.size })
                assertTrue(playsThisCycle.all { it.discarded > 0 })

                factory.playRepository.restoreDiscardedElements(setUuid).getOrThrow()
                assertTrue(
                    factory.playRepository
                        .getPlaySelectionData()
                        .getOrThrow()
                        .discardedElementUuids
                        .intersect(elementUuids)
                        .isEmpty(),
                )
            }
        }

    @Test
    fun undoingDiscardedPlayMakesItsElementAvailableAgain() =
        runTest(mainDispatcherRule.testDispatcher) {
            val factory = repositories()
            val viewModel = PlayViewModel(factory.playRepository, factory.setRepository, factory.collectionRepository, factory.settingsRepository)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }
            val setUuid = UUID.randomUUID().toString()
            val elementUuid = UUID.randomUUID().toString()
            factory.setRepository.store(ChanceSet(uuid = setUuid, title = "Single card", selected = true, discard = true, recycle = false))
            factory.setRepository.store(Element(uuid = elementUuid, setUuid = setUuid, value = 1, valueOverride = 1))
            advanceUntilIdle()

            viewModel.onAddPlayClicked()
            advanceUntilIdle()
            assertEquals(
                setOf(elementUuid),
                factory.playRepository
                    .getPlaySelectionData()
                    .getOrThrow()
                    .discardedElementUuids,
            )

            viewModel.onUndoPlayClicked()
            advanceUntilIdle()
            assertTrue(
                factory.playRepository
                    .getPlaySelectionData()
                    .getOrThrow()
                    .discardedElementUuids
                    .isEmpty(),
            )

            viewModel.onAddPlayClicked()
            advanceUntilIdle()
            assertEquals(
                elementUuid,
                factory.playRepository
                    .getPlays()
                    .first()
                    .getOrThrow()
                    .single()
                    .elementUuid,
            )
        }

    @Test
    fun exhaustedSetRestoresElementsWhenRecycleIsEnabled() =
        runTest(mainDispatcherRule.testDispatcher) {
            val factory = repositories()
            val viewModel = PlayViewModel(factory.playRepository, factory.setRepository, factory.collectionRepository, factory.settingsRepository)
            val events = mutableListOf<PlayViewModel.PlaysUiEvent>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiEvents.collect(events::add)
            }
            val setUuid = UUID.randomUUID().toString()
            val elementUuids = setOf(UUID.randomUUID().toString(), UUID.randomUUID().toString())
            factory.setRepository.store(ChanceSet(uuid = setUuid, title = "Two cards", turns = 3, selected = true, discard = true, recycle = true))
            elementUuids.forEachIndexed { index, elementUuid ->
                factory.setRepository.store(Element(uuid = elementUuid, setUuid = setUuid, value = index + 1, valueOverride = index + 1))
            }
            val setViewModel =
                SetViewModel(
                    factory.setRepository,
                    mockk<ImportExportService>(relaxed = true),
                    factory.settingsRepository,
                    factory.imageRepository,
                    factory.playRepository,
                )
            setViewModel.loadElementsForSet(setUuid)
            advanceUntilIdle()

            viewModel.onAddPlayClicked()
            advanceUntilIdle()

            val plays =
                factory.playRepository
                    .getPlays()
                    .first()
                    .getOrThrow()
            assertEquals(2, plays.size)
            assertEquals(elementUuids, plays.map { it.elementUuid }.toSet())
            assertEquals(
                elementUuids,
                factory.playRepository
                    .getPlaySelectionData()
                    .getOrThrow()
                    .discardedElementUuids,
            )
            assertTrue(events.contains(PlayViewModel.PlaysUiEvent.SetRestored(setUuid, "Two cards")))

            setViewModel.onSetAutomaticallyRestored(setUuid)
            setViewModel.loadElementsForSet(setUuid)
            assertTrue(setViewModel.selectedDiscardedElementUuids.isEmpty())
            val restoredSet =
                factory.setRepository
                    .getSets()
                    .first()
                    .getOrThrow()
                    .single()
            val editState =
                SetEditState(
                    restoredSet,
                    setViewModel.selectedSetElements,
                    setViewModel.selectedDiscardedElementUuids,
                )
            assertEquals(elementUuids.size, editState.availableElementCount)

            factory.playRepository
                .store(
                    Play(
                        uuid = UUID.randomUUID().toString(),
                        epoch = System.currentTimeMillis(),
                        turnIndex = 0,
                        explodeIndex = 0,
                        scoreAdjustment = 0,
                        score = 1,
                        discarded = 3,
                        elementUuid = elementUuids.first(),
                    ),
                ).getOrThrow()
            advanceUntilIdle()

            assertEquals(setOf(elementUuids.first()), setViewModel.selectedDiscardedElementUuids)
        }

    @Test
    fun reloadedSetAfterAutomaticRestoreShowsAllElementsAvailable() =
        runTest(mainDispatcherRule.testDispatcher) {
            val factory = repositories()
            val playViewModel = PlayViewModel(factory.playRepository, factory.setRepository, factory.collectionRepository, factory.settingsRepository)
            val setUuid = UUID.randomUUID().toString()
            val elementUuids = setOf(UUID.randomUUID().toString(), UUID.randomUUID().toString())
            factory.setRepository.store(
                ChanceSet(uuid = setUuid, title = "Two cards", turns = 2, selected = true, discard = true, recycle = true),
            )
            elementUuids.forEachIndexed { index, elementUuid ->
                factory.setRepository.store(Element(uuid = elementUuid, setUuid = setUuid, value = index + 1, valueOverride = index + 1))
            }

            playViewModel.onAddPlayClicked()
            advanceUntilIdle()

            val setViewModel =
                SetViewModel(
                    factory.setRepository,
                    mockk<ImportExportService>(relaxed = true),
                    factory.settingsRepository,
                    factory.imageRepository,
                    factory.playRepository,
                )
            setViewModel.loadElementsForSet(setUuid)
            advanceUntilIdle()

            val restoredSet =
                factory.setRepository
                    .getSets()
                    .first()
                    .getOrThrow()
                    .single()
            val editState =
                SetEditState(
                    restoredSet,
                    setViewModel.selectedSetElements,
                    setViewModel.selectedDiscardedElementUuids,
                )
            assertEquals(elementUuids.size, editState.availableElementCount)
            assertTrue(editState.isTurnsValid)
        }

    @Test
    fun recycleBoundaryRowCannotBeLockedButTheNextCycleCan() =
        runTest(mainDispatcherRule.testDispatcher) {
            val factory = repositories()
            val viewModel =
                PlayViewModel(
                    factory.playRepository,
                    factory.setRepository,
                    factory.collectionRepository,
                    factory.settingsRepository,
                    lockedPlayRepository = factory.lockedPlayRepository,
                )
            val setUuid = UUID.randomUUID().toString()
            factory.setRepository.store(
                ChanceSet(uuid = setUuid, title = "Two cards", turns = 3, selected = true, discard = true, recycle = true),
            )
            repeat(2) { index ->
                factory.setRepository.store(
                    Element(
                        uuid = UUID.randomUUID().toString(),
                        setUuid = setUuid,
                        value = index + 1,
                        valueOverride = index + 1,
                    ),
                )
            }
            advanceUntilIdle()

            viewModel.onAddPlayClicked()
            advanceUntilIdle()
            val endingRow =
                factory.playRepository
                    .getPlays()
                    .first()
                    .getOrThrow()
            val endingEpoch = endingRow.maxOf { it.epoch }
            val endingPlays = endingRow.filter { it.epoch == endingEpoch }
            assertEquals(2, endingPlays.size)

            viewModel.onTogglePlayLocked(endingPlays.first().uuid, displayIndex = 0)
            advanceUntilIdle()
            assertTrue(
                factory.lockedPlayRepository
                    .getLockedPlays()
                    .first()
                    .getOrThrow()
                    .isEmpty(),
            )
            factory.lockedPlayRepository
                .store(LockedPlay(endingPlays.first().uuid, displayIndex = 0))
                .getOrThrow()

            factory.setRepository.store(
                factory.setRepository
                    .getSets()
                    .first()
                    .getOrThrow()
                    .single()
                    .copy(turns = 1),
            )
            val otherSetUuid = UUID.randomUUID().toString()
            factory.setRepository.store(ChanceSet(uuid = otherSetUuid, title = "Extra result", selected = true))
            factory.setRepository.store(
                Element(
                    uuid = UUID.randomUUID().toString(),
                    setUuid = otherSetUuid,
                    value = 1,
                    valueOverride = 1,
                ),
            )
            advanceUntilIdle()

            viewModel.onAddPlayClicked()
            advanceUntilIdle()
            val nextRow =
                factory.playRepository
                    .getPlays()
                    .first()
                    .getOrThrow()
            val nextEpoch = nextRow.maxOf { it.epoch }
            val nextCyclePlays = nextRow.filter { it.epoch == nextEpoch }
            assertEquals(2, nextCyclePlays.size)
            val recycledSetPlay = nextCyclePlays.single { it.discarded == 2 }
            assertTrue(
                factory.lockedPlayRepository
                    .getLockedPlays()
                    .first()
                    .getOrThrow()
                    .isEmpty(),
            )

            viewModel.onTogglePlayLocked(recycledSetPlay.uuid, displayIndex = 0)
            advanceUntilIdle()

            assertEquals(
                listOf(LockedPlay(recycledSetPlay.uuid, displayIndex = 0)),
                factory.lockedPlayRepository
                    .getLockedPlays()
                    .first()
                    .getOrThrow(),
            )
        }

    @Test
    fun collectionInstancesRespectDiscardedElements() =
        runTest(mainDispatcherRule.testDispatcher) {
            val factory = repositories()
            val viewModel = PlayViewModel(factory.playRepository, factory.setRepository, factory.collectionRepository, factory.settingsRepository)
            val collectionUuid = UUID.randomUUID().toString()
            val setUuid = UUID.randomUUID().toString()
            val elementUuids = setOf(UUID.randomUUID().toString(), UUID.randomUUID().toString())
            factory.collectionRepository.store(ChanceCollection(uuid = collectionUuid, name = "Collection", selected = true))
            factory.setRepository.store(ChanceSet(uuid = setUuid, title = "Two cards", discard = true, recycle = false))
            elementUuids.forEachIndexed { index, elementUuid ->
                factory.setRepository.store(Element(uuid = elementUuid, setUuid = setUuid, value = index + 1, valueOverride = index + 1))
            }
            factory.collectionRepository.store(
                CollectionSet(collectionUuid = collectionUuid, setUuid = setUuid, instances = 3),
            )
            advanceUntilIdle()

            viewModel.onAddPlayClicked()
            advanceUntilIdle()

            val plays =
                factory.playRepository
                    .getPlays()
                    .first()
                    .getOrThrow()
            assertEquals(elementUuids, plays.map { it.elementUuid }.toSet())
            assertEquals(2, plays.size)
        }

    @Test
    fun scoreModifierAppliesToLastAvailableTurnWhenSetIsDecommissioned() =
        runTest(mainDispatcherRule.testDispatcher) {
            val factory = repositories()
            val viewModel = PlayViewModel(factory.playRepository, factory.setRepository, factory.collectionRepository, factory.settingsRepository)
            val setUuid = UUID.randomUUID().toString()
            val elementUuids = setOf(UUID.randomUUID().toString(), UUID.randomUUID().toString())
            factory.setRepository.store(
                ChanceSet(
                    uuid = setUuid,
                    title = "Two cards",
                    turns = 3,
                    selected = true,
                    discard = true,
                    recycle = false,
                    modifyScoreValue = 5,
                ),
            )
            elementUuids.forEachIndexed { index, elementUuid ->
                factory.setRepository.store(
                    Element(uuid = elementUuid, setUuid = setUuid, value = index + 1, valueOverride = index + 1),
                )
            }
            advanceUntilIdle()

            viewModel.onAddPlayClicked()
            advanceUntilIdle()

            val plays =
                factory.playRepository
                    .getPlays()
                    .first()
                    .getOrThrow()
                    .sortedBy { it.turnIndex }
            assertEquals(2, plays.size)
            assertEquals(listOf(0, 5), plays.map { it.scoreAdjustment })
        }

    @Test
    fun setScoreModifierAppliesOnlyToTheFinalTurn() =
        runTest(mainDispatcherRule.testDispatcher) {
            val factory = repositories()
            val viewModel = PlayViewModel(factory.playRepository, factory.setRepository, factory.collectionRepository, factory.settingsRepository)

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }
            advanceUntilIdle()

            val setUuid = UUID.randomUUID().toString()
            val elementUuid = UUID.randomUUID().toString()
            factory.setRepository.store(
                ChanceSet(uuid = setUuid, title = "D6", turns = 3, selected = true, modifyScoreValue = 2),
            )
            factory.setRepository.store(Element(uuid = elementUuid, setUuid = setUuid, value = 1, valueOverride = 3))

            viewModel.onAddPlayClicked()
            advanceUntilIdle()

            val plays = assertIs<AsyncState.Success<List<Play>>>(viewModel.uiState.value).data
            assertEquals(3, plays.size)
            assertEquals(listOf(0, 0, 2), plays.sortedBy { it.turnIndex }.map { it.scoreAdjustment })
            assertEquals(listOf(3, 3, 5), plays.sortedBy { it.turnIndex }.map { it.score })
        }

    @Test
    fun selectedSetExplosionsApplyEachComparisonAndStopAfterFive() =
        runTest(mainDispatcherRule.testDispatcher) {
            val factory = repositories()
            val viewModel = PlayViewModel(factory.playRepository, factory.setRepository, factory.collectionRepository, factory.settingsRepository)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }
            advanceUntilIdle()

            val cases =
                listOf(
                    Triple("=", 2, 2),
                    Triple("<", 3, 2),
                    Triple(">", 1, 2),
                    Triple("<", 1, 2),
                    Triple("=", 2, 2),
                )
            val elementUuids =
                cases.mapIndexed { index, (explodeWhen, explodeValue, elementValue) ->
                    val setUuid = UUID.randomUUID().toString()
                    val elementUuid = UUID.randomUUID().toString()
                    factory.setRepository.store(
                        ChanceSet(
                            uuid = setUuid,
                            title = "Set $index",
                            selected = true,
                            explode = index != 4,
                            explodeWhen = explodeWhen,
                            explodeValue = explodeValue,
                        ),
                    )
                    factory.setRepository.store(
                        Element(
                            uuid = elementUuid,
                            setUuid = setUuid,
                            value = if (index == 0) 1 else elementValue,
                            valueOverride = elementValue,
                        ),
                    )
                    elementUuid
                }
            advanceUntilIdle()

            viewModel.onAddPlayClicked()
            advanceUntilIdle()

            val plays = assertIs<AsyncState.Success<List<Play>>>(viewModel.uiState.value).data
            val playsByElement = plays.groupBy { it.elementUuid }
            elementUuids.take(3).forEach { elementUuid ->
                assertEquals((0..5).toList(), playsByElement.getValue(elementUuid).map { it.explodeIndex }.sorted())
            }
            elementUuids.drop(3).forEach { elementUuid ->
                assertEquals(listOf(0), playsByElement.getValue(elementUuid).map { it.explodeIndex })
            }
        }

    @Test
    fun collectionSetExplosionsGenerateAdditionalPlays() =
        runTest(mainDispatcherRule.testDispatcher) {
            val factory = repositories()
            val viewModel = PlayViewModel(factory.playRepository, factory.setRepository, factory.collectionRepository, factory.settingsRepository)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.collectionsState.collect {}
            }
            advanceUntilIdle()

            val collectionUuid = UUID.randomUUID().toString()
            val setUuid = UUID.randomUUID().toString()
            val elementUuid = UUID.randomUUID().toString()
            factory.collectionRepository.store(ChanceCollection(uuid = collectionUuid, name = "C1", selected = true))
            factory.setRepository.store(
                ChanceSet(uuid = setUuid, title = "D6", explode = true, explodeWhen = ">", explodeValue = 1),
            )
            factory.setRepository.store(Element(uuid = elementUuid, setUuid = setUuid, value = 2, valueOverride = 2))
            factory.collectionRepository.store(
                CollectionSet(collectionUuid = collectionUuid, setUuid = setUuid, instances = 1),
            )
            advanceUntilIdle()

            viewModel.onAddPlayClicked()
            advanceUntilIdle()

            val plays = assertIs<AsyncState.Success<List<Play>>>(viewModel.uiState.value).data
            assertEquals((0..5).toList(), plays.map { it.explodeIndex }.sorted())
            assertTrue(plays.all { it.collectionUuid == collectionUuid })
        }

    @Test
    fun playsAreRemovedAfterUndo() =
        runTest(mainDispatcherRule.testDispatcher) {
            val factory = repositories()
            val viewModel = PlayViewModel(factory.playRepository, factory.setRepository, factory.collectionRepository, factory.settingsRepository)

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            advanceUntilIdle()

            val setUuid = UUID.randomUUID().toString()
            val elementUuid = UUID.randomUUID().toString()
            factory.setRepository.store(ChanceSet(uuid = setUuid, title = "D6", turns = 2, selected = true))
            factory.setRepository.store(Element(uuid = elementUuid, setUuid = setUuid, value = 1, valueOverride = 1))

            viewModel.onAddPlayClicked()
            advanceUntilIdle()

            val initial = assertIs<AsyncState.Success<List<Play>>>(viewModel.uiState.value)
            assertEquals(2, initial.data.size)
            assertEquals(
                1,
                initial.data
                    .map { it.epoch }
                    .distinct()
                    .size,
            )

            viewModel.onUndoPlayClicked()
            advanceUntilIdle()

            val updated = assertIs<AsyncState.Success<List<Play>>>(viewModel.uiState.value)
            assertTrue(updated.data.isEmpty())
        }

    @Test
    fun allPlaysAreClearedAfterAll() =
        runTest(mainDispatcherRule.testDispatcher) {
            val factory = repositories()
            val viewModel = PlayViewModel(factory.playRepository, factory.setRepository, factory.collectionRepository, factory.settingsRepository)

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            advanceUntilIdle()

            val setUuid = UUID.randomUUID().toString()
            val elementUuid = UUID.randomUUID().toString()
            factory.setRepository.store(ChanceSet(uuid = setUuid, title = "D6", turns = 2))
            factory.setRepository.store(Element(uuid = elementUuid, setUuid = setUuid, value = 1, valueOverride = 1))

            factory.playRepository.store(
                Play(
                    uuid = UUID.randomUUID().toString(),
                    epoch = System.currentTimeMillis(),
                    turnIndex = 0,
                    explodeIndex = 0,
                    scoreAdjustment = 0,
                    score = 1,
                    elementUuid = elementUuid,
                    collectionUuid = null,
                ),
            )
            factory.playRepository.store(
                Play(
                    uuid = UUID.randomUUID().toString(),
                    epoch = System.currentTimeMillis() + 1,
                    turnIndex = 0,
                    explodeIndex = 0,
                    scoreAdjustment = 0,
                    score = 2,
                    elementUuid = elementUuid,
                    collectionUuid = null,
                ),
            )
            advanceUntilIdle()

            val initial = assertIs<AsyncState.Success<List<Play>>>(viewModel.uiState.value)
            assertEquals(2, initial.data.size)

            viewModel.onAllPlaysClicked()
            advanceUntilIdle()

            val updated = assertIs<AsyncState.Success<List<Play>>>(viewModel.uiState.value)
            assertTrue(updated.data.isEmpty())
        }

    @Test
    fun setSelectionIsToggledAfterToggleSetSelected() =
        runTest(mainDispatcherRule.testDispatcher) {
            val factory = repositories()
            val viewModel = PlayViewModel(factory.playRepository, factory.setRepository, factory.collectionRepository, factory.settingsRepository)

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.setsState.collect {}
            }

            advanceUntilIdle()

            val setUuid = UUID.randomUUID().toString()
            val set = ChanceSet(uuid = setUuid, title = "D6", selected = false)
            factory.setRepository.store(set)
            advanceUntilIdle()

            viewModel.onToggleSetSelected(set)
            advanceUntilIdle()

            val setsResult = factory.setRepository.getSets().first()
            val sets = setsResult.getOrThrow()
            assertEquals(1, sets.size)
            assertTrue(sets.first().selected)
        }

    @Test
    fun collectionSelectionIsToggledAfterToggleCollectionSelected() =
        runTest(mainDispatcherRule.testDispatcher) {
            val factory =
                RepositoryFactory.buildSqlDelight(
                    mockk<Context>(relaxed = true),
                    mainDispatcherRule.testDispatcher,
                    database = TestDatabase.createInMemory(),
                )
            val viewModel = PlayViewModel(factory.playRepository, factory.setRepository, factory.collectionRepository, factory.settingsRepository)

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.collectionsState.collect {}
            }

            advanceUntilIdle()

            val collectionUuid = UUID.randomUUID().toString()
            val collection = ChanceCollection(uuid = collectionUuid, name = "C1", selected = false)
            factory.collectionRepository.store(collection)
            advanceUntilIdle()

            viewModel.onToggleCollectionSelected(collection)
            advanceUntilIdle()

            val collectionsResult = factory.collectionRepository.getCollections().first()
            val collections = collectionsResult.getOrThrow()
            assertEquals(1, collections.size)
            assertTrue(collections.first().selected)
        }

    @Test
    fun playIsAddedWithCollectionUuidWhenSelectedCollectionIsRolled() =
        runTest(mainDispatcherRule.testDispatcher) {
            val factory =
                RepositoryFactory.buildSqlDelight(
                    mockk<Context>(relaxed = true),
                    mainDispatcherRule.testDispatcher,
                    database = TestDatabase.createInMemory(),
                )
            val viewModel = PlayViewModel(factory.playRepository, factory.setRepository, factory.collectionRepository, factory.settingsRepository)

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.collectionsState.collect {}
            }

            advanceUntilIdle()

            val collectionUuid = UUID.randomUUID().toString()
            val setUuid = UUID.randomUUID().toString()
            val elementUuid = UUID.randomUUID().toString()

            val collection = ChanceCollection(uuid = collectionUuid, name = "C1", selected = true)
            val set = ChanceSet(uuid = setUuid, title = "D6", turns = 1)
            val element = Element(uuid = elementUuid, setUuid = setUuid, value = 1, valueOverride = 3)
            val collectionSet = CollectionSet(collectionUuid = collectionUuid, setUuid = setUuid, instances = 1)

            factory.collectionRepository.store(collection)
            factory.setRepository.store(set)
            factory.setRepository.store(element)
            factory.collectionRepository.store(collectionSet)
            advanceUntilIdle()

            viewModel.onAddPlayClicked()
            advanceUntilIdle()

            val playsState = assertIs<AsyncState.Success<List<Play>>>(viewModel.uiState.value)
            assertEquals(1, playsState.data.size)
            assertEquals(collectionUuid, playsState.data.first().collectionUuid)
            assertEquals(elementUuid, playsState.data.first().elementUuid)
        }

    @Test
    fun selectedSetAndCollectionAreBothIncludedInTheSameRoll() =
        runTest(mainDispatcherRule.testDispatcher) {
            val factory =
                RepositoryFactory.buildSqlDelight(
                    mockk<Context>(relaxed = true),
                    mainDispatcherRule.testDispatcher,
                    database = TestDatabase.createInMemory(),
                )
            val viewModel = PlayViewModel(factory.playRepository, factory.setRepository, factory.collectionRepository, factory.settingsRepository)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }
            advanceUntilIdle()

            val collectionUuid = UUID.randomUUID().toString()
            val collectionSetUuid = UUID.randomUUID().toString()
            val selectedSetUuid = UUID.randomUUID().toString()
            val collectionElementUuid = UUID.randomUUID().toString()
            val selectedElementUuid = UUID.randomUUID().toString()

            factory.collectionRepository.store(ChanceCollection(uuid = collectionUuid, name = "C1", selected = true))
            factory.setRepository.store(ChanceSet(uuid = collectionSetUuid, title = "Collection set"))
            factory.setRepository.store(ChanceSet(uuid = selectedSetUuid, title = "Selected set", selected = true))
            factory.setRepository.store(Element(uuid = collectionElementUuid, setUuid = collectionSetUuid, value = 1, valueOverride = 1))
            factory.setRepository.store(Element(uuid = selectedElementUuid, setUuid = selectedSetUuid, value = 2, valueOverride = 2))
            factory.collectionRepository.store(
                CollectionSet(collectionUuid = collectionUuid, setUuid = collectionSetUuid, instances = 1),
            )
            advanceUntilIdle()

            viewModel.onAddPlayClicked()
            advanceUntilIdle()

            val plays = assertIs<AsyncState.Success<List<Play>>>(viewModel.uiState.value).data
            assertEquals(setOf(collectionElementUuid, selectedElementUuid), plays.map { it.elementUuid }.toSet())
            assertEquals(collectionUuid, plays.single { it.elementUuid == collectionElementUuid }.collectionUuid)
            assertEquals(null, plays.single { it.elementUuid == selectedElementUuid }.collectionUuid)
            assertEquals(1, plays.map { it.epoch }.distinct().size)
        }

    @Test
    fun playCollectionRespectsSetInstancesCount() =
        runTest(mainDispatcherRule.testDispatcher) {
            val factory =
                RepositoryFactory.buildSqlDelight(
                    mockk<Context>(relaxed = true),
                    mainDispatcherRule.testDispatcher,
                    database = TestDatabase.createInMemory(),
                )
            val viewModel = PlayViewModel(factory.playRepository, factory.setRepository, factory.collectionRepository, factory.settingsRepository)

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.collectionsState.collect {}
            }

            advanceUntilIdle()

            val collectionUuid = UUID.randomUUID().toString()
            val setUuidA = UUID.randomUUID().toString()
            val setUuidB = UUID.randomUUID().toString()
            val elementUuidA = UUID.randomUUID().toString()
            val elementUuidB = UUID.randomUUID().toString()

            val collection = ChanceCollection(uuid = collectionUuid, name = "C1", selected = true)
            val setA = ChanceSet(uuid = setUuidA, title = "Set A", turns = 1)
            val setB = ChanceSet(uuid = setUuidB, title = "Set B", turns = 1)
            val elementA = Element(uuid = elementUuidA, setUuid = setUuidA, value = 1, valueOverride = 1)
            val elementB = Element(uuid = elementUuidB, setUuid = setUuidB, value = 2, valueOverride = 2)

            val collectionSetA = CollectionSet(collectionUuid = collectionUuid, setUuid = setUuidA, instances = 1)
            val collectionSetB = CollectionSet(collectionUuid = collectionUuid, setUuid = setUuidB, instances = 2)

            factory.collectionRepository.store(collection)
            factory.setRepository.store(setA)
            factory.setRepository.store(setB)
            factory.setRepository.store(elementA)
            factory.setRepository.store(elementB)
            factory.collectionRepository.store(collectionSetA)
            factory.collectionRepository.store(collectionSetB)
            advanceUntilIdle()

            viewModel.onAddPlayClicked()
            advanceUntilIdle()

            val playsState = assertIs<AsyncState.Success<List<Play>>>(viewModel.uiState.value)
            assertEquals(3, playsState.data.size)
            assertEquals(1, playsState.data.count { it.elementUuid == elementUuidA })
            assertEquals(2, playsState.data.count { it.elementUuid == elementUuidB })
        }

    @Test
    fun collectionScoreModifierAppliesToEachInstanceFinalTurn() =
        runTest(mainDispatcherRule.testDispatcher) {
            val factory = repositories()
            val viewModel = PlayViewModel(factory.playRepository, factory.setRepository, factory.collectionRepository, factory.settingsRepository)

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.collectionsState.collect {}
            }
            advanceUntilIdle()

            val collectionUuid = UUID.randomUUID().toString()
            val setUuid = UUID.randomUUID().toString()
            val elementUuid = UUID.randomUUID().toString()
            factory.collectionRepository.store(ChanceCollection(uuid = collectionUuid, name = "C1", selected = true))
            factory.setRepository.store(
                ChanceSet(uuid = setUuid, title = "D6", turns = 2, modifyScoreValue = 5),
            )
            factory.setRepository.store(Element(uuid = elementUuid, setUuid = setUuid, value = 1, valueOverride = 4))
            factory.collectionRepository.store(
                CollectionSet(collectionUuid = collectionUuid, setUuid = setUuid, instances = 2),
            )
            advanceUntilIdle()

            viewModel.onAddPlayClicked()
            advanceUntilIdle()

            val plays = assertIs<AsyncState.Success<List<Play>>>(viewModel.uiState.value).data
            assertEquals(4, plays.size)
            assertEquals(2, plays.count { it.turnIndex == 1 && it.scoreAdjustment == 5 && it.score == 9 })
            assertEquals(2, plays.count { it.turnIndex == 0 && it.scoreAdjustment == 0 && it.score == 4 })
        }

    @Test
    fun setSelectionWriteFailureDoesNotLeaveOptimisticStateVisible() =
        runTest(mainDispatcherRule.testDispatcher) {
            val playRepository = mockk<PlayRepository>(relaxed = true)
            val setRepository = mockk<SetRepository>(relaxed = true)

            val setUuid = UUID.randomUUID().toString()
            val set = ChanceSet(uuid = setUuid, title = "D6", selected = false)
            val error = ChanceError("Database error")

            val setsFlow = MutableStateFlow(Result.success(listOf(set)))
            coEvery { setRepository.getSets() } returns setsFlow
            coEvery { setRepository.store(any<ChanceSet>()) } returns
                Result.failure(
                    com.github.jameshnsears.chance.domain.error
                        .ChanceErrorException(error),
                )

            val viewModel = PlayViewModel(playRepository, setRepository, collectionRepository, settingsRepository)
            val events = mutableListOf<PlayViewModel.PlaysUiEvent>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiEvents.collect { event ->
                    events.add(event)
                }
            }
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.setsState.collect {}
            }
            advanceUntilIdle()

            val initialState = assertIs<AsyncState.Success<List<ChanceSet>>>(viewModel.setsState.value)
            assertEquals(false, initialState.data.first().selected)

            viewModel.onToggleSetSelected(set)
            advanceUntilIdle()

            val finalState = assertIs<AsyncState.Success<List<ChanceSet>>>(viewModel.setsState.value)
            assertEquals(false, finalState.data.first().selected)
            assertTrue(events.any { it is PlayViewModel.PlaysUiEvent.Error })
        }

    @Test
    fun collectionSelectionWriteFailureDoesNotLeaveOptimisticStateVisible() =
        runTest(mainDispatcherRule.testDispatcher) {
            val playRepository = mockk<PlayRepository>(relaxed = true)
            val setRepository = mockk<SetRepository>(relaxed = true)
            val collectionRepository = mockk<CollectionRepository>(relaxed = true)

            val collectionUuid = UUID.randomUUID().toString()
            val collection = ChanceCollection(uuid = collectionUuid, name = "C1", selected = false)
            val error = ChanceError("Database error")

            val collectionsFlow = MutableStateFlow(Result.success(listOf(collection)))
            coEvery { collectionRepository.getCollections() } returns collectionsFlow
            coEvery { collectionRepository.store(any<ChanceCollection>()) } returns
                Result.failure(
                    com.github.jameshnsears.chance.domain.error
                        .ChanceErrorException(error),
                )

            val viewModel = PlayViewModel(playRepository, setRepository, collectionRepository, settingsRepository)
            val events = mutableListOf<PlayViewModel.PlaysUiEvent>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiEvents.collect { event ->
                    events.add(event)
                }
            }
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.collectionsState.collect {}
            }
            advanceUntilIdle()

            val initialState = assertIs<AsyncState.Success<List<ChanceCollection>>>(viewModel.collectionsState.value)
            assertEquals(false, initialState.data.first().selected)

            viewModel.onToggleCollectionSelected(collection)
            advanceUntilIdle()

            val finalState = assertIs<AsyncState.Success<List<ChanceCollection>>>(viewModel.collectionsState.value)
            assertEquals(false, finalState.data.first().selected)
            assertTrue(events.any { it is PlayViewModel.PlaysUiEvent.Error })
        }

    @Test
    fun playSelectionDataQueryFailureCreatesNoPlayAndEmitsOriginalError() =
        runTest(mainDispatcherRule.testDispatcher) {
            val playRepository = mockk<PlayRepository>(relaxed = true)
            val setRepository = mockk<SetRepository>(relaxed = true)
            val collectionRepository = mockk<CollectionRepository>(relaxed = true)

            val error = ChanceError("Play selection query error")
            coEvery { playRepository.getPlaySelectionData() } returns
                Result.failure(
                    com.github.jameshnsears.chance.domain.error
                        .ChanceErrorException(error),
                )

            val viewModel = PlayViewModel(playRepository, setRepository, collectionRepository, settingsRepository)
            val events = mutableListOf<PlayViewModel.PlaysUiEvent>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiEvents.collect { event ->
                    events.add(event)
                }
            }
            advanceUntilIdle()

            viewModel.onAddPlayClicked()
            advanceUntilIdle()

            coVerify(exactly = 0) { playRepository.store(any<Play>()) }
            coVerify(exactly = 0) { playRepository.store(any<List<Play>>()) }
            coVerify(exactly = 0) { setRepository.getSets() }
            assertEquals(1, events.size)
            val event = assertIs<PlayViewModel.PlaysUiEvent.Error>(events.first())
            assertEquals(error, event.error)
        }

    @Test
    fun rollCollectionFetchesPlaySelectionDataInSingleQuery() =
        runTest(mainDispatcherRule.testDispatcher) {
            val playRepository = mockk<PlayRepository>(relaxed = true)
            val setRepository = mockk<SetRepository>(relaxed = true)
            val collectionRepository = mockk<CollectionRepository>(relaxed = true)

            val collectionUuid = UUID.randomUUID().toString()
            val setUuid1 = UUID.randomUUID().toString()
            val setUuid2 = UUID.randomUUID().toString()

            val collection = ChanceCollection(uuid = collectionUuid, name = "C1", selected = true)
            val set1 = ChanceSet(uuid = setUuid1, title = "D6", turns = 1)
            val set2 = ChanceSet(uuid = setUuid2, title = "D20", turns = 1)
            val element1 = Element(uuid = UUID.randomUUID().toString(), setUuid = setUuid1, value = 1, valueOverride = 3)
            val element2 = Element(uuid = UUID.randomUUID().toString(), setUuid = setUuid2, value = 1, valueOverride = 5)

            val collectionSets =
                listOf(
                    CollectionSet(collectionUuid = collectionUuid, setUuid = setUuid1, instances = 1),
                    CollectionSet(collectionUuid = collectionUuid, setUuid = setUuid2, instances = 1),
                )

            val selectionData =
                PlaySelectionData(
                    collections = listOf(collection),
                    collectionSets = collectionSets,
                    sets = listOf(set1, set2),
                    elements = listOf(element1, element2),
                )

            coEvery { playRepository.getPlaySelectionData() } returns Result.success(selectionData)
            coEvery { playRepository.store(any<List<Play>>()) } returns Result.success(Unit)

            val viewModel = PlayViewModel(playRepository, setRepository, collectionRepository, settingsRepository)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }
            advanceUntilIdle()

            viewModel.onAddPlayClicked()
            advanceUntilIdle()

            coVerify(exactly = 1) { playRepository.getPlaySelectionData() }
            coVerify(exactly = 0) { collectionRepository.getCollections() }
            coVerify(exactly = 0) { setRepository.getElements(any<List<String>>()) }
            coVerify(exactly = 0) { setRepository.getElements(any<String>()) }
        }

    @Test
    fun playGroupsElementsBySetDisplayIndexWhenShuffleIsDisabled() =
        runTest(mainDispatcherRule.testDispatcher) {
            val playRepository = mockk<PlayRepository>(relaxed = true)
            val setRepository = mockk<SetRepository>(relaxed = true)
            val collectionRepository = mockk<CollectionRepository>(relaxed = true)

            val laterSetUuid = UUID.randomUUID().toString()
            val earlierSetUuid = UUID.randomUUID().toString()
            val laterSetElementUuid = UUID.randomUUID().toString()
            val earlierSetElementUuid = UUID.randomUUID().toString()
            val selectionData =
                PlaySelectionData(
                    sets =
                        listOf(
                            ChanceSet(uuid = laterSetUuid, title = "Later", selected = true, displayIndex = 1),
                            ChanceSet(uuid = earlierSetUuid, title = "Earlier", selected = true, displayIndex = 0),
                        ),
                    elements =
                        listOf(
                            Element(uuid = laterSetElementUuid, setUuid = laterSetUuid, value = 1, valueOverride = 1),
                            Element(uuid = earlierSetElementUuid, setUuid = earlierSetUuid, value = 1, valueOverride = 1),
                        ),
                )
            coEvery { playRepository.getPlaySelectionData() } returns Result.success(selectionData)
            coEvery { playRepository.store(any<List<Play>>()) } returns Result.success(Unit)

            val viewModel = PlayViewModel(playRepository, setRepository, collectionRepository, settingsRepository)
            viewModel.onAddPlayClicked()
            advanceUntilIdle()

            coVerify(exactly = 1) {
                playRepository.store(
                    match<List<Play>> { plays ->
                        plays.map { it.elementUuid } == listOf(earlierSetElementUuid, laterSetElementUuid)
                    },
                )
            }
        }

    @Test
    fun missingCollectionSetsEmitsError() =
        runTest(mainDispatcherRule.testDispatcher) {
            val playRepository = mockk<PlayRepository>(relaxed = true)
            val setRepository = mockk<SetRepository>(relaxed = true)
            val collectionRepository = mockk<CollectionRepository>(relaxed = true)

            val collectionUuid = UUID.randomUUID().toString()
            val collection = ChanceCollection(uuid = collectionUuid, name = "C1", selected = true)
            val selectionData =
                PlaySelectionData(
                    collections = listOf(collection),
                    collectionSets = emptyList(),
                )

            coEvery { playRepository.getPlaySelectionData() } returns Result.success(selectionData)

            val viewModel = PlayViewModel(playRepository, setRepository, collectionRepository, settingsRepository)
            val events = mutableListOf<PlayViewModel.PlaysUiEvent>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiEvents.collect { event ->
                    events.add(event)
                }
            }
            advanceUntilIdle()

            viewModel.onAddPlayClicked()
            advanceUntilIdle()

            coVerify(exactly = 0) { playRepository.store(any<Play>()) }
            coVerify(exactly = 0) { playRepository.store(any<List<Play>>()) }
            assertEquals(1, events.size)
            val event = assertIs<PlayViewModel.PlaysUiEvent.Error>(events.first())
            assertEquals("No collection sets available", event.error.throwable.message)
        }

    @Test
    fun missingElementsEmitsError() =
        runTest(mainDispatcherRule.testDispatcher) {
            val playRepository = mockk<PlayRepository>(relaxed = true)
            val setRepository = mockk<SetRepository>(relaxed = true)
            val collectionRepository = mockk<CollectionRepository>(relaxed = true)

            val setUuid = UUID.randomUUID().toString()
            val set = ChanceSet(uuid = setUuid, title = "D6", selected = true)
            val selectionData =
                PlaySelectionData(
                    collections = emptyList(),
                    sets = listOf(set),
                    elements = emptyList(),
                )

            coEvery { playRepository.getPlaySelectionData() } returns Result.success(selectionData)

            val viewModel = PlayViewModel(playRepository, setRepository, collectionRepository, settingsRepository)
            val events = mutableListOf<PlayViewModel.PlaysUiEvent>()
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiEvents.collect { event ->
                    events.add(event)
                }
            }
            advanceUntilIdle()

            viewModel.onAddPlayClicked()
            advanceUntilIdle()

            coVerify(exactly = 0) { playRepository.store(any<Play>()) }
            coVerify(exactly = 0) { playRepository.store(any<List<Play>>()) }
            assertEquals(1, events.size)
            val event = assertIs<PlayViewModel.PlaysUiEvent.Error>(events.first())
            assertEquals("No elements available", event.error.throwable.message)
        }

    @Test
    fun successfulEmptyCollectionSelectionFallsBackToRollSet() =
        runTest(mainDispatcherRule.testDispatcher) {
            val factory = repositories()

            val setUuid = UUID.randomUUID().toString()
            val elementUuid = UUID.randomUUID().toString()
            val set = ChanceSet(uuid = setUuid, title = "D6", turns = 1, selected = true)
            val element = Element(uuid = elementUuid, setUuid = setUuid, value = 1, valueOverride = 2)
            factory.setRepository.store(set)
            factory.setRepository.store(element)

            val viewModel = PlayViewModel(factory.playRepository, factory.setRepository, factory.collectionRepository, factory.settingsRepository)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }
            advanceUntilIdle()

            viewModel.onAddPlayClicked()
            advanceUntilIdle()

            val playsState = assertIs<AsyncState.Success<List<Play>>>(viewModel.uiState.value)
            assertEquals(1, playsState.data.size)
            assertEquals(elementUuid, playsState.data.first().elementUuid)
        }
}
