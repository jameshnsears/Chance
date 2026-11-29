package com.github.jameshnsears.chance.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.data.importexport.ImportExportService
import com.github.jameshnsears.chance.data.repository.preview.PreviewRepositoryState
import com.github.jameshnsears.chance.data.repository.preview.datasource.PreviewRepositoryStateStore
import com.github.jameshnsears.chance.domain.error.ChanceError
import com.github.jameshnsears.chance.domain.error.ChanceErrorException
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.ChanceSetWithImages
import com.github.jameshnsears.chance.domain.model.LockedPlay
import com.github.jameshnsears.chance.domain.model.Play
import com.github.jameshnsears.chance.domain.model.Settings
import com.github.jameshnsears.chance.domain.repository.CollectionRepository
import com.github.jameshnsears.chance.domain.repository.ImageRepository
import com.github.jameshnsears.chance.domain.repository.LockedPlayRepository
import com.github.jameshnsears.chance.domain.repository.PlayRepository
import com.github.jameshnsears.chance.domain.repository.SetRepository
import com.github.jameshnsears.chance.domain.repository.SettingsRepository
import com.github.jameshnsears.chance.ui.common.AsyncState
import com.github.jameshnsears.chance.ui.screens.collection.CollectionScreenContent
import com.github.jameshnsears.chance.ui.screens.collection.CollectionViewModel
import com.github.jameshnsears.chance.ui.screens.play.PlayScoreSpeaker
import com.github.jameshnsears.chance.ui.screens.play.PlayScreenContent
import com.github.jameshnsears.chance.ui.screens.play.PlayViewModel
import com.github.jameshnsears.chance.ui.screens.set.SetScreenContent
import com.github.jameshnsears.chance.ui.screens.set.SetViewModel
import com.github.jameshnsears.chance.ui.theme.ChanceTheme
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AsyncScreenStateTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun setsLoadingTransitionsToLocalizedEmptyState() {
        val fixture = Fixture()
        showSets(fixture)

        assertLoading(SET_EMPTY_STATE_IDS)

        fixture.repositories.setsWithImages.tryEmit(Result.success(emptyList()))

        waitForText(R.string.sets_screen_empty_01)
        SET_EMPTY_STATE_IDS.forEach { assertTextDisplayed(it) }
    }

    @Test
    fun setsLoadingTransitionsToLocalizedErrorInsteadOfEmptyState() {
        val fixture = Fixture()
        showSets(fixture)

        assertLoading(SET_EMPTY_STATE_IDS)

        fixture.repositories.setsWithImages.tryEmit(persistenceFailure())

        waitForText(R.string.error_persistence)
        assertTextDisplayed(R.string.error_persistence)
        SET_EMPTY_STATE_IDS.forEach { assertTextAbsent(it) }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun setsReloadDoesNotRenderPreviouslyLoadedRowsWhileLoading() {
        val fixture = Fixture()
        val viewModel = showSets(fixture)
        val staleSet =
            ChanceSetWithImages(
                chanceSet = ChanceSet(uuid = STALE_SET_UUID, title = STALE_SET_TITLE),
                images = emptyList(),
            )
        fixture.repositories.setsWithImages.tryEmit(Result.success(listOf(staleSet)))
        waitForText(STALE_SET_TITLE)

        fixture.repositories.setsWithImages.resetReplayCache()
        viewModel.onResetAppClicked()

        composeTestRule.waitUntil(timeoutMillis = WAIT_TIMEOUT_MILLIS) {
            viewModel.uiState.value is AsyncState.Loading
        }
        composeTestRule.waitForIdle()
        assertTextAbsent(STALE_SET_TITLE)
        assertLoading(SET_EMPTY_STATE_IDS)

        fixture.repositories.setsWithImages.tryEmit(Result.success(emptyList()))
        waitForText(R.string.sets_screen_empty_01)
        SET_EMPTY_STATE_IDS.forEach { assertTextDisplayed(it) }
    }

    @Test
    fun collectionsLoadingTransitionsToLocalizedEmptyState() {
        val fixture = Fixture()
        showCollections(fixture)

        assertLoading(listOf(R.string.collections_screen_empty))

        fixture.repositories.collections.tryEmit(Result.success(emptyList()))

        waitForText(R.string.collections_screen_empty)
        assertTextDisplayed(R.string.collections_screen_empty)
    }

    @Test
    fun collectionsLoadingTransitionsToLocalizedErrorInsteadOfEmptyState() {
        val fixture = Fixture()
        showCollections(fixture)

        assertLoading(listOf(R.string.collections_screen_empty))

        fixture.repositories.collections.tryEmit(persistenceFailure())

        waitForText(R.string.error_persistence)
        assertTextDisplayed(R.string.error_persistence)
        assertTextAbsent(R.string.collections_screen_empty)
    }

    @Test
    fun playsLoadingTransitionsToBothLocalizedEmptyStateLines() {
        val fixture = Fixture()
        showPlays(fixture)

        assertLoading(PLAY_EMPTY_STATE_IDS)

        fixture.repositories.plays.tryEmit(Result.success(emptyList()))

        waitForText(R.string.plays_screen_empty_01)
        PLAY_EMPTY_STATE_IDS.forEach { assertTextDisplayed(it) }
    }

    @Test
    fun playsLoadingTransitionsToLocalizedErrorInsteadOfEmptyState() {
        val fixture = Fixture()
        showPlays(fixture)

        assertLoading(PLAY_EMPTY_STATE_IDS)

        fixture.repositories.plays.tryEmit(persistenceFailure())

        waitForText(R.string.error_persistence)
        assertTextDisplayed(R.string.error_persistence)
        PLAY_EMPTY_STATE_IDS.forEach { assertTextAbsent(it) }
    }

    @Test
    fun lockedPlayFailureDisplaysErrorInsteadOfTheSuccessfulEmptyState() {
        val fixture = Fixture()
        showPlays(fixture)

        fixture.repositories.plays.tryEmit(Result.success(emptyList()))
        waitForText(R.string.plays_screen_empty_01)
        PLAY_EMPTY_STATE_IDS.forEach { assertTextDisplayed(it) }

        fixture.repositories.lockedPlays.tryEmit(persistenceFailure())

        waitForText(R.string.error_persistence)
        assertTextDisplayed(R.string.error_persistence)
        PLAY_EMPTY_STATE_IDS.forEach { assertTextAbsent(it) }
    }

    private fun showSets(fixture: Fixture): SetViewModel {
        val viewModel =
            ViewModelProvider(
                composeTestRule.activity,
                SetViewModel.Factory(
                    setRepository = fixture.repositories,
                    settingsRepository = fixture.repositories,
                    importExportService =
                        ImportExportService(
                            repositoryStateStore = fixture.repositoryStateStore,
                            contentResolver = composeTestRule.activity.contentResolver,
                        ),
                    imageRepository = fixture.repositories,
                    playRepository = fixture.repositories,
                ),
            )[SetViewModel::class.java]

        composeTestRule.setContent {
            ChanceTheme {
                SetScreenContent(
                    setViewModel = viewModel,
                    listState = LazyListState(),
                )
            }
        }
        composeTestRule.waitForIdle()
        return viewModel
    }

    private fun showCollections(fixture: Fixture) {
        val viewModel =
            ViewModelProvider(
                composeTestRule.activity,
                CollectionViewModel.Factory(
                    collectionRepository = fixture.repositories,
                    setRepository = fixture.repositories,
                ),
            )[CollectionViewModel::class.java]

        composeTestRule.setContent {
            ChanceTheme {
                CollectionScreenContent(
                    collectionViewModel = viewModel,
                    onEdit = {},
                    listState = LazyListState(),
                )
            }
        }
        composeTestRule.waitForIdle()
    }

    private fun showPlays(fixture: Fixture) {
        val viewModel =
            ViewModelProvider(
                composeTestRule.activity,
                PlayViewModel.Factory(
                    playRepository = fixture.repositories,
                    setRepository = fixture.repositories,
                    collectionRepository = fixture.repositories,
                    settingsRepository = fixture.repositories,
                    lockedPlayRepository = fixture.repositories,
                ),
            )[PlayViewModel::class.java]

        composeTestRule.setContent {
            ChanceTheme {
                PlayScreenContent(
                    playViewModel = viewModel,
                    scoreSpeaker = NoOpPlayScoreSpeaker,
                    listState = LazyListState(),
                )
            }
        }
        composeTestRule.waitForIdle()
    }

    private fun assertLoading(emptyStateIds: List<Int>) {
        emptyStateIds.forEach { assertTextAbsent(it) }
        assertTextAbsent(R.string.error_persistence)
    }

    private fun waitForText(stringId: Int) {
        waitForText(composeTestRule.activity.getString(stringId))
    }

    private fun waitForText(text: String) {
        composeTestRule.waitUntil(timeoutMillis = WAIT_TIMEOUT_MILLIS) {
            composeTestRule.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun assertTextDisplayed(stringId: Int) {
        composeTestRule
            .onNodeWithText(composeTestRule.activity.getString(stringId))
            .assertIsDisplayed()
    }

    private fun assertTextAbsent(stringId: Int) {
        composeTestRule
            .onAllNodesWithText(composeTestRule.activity.getString(stringId))
            .assertCountEquals(0)
    }

    private fun assertTextAbsent(text: String) {
        composeTestRule.onAllNodesWithText(text).assertCountEquals(0)
    }

    private class Fixture {
        val repositoryStateStore =
            PreviewRepositoryStateStore(
                stateFlow = MutableStateFlow(PreviewRepositoryState()),
            )
        val repositories = ControlledRepositories(repositoryStateStore)
    }

    private class ControlledRepositories(
        private val backing: PreviewRepositoryStateStore,
    ) : SetRepository by backing,
        CollectionRepository by backing,
        PlayRepository by backing,
        SettingsRepository by backing,
        ImageRepository by backing,
        LockedPlayRepository by backing {
        val setsWithImages = MutableSharedFlow<Result<List<ChanceSetWithImages>>>(replay = 1)
        val collections = MutableSharedFlow<Result<List<ChanceCollection>>>(replay = 1)
        val plays = MutableSharedFlow<Result<List<Play>>>(replay = 1)
        private val settings = MutableSharedFlow<Result<Settings?>>(replay = 1)
        val lockedPlays = MutableSharedFlow<Result<List<LockedPlay>>>(replay = 1)
        private val sets = MutableSharedFlow<Result<List<ChanceSet>>>(replay = 1)

        init {
            settings.tryEmit(Result.success(null))
            lockedPlays.tryEmit(Result.success(emptyList()))
            sets.tryEmit(Result.success(emptyList()))
        }

        override fun getSetsWithImages(): Flow<Result<List<ChanceSetWithImages>>> = setsWithImages

        override fun getCollections(): Flow<Result<List<ChanceCollection>>> = collections

        override fun getPlays(): Flow<Result<List<Play>>> = plays

        override fun getSettings(): Flow<Result<Settings?>> = settings

        override fun getLockedPlays(): Flow<Result<List<LockedPlay>>> = lockedPlays

        override fun getSets(): Flow<Result<List<ChanceSet>>> = sets

        override suspend fun reset(): Result<Unit> = Result.success(Unit)
    }

    private object NoOpPlayScoreSpeaker : PlayScoreSpeaker {
        override fun speak(score: Long) = Unit

        override fun stop() = Unit

        override fun shutdown() = Unit
    }

    private companion object {
        const val WAIT_TIMEOUT_MILLIS = 5_000L
        const val STALE_SET_TITLE = "Stale set row"
        const val STALE_SET_UUID = "123e4567-e89b-12d3-a456-426614174000"

        fun <T> persistenceFailure(): Result<T> =
            Result.failure(
                ChanceErrorException(
                    ChanceError.dataOperation(IllegalStateException("fixture failure")),
                ),
            )

        val SET_EMPTY_STATE_IDS =
            listOf(
                R.string.sets_screen_empty_01,
                R.string.sets_screen_empty_02,
                R.string.sets_screen_empty_03,
            )
        val PLAY_EMPTY_STATE_IDS =
            listOf(
                R.string.plays_screen_empty_01,
                R.string.plays_screen_empty_02,
            )
    }
}
