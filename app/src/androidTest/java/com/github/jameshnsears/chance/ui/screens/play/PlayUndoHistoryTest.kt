package com.github.jameshnsears.chance.ui.screens.play

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.data.importexport.ImportExportService
import com.github.jameshnsears.chance.data.repository.ChanceRepository
import com.github.jameshnsears.chance.data.repository.preview.PreviewRepositoryState
import com.github.jameshnsears.chance.data.repository.preview.datasource.PreviewRepositoryStateStore
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.model.Play
import com.github.jameshnsears.chance.domain.model.Settings
import com.github.jameshnsears.chance.ui.screens.set.SetViewModel
import com.github.jameshnsears.chance.ui.theme.ChanceTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PlayUndoHistoryTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun undoAndUndoAllAreUnavailableWhenThereAreNoPlays() {
        val fixture = createFixture(includePlays = false)
        showPlayScreen(fixture)

        composeTestRule.waitUntil(timeoutMillis = WAIT_TIMEOUT_MILLIS) {
            composeTestRule
                .onAllNodesWithText(composeTestRule.activity.getString(R.string.plays_screen_empty_01))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeTestRule
            .onNodeWithText(composeTestRule.activity.getString(R.string.plays_screen_empty_01))
            .assertIsDisplayed()
        expandFilterSheet(fixture.set)

        undoButton().assertIsNotEnabled()
        undoOptionsButton().assertIsNotEnabled()
        undoAllOption().assertCountEquals(0)
        assertEquals(emptyList<Play>(), readPlays(fixture.repository))
    }

    @Test
    fun undoDeletesOnlyTheNewestPlayEpoch() {
        val fixture = createFixture()
        val earlierPlay = fixture.plays.single { it.epoch == EARLIER_EPOCH }
        val newestPlay = fixture.plays.single { it.epoch == NEWEST_EPOCH }
        showPlayScreen(fixture)
        expandFilterSheet(fixture.set)
        waitForPlayRows(fixture.plays)

        undoButton().assertIsEnabled()
        undoOptionsButton().assertIsEnabled()
        assertPlayRowDisplayed(earlierPlay)
        assertPlayRowDisplayed(newestPlay)

        undoButton().performClick()

        composeTestRule.waitUntil(timeoutMillis = WAIT_TIMEOUT_MILLIS) {
            readPlays(fixture.repository) == listOf(earlierPlay) &&
                composeTestRule.onAllNodesWithTag(playRowTag(newestPlay)).fetchSemanticsNodes().isEmpty() &&
                composeTestRule.onAllNodesWithTag(playRowTag(earlierPlay)).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onAllNodesWithTag(playRowTag(newestPlay)).assertCountEquals(0)
        assertPlayRowDisplayed(earlierPlay)
        assertEquals(listOf(earlierPlay), readPlays(fixture.repository))
    }

    @Test
    fun undoAllClearsHistoryAndReenablesOptionsForANewPlay() {
        val fixture = createFixture()
        showPlayScreen(fixture)
        expandFilterSheet(fixture.set)
        waitForPlayRows(fixture.plays)

        undoOptionsButton().assertIsEnabled().performClick()
        composeTestRule.waitUntil(timeoutMillis = WAIT_TIMEOUT_MILLIS) {
            composeTestRule.onAllNodesWithText(UNDO_ALL_TEXT).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule
            .onNodeWithText(UNDO_ALL_TEXT)
            .assertIsDisplayed()
            .performClick()
        composeTestRule
            .onNodeWithText(UNDO_ALL_CONFIRM_TEXT)
            .assertIsDisplayed()
            .performClick()

        composeTestRule.waitUntil(timeoutMillis = WAIT_TIMEOUT_MILLIS) {
            readPlays(fixture.repository).isEmpty() &&
                fixture.plays.all { composeTestRule.onAllNodesWithTag(playRowTag(it)).fetchSemanticsNodes().isEmpty() }
        }
        fixture.plays.forEach { play ->
            composeTestRule.onAllNodesWithTag(playRowTag(play)).assertCountEquals(0)
        }
        undoButton().assertIsNotEnabled()
        undoOptionsButton().assertIsNotEnabled()
        undoAllOption().assertCountEquals(0)
        assertEquals(emptyList<Play>(), readPlays(fixture.repository))

        composeTestRule.onNodeWithTag("play_fab").performClick()
        composeTestRule.waitUntil(timeoutMillis = WAIT_TIMEOUT_MILLIS) {
            val newPlays = readPlays(fixture.repository)
            newPlays.isNotEmpty() &&
                composeTestRule
                    .onAllNodesWithTag(playRowTag(newPlays.first()))
                    .fetchSemanticsNodes()
                    .isNotEmpty()
        }
        undoButton().assertIsDisplayed().assertIsEnabled()
        undoOptionsButton().assertIsDisplayed().assertIsEnabled()
    }

    private fun showPlayScreen(fixture: PlayFixture) {
        val viewModel =
            ViewModelProvider(
                composeTestRule.activity,
                PlayViewModel.Factory(
                    playRepository = fixture.repository.playRepository,
                    setRepository = fixture.repository.setRepository,
                    collectionRepository = fixture.repository.collectionRepository,
                    settingsRepository = fixture.repository.settingsRepository,
                    lockedPlayRepository = fixture.repository.lockedPlayRepository,
                ),
            )[PlayViewModel::class.java]

        val setViewModel =
            ViewModelProvider(
                composeTestRule.activity,
                SetViewModel.Factory(
                    setRepository = fixture.repository.setRepository,
                    settingsRepository = fixture.repository.settingsRepository,
                    importExportService =
                        ImportExportService(
                            repositoryStateStore = fixture.repository.repositoryStateStore,
                            contentResolver = composeTestRule.activity.contentResolver,
                        ),
                    imageRepository = fixture.repository.imageRepository,
                    playRepository = fixture.repository.playRepository,
                ),
            )[SetViewModel::class.java]

        composeTestRule.setContent {
            ChanceTheme {
                PlayScreen(
                    chanceRepository = fixture.repository,
                    playViewModel = viewModel,
                    setViewModel = setViewModel,
                )
            }
        }
        composeTestRule.waitUntil(timeoutMillis = WAIT_TIMEOUT_MILLIS) {
            composeTestRule.onAllNodesWithTag("play_fab").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun expandFilterSheet(set: ChanceSet) {
        composeTestRule.onRoot().performTouchInput {
            swipe(
                start = Offset(width / 2f, height * 0.95f),
                end = Offset(width / 2f, height * 0.05f),
                durationMillis = 300,
            )
        }
        composeTestRule.waitUntil(timeoutMillis = WAIT_TIMEOUT_MILLIS) {
            runCatching {
                composeTestRule.onNodeWithTag(filterTag(set)).assertIsDisplayed()
                true
            }.getOrDefault(false)
        }
        composeTestRule.onNodeWithTag(filterTag(set)).assertIsDisplayed()
        undoOptionsButton().assertIsDisplayed()
    }

    private fun assertPlayRowDisplayed(play: Play) {
        val rowTag = playRowTag(play)
        composeTestRule.onNodeWithTag(rowTag).assertIsDisplayed()
        composeTestRule
            .onNode(hasText(SET_TITLE) and hasAnyAncestor(hasTestTag(rowTag)))
            .assertIsDisplayed()
        composeTestRule
            .onNode(hasText(play.score.toString()) and hasAnyAncestor(hasTestTag(rowTag)))
            .assertIsDisplayed()
    }

    private fun waitForPlayRows(plays: List<Play>) {
        composeTestRule.waitUntil(timeoutMillis = WAIT_TIMEOUT_MILLIS) {
            plays.all { composeTestRule.onAllNodesWithTag(playRowTag(it)).fetchSemanticsNodes().isNotEmpty() }
        }
    }

    private fun undoButton() = composeTestRule.onNodeWithText(UNDO_TEXT)

    private fun undoOptionsButton() = composeTestRule.onNodeWithTag("undo_dropdown_button")

    private fun undoAllOption() = composeTestRule.onAllNodesWithText(UNDO_ALL_TEXT)

    private fun filterTag(set: ChanceSet) = "play_filter_set_${set.uuid}"

    private fun playRowTag(play: Play) = "play_result_${play.uuid}"

    private fun readPlays(repository: ChanceRepository): List<Play> =
        runBlocking {
            repository.playRepository
                .getPlays()
                .first()
                .getOrThrow()
        }

    private fun createFixture(includePlays: Boolean = true): PlayFixture {
        val set =
            ChanceSet(
                uuid = SET_UUID,
                title = SET_TITLE,
                selected = true,
                displayIndex = 0,
            )
        val elements =
            listOf(
                Element(
                    uuid = EARLIER_ELEMENT_UUID,
                    setUuid = set.uuid,
                    value = 10,
                    valueOverride = 10,
                ),
                Element(
                    uuid = NEWEST_ELEMENT_UUID,
                    setUuid = set.uuid,
                    value = 20,
                    valueOverride = 20,
                ),
            )
        val plays =
            if (includePlays) {
                listOf(
                    fixturePlay(EARLIER_PLAY_UUID, EARLIER_EPOCH, EARLIER_ELEMENT_UUID, 71),
                    fixturePlay(NEWEST_PLAY_UUID, NEWEST_EPOCH, NEWEST_ELEMENT_UUID, 93),
                )
            } else {
                emptyList()
            }
        val store =
            PreviewRepositoryStateStore(
                stateFlow =
                    MutableStateFlow(
                        PreviewRepositoryState(
                            settings =
                                Settings(
                                    history = true,
                                    setTitle = true,
                                    elementSVG = false,
                                ),
                            sets = listOf(set),
                            elements = elements,
                            plays = plays,
                        ),
                    ),
            )
        val repository =
            ChanceRepository(
                settingsRepository = store,
                setRepository = store,
                imageRepository = store,
                collectionRepository = store,
                playRepository = store,
                lockedPlayRepository = store,
                repositoryStateStore = store,
            )
        return PlayFixture(repository, set, plays)
    }

    private fun fixturePlay(
        uuid: String,
        epoch: Long,
        elementUuid: String,
        score: Int,
    ) = Play(
        uuid = uuid,
        epoch = epoch,
        turnIndex = 0,
        explodeIndex = 0,
        scoreAdjustment = 0,
        score = score,
        elementUuid = elementUuid,
    )

    private data class PlayFixture(
        val repository: ChanceRepository,
        val set: ChanceSet,
        val plays: List<Play>,
    )

    private companion object {
        const val WAIT_TIMEOUT_MILLIS = 5_000L
        const val UNDO_TEXT = "Undo"
        const val UNDO_ALL_TEXT = "Undo all"
        const val UNDO_ALL_CONFIRM_TEXT = "OK"
        const val SET_TITLE = "Undo history fixture set"
        const val SET_UUID = "123e4567-e89b-12d3-a456-426614174000"
        const val EARLIER_ELEMENT_UUID = "123e4567-e89b-12d3-a456-426614174001"
        const val NEWEST_ELEMENT_UUID = "123e4567-e89b-12d3-a456-426614174002"
        const val EARLIER_PLAY_UUID = "123e4567-e89b-12d3-a456-426614174003"
        const val NEWEST_PLAY_UUID = "123e4567-e89b-12d3-a456-426614174004"
        const val EARLIER_EPOCH = 1_700_000_000_000L
        const val NEWEST_EPOCH = 1_700_000_001_000L
    }
}
