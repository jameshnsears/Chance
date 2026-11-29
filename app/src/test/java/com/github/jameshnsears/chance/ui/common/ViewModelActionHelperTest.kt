package com.github.jameshnsears.chance.ui.common

import com.github.jameshnsears.chance.data.repository.RepositoryFactory
import com.github.jameshnsears.chance.data.repository.TestDatabase
import com.github.jameshnsears.chance.domain.model.Settings
import com.github.jameshnsears.chance.testing.MainDispatcherRule
import com.github.jameshnsears.chance.ui.screens.play.settings.PlaySettingsViewModel
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelActionHelperTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun emitEventDeliversEventsQueuedBeforeCollectorStarts() =
        runTest(mainDispatcherRule.testDispatcher) {
            val helper = ViewModelActionHelper<Int>(this)
            val expectedEvents = (0 until 100).toList()
            val receivedEvents = mutableListOf<Int>()

            expectedEvents.forEach(helper::emitEvent)

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                helper.uiEvents.take(expectedEvents.size).toList(receivedEvents)
            }
            advanceUntilIdle()

            assertEquals(expectedEvents, receivedEvents)
        }

    @Test
    fun helperStateInInitializesLoadingAndSucceeds() =
        runTest(mainDispatcherRule.testDispatcher) {
            val factory =
                RepositoryFactory.buildSqlDelight(
                    mockk(relaxed = true),
                    mainDispatcherRule.testDispatcher,
                    database = TestDatabase.createInMemory(),
                )
            factory.settingsRepository.store(Settings())
            val viewModel = PlaySettingsViewModel(factory.settingsRepository)

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            advanceUntilIdle()

            assertIs<AsyncState.Success<Settings?>>(viewModel.uiState.value)
        }

    @Test
    fun launchWithSavingPreventsConcurrentLaunches() =
        runTest(mainDispatcherRule.testDispatcher) {
            val helper = ViewModelActionHelper<Unit>(this)
            val blockStarted = CompletableDeferred<Unit>()
            val releaseBlock = CompletableDeferred<Unit>()
            var secondBlockRan = false

            helper.launchWithSaving {
                blockStarted.complete(Unit)
                releaseBlock.await()
            }
            advanceUntilIdle()
            blockStarted.await()
            assertTrue(helper.isSaving.value)

            helper.launchWithSaving {
                secondBlockRan = true
            }
            advanceUntilIdle()
            assertFalse(secondBlockRan)

            releaseBlock.complete(Unit)
            advanceUntilIdle()
            assertFalse(helper.isSaving.value)
        }
}
