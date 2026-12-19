package com.github.jameshnsears.chance.ui.common

import com.github.jameshnsears.chance.domain.error.ChanceError
import com.github.jameshnsears.chance.domain.model.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsPersistenceHelperTest {
    @Test
    fun updatesRequireSuccessAndDebounceUsingPendingSettings() =
        runTest {
            val settingsState = MutableStateFlow<AsyncState<Settings?>>(AsyncState.Loading)
            val storedSettings = mutableListOf<Settings>()
            val persistence =
                SettingsPersistenceHelper(
                    backgroundScope,
                    settingsState,
                    { settings ->
                        storedSettings.add(settings)
                        Result.success(Unit)
                    },
                    {},
                    {},
                )

            runCurrent()
            persistence.update { it.copy(history = true) }
            settingsState.value = AsyncState.Error(ChanceError.dataOperation(IllegalStateException()))
            persistence.update { it.copy(history = true) }
            runCurrent()
            advanceTimeBy(250.milliseconds)
            runCurrent()
            assertTrue(storedSettings.isEmpty())

            settingsState.value = AsyncState.Success(null)

            runCurrent()
            persistence.update { it.copy(history = true) }
            persistence.update { it.copy(resize = 3.0f) }
            runCurrent()
            advanceTimeBy(99.milliseconds)
            runCurrent()
            assertTrue(storedSettings.isEmpty())

            advanceTimeBy(1.milliseconds)
            runCurrent()

            assertEquals(listOf(Settings(history = true, resize = 3.0f)), storedSettings)
        }

    @Test
    fun newerSettingsCancelInFlightWriteAndPersistLatestComposedValue() =
        runTest {
            val settingsState = MutableStateFlow<AsyncState<Settings?>>(AsyncState.Success(Settings()))
            val storedSettings = mutableListOf<Settings>()
            val persistence =
                SettingsPersistenceHelper(
                    backgroundScope,
                    settingsState,
                    { settings ->
                        storedSettings.add(settings)
                        if (storedSettings.size == 1) {
                            awaitCancellation()
                        }
                        Result.success(Unit)
                    },
                    {},
                    {},
                )

            runCurrent()
            persistence.update { it.copy(resize = 1.0f) }
            runCurrent()
            advanceTimeBy(200.milliseconds)
            runCurrent()

            persistence.update { it.copy(history = true) }
            persistence.update { it.copy(resize = 3.0f) }
            runCurrent()
            advanceTimeBy(200.milliseconds)
            runCurrent()

            assertEquals(
                listOf(Settings(resize = 1.0f), Settings(resize = 3.0f, history = true)),
                storedSettings,
            )
        }

    @Test
    fun failedWriteClearsPendingSettingsAndReportsFailure() =
        runTest {
            val settingsState =
                MutableStateFlow<AsyncState<Settings?>>(
                    AsyncState.Success(Settings(playIndexTime = false, shuffleSets = false)),
                )
            val storedSettings = mutableListOf<Settings>()
            val failures = mutableListOf<Throwable>()
            val persistence =
                SettingsPersistenceHelper(
                    backgroundScope,
                    settingsState,
                    { settings ->
                        storedSettings.add(settings)
                        if (storedSettings.size == 1) {
                            Result.failure(IllegalStateException("save failed"))
                        } else {
                            Result.success(Unit)
                        }
                    },
                    {},
                    failures::add,
                )

            runCurrent()
            persistence.update { it.copy(playIndexTime = true) }
            runCurrent()
            advanceTimeBy(200.milliseconds)
            runCurrent()

            persistence.update { it.copy(shuffleSets = true) }
            runCurrent()
            advanceTimeBy(200.milliseconds)
            runCurrent()

            assertEquals(false, storedSettings[1].playIndexTime)
            assertEquals(true, storedSettings[1].shuffleSets)
            assertEquals(1, failures.size)
        }

    @Test
    fun cancellingScopeCancelsStoreWithoutReportingFailure() =
        runTest {
            val helperJob = SupervisorJob()
            val settingsState = MutableStateFlow<AsyncState<Settings?>>(AsyncState.Success(Settings()))
            var storeCancelled = false
            var reportedFailure = false
            val persistence =
                SettingsPersistenceHelper(
                    CoroutineScope(helperJob + StandardTestDispatcher(testScheduler)),
                    settingsState,
                    {
                        try {
                            awaitCancellation()
                        } finally {
                            storeCancelled = true
                        }
                    },
                    {},
                    { reportedFailure = true },
                )

            runCurrent()
            persistence.update { it.copy(history = true) }
            runCurrent()
            advanceTimeBy(200.milliseconds)
            runCurrent()

            helperJob.cancel()
            runCurrent()

            assertTrue(storeCancelled)
            assertFalse(reportedFailure)
        }
}
