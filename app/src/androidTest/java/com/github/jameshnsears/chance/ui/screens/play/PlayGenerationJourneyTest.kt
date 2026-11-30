package com.github.jameshnsears.chance.ui.screens.play

import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.lifecycle.ViewModelProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.jameshnsears.chance.data.importexport.ImportExportService
import com.github.jameshnsears.chance.data.repository.ChanceRepository
import com.github.jameshnsears.chance.data.repository.preview.PreviewRepositoryState
import com.github.jameshnsears.chance.data.repository.preview.datasource.PreviewRepositoryStateStore
import com.github.jameshnsears.chance.domain.model.ChanceCollection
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
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.security.SecureRandom

@RunWith(AndroidJUnit4::class)
class PlayGenerationJourneyTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun selectingSetEnablesPlayAndDisplaysOneOfItsElements() {
        val fixture = createFixture()
        showPlayScreen(fixture)

        assertFalse(readSets(fixture.repository).single().selected)
        assertTrue(readCollections(fixture.repository).isEmpty())
        playFab().assertIsNotEnabled()
        playFab().performClick()
        assertTrue(readPlays(fixture.repository).isEmpty())

        expandFilterSheet()
        val filterChip = composeTestRule.onNodeWithTag(filterTag(fixture.set))
        filterChip.assertIsDisplayed()
        filterChip.assertIsNotSelected()
        filterChip.performClick()

        composeTestRule.waitUntil(timeoutMillis = WAIT_TIMEOUT_MILLIS) {
            readSets(fixture.repository).single().selected
        }
        filterChip.assertIsSelected()
        playFab().assertIsEnabled()

        playFab().performClick()
        composeTestRule.waitUntil(timeoutMillis = WAIT_TIMEOUT_MILLIS) {
            readPlays(fixture.repository).isNotEmpty()
        }

        val generatedPlay = readPlays(fixture.repository).single()
        val generatedElement = fixture.elements.single { it.uuid == generatedPlay.elementUuid }
        assertEquals(fixture.set.uuid, generatedElement.setUuid)

        val resultTag = resultTag(generatedPlay)
        composeTestRule.onNodeWithTag(resultTag).assertIsDisplayed()
        assertTrue(
            composeTestRule
                .onAllNodes(hasText(generatedElement.value.toString()) and hasAnyAncestor(hasTestTag(resultTag)))
                .fetchSemanticsNodes()
                .isNotEmpty(),
        )
        composeTestRule
            .onNode(hasText(fixture.set.title) and hasAnyAncestor(hasTestTag(resultTag)))
            .assertIsDisplayed()
    }

    @Test
    fun exhaustedDiscardSetRemainsUnavailableWithoutAnotherSelectedSource() {
        val fixture = createFixture(exhaustedDiscard = true)
        showPlayScreen(fixture)

        playFab().assertIsNotEnabled()
        expandFilterSheet()

        val filterChip = composeTestRule.onNodeWithTag(filterTag(fixture.set))
        filterChip.assertIsDisplayed()
        filterChip.assertIsNotEnabled()
        filterChip.assertIsNotSelected()
        playFab().assertIsNotEnabled()
        assertEquals(fixture.initialPlays.size, readPlays(fixture.repository).size)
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
                    playViewModel = viewModel,
                    setViewModel = setViewModel,
                )
            }
        }
        composeTestRule.waitUntil(timeoutMillis = WAIT_TIMEOUT_MILLIS) {
            composeTestRule.onAllNodesWithTag("play_fab").fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun expandFilterSheet(set: ChanceSet = FIXTURE_SET) {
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
    }

    private fun playFab() = composeTestRule.onNodeWithTag("play_fab")

    private fun filterTag(set: ChanceSet) = "play_filter_set_${set.uuid}"

    private fun resultTag(play: Play) = "play_result_${play.uuid}"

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

    private fun readCollections(repository: ChanceRepository): List<ChanceCollection> =
        runBlocking {
            repository.collectionRepository
                .getCollections()
                .first()
                .getOrThrow()
        }

    private fun createFixture(exhaustedDiscard: Boolean = false): PlayFixture {
        val set =
            FIXTURE_SET.copy(
                discard = exhaustedDiscard,
                recycle = !exhaustedDiscard,
            )
        val elements =
            listOf(
                Element(
                    uuid = FIRST_ELEMENT_UUID,
                    setUuid = set.uuid,
                    value = 71,
                    valueOverride = 71,
                ),
                Element(
                    uuid = SECOND_ELEMENT_UUID,
                    setUuid = set.uuid,
                    value = 93,
                    valueOverride = 93,
                ),
            )
        val initialPlays =
            if (exhaustedDiscard) {
                elements.mapIndexed { index, element ->
                    Play(
                        uuid = if (index == 0) FIRST_PLAY_UUID else SECOND_PLAY_UUID,
                        epoch = FIXTURE_EPOCH,
                        turnIndex = index,
                        explodeIndex = 0,
                        scoreAdjustment = 0,
                        score = element.value,
                        discarded = 1,
                        elementUuid = element.uuid,
                    )
                }
            } else {
                emptyList()
            }
        val store =
            PreviewRepositoryStateStore(
                stateFlow =
                    MutableStateFlow(
                        PreviewRepositoryState(
                            settings = Settings(setTitle = true),
                            sets = listOf(set),
                            elements = elements,
                            plays = initialPlays,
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
        return PlayFixture(repository, set, elements, initialPlays)
    }

    private data class PlayFixture(
        val repository: ChanceRepository,
        val set: ChanceSet,
        val elements: List<Element>,
        val initialPlays: List<Play>,
    )

    private class DeterministicSecureRandom : SecureRandom() {
        override fun nextInt(bound: Int): Int {
            require(bound > 0)
            return 0
        }
    }

    private companion object {
        const val WAIT_TIMEOUT_MILLIS = 5_000L
        const val FIXTURE_EPOCH = 1_700_000_000_000L
        const val FIRST_ELEMENT_UUID = "123e4567-e89b-12d3-a456-426614174001"
        const val SECOND_ELEMENT_UUID = "123e4567-e89b-12d3-a456-426614174002"
        const val FIRST_PLAY_UUID = "123e4567-e89b-12d3-a456-426614174003"
        const val SECOND_PLAY_UUID = "123e4567-e89b-12d3-a456-426614174004"
        val FIXTURE_SET =
            ChanceSet(
                uuid = "123e4567-e89b-12d3-a456-426614174000",
                title = "Play journey fixture set",
                selected = false,
                displayIndex = 0,
            )
    }
}
