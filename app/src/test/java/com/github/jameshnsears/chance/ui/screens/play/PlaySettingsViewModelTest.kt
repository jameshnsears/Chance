package com.github.jameshnsears.chance.ui.screens.play

import android.content.Context
import com.github.jameshnsears.chance.data.repository.RepositoryFactory
import com.github.jameshnsears.chance.data.repository.TestDatabase
import com.github.jameshnsears.chance.domain.error.toChanceError
import com.github.jameshnsears.chance.domain.model.Settings
import com.github.jameshnsears.chance.domain.repository.SettingsRepository
import com.github.jameshnsears.chance.testing.MainDispatcherRule
import com.github.jameshnsears.chance.testing.TimberRule
import com.github.jameshnsears.chance.ui.common.AsyncState
import com.github.jameshnsears.chance.ui.screens.play.settings.PlaySettingsViewModel
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.test.assertIs

@OptIn(ExperimentalCoroutinesApi::class)
class PlaySettingsViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val timberRule = TimberRule()

    private suspend fun settingsRepository(): SettingsRepository {
        val factory =
            RepositoryFactory.buildSqlDelight(
                mockk<Context>(relaxed = true),
                mainDispatcherRule.testDispatcher,
                database = TestDatabase.createInMemory(),
            )
        factory.settingsRepository.store(Settings())
        return factory.settingsRepository
    }

    @Test
    fun uiStateInitialState() =
        runTest(mainDispatcherRule.testDispatcher) {
            val settingsRepo = settingsRepository()
            val viewModel = PlaySettingsViewModel(settingsRepo)

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            advanceUntilIdle()

            val state = assertIs<AsyncState.Success<Settings?>>(viewModel.uiState.value)
            assertTrue(state.data != null)
        }

    @Test
    fun updateSettingPersistsChanges() =
        runTest(mainDispatcherRule.testDispatcher) {
            val settingsRepo = settingsRepository()
            val viewModel = PlaySettingsViewModel(settingsRepo)

            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }

            advanceUntilIdle()

            viewModel.onUpdateSetting { it.copy(playIndexTime = true) }
            advanceUntilIdle()

            val updatedSettings = settingsRepo.getSettings().first()
            assertTrue(updatedSettings.getOrNull()?.playIndexTime == true)
        }

    @Test
    fun rapidUpdatesWhileWriteSuspendedPersistsLatest() =
        runTest(mainDispatcherRule.testDispatcher) {
            val repository = mockk<SettingsRepository>(relaxed = true)
            every { repository.getSettings() } returns flowOf(Result.success(Settings()))

            val storeStarted = CompletableDeferred<Unit>()
            val releaseStore = CompletableDeferred<Unit>()
            val storedValues = mutableListOf<Float>()

            coEvery { repository.store(any()) } coAnswers {
                val settings = arg<Settings>(0)
                storedValues.add(settings.resize)
                storeStarted.complete(Unit)
                releaseStore.await()
                Result.success(Unit)
            }

            val viewModel = PlaySettingsViewModel(repository)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }
            advanceUntilIdle()

            viewModel.onUpdateSetting { it.copy(resize = 1.0f) }
            storeStarted.await()

            viewModel.onUpdateSetting { it.copy(resize = 2.0f) }
            viewModel.onUpdateSetting { it.copy(resize = 3.0f) }

            releaseStore.complete(Unit)
            advanceUntilIdle()

            assertEquals(listOf(1.0f, 3.0f), storedValues)
        }

    @Test
    fun updatesIgnoredWhenLoadingOrError() =
        runTest(mainDispatcherRule.testDispatcher) {
            val repository = mockk<SettingsRepository>(relaxed = true)
            every { repository.getSettings() } returns
                flowOf(
                    Result.failure(
                        com.github.jameshnsears.chance.domain.error
                            .ChanceErrorException(Exception("error").toChanceError()),
                    ),
                )

            val viewModel = PlaySettingsViewModel(repository)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }
            advanceUntilIdle()

            assertIs<AsyncState.Error>(viewModel.uiState.value)

            viewModel.onUpdateSetting { it.copy(playIndexTime = true) }
            advanceUntilIdle()

            coVerify(exactly = 0) { repository.store(any()) }
        }

    @Test
    fun defaultsUsedAfterSuccessfulNoSettingsRowResult() =
        runTest(mainDispatcherRule.testDispatcher) {
            val repository = mockk<SettingsRepository>(relaxed = true)
            every { repository.getSettings() } returns flowOf(Result.success(null))
            coEvery { repository.store(any()) } returns Result.success(Unit)

            val viewModel = PlaySettingsViewModel(repository)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }
            advanceUntilIdle()

            val state = assertIs<AsyncState.Success<Settings?>>(viewModel.uiState.value)
            assertEquals(null, state.data)

            viewModel.onUpdateSetting { it.copy(playIndexTime = true) }
            advanceUntilIdle()

            coVerify(exactly = 1) { repository.store(match { it.playIndexTime }) }
        }

    @Test
    fun failedWriteDiscardsOptimisticValueForLaterUpdate() =
        runTest(mainDispatcherRule.testDispatcher) {
            val repository = mockk<SettingsRepository>(relaxed = true)
            every { repository.getSettings() } returns flowOf(Result.success(Settings(playIndexTime = false, shuffleSets = false)))

            val storedSettingsList = mutableListOf<Settings>()
            coEvery { repository.store(any()) } answers {
                val settings = arg<Settings>(0)
                storedSettingsList.add(settings)
                if (storedSettingsList.size == 1) {
                    Result.failure(
                        com.github.jameshnsears.chance.domain.error
                            .ChanceErrorException(Exception("save failed").toChanceError()),
                    )
                } else {
                    Result.success(Unit)
                }
            }

            val viewModel = PlaySettingsViewModel(repository)
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
                viewModel.uiState.collect {}
            }
            advanceUntilIdle()

            viewModel.onUpdateSetting { it.copy(playIndexTime = true) }
            advanceUntilIdle()

            assertEquals(1, storedSettingsList.size)
            assertTrue(storedSettingsList[0].playIndexTime)

            viewModel.onUpdateSetting { it.copy(shuffleSets = true) }
            advanceUntilIdle()

            assertEquals(2, storedSettingsList.size)

            assertFalse(storedSettingsList[1].playIndexTime)
            assertTrue(storedSettingsList[1].shuffleSets)
        }
}
