package com.github.jameshnsears.chance.ui.screens.play

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.ChanceSetWithImages
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.model.Play
import com.github.jameshnsears.chance.domain.model.Settings
import com.github.jameshnsears.chance.ui.common.AsyncState
import com.github.jameshnsears.chance.ui.theme.ChanceTheme
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class PlayScreenContentUiTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun emptyScreenExplainsLocksWithoutSuggestingAResultCanBeTapped() {
        val viewModel =
            mockk<PlayViewModel>(relaxed = true).apply {
                every { uiState } returns MutableStateFlow(AsyncState.Success(emptyList()))
                every { lockedPlayState } returns MutableStateFlow(AsyncState.Success(emptyList()))
                every { settingsState } returns MutableStateFlow(AsyncState.Success(Settings()))
                every { setsWithImagesState } returns MutableStateFlow(AsyncState.Success(emptyList()))
                every { collectionsState } returns MutableStateFlow(AsyncState.Success(emptyList()))
            }

        showPlayScreen(viewModel)

        composeTestRule
            .onNodeWithText(composeTestRule.activity.getString(R.string.plays_screen_empty_01))
            .assertExists()
        composeTestRule
            .onNodeWithText(composeTestRule.activity.getString(R.string.plays_screen_empty_02))
            .assertExists()
        composeTestRule.onAllNodesWithText("Tap element to toggle a lock").assertCountEquals(0)
    }

    @Test
    fun invokesOnSetExhaustedCallback() {
        val events = MutableSharedFlow<PlayViewModel.PlaysUiEvent>(extraBufferCapacity = 1)
        var exhaustedSetTitle: String? = null

        composeTestRule.setContent {
            ChanceTheme {
                PlayUiEventEffect(
                    uiEvents = events,
                    onError = {},
                    onSetExhausted = { exhaustedSetTitle = it },
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.runOnIdle {
            assertTrue(events.tryEmit(PlayViewModel.PlaysUiEvent.SetExhausted("D6")))
        }
        composeTestRule.waitForIdle()

        assertEquals("D6", exhaustedSetTitle)
    }

    @Test
    fun invokesOnSetRestoredCallback() {
        val events = MutableSharedFlow<PlayViewModel.PlaysUiEvent>(extraBufferCapacity = 1)
        var restoredSetTitle: String? = null
        var restoredSetUuid: String? = null

        composeTestRule.setContent {
            ChanceTheme {
                PlayUiEventEffect(
                    uiEvents = events,
                    onError = {},
                    onSetRestored = { restoredSetTitle = it },
                    onSetRestoredUuid = { restoredSetUuid = it },
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.runOnIdle {
            assertTrue(events.tryEmit(PlayViewModel.PlaysUiEvent.SetRestored("s1", "D6")))
        }
        composeTestRule.waitForIdle()

        assertEquals("D6", restoredSetTitle)
        assertEquals("s1", restoredSetUuid)
    }

    @Test
    fun newPlayScrollsListToTopAfterPrepending() {
        val plays = MutableStateFlow<AsyncState<List<Play>>>(AsyncState.Success((1L..20L).reversed().map(::play)))
        val elements = (1L..21L).map { Element(uuid = "element-$it", setUuid = "set", value = 1, valueOverride = 1) }
        val viewModel = mockk<PlayViewModel>(relaxed = true)
        every { viewModel.uiState } returns plays
        every { viewModel.lockedPlayState } returns MutableStateFlow(AsyncState.Success(emptyList()))
        every { viewModel.settingsState } returns MutableStateFlow(AsyncState.Success(Settings(total = true, history = true)))
        every { viewModel.setsWithImagesState } returns
            MutableStateFlow(
                AsyncState.Success(
                    listOf(
                        ChanceSetWithImages(
                            chanceSet = ChanceSet(uuid = "set", title = "D6"),
                            images = emptyList(),
                            elements = elements,
                        ),
                    ),
                ),
            )
        every { viewModel.collectionsState } returns MutableStateFlow(AsyncState.Success(emptyList()))
        val scrollToBottom = mutableStateOf(false)
        lateinit var listState: LazyListState

        composeTestRule.setContent {
            listState = rememberLazyListState()
            LaunchedEffect(scrollToBottom.value) {
                if (scrollToBottom.value) {
                    listState.scrollToItem(10)
                }
            }
            ChanceTheme {
                PlayScreenContent(
                    playViewModel = viewModel,
                    scoreSpeaker = RecordingPlayScoreSpeaker(),
                    modifier = Modifier.fillMaxSize(),
                    listState = listState,
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.runOnIdle { scrollToBottom.value = true }
        composeTestRule.waitForIdle()
        assertEquals(10, listState.firstVisibleItemIndex)

        composeTestRule.runOnIdle {
            val existingPlays = (plays.value as AsyncState.Success<List<Play>>).data
            plays.value = AsyncState.Success(listOf(play(21L)) + existingPlays)
        }
        composeTestRule.waitForIdle()

        assertEquals(0, listState.firstVisibleItemIndex)
    }

    @Test
    fun enablingDisplaySettingsUpdatesExistingPlays() {
        val element =
            Element(
                uuid = "element",
                setUuid = "set",
                value = 3,
                description = "Element description",
                valueOverride = 2,
            )
        val play =
            Play(
                uuid = "play",
                epoch = 1L,
                turnIndex = 0,
                explodeIndex = 0,
                scoreAdjustment = 0,
                score = 2,
                elementUuid = element.uuid,
                collectionUuid = "collection",
            )
        val settings =
            MutableStateFlow<AsyncState<Settings?>>(
                AsyncState.Success(
                    Settings(
                        total = false,
                        elementScore = false,
                        elementSVG = false,
                        elementDescription = false,
                    ),
                ),
            )
        val viewModel = playViewModel(play, element, settings)

        showPlayScreen(viewModel)

        composeTestRule.onAllNodesWithText("D6").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Adventure").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Element description").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("3").assertCountEquals(0)

        composeTestRule.runOnIdle {
            settings.value =
                AsyncState.Success(
                    Settings(
                        total = false,
                        setTitle = true,
                        collectionTitle = true,
                        elementScore = true,
                        elementDescription = true,
                    ),
                )
        }
        composeTestRule.waitForIdle()

        composeTestRule.onAllNodesWithText("D6").assertCountEquals(1)
        composeTestRule.onAllNodesWithText("Adventure").assertCountEquals(1)
        composeTestRule.onAllNodesWithText("Element description").assertCountEquals(1)
        composeTestRule.onAllNodesWithText("3").assertCountEquals(1)
    }

    @Test
    fun historyDisabledDisplaysOnlyMostRecentPlayRow() {
        val playOld = play(100L)
        val playNew = play(200L)
        val plays = MutableStateFlow<AsyncState<List<Play>>>(AsyncState.Success(listOf(playNew, playOld)))
        val settings = MutableStateFlow<AsyncState<Settings?>>(AsyncState.Success(Settings(total = true, history = false, playIndexTime = true)))
        val viewModel =
            mockk<PlayViewModel>(relaxed = true).apply {
                every { uiState } returns plays
                every { lockedPlayState } returns MutableStateFlow(AsyncState.Success(emptyList()))
                every { settingsState } returns settings
                every { setsWithImagesState } returns
                    MutableStateFlow(
                        AsyncState.Success(
                            listOf(
                                ChanceSetWithImages(
                                    chanceSet = ChanceSet(uuid = "set", title = "D6"),
                                    images = emptyList(),
                                    elements =
                                        listOf(
                                            Element(uuid = "element-100", setUuid = "set", value = 1, valueOverride = 1),
                                            Element(uuid = "element-200", setUuid = "set", value = 1, valueOverride = 1),
                                        ),
                                ),
                            ),
                        ),
                    )
                every { collectionsState } returns MutableStateFlow(AsyncState.Success(emptyList()))
            }

        showPlayScreen(viewModel)

        composeTestRule.onAllNodesWithText("200").assertCountEquals(1)
        composeTestRule.onAllNodesWithText("100").assertCountEquals(0)
    }

    @Test
    fun historyEnabledDisplaysAllPlayRows() {
        val playOld = play(100L)
        val playNew = play(200L)
        val plays = MutableStateFlow<AsyncState<List<Play>>>(AsyncState.Success(listOf(playNew, playOld)))
        val settings = MutableStateFlow<AsyncState<Settings?>>(AsyncState.Success(Settings(total = true, history = true)))
        val viewModel =
            mockk<PlayViewModel>(relaxed = true).apply {
                every { uiState } returns plays
                every { lockedPlayState } returns MutableStateFlow(AsyncState.Success(emptyList()))
                every { settingsState } returns settings
                every { setsWithImagesState } returns
                    MutableStateFlow(
                        AsyncState.Success(
                            listOf(
                                ChanceSetWithImages(
                                    chanceSet = ChanceSet(uuid = "set", title = "D6"),
                                    images = emptyList(),
                                    elements =
                                        listOf(
                                            Element(uuid = "element-100", setUuid = "set", value = 1, valueOverride = 1),
                                            Element(uuid = "element-200", setUuid = "set", value = 1, valueOverride = 1),
                                        ),
                                ),
                            ),
                        ),
                    )
                every { collectionsState } returns MutableStateFlow(AsyncState.Success(emptyList()))
            }

        showPlayScreen(viewModel)

        composeTestRule.onAllNodesWithText("200").assertCountEquals(1)
        composeTestRule.onAllNodesWithText("100").assertCountEquals(1)
    }

    @Test
    fun speaksOnlyNewScoresOnceWhenScoreAndTtsAreEnabled() {
        val settings =
            MutableStateFlow<AsyncState<Settings?>>(
                AsyncState.Success(Settings(total = false, totalTTS = true, history = true)),
            )
        val speaker = RecordingPlayScoreSpeaker()
        val olderPlay = play(100L).copy(score = 9)
        val newestPlays =
            listOf(
                play(200L).copy(score = 3),
                play(200L).copy(uuid = "play-200-second", score = 4),
            )
        val viewModel =
            playViewModel(
                olderPlay,
                Element(uuid = "element", setUuid = "set", value = 1, valueOverride = 1),
                settings,
            )
        val plays = MutableStateFlow<AsyncState<List<Play>>>(AsyncState.Success(newestPlays + olderPlay))
        every { viewModel.uiState } returns plays

        composeTestRule.setContent {
            ChanceTheme {
                PlayScreenContent(
                    playViewModel = viewModel,
                    scoreSpeaker = speaker,
                    modifier = Modifier.fillMaxSize(),
                    listState = rememberLazyListState(),
                )
            }
        }
        composeTestRule.waitForIdle()
        assertEquals(emptyList<Long>(), speaker.spokenScores)

        composeTestRule.runOnIdle {
            settings.value = AsyncState.Success(Settings(total = true, totalTTS = true, history = true))
        }
        composeTestRule.waitForIdle()
        assertEquals(emptyList<Long>(), speaker.spokenScores)

        composeTestRule.runOnIdle {
            plays.value = AsyncState.Success(listOf(play(300L).copy(score = 12)) + newestPlays + olderPlay)
        }
        composeTestRule.waitForIdle()
        assertEquals(listOf(12L), speaker.spokenScores)

        composeTestRule.runOnIdle {
            settings.value = AsyncState.Success(Settings(total = true, totalTTS = false, history = true))
        }
        composeTestRule.waitForIdle()
        composeTestRule.runOnIdle {
            settings.value = AsyncState.Success(Settings(total = true, totalTTS = true, history = true))
        }
        composeTestRule.waitForIdle()
        assertEquals(listOf(12L), speaker.spokenScores)

        composeTestRule.runOnIdle {
            plays.value = AsyncState.Success(newestPlays + olderPlay)
        }
        composeTestRule.waitForIdle()
        assertEquals(listOf(12L), speaker.spokenScores)
    }

    @Test
    fun reenteringPlayScreenDoesNotSpeakExistingScores() {
        val settings =
            MutableStateFlow<AsyncState<Settings?>>(
                AsyncState.Success(Settings(total = true, totalTTS = true)),
            )
        val existingPlay = play(500L).copy(score = 42)
        val plays = MutableStateFlow<AsyncState<List<Play>>>(AsyncState.Success(listOf(existingPlay)))
        val viewModel =
            playViewModel(
                existingPlay,
                Element(uuid = "element", setUuid = "set", value = 1, valueOverride = 1),
                settings,
            )
        every { viewModel.uiState } returns plays
        val firstSpeaker = RecordingPlayScoreSpeaker()
        val returningSpeaker = RecordingPlayScoreSpeaker()
        val isVisible = mutableStateOf(true)
        val isReturning = mutableStateOf(false)

        composeTestRule.setContent {
            ChanceTheme {
                if (isVisible.value) {
                    PlayScreenContent(
                        playViewModel = viewModel,
                        scoreSpeaker = if (isReturning.value) returningSpeaker else firstSpeaker,
                        modifier = Modifier.fillMaxSize(),
                        listState = rememberLazyListState(),
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.runOnIdle { isVisible.value = false }
        composeTestRule.waitForIdle()
        composeTestRule.runOnIdle {
            isReturning.value = true
            isVisible.value = true
        }
        composeTestRule.waitForIdle()
        assertEquals(emptyList<Long>(), returningSpeaker.spokenScores)

        composeTestRule.runOnIdle {
            plays.value = AsyncState.Success(listOf(play(600L).copy(score = 81), existingPlay))
        }
        composeTestRule.waitForIdle()
        assertEquals(listOf(81L), returningSpeaker.spokenScores)
    }

    @Test
    fun speaksScoreAgainWhenPreviouslySpokenEpochReturnsAfterReset() {
        val settings =
            MutableStateFlow<AsyncState<Settings?>>(
                AsyncState.Success(Settings(total = true, totalTTS = true)),
            )
        val speaker = RecordingPlayScoreSpeaker()
        val existingPlay = play(500L).copy(score = 42)
        val plays = MutableStateFlow<AsyncState<List<Play>>>(AsyncState.Success(listOf(existingPlay)))
        val viewModel =
            playViewModel(
                existingPlay,
                Element(uuid = "element", setUuid = "set", value = 1, valueOverride = 1),
                settings,
            )
        every { viewModel.uiState } returns plays

        composeTestRule.setContent {
            ChanceTheme {
                PlayScreenContent(
                    playViewModel = viewModel,
                    scoreSpeaker = speaker,
                    modifier = Modifier.fillMaxSize(),
                    listState = rememberLazyListState(),
                )
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.runOnIdle { plays.value = AsyncState.Success(emptyList()) }
        composeTestRule.waitForIdle()
        composeTestRule.runOnIdle {
            plays.value = AsyncState.Success(listOf(existingPlay.copy(score = 81)))
        }
        composeTestRule.waitForIdle()

        assertEquals(listOf(81L), speaker.spokenScores)
    }

    private fun playViewModel(
        play: Play,
        element: Element,
        settings: MutableStateFlow<AsyncState<Settings?>>,
    ): PlayViewModel =
        mockk<PlayViewModel>(relaxed = true).apply {
            every { uiState } returns MutableStateFlow(AsyncState.Success(listOf(play)))
            every { lockedPlayState } returns MutableStateFlow(AsyncState.Success(emptyList()))
            every { settingsState } returns settings
            every { setsWithImagesState } returns
                MutableStateFlow(
                    AsyncState.Success(
                        listOf(
                            ChanceSetWithImages(
                                chanceSet = ChanceSet(uuid = "set", title = "D6"),
                                images = emptyList(),
                                elements = listOf(element),
                            ),
                        ),
                    ),
                )
            every { collectionsState } returns
                MutableStateFlow(AsyncState.Success(listOf(ChanceCollection(uuid = "collection", name = "Adventure"))))
        }

    private fun showPlayScreen(viewModel: PlayViewModel) {
        composeTestRule.setContent {
            ChanceTheme {
                PlayScreenContent(
                    playViewModel = viewModel,
                    scoreSpeaker = RecordingPlayScoreSpeaker(),
                    modifier = Modifier.fillMaxSize(),
                    listState = rememberLazyListState(),
                )
            }
        }
    }

    private fun play(epoch: Long) =
        Play(
            uuid = "play-$epoch",
            epoch = epoch,
            turnIndex = 0,
            explodeIndex = 0,
            scoreAdjustment = 0,
            score = epoch.toInt(),
            elementUuid = "element-$epoch",
        )

    private class RecordingPlayScoreSpeaker : PlayScoreSpeaker {
        val spokenScores = mutableListOf<Long>()

        override fun speak(score: Long) {
            spokenScores.add(score)
        }

        override fun stop() = Unit

        override fun shutdown() = Unit
    }
}
