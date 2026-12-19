package com.github.jameshnsears.chance.ui.initialize

import android.app.Application
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.github.jameshnsears.chance.data.repository.ChanceRepository
import com.github.jameshnsears.chance.domain.error.ChanceError
import com.github.jameshnsears.chance.domain.error.ChanceErrorException
import com.github.jameshnsears.chance.testing.MainDispatcherRule
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.util.concurrent.TimeoutException
import kotlin.test.assertIs
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class InitializeViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    private val application: Application = mockk(relaxed = true)
    private var initializeRepository: suspend (Context) -> Result<ChanceRepository> = {
        Result.success(mockk(relaxed = true))
    }

    @Test
    fun successfulInitializationEmitsSuccess() =
        runTest(mainDispatcherRule.testDispatcher) {
            val components = mockk<ChanceRepository>(relaxed = true)
            initializeRepository = { Result.success(components) }
            val viewModel = InitializeViewModel(application, initializeRepository)

            advanceUntilIdle()

            val state = assertIs<InitializeViewModel.UiState.Success>(viewModel.uiState.value)
            assertSame(components, state.components)
        }

    @Test
    fun failedInitializationEmitsError() =
        runTest(mainDispatcherRule.testDispatcher) {
            val error = ChanceError.dataOperation(IllegalStateException("initialization failed"))
            initializeRepository = { Result.failure(ChanceErrorException(error)) }

            val viewModel = InitializeViewModel(application, initializeRepository)

            advanceUntilIdle()

            val state = assertIs<InitializeViewModel.UiState.Error>(viewModel.uiState.value)
            assertIs<ChanceError>(state.error)
        }

    @Test
    fun initializationTimeoutEmitsError() =
        runTest(mainDispatcherRule.testDispatcher) {
            initializeRepository = {
                delay(Long.MAX_VALUE.milliseconds)
                Result.success(mockk<ChanceRepository>(relaxed = true))
            }

            val viewModel = InitializeViewModel(application, initializeRepository)

            advanceTimeBy(10_000.milliseconds)
            advanceUntilIdle()

            val state = assertIs<InitializeViewModel.UiState.Error>(viewModel.uiState.value)
            assertIs<TimeoutException>(state.error.throwable)
            assertEquals("system", state.error.code)
        }

    @Test
    fun databaseRecoveryClosesOldRepositoryDeletesDatabaseAndReinitializesDefaults() =
        runTest(mainDispatcherRule.testDispatcher) {
            val oldComponents = mockk<ChanceRepository>(relaxed = true)
            val newComponents = mockk<ChanceRepository>(relaxed = true)
            val databaseFile = temporaryFolder.newFile("chance-recovery.db")
            every { application.getDatabasePath("chance.db") } returns databaseFile
            every { application.deleteDatabase("chance.db") } answers {
                databaseFile.delete()
                true
            }
            var initializationCount = 0
            initializeRepository = {
                initializationCount++
                Result.success(if (initializationCount == 1) oldComponents else newComponents)
            }
            val viewModel =
                InitializeViewModel(
                    application,
                    initializeRepository,
                    mainDispatcherRule.testDispatcher,
                )

            advanceUntilIdle()

            viewModel.recreateRepositoryWithDefaults()
            advanceUntilIdle()

            val state = assertIs<InitializeViewModel.UiState.Success>(viewModel.uiState.value)
            assertSame(newComponents, state.components)
            verify { oldComponents.close() }
            verify { application.deleteDatabase("chance.db") }
        }

    @Test
    fun databaseRecoveryClearsRepositoryViewModelsBeforeClosingRepository() =
        runTest(mainDispatcherRule.testDispatcher) {
            val oldComponents = mockk<ChanceRepository>(relaxed = true)
            val newComponents = mockk<ChanceRepository>(relaxed = true)
            var oldViewModelCleared = false
            var repositoryClosedAfterViewModel = false
            every { oldComponents.close() } answers {
                repositoryClosedAfterViewModel = oldViewModelCleared
            }
            val databaseFile = temporaryFolder.newFile("chance-recovery.db")
            every { application.getDatabasePath("chance.db") } returns databaseFile
            every { application.deleteDatabase("chance.db") } answers {
                databaseFile.delete()
                true
            }
            var initializationCount = 0
            initializeRepository = {
                initializationCount++
                Result.success(if (initializationCount == 1) oldComponents else newComponents)
            }
            val viewModel = InitializeViewModel(application, initializeRepository, mainDispatcherRule.testDispatcher)
            advanceUntilIdle()

            val oldChildViewModel =
                ViewModelProvider(
                    viewModel.repositoryViewModelStoreOwner,
                    viewModelFactory {
                        initializer { TrackingViewModel { oldViewModelCleared = true } }
                    },
                )[TrackingViewModel::class.java]

            viewModel.recreateRepositoryWithDefaults()

            assertTrue(oldViewModelCleared)
            advanceUntilIdle()
            assertTrue(repositoryClosedAfterViewModel)

            val newChildViewModel =
                ViewModelProvider(
                    viewModel.repositoryViewModelStoreOwner,
                    viewModelFactory { initializer { TrackingViewModel {} } },
                )[TrackingViewModel::class.java]
            assertNotSame(oldChildViewModel, newChildViewModel)
        }

    private class TrackingViewModel(
        private val onClearedCallback: () -> Unit,
    ) : ViewModel() {
        override fun onCleared() {
            onClearedCallback()
        }
    }
}
