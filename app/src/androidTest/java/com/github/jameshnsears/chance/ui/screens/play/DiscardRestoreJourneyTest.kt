package com.github.jameshnsears.chance.ui.screens.play

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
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
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.security.SecureRandom

@RunWith(AndroidJUnit4::class)
class DiscardRestoreJourneyTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun d6CanRecycleBeDisabledThenManuallyRestored() {
        val fixture = createFixture()
        showPlayScreen(fixture)

        playFab().assertIsEnabled()
        repeat(D6_FACE_COUNT) { index ->
            playOnceAndWaitFor(fixture.repository, index + 1)
        }
        assertEquals((1..D6_FACE_COUNT).toSet(), valuesFor(readPlays(fixture.repository), fixture.elements))

        // The next play starts the next discard cycle and signals automatic restoration.
        playOnceAndWaitFor(fixture.repository, D6_FACE_COUNT + 1)
        composeTestRule.onNodeWithText("Set restored").assertIsDisplayed()
        composeTestRule.onNodeWithText("OK").performClick()
        assertEquals(
            1,
            readPlays(fixture.repository).count { it.discarded == SECOND_DISCARD_CYCLE },
        )

        openSetRules()
        composeTestRule.onNodeWithText("Automatically restore the set").assertIsSelected()
        composeTestRule.onNodeWithText("Disable the set").assertIsNotSelected().performClick()
        composeTestRule.onNodeWithText("Disable the set").assertIsSelected()
        restoreSet(fixture)
        saveSetRulesAndWait(fixture)

        val previousPlays = readPlays(fixture.repository).mapTo(mutableSetOf()) { it.uuid }
        repeat(D6_FACE_COUNT) { index ->
            playOnceAndWaitFor(fixture.repository, D6_FACE_COUNT + 1 + index + 1)
        }
        val disabledRun =
            readPlays(fixture.repository).filterNot { it.uuid in previousPlays }
        assertEquals(D6_FACE_COUNT, disabledRun.size)
        assertEquals((1..D6_FACE_COUNT).toSet(), valuesFor(disabledRun, fixture.elements))
        playFab().assertIsNotEnabled()

        openSetRules()
        restoreSet(fixture)
        composeTestRule.onNodeWithContentDescription("Close").performClick()

        val playsBeforeFinalRoll = readPlays(fixture.repository).mapTo(mutableSetOf()) { it.uuid }
        playFab().assertIsEnabled()
        playOnceAndWaitFor(fixture.repository, D6_FACE_COUNT * 2 + 2)
        val restoredPlay =
            readPlays(fixture.repository).single { it.uuid !in playsBeforeFinalRoll }
        assertTrue(fixture.elements.any { it.uuid == restoredPlay.elementUuid })
    }

    private fun showPlayScreen(fixture: Fixture) {
        val playViewModel =
            ViewModelProvider(
                composeTestRule.activity,
                PlayViewModel.Factory(
                    playRepository = fixture.repository.playRepository,
                    setRepository = fixture.repository.setRepository,
                    collectionRepository = fixture.repository.collectionRepository,
                    settingsRepository = fixture.repository.settingsRepository,
                    secureRandom = DeterministicSecureRandom(),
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
                    playViewModel = playViewModel,
                    setViewModel = setViewModel,
                )
            }
        }
        composeTestRule.waitUntil(timeoutMillis = WAIT_TIMEOUT_MILLIS) {
            composeTestRule.onAllNodesWithTag("play_fab").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun playOnceAndWaitFor(
        repository: ChanceRepository,
        expectedCount: Int,
    ) {
        playFab().performClick()
        composeTestRule.waitUntil(timeoutMillis = WAIT_TIMEOUT_MILLIS) {
            readPlays(repository).size == expectedCount
        }
    }

    private fun openSetRules() {
        composeTestRule.onNodeWithContentDescription("Play row actions").performClick()
        composeTestRule.onNode(hasText(D6_TITLE) and hasClickAction()).performClick()
        composeTestRule.waitUntil(timeoutMillis = WAIT_TIMEOUT_MILLIS) {
            composeTestRule.onAllNodesWithTag("set_edit_save_button").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun saveSetRulesAndWait(fixture: Fixture) {
        composeTestRule.onNodeWithTag("set_edit_save_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = WAIT_TIMEOUT_MILLIS) {
            readSets(fixture.repository).single().recycle.not() &&
                composeTestRule.onAllNodesWithTag("set_edit_save_button").fetchSemanticsNodes().isEmpty()
        }
    }

    private fun restoreSet(fixture: Fixture) {
        composeTestRule.onNodeWithText("Restore set").assertIsEnabled().performClick()
        composeTestRule.onNodeWithText("OK").performClick()
        composeTestRule.waitUntil(timeoutMillis = WAIT_TIMEOUT_MILLIS) {
            runBlocking {
                fixture.repository.playRepository
                    .getPlaySelectionData()
                    .getOrThrow()
                    .discardedElementUuids
                    .isEmpty()
            }
        }
    }

    private fun playFab() = composeTestRule.onNodeWithTag("play_fab")

    private fun readSets(repository: ChanceRepository): List<ChanceSet> =
        runBlocking {
            repository.setRepository
                .getSets()
                .first()
                .getOrThrow()
        }

    private fun readPlays(repository: ChanceRepository): List<Play> =
        runBlocking {
            repository.playRepository
                .getPlays()
                .first()
                .getOrThrow()
        }

    private fun valuesFor(
        plays: List<Play>,
        elements: List<Element>,
    ): Set<Int> {
        val valuesByElementUuid = elements.associate { it.uuid to it.value }
        return plays.mapNotNull { valuesByElementUuid[it.elementUuid] }.toSet()
    }

    private fun createFixture(): Fixture {
        val set =
            ChanceSet(
                uuid = D6_SET_UUID,
                title = D6_TITLE,
                selected = true,
                turns = 1,
                discard = true,
                recycle = true,
            )
        val elements =
            (1..D6_FACE_COUNT).map { value ->
                Element(
                    uuid = "123e4567-e89b-12d3-a456-42661417400$value",
                    setUuid = set.uuid,
                    value = value,
                    valueOverride = value,
                )
            }
        val store =
            PreviewRepositoryStateStore(
                stateFlow =
                    MutableStateFlow(
                        PreviewRepositoryState(
                            settings = Settings(setTitle = true),
                            sets = listOf(set),
                            elements = elements,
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
        return Fixture(repository, elements)
    }

    private data class Fixture(
        val repository: ChanceRepository,
        val elements: List<Element>,
    )

    private class DeterministicSecureRandom : SecureRandom() {
        override fun nextInt(bound: Int): Int {
            require(bound > 0)
            return 0
        }
    }

    private companion object {
        const val WAIT_TIMEOUT_MILLIS = 5_000L
        const val D6_FACE_COUNT = 6
        const val D6_TITLE = "d6"
        const val D6_SET_UUID = "123e4567-e89b-12d3-a456-426614174000"
        const val SECOND_DISCARD_CYCLE = 2
    }
}
