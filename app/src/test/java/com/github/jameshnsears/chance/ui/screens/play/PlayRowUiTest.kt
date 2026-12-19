package com.github.jameshnsears.chance.ui.screens.play

import android.content.res.Configuration
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.ChanceSetWithImages
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.model.Image
import com.github.jameshnsears.chance.domain.model.LockedPlay
import com.github.jameshnsears.chance.domain.model.Play
import com.github.jameshnsears.chance.domain.model.Settings
import com.github.jameshnsears.chance.ui.theme.ChanceTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.security.SecureRandom
import java.time.Instant
import kotlin.math.abs

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class PlayRowUiTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun testPlayRowEpochDisplayedWhenIndexTimeEnabled() {
        val epochValue = 1630742400000L
        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play =
                        Play(
                            uuid = "uuid",
                            epoch = epochValue,
                            turnIndex = 0,
                            explodeIndex = 0,
                            scoreAdjustment = 0,
                            score = 42,
                            elementUuid = "element-uuid",
                        ),
                    settings = Settings(playIndexTime = true, total = false),
                )
            }
        }

        val formatted = "1: ${epochFormatter.format(Instant.ofEpochMilli(epochValue))}"
        composeTestRule.onNodeWithText(formatted).assertExists()
    }

    @Test
    fun testPlayRowScoreDisplayedWhenScoreEnabled() {
        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play =
                        Play(
                            uuid = "uuid",
                            epoch = 1630742400000L,
                            turnIndex = 0,
                            explodeIndex = 0,
                            scoreAdjustment = 0,
                            score = 42,
                            elementUuid = "element-uuid",
                        ),
                    settings = Settings(playIndexTime = false, total = true),
                )
            }
        }

        composeTestRule.onNodeWithText("42").assertExists()
    }

    @Test
    fun playRowScoreCircleExpandsToContainLargeTotals() {
        val score = "123456789"

        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play = Play("large-score", 1L, 0, 0, 0, score.toInt(), elementUuid = "large-score-element"),
                    settings = Settings(total = true),
                )
            }
        }

        composeTestRule.waitForIdle()

        val circleBounds = composeTestRule.onNodeWithTag("play-row-score").fetchSemanticsNode().boundsInRoot
        val scoreBounds = composeTestRule.onNodeWithText(score).fetchSemanticsNode().boundsInRoot

        with(composeTestRule.density) {
            assertTrue(circleBounds.width > 44.dp.toPx())
        }
        assertTrue(scoreBounds.left >= circleBounds.left)
        assertTrue(scoreBounds.right <= circleBounds.right)
        assertTrue(scoreBounds.top >= circleBounds.top)
        assertTrue(scoreBounds.bottom <= circleBounds.bottom)
    }

    @Test
    fun playRowMenuIsLevelWithScoreInPortraitWhenPlayIndexTimeIsDisabled() {
        val element = Element(uuid = "menu-element", setUuid = "menu-set", value = 7, valueOverride = 7)
        val overflowDescription = composeTestRule.activity.getString(R.string.plays_screen_overflow)

        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play = Play("menu-play", 1L, 0, 0, 0, 42, elementUuid = element.uuid),
                    elements =
                        listOf(
                            PlayRowElement(
                                element = element,
                                image = null,
                                setUuid = "menu-set",
                                setTitle = "Menu set",
                            ),
                        ),
                    settings = Settings(playIndexTime = false, total = true),
                )
            }
        }

        composeTestRule.waitForIdle()

        val scoreBounds = composeTestRule.onNodeWithText("42").fetchSemanticsNode().boundsInRoot
        val menuBounds =
            composeTestRule
                .onNodeWithContentDescription(overflowDescription)
                .fetchSemanticsNode()
                .boundsInRoot
        with(composeTestRule.density) {
            assertTrue(abs(scoreBounds.center.y - menuBounds.center.y) <= 3.dp.toPx())
        }
    }

    @Test
    fun playRowMenuFollowsLastElementInLandscapeWhenPlayIndexTimeIsDisabled() {
        val landscapeConfiguration =
            Configuration(composeTestRule.activity.resources.configuration).apply {
                orientation = Configuration.ORIENTATION_LANDSCAPE
            }
        val element = Element(uuid = "last-element", setUuid = "menu-set", value = 7, valueOverride = 7)
        val overflowDescription = composeTestRule.activity.getString(R.string.plays_screen_overflow)

        composeTestRule.setContent {
            CompositionLocalProvider(LocalConfiguration provides landscapeConfiguration) {
                ChanceTheme {
                    PlayRow(
                        play = Play("menu-play", 1L, 0, 0, 0, 0, elementUuid = element.uuid),
                        elements =
                            listOf(
                                PlayRowElement(
                                    element = element,
                                    image = null,
                                    setUuid = "menu-set",
                                    setTitle = "Menu set",
                                ),
                            ),
                        settings = Settings(playIndexTime = false, total = true, elementScore = true),
                    )
                }
            }
        }

        val lastElementBounds = composeTestRule.onNodeWithText("7").fetchSemanticsNode().boundsInRoot
        val menuBounds =
            composeTestRule
                .onNodeWithContentDescription(overflowDescription)
                .fetchSemanticsNode()
                .boundsInRoot
        assertTrue(menuBounds.left >= lastElementBounds.right)
    }

    @Test
    fun playRowMenuNotShownWhenScoreIsDisabled() {
        val element = Element(uuid = "menu-element", setUuid = "menu-set", value = 7, valueOverride = 7)
        val overflowDescription = composeTestRule.activity.getString(R.string.plays_screen_overflow)

        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play = Play("menu-play", 1L, 0, 0, 0, 42, elementUuid = element.uuid),
                    elements =
                        listOf(
                            PlayRowElement(
                                element = element,
                                image = null,
                                setUuid = "menu-set",
                                setTitle = "Menu set",
                            ),
                        ),
                    settings = Settings(playIndexTime = false, total = false),
                )
            }
        }

        composeTestRule
            .onAllNodesWithContentDescription(overflowDescription)
            .assertCountEquals(0)
    }

    @Test
    fun playRowMenuListsEachDistinctSetAndOpensSelectedRulesAction() {
        val firstElement = Element(uuid = "first-element", setUuid = "first-set", value = 1, valueOverride = 1)
        val secondElement = Element(uuid = "second-element", setUuid = "second-set", value = 2, valueOverride = 2)
        val secondSetTitle = "An unusually long set title that should be truncated with an ellipsis"
        var editedSetUuid: String? = null
        val overflowDescription = composeTestRule.activity.getString(R.string.plays_screen_overflow)

        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play =
                        Play(
                            uuid = "menu-play",
                            epoch = 1L,
                            turnIndex = 0,
                            explodeIndex = 0,
                            scoreAdjustment = 0,
                            score = 0,
                            elementUuid = firstElement.uuid,
                        ),
                    elements =
                        listOf(
                            PlayRowElement(
                                element = firstElement,
                                image = null,
                                playUuid = "first-play",
                                setUuid = "first-set",
                                setTitle = "First set",
                            ),
                            PlayRowElement(
                                element = firstElement,
                                image = null,
                                playUuid = "duplicate-first-play",
                                setUuid = "first-set",
                                setTitle = "First set",
                            ),
                            PlayRowElement(
                                element = secondElement,
                                image = null,
                                playUuid = "second-play",
                                setUuid = "second-set",
                                setTitle = secondSetTitle,
                            ),
                        ),
                    settings = Settings(playIndexTime = false, total = true),
                    onEditSetRules = { editedSetUuid = it },
                )
            }
        }

        val rowBounds =
            composeTestRule
                .onNodeWithTag("play_result_menu-play")
                .fetchSemanticsNode()
                .boundsInRoot
        val menuButton =
            composeTestRule.onNodeWithContentDescription(overflowDescription)
        val menuBounds = menuButton.fetchSemanticsNode().boundsInRoot
        with(composeTestRule.density) {
            assertTrue(menuBounds.right <= rowBounds.right)
            assertTrue(rowBounds.right - menuBounds.right < 24.dp.toPx())
            assertTrue(menuBounds.top - rowBounds.top < 24.dp.toPx())
        }

        menuButton.performClick()
        composeTestRule.onNodeWithText("First set").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("First set").assertCountEquals(1)
        composeTestRule.onNodeWithText(secondSetTitle).assertIsDisplayed()
        val longTitleBounds = composeTestRule.onNodeWithText(secondSetTitle).fetchSemanticsNode().boundsInRoot
        with(composeTestRule.density) {
            assertTrue(longTitleBounds.width <= 240.dp.toPx())
        }
        composeTestRule.onNodeWithText(secondSetTitle).performClick()

        assertEquals("second-set", editedSetUuid)
    }

    @Test
    fun olderPlayRowsDoNotShowEditRulesMenu() {
        val element = Element(uuid = "older-element", setUuid = "older-set", value = 1, valueOverride = 1)

        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play =
                        Play(
                            uuid = "older-play",
                            epoch = 1L,
                            turnIndex = 0,
                            explodeIndex = 0,
                            scoreAdjustment = 0,
                            score = 0,
                            elementUuid = element.uuid,
                        ),
                    elements =
                        listOf(
                            PlayRowElement(
                                element = element,
                                image = null,
                                setUuid = "older-set",
                                setTitle = "Older set",
                            ),
                        ),
                    isLatestPlayRow = false,
                    settings = Settings(playIndexTime = false, total = false),
                )
            }
        }

        composeTestRule
            .onAllNodesWithContentDescription(composeTestRule.activity.getString(R.string.plays_screen_overflow))
            .assertCountEquals(0)
    }

    @Test
    fun unlockingWithDiscardEnabledResultsShowsDiscardConsequence() {
        val firstElement = Element(uuid = "first", setUuid = "discard-set", value = 1, valueOverride = 1)
        val secondElement = Element(uuid = "second", setUuid = "discard-set", value = 2, valueOverride = 2)
        val plays =
            listOf(
                Play("first-play", 1L, 0, 0, 0, 1, elementUuid = firstElement.uuid),
                Play("second-play", 1L, 1, 0, 0, 2, elementUuid = secondElement.uuid),
            )

        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play = plays.first(),
                    plays = plays,
                    elements =
                        listOf(
                            PlayRowElement(element = firstElement, image = null, playUuid = "first-play", setUuid = "discard-set"),
                            PlayRowElement(element = secondElement, image = null, playUuid = "second-play", setUuid = "discard-set"),
                        ),
                    settings = Settings(total = false, elementScore = true),
                    lockedPlays = listOf(LockedPlay("first-play", displayIndex = 0)),
                )
            }
        }
    }

    @Test
    fun testPlayRowElementValueDisplayedWhenScoreDisabled() {
        val element =
            Element(
                uuid = "element",
                setUuid = "set",
                value = 2,
                valueOverride = 2,
            )

        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play =
                        Play(
                            uuid = "play",
                            epoch = 1630742400000L,
                            turnIndex = 0,
                            explodeIndex = 0,
                            scoreAdjustment = 0,
                            score = 42,
                            elementUuid = element.uuid,
                        ),
                    elements = listOf(PlayRowElement(element = element, image = null)),
                    settings = Settings(total = false, elementScore = true),
                )
            }
        }

        composeTestRule.onNodeWithText("2").assertExists()
        composeTestRule.onNodeWithText("42").assertDoesNotExist()
    }

    @Test
    fun elementsWithoutImagesHaveTwentyFourDpBetweenThem() {
        val firstElement = Element(uuid = "first", setUuid = "set", value = 1, valueOverride = 1)
        val secondElement = Element(uuid = "second", setUuid = "set", value = 2, valueOverride = 2)

        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play = Play("play", 1L, 0, 0, 0, 3, elementUuid = firstElement.uuid),
                    elements =
                        listOf(
                            PlayRowElement(element = firstElement, image = null),
                            PlayRowElement(element = secondElement, image = null),
                        ),
                    settings = Settings(total = false, elementScore = true, elementSVG = true),
                )
            }
        }

        val firstElementRight =
            composeTestRule
                .onNodeWithText("1")
                .fetchSemanticsNode()
                .boundsInRoot.right
        val secondElementLeft =
            composeTestRule
                .onNodeWithText("2")
                .fetchSemanticsNode()
                .boundsInRoot.left
        val expectedSpacing = with(composeTestRule.density) { 24.dp.toPx() }

        assertTrue(secondElementLeft - firstElementRight >= expectedSpacing)
    }

    @Test
    fun testPlayRowElementValueHiddenWhenElementValueDisabled() {
        val element =
            Element(
                uuid = "element",
                setUuid = "set",
                value = 2,
                valueOverride = 2,
            )

        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play =
                        Play(
                            uuid = "play",
                            epoch = 1630742400000L,
                            turnIndex = 0,
                            explodeIndex = 0,
                            scoreAdjustment = 0,
                            score = 42,
                            elementUuid = element.uuid,
                        ),
                    elements = listOf(PlayRowElement(element = element, image = null)),
                    settings = Settings(total = true, elementScore = false),
                )
            }
        }

        composeTestRule.onNodeWithText("2").assertDoesNotExist()
        composeTestRule.onNodeWithText("42").assertExists()
    }

    @Test
    fun elementValueAppearsAboveElementImage() {
        val element =
            Element(
                uuid = "element",
                setUuid = "set",
                value = 2,
                imageUuid = "image",
                valueOverride = 2,
            )

        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play = Play("play", 1L, 0, 0, 0, 42, elementUuid = element.uuid),
                    elements =
                        listOf(
                            PlayRowElement(
                                element = element,
                                image = Image(uuid = "image", svg = "<svg viewBox=\"0 0 100 100\"/>"),
                            ),
                        ),
                    settings = Settings(total = false, elementScore = true, elementSVG = true),
                )
            }
        }

        val valueBottom =
            composeTestRule
                .onNodeWithText("2")
                .fetchSemanticsNode()
                .boundsInRoot.bottom
        val imageTop =
            composeTestRule
                .onNodeWithContentDescription("Image for element 2")
                .fetchSemanticsNode()
                .boundsInRoot.top

        assertTrue(valueBottom <= imageTop)
    }

    @Test
    fun playRuleIndicatorsAppearBelowElementDescription() {
        val element =
            Element(
                uuid = "element",
                setUuid = "set",
                value = 2,
                valueOverride = 2,
                description = "Element description",
            )
        val play = Play("play", 1L, 0, 0, 1, 3, elementUuid = element.uuid)

        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play = play,
                    elements =
                        listOf(
                            PlayRowElement(
                                element = element,
                                image = null,
                                scoreAdjustment = 1,
                                isExplosion = true,
                                isDiscarded = true,
                            ),
                        ),
                    settings = Settings(total = false, elementDescription = true, elementSVG = false, rules = true),
                )
            }
        }

        val descriptionBottom =
            composeTestRule
                .onNodeWithText("Element description")
                .fetchSemanticsNode()
                .boundsInRoot.bottom
        val ruleIndicators =
            listOf(
                R.string.set_edit_rules_discard,
                R.string.set_edit_rules_modify_score_value,
                R.string.set_edit_rules_explosions,
            )

        ruleIndicators.forEach { indicator ->
            val indicatorTop =
                composeTestRule
                    .onNodeWithContentDescription(composeTestRule.activity.getString(indicator))
                    .fetchSemanticsNode()
                    .boundsInRoot.top
            assertTrue(descriptionBottom <= indicatorTop)
        }
    }

    @Test
    fun tappingPlayedElementTogglesItsLock() {
        val locked = mutableStateOf(false)
        var toggledPlayUuid: String? = null
        val play = Play("play", 1L, 0, 0, 0, 5, elementUuid = "element")
        val secondPlay = play.copy(uuid = "second-play", elementUuid = "second-element", score = 6)

        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play = play,
                    plays = listOf(play, secondPlay),
                    elements =
                        listOf(
                            PlayRowElement(
                                element = Element(uuid = "element", setUuid = "set", value = 2, valueOverride = 2),
                                image = null,
                                playUuid = play.uuid,
                            ),
                            PlayRowElement(
                                element =
                                    Element(
                                        uuid = "second-element",
                                        setUuid = "set",
                                        value = 3,
                                        valueOverride = 3,
                                    ),
                                image = null,
                                playUuid = secondPlay.uuid,
                            ),
                        ),
                    settings = Settings(total = true),
                    lockedPlays = if (locked.value) listOf(LockedPlay(play.uuid, 0)) else emptyList(),
                    onTogglePlayLocked = { uuid, _ ->
                        toggledPlayUuid = uuid
                        locked.value = !locked.value
                    },
                )
            }
        }

        composeTestRule.onAllNodesWithContentDescription("Locked").assertCountEquals(0)
        composeTestRule.onNodeWithText("2").performTouchInput { click() }
        composeTestRule.waitForIdle()

        assertEquals(play.uuid, toggledPlayUuid)
        composeTestRule.onNodeWithContentDescription("Locked").assertExists()
        composeTestRule
            .onNodeWithContentDescription(composeTestRule.activity.getString(R.string.plays_unlock_play))
            .assertExists()
        val lockBounds =
            composeTestRule
                .onNodeWithContentDescription("Locked")
                .fetchSemanticsNode()
                .boundsInRoot
        val valueBounds =
            composeTestRule
                .onNodeWithText("2")
                .fetchSemanticsNode()
                .boundsInRoot
        assertTrue(lockBounds.top >= valueBounds.bottom)
        composeTestRule.onNodeWithText("2").performTouchInput { click() }
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithContentDescription("Locked").assertCountEquals(0)
        composeTestRule
            .onAllNodesWithContentDescription(composeTestRule.activity.getString(R.string.plays_lock_play))
            .assertCountEquals(2)
    }

    @Test
    fun longTappingPlayedElementInversesLocksForTheRow() {
        val play = Play("play", 1L, 0, 0, 0, 5, elementUuid = "element")
        val secondPlay = play.copy(uuid = "second-play", elementUuid = "second-element", score = 6)
        var invertedDisplayIndexes: Map<String, Int>? = null

        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play = play,
                    plays = listOf(play, secondPlay),
                    elements =
                        listOf(
                            PlayRowElement(
                                element = Element(uuid = "element", setUuid = "set", value = 2, valueOverride = 2),
                                image = null,
                                playUuid = play.uuid,
                            ),
                            PlayRowElement(
                                element =
                                    Element(
                                        uuid = "second-element",
                                        setUuid = "set",
                                        value = 3,
                                        valueOverride = 3,
                                    ),
                                image = null,
                                playUuid = secondPlay.uuid,
                            ),
                        ),
                    settings = Settings(total = true),
                    lockedPlays = listOf(LockedPlay(play.uuid, 0)),
                    onInversePlayLocked = { displayIndexes ->
                        invertedDisplayIndexes = displayIndexes
                    },
                )
            }
        }

        composeTestRule.onNodeWithText("2").performTouchInput {
            down(center)
            advanceEventTime(1_000)
            up()
        }
        composeTestRule.waitForIdle()

        assertEquals(
            mapOf(play.uuid to 0, secondPlay.uuid to 1),
            invertedDisplayIndexes,
        )
    }

    @Test
    fun lockedIconRemainsVisibleWhenScoreIsDisabled() {
        val play = Play("play", 1L, 0, 0, 0, 2, elementUuid = "element")

        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play = play,
                    elements =
                        listOf(
                            PlayRowElement(
                                element = Element(uuid = "element", setUuid = "set", value = 2, valueOverride = 2),
                                image = null,
                                playUuid = play.uuid,
                            ),
                        ),
                    settings = Settings(total = false, elementScore = true),
                    lockedPlays = listOf(LockedPlay(play.uuid, 0)),
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Locked").assertExists()
        composeTestRule.onNodeWithText("2").assertExists()
    }

    @Test
    fun allElementDisplaySettingsDisabledHidesAndDisablesPlayLocks() {
        val lockedPlay = Play("locked-play", 1L, 0, 0, 0, 2, elementUuid = "element")
        val unlockedPlay = Play("unlocked-play", 1L, 0, 0, 0, 3, elementUuid = "second-element")

        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play = lockedPlay,
                    plays = listOf(lockedPlay, unlockedPlay),
                    elements =
                        listOf(
                            PlayRowElement(
                                element = Element(uuid = "element", setUuid = "set", value = 2, valueOverride = 2),
                                image = null,
                                playUuid = lockedPlay.uuid,
                            ),
                            PlayRowElement(
                                element =
                                    Element(
                                        uuid = "second-element",
                                        setUuid = "set",
                                        value = 3,
                                        valueOverride = 3,
                                    ),
                                image = null,
                                playUuid = unlockedPlay.uuid,
                            ),
                        ),
                    settings =
                        Settings(
                            collectionTitle = false,
                            setTitle = false,
                            elementScore = false,
                            elementSVG = false,
                            elementDescription = false,
                            rules = false,
                        ),
                    lockedPlays = listOf(LockedPlay(lockedPlay.uuid, 0)),
                )
            }
        }

        composeTestRule.onAllNodesWithContentDescription("Locked").assertCountEquals(0)
        composeTestRule
            .onAllNodesWithContentDescription(composeTestRule.activity.getString(R.string.plays_lock_play))
            .assertCountEquals(0)
        composeTestRule
            .onAllNodesWithContentDescription(composeTestRule.activity.getString(R.string.plays_unlock_play))
            .assertCountEquals(0)
    }

    @Test
    fun lockedIconAppearsBelowElementIndicators() {
        val scoreModifierDescription =
            composeTestRule.activity.getString(R.string.set_edit_rules_modify_score_value)
        val element =
            Element(
                uuid = "element",
                setUuid = "set",
                value = 2,
                imageUuid = "image",
                valueOverride = 2,
            )
        val play = Play("play", 1L, 0, 0, 0, 1, elementUuid = element.uuid)

        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play = play,
                    elements =
                        listOf(
                            PlayRowElement(
                                element = element,
                                image = Image(uuid = "image", svg = "<svg viewBox=\"0 0 100 100\"/>"),
                                playUuid = play.uuid,
                                scoreAdjustment = 1,
                            ),
                        ),
                    settings = Settings(total = true, elementSVG = true, rules = true),
                    lockedPlays = listOf(LockedPlay(play.uuid, 0)),
                )
            }
        }

        val lockBounds =
            composeTestRule
                .onNodeWithContentDescription("Locked")
                .fetchSemanticsNode()
                .boundsInRoot
        val indicatorBounds =
            composeTestRule
                .onNodeWithContentDescription(scoreModifierDescription)
                .fetchSemanticsNode()
                .boundsInRoot
        assertTrue(lockBounds.top >= indicatorBounds.bottom)
    }

    @Test
    fun lockSlotIsReservedForLockedAndUnlockedElements() {
        val firstPlay = Play("first-play", 1L, 0, 0, 0, 1, elementUuid = "first-element")
        val secondPlay = firstPlay.copy(uuid = "second-play", elementUuid = "second-element", score = 2)

        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play = firstPlay,
                    plays = listOf(firstPlay, secondPlay),
                    elements =
                        listOf(
                            PlayRowElement(
                                element =
                                    Element(
                                        uuid = "first-element",
                                        setUuid = "set",
                                        value = 1,
                                        valueOverride = 1,
                                    ),
                                image = null,
                                playUuid = firstPlay.uuid,
                            ),
                            PlayRowElement(
                                element =
                                    Element(
                                        uuid = "second-element",
                                        setUuid = "set",
                                        value = 2,
                                        valueOverride = 2,
                                    ),
                                image = null,
                                playUuid = secondPlay.uuid,
                            ),
                        ),
                    settings = Settings(total = false, elementScore = true),
                    lockedPlays = listOf(LockedPlay(firstPlay.uuid, 0)),
                )
            }
        }

        val lockSlots =
            composeTestRule
                .onAllNodesWithTag("play_row_lock_slot")
                .fetchSemanticsNodes()
                .map { it.boundsInRoot }
        assertEquals(2, lockSlots.size)
        assertEquals(lockSlots[0].height, lockSlots[1].height, 0f)
        assertEquals(lockSlots[0].top, lockSlots[1].top, 0f)
        composeTestRule.onNodeWithContentDescription("Locked").assertExists()
    }

    @Test
    fun replayKeepsLockSlotsWhileNewResultsArriveBeforeTheirLockIds() {
        val firstPlay = Play("first-play", 1L, 0, 0, 0, 1, elementUuid = "first-element")
        val secondPlay = firstPlay.copy(uuid = "second-play", elementUuid = "second-element", score = 2)
        val plays = mutableStateOf(listOf(firstPlay, secondPlay))

        fun rowElement(play: Play) =
            PlayRowElement(
                element = Element(uuid = play.elementUuid, setUuid = "set", value = play.score, valueOverride = play.score),
                image = Image(uuid = "image-${play.elementUuid}", svg = "<svg viewBox=\"0 0 100 100\"/>"),
                playUuid = play.uuid,
            )

        val elements = mutableStateOf(plays.value.map(::rowElement))
        val lockedPlays = mutableStateOf(listOf(LockedPlay(firstPlay.uuid, displayIndex = 0)))

        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play = plays.value.first(),
                    plays = plays.value,
                    elements = elements.value,
                    settings = Settings(total = false, elementSVG = true),
                    lockedPlays = lockedPlays.value,
                )
            }
        }

        val initialSlots =
            composeTestRule
                .onAllNodesWithTag("play_row_lock_slot")
                .fetchSemanticsNodes()
                .map { it.boundsInRoot }
        assertEquals(2, initialSlots.size)

        val replayedFirstPlay = firstPlay.copy(uuid = "replayed-first-play")
        val replayedSecondPlay = secondPlay.copy(uuid = "replayed-second-play")
        composeTestRule.runOnIdle {
            plays.value = listOf(replayedFirstPlay, replayedSecondPlay)
            elements.value = plays.value.map(::rowElement)
        }
        composeTestRule.waitForIdle()

        val slotsBeforeLockIdsUpdate =
            composeTestRule
                .onAllNodesWithTag("play_row_lock_slot")
                .fetchSemanticsNodes()
                .map { it.boundsInRoot }
        assertEquals(initialSlots, slotsBeforeLockIdsUpdate)
        composeTestRule.onAllNodesWithContentDescription("Locked").assertCountEquals(0)

        lockedPlays.value = listOf(LockedPlay(replayedFirstPlay.uuid, displayIndex = 0))
        composeTestRule.waitForIdle()

        val slotsAfterLockIdsUpdate =
            composeTestRule
                .onAllNodesWithTag("play_row_lock_slot")
                .fetchSemanticsNodes()
                .map { it.boundsInRoot }
        assertEquals(initialSlots, slotsAfterLockIdsUpdate)
        composeTestRule.onAllNodesWithContentDescription("Locked").assertCountEquals(1)
    }

    @Test
    fun lockSlotNotDisplayedWhenNoElementsAreLocked() {
        val firstPlay = Play("first-play", 1L, 0, 0, 0, 1, elementUuid = "first-element")
        val secondPlay = firstPlay.copy(uuid = "second-play", elementUuid = "second-element", score = 2)

        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play = firstPlay,
                    plays = listOf(firstPlay, secondPlay),
                    elements =
                        listOf(
                            PlayRowElement(
                                element =
                                    Element(
                                        uuid = "first-element",
                                        setUuid = "set",
                                        value = 1,
                                        valueOverride = 1,
                                    ),
                                image = null,
                                playUuid = firstPlay.uuid,
                            ),
                            PlayRowElement(
                                element =
                                    Element(
                                        uuid = "second-element",
                                        setUuid = "set",
                                        value = 2,
                                        valueOverride = 2,
                                    ),
                                image = null,
                                playUuid = secondPlay.uuid,
                            ),
                        ),
                    settings = Settings(total = false, elementScore = true),
                    lockedPlays = emptyList(),
                )
            }
        }

        composeTestRule
            .onAllNodesWithTag("play_row_lock_slot")
            .assertCountEquals(0)
    }

    @Test
    fun singlePlayedElementCannotBeLocked() {
        var toggled = false
        val play = Play("play", 1L, 0, 0, 0, 10, elementUuid = "element")

        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play = play,
                    elements =
                        listOf(
                            PlayRowElement(
                                element = Element(uuid = "element", setUuid = "set", value = 2, valueOverride = 2),
                                image = null,
                                playUuid = play.uuid,
                            ),
                        ),
                    settings = Settings(total = true),
                    onTogglePlayLocked = { _, _ -> toggled = true },
                )
            }
        }

        composeTestRule.onNodeWithText("2").performTouchInput { click() }
        composeTestRule.waitForIdle()

        assertFalse(toggled)
        composeTestRule
            .onAllNodesWithContentDescription(composeTestRule.activity.getString(R.string.plays_lock_play))
            .assertCountEquals(0)
    }

    @Test
    fun restoredSetCannotBeLockedButOtherSetsInRowCanBeLocked() {
        var toggledPlayUuid: String? = null
        val play = Play("play", 1L, 0, 0, 0, 2, elementUuid = "element")
        val secondPlay = play.copy(uuid = "second-play", elementUuid = "second-element")

        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play = play,
                    plays = listOf(play, secondPlay),
                    elements =
                        listOf(
                            PlayRowElement(
                                element = Element(uuid = "element", setUuid = "restored-set", value = 2, valueOverride = 2),
                                image = null,
                                setUuid = "restored-set",
                                playUuid = play.uuid,
                            ),
                            PlayRowElement(
                                element =
                                    Element(
                                        uuid = "second-element",
                                        setUuid = "other-set",
                                        value = 3,
                                        valueOverride = 3,
                                    ),
                                image = null,
                                setUuid = "other-set",
                                playUuid = secondPlay.uuid,
                            ),
                        ),
                    settings = Settings(total = true),
                    nonLockableSetUuids = setOf("restored-set"),
                    onTogglePlayLocked = { uuid, _ -> toggledPlayUuid = uuid },
                )
            }
        }

        composeTestRule
            .onAllNodesWithContentDescription(composeTestRule.activity.getString(R.string.plays_lock_play))
            .assertCountEquals(1)

        composeTestRule
            .onNodeWithContentDescription(composeTestRule.activity.getString(R.string.plays_lock_play))
            .performTouchInput { click() }
        composeTestRule.waitForIdle()
        assertEquals(secondPlay.uuid, toggledPlayUuid)
    }

    @Test
    fun decommissionedSetCannotToggleButOtherSetsInRowCanBeLocked() {
        var toggledPlayUuid: String? = null
        val play = Play("play", 1L, 0, 0, 0, 2, elementUuid = "element")
        val secondPlay = play.copy(uuid = "second-play", elementUuid = "second-element")

        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play = play,
                    plays = listOf(play, secondPlay),
                    elements =
                        listOf(
                            PlayRowElement(
                                element = Element(uuid = "element", setUuid = "decommissioned-set", value = 2, valueOverride = 2),
                                image = null,
                                setUuid = "decommissioned-set",
                                playUuid = play.uuid,
                            ),
                            PlayRowElement(
                                element =
                                    Element(
                                        uuid = "second-element",
                                        setUuid = "other-set",
                                        value = 3,
                                        valueOverride = 3,
                                    ),
                                image = null,
                                setUuid = "other-set",
                                playUuid = secondPlay.uuid,
                            ),
                        ),
                    settings = Settings(total = true),
                    lockedPlays = listOf(LockedPlay(play.uuid, 0)),
                    nonLockableSetUuids = setOf("decommissioned-set"),
                    onTogglePlayLocked = { uuid, _ -> toggledPlayUuid = uuid },
                )
            }
        }

        composeTestRule
            .onAllNodesWithContentDescription(composeTestRule.activity.getString(R.string.plays_unlock_play))
            .assertCountEquals(0)

        composeTestRule
            .onNodeWithContentDescription(composeTestRule.activity.getString(R.string.plays_lock_play))
            .performTouchInput { click() }
        composeTestRule.waitForIdle()
        assertEquals(secondPlay.uuid, toggledPlayUuid)
    }

    @Test
    fun oldPlayRowCannotBeLocked() {
        var toggled = false
        val oldPlay = Play("old-play", 1L, 0, 0, 0, 2, elementUuid = "old-element")
        val secondPlay = oldPlay.copy(uuid = "second-old-play", elementUuid = "second-old-element")

        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play = oldPlay,
                    plays = listOf(oldPlay, secondPlay),
                    elements =
                        listOf(
                            PlayRowElement(
                                element = Element(uuid = "old-element", setUuid = "set", value = 2, valueOverride = 2),
                                image = null,
                                playUuid = oldPlay.uuid,
                            ),
                            PlayRowElement(
                                element = Element(uuid = "second-old-element", setUuid = "set", value = 3, valueOverride = 3),
                                image = null,
                                playUuid = secondPlay.uuid,
                            ),
                        ),
                    settings = Settings(total = true),
                    lockedPlays = listOf(LockedPlay(oldPlay.uuid, 0)),
                    isLatestPlayRow = false,
                    onTogglePlayLocked = { _, _ -> toggled = true },
                )
            }
        }

        composeTestRule.onNodeWithText("2").performTouchInput { click() }
        composeTestRule.waitForIdle()

        assertFalse(toggled)
        composeTestRule
            .onAllNodesWithContentDescription(composeTestRule.activity.getString(R.string.plays_lock_play))
            .assertCountEquals(0)
        composeTestRule
            .onAllNodesWithContentDescription(composeTestRule.activity.getString(R.string.plays_unlock_play))
            .assertCountEquals(0)
        composeTestRule.onAllNodesWithContentDescription("Locked").assertCountEquals(0)
    }

    @Test
    fun playRowDisplaysExplosionIconAboveExplodedElement() {
        val epoch = 1630742400000L
        val originalPlay =
            Play(
                uuid = "original",
                epoch = epoch,
                turnIndex = 0,
                explodeIndex = 0,
                scoreAdjustment = 0,
                score = 7,
                elementUuid = "element-uuid",
            )
        val explodedPlay =
            originalPlay.copy(
                uuid = "exploded",
                explodeIndex = 1,
                scoreAdjustment = 5,
                score = 3,
                elementUuid = "element-uuid-2",
            )
        val element1 = Element(uuid = "element-uuid", setUuid = "set", value = 2, valueOverride = 2)
        val element2 = Element(uuid = "element-uuid-2", setUuid = "set", value = 1, valueOverride = 1)

        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play = originalPlay,
                    plays = listOf(originalPlay, explodedPlay),
                    elements =
                        listOf(
                            PlayRowElement(
                                element = element1,
                                image = null,
                                scoreAdjustment = 0,
                                explodeIndex = 0,
                                isExplosion = false,
                                setUuid = "set",
                            ),
                            PlayRowElement(
                                element = element2,
                                image = null,
                                scoreAdjustment = 5,
                                explodeIndex = 1,
                                isExplosion = true,
                                setUuid = "set",
                            ),
                        ),
                    settings = Settings(total = true, elementScore = true, shuffleSets = true, rules = true),
                )
            }
        }

        val scoreBounds = composeTestRule.onNodeWithText("10").fetchSemanticsNode().boundsInRoot
        val scoreModifierDescription =
            composeTestRule.activity.getString(R.string.set_edit_rules_modify_score_value)
        val explosionIconBounds =
            composeTestRule
                .onNodeWithContentDescription("Explosions")
                .fetchSemanticsNode()
                .boundsInRoot
        val scoreModifierBounds =
            composeTestRule
                .onNodeWithContentDescription(scoreModifierDescription)
                .fetchSemanticsNode()
                .boundsInRoot
        val element1Bounds = composeTestRule.onNodeWithText("2").fetchSemanticsNode().boundsInRoot
        val element2Bounds = composeTestRule.onNodeWithText("1").fetchSemanticsNode().boundsInRoot

        assertTrue(element1Bounds.left < element2Bounds.left)

        assertTrue(explosionIconBounds.top > element2Bounds.bottom)
        assertTrue(scoreModifierBounds.left < explosionIconBounds.left)
        assertTrue(explosionIconBounds.top > scoreBounds.bottom)
    }

    @Test
    fun lockedElementKeepsItsDisplayedSlotWhileOtherElementsKeepTheirPlayOrder() {
        val locked = rowElement("locked", value = 3)
        val firstUnlocked = rowElement("unlocked-1", value = 1)
        val secondUnlocked = rowElement("unlocked-2", value = 2)

        val sorted =
            preserveLockedPlayPositions(
                sortedElements =
                    sortPlayRowElements(
                        elements = listOf(locked, firstUnlocked, secondUnlocked),
                        shuffle = false,
                    ),
                lockedPlays = listOf(LockedPlay("locked", displayIndex = 0)),
            )

        assertEquals(listOf("locked", "unlocked-1", "unlocked-2"), sorted.map { it.playUuid })
    }

    @Test
    fun replayDoesNotCarryLockToDuplicateResultWhenReplacementIsAlreadyLocked() {
        val element = Element(uuid = "same-element", setUuid = "set", value = 5, valueOverride = 5)
        val previous = PlayRowElement(element = element, image = null, playUuid = "previous")
        val replacement = previous.copy(playUuid = "replacement")
        val duplicate = previous.copy(playUuid = "duplicate")

        val carriedLocks =
            carryForwardDisplayedLockedPositions(
                currentElements = listOf(replacement, duplicate),
                previousElements = listOf(previous),
                previousLockedPlays = listOf(LockedPlay("previous", displayIndex = 0)),
                currentLockedPlayUuids = setOf("replacement"),
            )

        assertEquals(emptyList<LockedPlay>(), carriedLocks)
    }

    @Test
    fun replayKeepsSetDisplayIndexOrderWhenShuffleIsDisabled() {
        val earlierPlay = Play("earlier-play", 1L, 0, 0, 0, 1, elementUuid = "earlier")
        val laterPlay = Play("later-play", 1L, 0, 0, 0, 2, elementUuid = "later")
        val plays = mutableStateOf(listOf(earlierPlay, laterPlay))
        val elements =
            mutableStateOf(
                listOf(
                    rowElement("earlier-play", value = 1).copy(setUuid = "earlier-set", setDisplayIndex = 0),
                    rowElement("later-play", value = 2).copy(setUuid = "later-set", setDisplayIndex = 1),
                ),
            )
        val lockedPlays = mutableStateOf(emptyList<LockedPlay>())

        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    collections =
                        PlayRowCollections(
                            plays = plays.value,
                            elements = elements.value,
                            lockedPlays = lockedPlays.value,
                        ),
                    settings = Settings(total = false, shuffleSets = false),
                )
            }
        }

        val replayedEarlier = earlierPlay.copy(uuid = "replayed-earlier")
        val replayedLater = laterPlay.copy(uuid = "replayed-later")
        composeTestRule.runOnIdle {
            plays.value = listOf(replayedLater, replayedEarlier)
            elements.value =
                listOf(
                    rowElement(replayedLater.uuid, value = 2).copy(setUuid = "later-set", setDisplayIndex = 1),
                    rowElement(replayedEarlier.uuid, value = 1).copy(setUuid = "earlier-set", setDisplayIndex = 0),
                )
            lockedPlays.value = listOf(LockedPlay(replayedLater.uuid, displayIndex = 0))
        }
        composeTestRule.waitForIdle()

        val earlierValue = composeTestRule.onNodeWithText("1").fetchSemanticsNode().boundsInRoot
        val laterValue = composeTestRule.onNodeWithText("2").fetchSemanticsNode().boundsInRoot
        assertTrue(earlierValue.left < laterValue.left)
    }

    @Test
    fun unlockingCollectionResultKeepsItsDisplayedPosition() {
        fun collectionElement(
            playUuid: String,
            elementUuid: String,
            value: Int,
            setUuid: String,
            setDisplayIndex: Int,
        ) = PlayRowElement(
            element = Element(uuid = elementUuid, setUuid = setUuid, value = value, valueOverride = value),
            image = null,
            playUuid = playUuid,
        ).copy(
            collectionUuid = "collection",
            collectionTitle = "Collection",
            setDisplayIndex = setDisplayIndex,
        )

        val earlierPlay =
            Play("earlier-play", 1L, 0, 0, 0, 1, elementUuid = "earlier", collectionUuid = "collection")
        val laterPlay =
            Play("later-play", 1L, 0, 0, 0, 2, elementUuid = "later", collectionUuid = "collection")
        val plays = mutableStateOf(listOf(earlierPlay, laterPlay))
        val elements =
            mutableStateOf(
                listOf(
                    collectionElement(earlierPlay.uuid, earlierPlay.elementUuid, 1, "earlier-set", 0),
                    collectionElement(laterPlay.uuid, laterPlay.elementUuid, 2, "later-set", 1),
                ),
            )
        val lockedPlays = mutableStateOf(listOf(LockedPlay(laterPlay.uuid, displayIndex = 0)))

        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    collections =
                        PlayRowCollections(
                            plays = plays.value,
                            elements = elements.value,
                            lockedPlays = lockedPlays.value,
                        ),
                    settings = Settings(collectionTitle = true, total = false, shuffleSets = true),
                )
            }
        }

        val laterValue = composeTestRule.onNodeWithText("2").fetchSemanticsNode().boundsInRoot
        val earlierValue = composeTestRule.onNodeWithText("1").fetchSemanticsNode().boundsInRoot
        assertTrue(laterValue.left < earlierValue.left)

        val replayedEarlierPlay = earlierPlay.copy(uuid = "replayed-earlier-play")
        val replayedLaterPlay = laterPlay.copy(uuid = "replayed-later-play")
        lockedPlays.value = listOf(LockedPlay(replayedLaterPlay.uuid, displayIndex = 0))
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithContentDescription("Locked").assertCountEquals(1)

        plays.value = listOf(replayedEarlierPlay, replayedLaterPlay)
        elements.value =
            listOf(
                collectionElement(
                    replayedEarlierPlay.uuid,
                    replayedEarlierPlay.elementUuid,
                    1,
                    "earlier-set",
                    0,
                ),
                collectionElement(
                    replayedLaterPlay.uuid,
                    replayedLaterPlay.elementUuid,
                    2,
                    "later-set",
                    1,
                ),
            )
        composeTestRule.waitForIdle()

        composeTestRule.onAllNodesWithContentDescription("Locked").assertCountEquals(1)
        val replayedLaterValue = composeTestRule.onNodeWithText("2").fetchSemanticsNode().boundsInRoot
        val replayedEarlierValue = composeTestRule.onNodeWithText("1").fetchSemanticsNode().boundsInRoot
        assertTrue(replayedLaterValue.left < replayedEarlierValue.left)

        composeTestRule.onAllNodesWithContentDescription("Locked").assertCountEquals(1)

        lockedPlays.value = emptyList()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithContentDescription("Locked").assertCountEquals(0)

        val unlockedLaterValue = composeTestRule.onNodeWithText("2").fetchSemanticsNode().boundsInRoot
        val unlockedEarlierValue = composeTestRule.onNodeWithText("1").fetchSemanticsNode().boundsInRoot
        assertTrue(unlockedLaterValue.left < unlockedEarlierValue.left)
    }

    @Test
    fun lockedCollectionInstanceKeepsItsDisplayedPositionOnReplayWhenShuffleIsDisabled() {
        fun collectionPlay(
            playUuid: String,
            elementUuid: String,
            score: Int,
        ) = Play(
            uuid = playUuid,
            epoch = 1L,
            turnIndex = 0,
            explodeIndex = 0,
            scoreAdjustment = 0,
            score = score,
            elementUuid = elementUuid,
            collectionUuid = "collection",
        )

        fun collectionElement(
            playUuid: String,
            elementUuid: String,
            value: Int,
        ) = PlayRowElement(
            element = Element(uuid = elementUuid, setUuid = "set", value = value, valueOverride = value),
            image = null,
            playUuid = playUuid,
            collectionUuid = "collection",
            collectionTitle = "Collection",
            setDisplayIndex = 0,
        )

        val firstPlay = collectionPlay("first-play", "first-element", 1)
        val lockedPlay = collectionPlay("locked-play", "locked-element", 2)
        val plays = mutableStateOf(listOf(firstPlay, lockedPlay))
        val elements =
            mutableStateOf(
                listOf(
                    collectionElement(firstPlay.uuid, firstPlay.elementUuid, 1),
                    collectionElement(lockedPlay.uuid, lockedPlay.elementUuid, 2),
                ),
            )
        val lockedPlays = mutableStateOf(listOf(LockedPlay(lockedPlay.uuid, displayIndex = 1)))

        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    collections =
                        PlayRowCollections(
                            plays = plays.value,
                            elements = elements.value,
                            lockedPlays = lockedPlays.value,
                        ),
                    settings = Settings(collectionTitle = true, total = false, shuffleSets = false),
                )
            }
        }

        val initialLock = composeTestRule.onNodeWithContentDescription("Locked").fetchSemanticsNode().boundsInRoot
        val initialValue = composeTestRule.onNodeWithText("2").fetchSemanticsNode().boundsInRoot
        assertEquals(initialValue.center.x, initialLock.center.x, 1f)

        val replayedFirstPlay = collectionPlay("replayed-first-play", firstPlay.elementUuid, 1)
        val replayedLockedPlay = collectionPlay("replayed-locked-play", lockedPlay.elementUuid, 2)
        composeTestRule.runOnIdle {
            plays.value = listOf(replayedLockedPlay, replayedFirstPlay)
            elements.value =
                listOf(
                    collectionElement(replayedLockedPlay.uuid, replayedLockedPlay.elementUuid, 2),
                    collectionElement(replayedFirstPlay.uuid, replayedFirstPlay.elementUuid, 1),
                )
            lockedPlays.value = listOf(LockedPlay(replayedLockedPlay.uuid, displayIndex = 1))
        }
        composeTestRule.waitForIdle()

        val replayedLock = composeTestRule.onNodeWithContentDescription("Locked").fetchSemanticsNode().boundsInRoot
        val replayedValue = composeTestRule.onNodeWithText("2").fetchSemanticsNode().boundsInRoot
        assertEquals(replayedValue.center.x, replayedLock.center.x, 1f)
    }

    @Test
    fun setsAndTurnsKeepTheirPlayOrderWhenShuffleIsDisabled() {
        val laterSetElement =
            rowElement("later-set", value = 10)
                .copy(score = 2, setUuid = "later-set", setDisplayIndex = 1, turnIndex = 0)
        val earlierSetSecondTurn =
            rowElement("earlier-set-second", value = 1)
                .copy(score = 1, setUuid = "earlier-set", setDisplayIndex = 0, turnIndex = 1)
        val earlierSetFirstTurn =
            rowElement("earlier-set-first", value = 9)
                .copy(score = 8, setUuid = "earlier-set", setDisplayIndex = 0, turnIndex = 0)

        val ordered =
            sortPlayRowElements(
                elements = listOf(earlierSetSecondTurn, laterSetElement, earlierSetFirstTurn),
                shuffle = false,
            )

        assertEquals(
            listOf("earlier-set-first", "earlier-set-second", "later-set"),
            ordered.map { it.playUuid },
        )
    }

    @Test
    fun replayedElementKeepsItsCompositionKeyWhenPlayUuidChanges() {
        val original = rowElement("old-play", value = 3).copy(turnIndex = 1, explodeIndex = 1, collectionUuid = "collection")
        val replayed = original.copy(playUuid = "new-play")

        assertEquals(original.compositionKey(0), replayed.compositionKey(0))
    }

    @Test
    fun repeatedCollectionResultsHaveUniqueStableCompositionKeys() {
        val firstInstance =
            rowElement("first-instance", value = 3)
                .copy(
                    element = Element(uuid = "shared-element", setUuid = "set", value = 3, valueOverride = 3),
                    collectionUuid = "collection",
                )
        val secondInstance = firstInstance.copy(playUuid = "second-instance")

        val originalKeys =
            listOf(firstInstance, secondInstance)
                .zip(playRowCompositionKeys(listOf(firstInstance, secondInstance)))
                .associate { (element, key) -> element.playUuid to key }
        val reordered = listOf(secondInstance, firstInstance)
        val reorderedKeys =
            reordered
                .zip(playRowCompositionKeys(reordered))
                .associate { (element, key) -> element.playUuid to key }

        assertEquals(2, originalKeys.values.toSet().size)
        assertEquals(originalKeys, reorderedKeys)
    }

    @Test
    fun shuffleCanReorderSetsAfterGroupingTurns() {
        val laterSetSecondTurn =
            rowElement("later-second", value = 2)
                .copy(setUuid = "set-later", setTitle = "Later", setDisplayIndex = 1, turnIndex = 1)
        val earlierSet =
            rowElement("earlier", value = 3).copy(setUuid = "set-earlier", setTitle = "Earlier", setDisplayIndex = 0)
        val laterSetFirstTurn =
            rowElement("later-first", value = 1)
                .copy(setUuid = "set-later", setTitle = "Later", setDisplayIndex = 1, turnIndex = 0)

        val shuffled =
            sortPlayRowElements(
                elements = listOf(laterSetSecondTurn, earlierSet, laterSetFirstTurn),
                shuffle = true,
                secureRandom =
                    object : SecureRandom() {
                        override fun nextInt(bound: Int) = 0
                    },
            )

        assertEquals(listOf("later-first", "later-second", "earlier"), shuffled.map { it.playUuid })
    }

    @Test
    fun shuffleGroupsTheSameSetAcrossMultipleCollectionsAndStandaloneResults() {
        val firstCollectionResult =
            rowElement("collection-result", value = 1)
                .copy(setUuid = "shared-set", setDisplayIndex = 0, collectionUuid = "collection")
        val secondCollectionResult =
            rowElement("second-collection-result", value = 2)
                .copy(setUuid = "shared-set", setDisplayIndex = 0, collectionUuid = "second-collection")
        val standaloneResult =
            rowElement("standalone-result", value = 3)
                .copy(setUuid = "shared-set", setDisplayIndex = 0)
        val otherSetResult =
            rowElement("other-set-result", value = 4)
                .copy(setUuid = "other-set", setDisplayIndex = 1)
        val lastSetResult =
            rowElement("last-set-result", value = 5)
                .copy(setUuid = "last-set", setDisplayIndex = 2)

        val shuffled =
            sortPlayRowElements(
                elements =
                    listOf(
                        firstCollectionResult,
                        otherSetResult,
                        standaloneResult,
                        secondCollectionResult,
                        lastSetResult,
                    ),
                shuffle = true,
                secureRandom =
                    object : SecureRandom() {
                        override fun nextInt(bound: Int) = 0
                    },
            )

        assertEquals(
            listOf(
                "other-set-result",
                "last-set-result",
                "collection-result",
                "standalone-result",
                "second-collection-result",
            ),
            shuffled.map { it.playUuid },
        )
    }

    @Test
    fun shufflePreservesLockedSlotsAcrossMultipleCollectionsAndStandaloneSets() {
        val collectionOne = rowElement("collection-one", value = 1).copy(setUuid = "set-one", setDisplayIndex = 0, collectionUuid = "collection-one")
        val collectionTwo = rowElement("collection-two", value = 2).copy(setUuid = "set-two", setDisplayIndex = 1, collectionUuid = "collection-two")
        val standalone = rowElement("standalone", value = 3).copy(setUuid = "set-three", setDisplayIndex = 2)
        val originalOrder =
            sortPlayRowElements(
                elements = listOf(collectionOne, collectionTwo, standalone),
                shuffle = true,
                secureRandom =
                    object : SecureRandom() {
                        override fun nextInt(bound: Int) = 0
                    },
            )
        val collectionOneDisplayIndex = originalOrder.indexOfFirst { it.playUuid == collectionOne.playUuid }
        val collectionTwoDisplayIndex = originalOrder.indexOfFirst { it.playUuid == collectionTwo.playUuid }
        val replayedCollectionOne = collectionOne.copy(playUuid = "replayed-collection-one")
        val replayedCollectionTwo = collectionTwo.copy(playUuid = "replayed-collection-two")
        val replayedStandalone = standalone.copy(playUuid = "replayed-standalone")
        val replayedOrder =
            sortPlayRowElements(
                elements = listOf(replayedCollectionOne, replayedCollectionTwo, replayedStandalone),
                shuffle = true,
                secureRandom =
                    object : SecureRandom() {
                        override fun nextInt(bound: Int) = bound - 1
                    },
            )

        val lockedOrder =
            preserveLockedPlayPositions(
                replayedOrder,
                listOf(
                    LockedPlay(replayedCollectionOne.playUuid.orEmpty(), collectionOneDisplayIndex),
                    LockedPlay(replayedCollectionTwo.playUuid.orEmpty(), collectionTwoDisplayIndex),
                ),
            )

        assertEquals("replayed-collection-one", lockedOrder[collectionOneDisplayIndex].playUuid)
        assertEquals("replayed-collection-two", lockedOrder[collectionTwoDisplayIndex].playUuid)
    }

    private fun rowElement(
        playUuid: String,
        value: Int,
    ) = PlayRowElement(
        element = Element(uuid = playUuid, setUuid = "set", value = value, valueOverride = value),
        image = null,
        score = value,
        playUuid = playUuid,
    )

    @Test
    fun playRowDisplaysExplosionIconWhenElementValueIsHidden() {
        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play =
                        Play(
                            uuid = "explosion",
                            epoch = 1630742400000L,
                            turnIndex = 0,
                            explodeIndex = 1,
                            scoreAdjustment = 0,
                            score = 1,
                            elementUuid = "element",
                        ),
                    elements =
                        listOf(
                            PlayRowElement(
                                element = Element(uuid = "element", setUuid = "set", value = 1, valueOverride = 1),
                                image = null,
                                explodeIndex = 1,
                                isExplosion = true,
                            ),
                        ),
                    settings = Settings(total = false, elementScore = false, elementSVG = false, rules = true),
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Explosions").assertExists()
    }

    @Test
    fun playRowHidesRuleIndicatorsWhenRuleSettingIsDisabled() {
        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play =
                        Play(
                            uuid = "explosion",
                            epoch = 1630742400000L,
                            turnIndex = 0,
                            explodeIndex = 1,
                            scoreAdjustment = 0,
                            score = 1,
                            elementUuid = "element",
                        ),
                    elements =
                        listOf(
                            PlayRowElement(
                                element = Element(uuid = "element", setUuid = "set", value = 1, valueOverride = 1),
                                image = null,
                                explodeIndex = 1,
                                isExplosion = true,
                            ),
                        ),
                    settings = Settings(total = false, elementScore = false, elementSVG = false, rules = false),
                )
            }
        }

        composeTestRule.onAllNodesWithContentDescription("Explosions").assertCountEquals(0)
    }

    @Test
    fun playRowDisplaysDiscardIconWhenElementValueIsHidden() {
        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play =
                        Play(
                            uuid = "discarded",
                            epoch = 1630742400000L,
                            turnIndex = 0,
                            explodeIndex = 0,
                            scoreAdjustment = 0,
                            score = 1,
                            discarded = 1,
                            elementUuid = "element",
                        ),
                    element = Element(uuid = "element", setUuid = "set", value = 1, valueOverride = 1),
                    settings = Settings(total = false, elementScore = false, rules = true),
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Discard").assertExists()
    }

    @Test
    fun playRowDisplaysDiscardIconForRestoredDiscardHistory() {
        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play =
                        Play(
                            uuid = "restored-discard",
                            epoch = 1630742400000L,
                            turnIndex = 0,
                            explodeIndex = 0,
                            scoreAdjustment = 0,
                            score = 1,
                            discarded = -1,
                            elementUuid = "element",
                        ),
                    element = Element(uuid = "element", setUuid = "set", value = 1, valueOverride = 1),
                    settings = Settings(total = false, elementScore = false, rules = true),
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Discard").assertExists()
    }

    @Test
    fun playRowDisplaysSetTitleWhenEnabled() {
        setPlayListContent(Settings(setTitle = true), collectionUuid = null)

        val setTitle =
            composeTestRule
                .onNodeWithText("D6")
                .fetchSemanticsNode()
                .boundsInRoot.top
        val override =
            composeTestRule
                .onNodeWithText("2")
                .fetchSemanticsNode()
                .boundsInRoot.top
        assertTrue(setTitle < override)
        composeTestRule.onAllNodesWithText("Adventure").assertCountEquals(0)
    }

    @Test
    fun playRowDisplaysScoreModifierIconAndSignedValue() {
        setPlayListContent(Settings(elementScore = true, rules = true), scoreAdjustment = 3)

        composeTestRule.onNodeWithText("+3").assertExists()
        val scoreModifierDescription =
            composeTestRule.activity.getString(R.string.set_edit_rules_modify_score_value)
        composeTestRule
            .onNodeWithContentDescription(scoreModifierDescription)
            .assertExists()
    }

    @Test
    fun playRowDisplaysNegativeScoreModifierValue() {
        setPlayListContent(Settings(elementScore = true, rules = true), scoreAdjustment = -2)

        composeTestRule.onNodeWithText("-2").assertExists()
    }

    @Test
    fun collectionElementsKeepTheirPlayedTurnOrderWhenShuffleIsDisabled() {
        val higherScoreElement = Element(uuid = "higher-score", setUuid = "set", value = 1, valueOverride = 1)
        val lowerScoreElement = Element(uuid = "lower-score", setUuid = "set", value = 9, valueOverride = 9)
        val plays =
            listOf(
                Play(
                    uuid = "higher-score-play",
                    epoch = 1630742400000L,
                    turnIndex = 0,
                    explodeIndex = 0,
                    scoreAdjustment = 0,
                    score = 8,
                    elementUuid = higherScoreElement.uuid,
                    collectionUuid = "collection",
                ),
                Play(
                    uuid = "lower-score-play",
                    epoch = 1630742400000L,
                    turnIndex = 1,
                    explodeIndex = 0,
                    scoreAdjustment = 0,
                    score = 2,
                    elementUuid = lowerScoreElement.uuid,
                    collectionUuid = "collection",
                ),
            )

        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play = plays.first(),
                    plays = plays,
                    elements =
                        listOf(
                            PlayRowElement(
                                element = higherScoreElement,
                                image = null,
                                score = 8,
                                turnIndex = 0,
                                collectionUuid = "collection",
                            ),
                            PlayRowElement(
                                element = lowerScoreElement,
                                image = null,
                                score = 2,
                                turnIndex = 1,
                                collectionUuid = "collection",
                            ),
                        ),
                    settings = Settings(total = true, elementScore = true),
                )
            }
        }

        val higherScoreBounds = composeTestRule.onNodeWithText("1").fetchSemanticsNode().boundsInRoot
        val lowerScoreBounds = composeTestRule.onNodeWithText("9").fetchSemanticsNode().boundsInRoot
        assertTrue(higherScoreBounds.left < lowerScoreBounds.left)
    }

    @Test
    fun nonCollectionElementsKeepTheirPlayedTurnOrderWhenShuffleIsDisabled() {
        val higherScoreElement = Element(uuid = "higher-score", setUuid = "set", value = 1, valueOverride = 1)
        val lowerScoreElement = Element(uuid = "lower-score", setUuid = "set", value = 9, valueOverride = 9)
        val plays =
            listOf(
                Play(
                    uuid = "higher-score-play",
                    epoch = 1630742400000L,
                    turnIndex = 0,
                    explodeIndex = 0,
                    scoreAdjustment = 0,
                    score = 8,
                    elementUuid = higherScoreElement.uuid,
                ),
                Play(
                    uuid = "lower-score-play",
                    epoch = 1630742400000L,
                    turnIndex = 1,
                    explodeIndex = 0,
                    scoreAdjustment = 0,
                    score = 2,
                    elementUuid = lowerScoreElement.uuid,
                ),
            )

        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play = plays.first(),
                    plays = plays,
                    elements =
                        listOf(
                            PlayRowElement(element = higherScoreElement, image = null, score = 8, turnIndex = 0),
                            PlayRowElement(element = lowerScoreElement, image = null, score = 2, turnIndex = 1),
                        ),
                    settings = Settings(total = true, elementScore = true),
                )
            }
        }

        val higherScoreBounds = composeTestRule.onNodeWithText("1").fetchSemanticsNode().boundsInRoot
        val lowerScoreBounds = composeTestRule.onNodeWithText("9").fetchSemanticsNode().boundsInRoot
        assertTrue(higherScoreBounds.left < lowerScoreBounds.left)
    }

    @Test
    fun playRowDisplaysSetAndCollectionTitlesForCollectionPlaysWhenSetTitleEnabled() {
        setPlayListContent(Settings(setTitle = true, collectionTitle = true))

        val collectionTitle =
            composeTestRule
                .onNodeWithText("Adventure")
                .fetchSemanticsNode()
                .boundsInRoot.top
        val override =
            composeTestRule
                .onNodeWithText("2")
                .fetchSemanticsNode()
                .boundsInRoot.top
        assertTrue(collectionTitle < override)
        composeTestRule.onNodeWithText("D6").assertExists()
    }

    @Test
    fun playRowHidesSetTitleForCollectionPlaysWhenSetTitleDisabled() {
        setPlayListContent(Settings())

        composeTestRule.onAllNodesWithText("Adventure").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("D6").assertCountEquals(0)
    }

    @Test
    fun playListOmitsRowsWithoutAvailableElements() {
        val set = ChanceSet(uuid = "set", title = "Set")
        val element = Element(uuid = "element", setUuid = set.uuid, value = 1, valueOverride = 1)
        val stalePlay =
            Play(
                uuid = "stale-play",
                epoch = 1L,
                turnIndex = 0,
                explodeIndex = 0,
                scoreAdjustment = 0,
                score = 0,
                elementUuid = "deleted-element",
            )
        val validPlay =
            Play(
                uuid = "valid-play",
                epoch = 2L,
                turnIndex = 0,
                explodeIndex = 0,
                scoreAdjustment = 0,
                score = 1,
                elementUuid = element.uuid,
            )

        composeTestRule.setContent {
            ChanceTheme {
                PlayList(
                    plays = listOf(stalePlay, validPlay),
                    playListData =
                        PlayListData(
                            setsWithImages = listOf(ChanceSetWithImages(set, emptyList(), listOf(element))),
                        ),
                    settings = Settings(),
                    listState = rememberLazyListState(),
                )
            }
        }

        composeTestRule.onNodeWithTag("play_result_${validPlay.uuid}").assertExists()
        composeTestRule.onAllNodesWithTag("play_result_${stalePlay.uuid}").assertCountEquals(0)
    }

    @Test
    fun playRowOrdersUncollectedSetsByDisplayIndexWhenShuffleIsDisabled() {
        val laterSet = ChanceSet(uuid = "set-later", title = "Later set", displayIndex = 1)
        val earlierSet = ChanceSet(uuid = "set-earlier", title = "Earlier set", displayIndex = 0)
        val laterElement = Element(uuid = "element-later", setUuid = laterSet.uuid, value = 1, valueOverride = 1)
        val earlierElement = Element(uuid = "element-earlier", setUuid = earlierSet.uuid, value = 1, valueOverride = 1)
        val epoch = 1630742400000L

        composeTestRule.setContent {
            ChanceTheme {
                PlayList(
                    plays =
                        listOf(
                            Play(
                                uuid = "play-later",
                                epoch = epoch,
                                turnIndex = 0,
                                explodeIndex = 0,
                                scoreAdjustment = 0,
                                score = 0,
                                elementUuid = laterElement.uuid,
                            ),
                            Play(
                                uuid = "play-earlier",
                                epoch = epoch,
                                turnIndex = 0,
                                explodeIndex = 0,
                                scoreAdjustment = 0,
                                score = 100,
                                elementUuid = earlierElement.uuid,
                            ),
                        ),
                    playListData =
                        PlayListData(
                            setsWithImages =
                                listOf(
                                    ChanceSetWithImages(laterSet, emptyList(), listOf(laterElement)),
                                    ChanceSetWithImages(earlierSet, emptyList(), listOf(earlierElement)),
                                ),
                        ),
                    settings = Settings(setTitle = true),
                    listState = rememberLazyListState(),
                )
            }
        }

        val earlierSetLeft =
            composeTestRule
                .onNodeWithText("Earlier set")
                .fetchSemanticsNode()
                .boundsInRoot.left
        val laterSetLeft =
            composeTestRule
                .onNodeWithText("Later set")
                .fetchSemanticsNode()
                .boundsInRoot.left

        assertTrue(earlierSetLeft < laterSetLeft)
    }

    @Test
    fun playRowMenuIncludesSetsThatHaveNotBeenPlayed() {
        val playedSet = ChanceSet(uuid = "played-set", title = "Played set", displayIndex = 0)
        val unplayedSet = ChanceSet(uuid = "unplayed-set", title = "Unplayed set", displayIndex = 1)
        val playedElement = Element(uuid = "played-element", setUuid = playedSet.uuid, value = 1, valueOverride = 1)
        val epoch = 1630742400000L
        var editedSetUuid: String? = null

        composeTestRule.setContent {
            ChanceTheme {
                PlayList(
                    plays =
                        listOf(
                            Play(
                                uuid = "played-play",
                                epoch = epoch,
                                turnIndex = 0,
                                explodeIndex = 0,
                                scoreAdjustment = 0,
                                score = 1,
                                elementUuid = playedElement.uuid,
                            ),
                        ),
                    playListData =
                        PlayListData(
                            setsWithImages =
                                listOf(
                                    ChanceSetWithImages(unplayedSet, emptyList()),
                                    ChanceSetWithImages(playedSet, emptyList(), listOf(playedElement)),
                                ),
                        ),
                    settings = Settings(total = true),
                    listState = rememberLazyListState(),
                    onEditSetRules = { editedSetUuid = it },
                )
            }
        }

        val overflowDescription = composeTestRule.activity.getString(R.string.plays_screen_overflow)
        composeTestRule.onNodeWithContentDescription(overflowDescription).performClick()
        composeTestRule.onNodeWithText("Played set").assertIsDisplayed()
        composeTestRule
            .onNodeWithTag("played_set_arrow_${playedSet.uuid}", useUnmergedTree = true)
            .assertExists()
        composeTestRule.onNodeWithText("Unplayed set").assertIsDisplayed()
        composeTestRule
            .onAllNodesWithTag("played_set_arrow_${unplayedSet.uuid}", useUnmergedTree = true)
            .assertCountEquals(0)
        composeTestRule.onNodeWithText("Unplayed set").performClick()

        assertEquals(unplayedSet.uuid, editedSetUuid)
    }

    @Test
    fun playRowMenuMarksOnlySetsUsedInLatestPlayRow() {
        val earlierSet = ChanceSet(uuid = "earlier-set", title = "Earlier set", displayIndex = 0)
        val latestSet = ChanceSet(uuid = "latest-set", title = "Latest set", displayIndex = 1)
        val earlierElement = Element(uuid = "earlier-element", setUuid = earlierSet.uuid, value = 1, valueOverride = 1)
        val latestElement = Element(uuid = "latest-element", setUuid = latestSet.uuid, value = 1, valueOverride = 1)
        val earlierEpoch = 1630742400000L
        val latestEpoch = earlierEpoch + 1

        composeTestRule.setContent {
            ChanceTheme {
                PlayList(
                    plays =
                        listOf(
                            Play(
                                uuid = "earlier-play",
                                epoch = earlierEpoch,
                                turnIndex = 0,
                                explodeIndex = 0,
                                scoreAdjustment = 0,
                                score = 1,
                                elementUuid = earlierElement.uuid,
                            ),
                            Play(
                                uuid = "latest-play",
                                epoch = latestEpoch,
                                turnIndex = 0,
                                explodeIndex = 0,
                                scoreAdjustment = 0,
                                score = 1,
                                elementUuid = latestElement.uuid,
                            ),
                        ),
                    playListData =
                        PlayListData(
                            setsWithImages =
                                listOf(
                                    ChanceSetWithImages(earlierSet, emptyList(), listOf(earlierElement)),
                                    ChanceSetWithImages(latestSet, emptyList(), listOf(latestElement)),
                                ),
                        ),
                    settings = Settings(total = true),
                    listState = rememberLazyListState(),
                )
            }
        }

        composeTestRule
            .onNodeWithContentDescription(composeTestRule.activity.getString(R.string.plays_screen_overflow))
            .performClick()
        composeTestRule
            .onNodeWithTag("played_set_arrow_${latestSet.uuid}", useUnmergedTree = true)
            .assertExists()
        composeTestRule
            .onAllNodesWithTag("played_set_arrow_${earlierSet.uuid}", useUnmergedTree = true)
            .assertCountEquals(0)
    }

    @Test
    fun playRowAlignsElementsWithAndWithoutCollectionTitles() {
        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play =
                        Play(
                            uuid = "play",
                            epoch = 1630742400000L,
                            turnIndex = 0,
                            explodeIndex = 0,
                            scoreAdjustment = 0,
                            score = 0,
                            elementUuid = "element-1",
                            collectionUuid = "collection",
                        ),
                    elements =
                        listOf(
                            PlayRowElement(
                                element = Element(uuid = "element-1", setUuid = "set", value = 1, valueOverride = 1),
                                image = null,
                                collectionTitle = "Adventure",
                            ),
                            PlayRowElement(
                                element = Element(uuid = "element-2", setUuid = "set", value = 2, valueOverride = 2),
                                image = null,
                            ),
                        ),
                    settings = Settings(collectionTitle = true),
                )
            }
        }

        val firstValueTop =
            composeTestRule
                .onNodeWithText("1")
                .fetchSemanticsNode()
                .boundsInRoot.top
        val secondValueTop =
            composeTestRule
                .onNodeWithText("2")
                .fetchSemanticsNode()
                .boundsInRoot.top

        assertEquals(firstValueTop, secondValueTop, 1f)
    }

    @Test
    fun playRowHidesSetAndCollectionTitlesWhenDisabled() {
        setPlayListContent(Settings(setTitle = false, collectionTitle = false), collectionUuid = null)

        composeTestRule.onAllNodesWithText("D6").assertCountEquals(0)
        composeTestRule.onAllNodesWithText("Adventure").assertCountEquals(0)
    }

    @Test
    fun playRowHidesCollectionTitleWhenNoCollectionsInPlay() {
        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play =
                        Play(
                            uuid = "play",
                            epoch = 1630742400000L,
                            turnIndex = 0,
                            explodeIndex = 0,
                            scoreAdjustment = 0,
                            score = 0,
                            elementUuid = "element-1",
                            collectionUuid = null,
                        ),
                    elements =
                        listOf(
                            PlayRowElement(
                                element = Element(uuid = "element-1", setUuid = "set", value = 1, valueOverride = 1),
                                image = null,
                                collectionTitle = "Adventure",
                            ),
                        ),
                    settings = Settings(collectionTitle = true),
                )
            }
        }

        composeTestRule.onAllNodesWithText("Adventure").assertCountEquals(0)
    }

    private fun setPlayListContent(
        settings: Settings,
        collectionUuid: String? = "collection",
        scoreAdjustment: Int = 0,
    ) {
        val element = Element(uuid = "element", setUuid = "set", value = 1, valueOverride = 2)
        val play =
            Play(
                uuid = "play",
                epoch = 1630742400000L,
                turnIndex = 0,
                explodeIndex = 0,
                scoreAdjustment = scoreAdjustment,
                score = 1,
                elementUuid = element.uuid,
                collectionUuid = collectionUuid,
            )

        composeTestRule.setContent {
            ChanceTheme {
                PlayList(
                    plays = listOf(play),
                    playListData =
                        PlayListData(
                            setsWithImages =
                                listOf(
                                    ChanceSetWithImages(
                                        chanceSet = ChanceSet(uuid = "set", title = "D6"),
                                        images = emptyList(),
                                        elements = listOf(element),
                                    ),
                                ),
                            collections = listOf(ChanceCollection(uuid = "collection", name = "Adventure")),
                        ),
                    settings = settings,
                    listState = rememberLazyListState(),
                )
            }
        }
    }

    @Test
    fun playsFromOneRollAreDisplayedInOneRow() {
        val epochValue = 1630742400000L
        val firstElement = Element(uuid = "element-1", setUuid = "set", value = 1, valueOverride = 1)
        val secondElement = Element(uuid = "element-2", setUuid = "set", value = 2, valueOverride = 2)
        val plays =
            listOf(
                Play(
                    uuid = "play-1",
                    epoch = epochValue,
                    turnIndex = 0,
                    explodeIndex = 0,
                    scoreAdjustment = 0,
                    score = 1,
                    elementUuid = firstElement.uuid,
                ),
                Play(
                    uuid = "play-2",
                    epoch = epochValue,
                    turnIndex = 1,
                    explodeIndex = 0,
                    scoreAdjustment = 0,
                    score = 2,
                    elementUuid = secondElement.uuid,
                ),
            )

        composeTestRule.setContent {
            ChanceTheme {
                PlayList(
                    plays = plays,
                    playListData =
                        PlayListData(
                            setsWithImages =
                                listOf(
                                    ChanceSetWithImages(
                                        chanceSet = ChanceSet(uuid = "set", title = "D6"),
                                        images = emptyList(),
                                        elements = listOf(firstElement, secondElement),
                                    ),
                                ),
                        ),
                    settings = Settings(playIndexTime = true, total = true),
                    listState = rememberLazyListState(),
                )
            }
        }

        val formatted = "1: ${epochFormatter.format(Instant.ofEpochMilli(epochValue))}"
        composeTestRule.onAllNodesWithText(formatted).assertCountEquals(1)
        composeTestRule.onNodeWithText("3").assertExists()
        composeTestRule.onNodeWithText("1").assertExists()
        composeTestRule.onNodeWithText("2").assertExists()
    }

    @Test
    fun playListDisplaysNewestFirstWithHighestIndexWhenIndexTimeIsEnabled() {
        val newestEpoch = 1630742400000L
        val oldestEpoch = newestEpoch - 1000
        val firstElement = Element(uuid = "element-1", setUuid = "set", value = 1, valueOverride = 1)
        val secondElement = Element(uuid = "element-2", setUuid = "set", value = 1, valueOverride = 1)
        val plays =
            listOf(
                Play(
                    uuid = "play-1",
                    epoch = newestEpoch,
                    turnIndex = 0,
                    explodeIndex = 0,
                    scoreAdjustment = 0,
                    score = 1,
                    elementUuid = "element-1",
                ),
                Play(
                    uuid = "play-2",
                    epoch = oldestEpoch,
                    turnIndex = 0,
                    explodeIndex = 0,
                    scoreAdjustment = 0,
                    score = 1,
                    elementUuid = "element-2",
                ),
            )

        composeTestRule.setContent {
            ChanceTheme {
                PlayList(
                    plays = plays,
                    playListData =
                        PlayListData(
                            setsWithImages =
                                listOf(
                                    ChanceSetWithImages(
                                        chanceSet = ChanceSet(uuid = "set", title = "D6"),
                                        images = emptyList(),
                                        elements = listOf(firstElement, secondElement),
                                    ),
                                ),
                        ),
                    settings = Settings(playIndexTime = true),
                    listState = rememberLazyListState(),
                )
            }
        }

        composeTestRule
            .onNodeWithText("1: ${epochFormatter.format(Instant.ofEpochMilli(oldestEpoch))}")
            .assertExists()
        composeTestRule
            .onNodeWithText("2: ${epochFormatter.format(Instant.ofEpochMilli(newestEpoch))}")
            .assertExists()

        val newestRow =
            composeTestRule
                .onNodeWithText("2: ${epochFormatter.format(Instant.ofEpochMilli(newestEpoch))}")
                .fetchSemanticsNode()
                .boundsInRoot.top
        val oldestRow =
            composeTestRule
                .onNodeWithText("1: ${epochFormatter.format(Instant.ofEpochMilli(oldestEpoch))}")
                .fetchSemanticsNode()
                .boundsInRoot.top
        assertTrue(newestRow < oldestRow)
    }

    @Test
    fun playRowImageSpaceUsesSettingsZoom() {
        val element =
            Element(
                uuid = "element-1",
                setUuid = "set",
                value = 1,
                imageUuid = "image-1",
                description = "Crit",
                valueOverride = 1,
            )
        val play =
            Play(
                uuid = "play-1",
                epoch = 1630742400000L,
                turnIndex = 0,
                explodeIndex = 0,
                scoreAdjustment = 0,
                score = 1,
                elementUuid = element.uuid,
            )
        val setsWithImages =
            listOf(
                ChanceSetWithImages(
                    chanceSet = ChanceSet(uuid = "set", title = "D6"),
                    images = listOf(Image(uuid = "image-1", svg = "<svg viewBox=\"0 0 100 100\"/>")),
                    elements = listOf(element),
                ),
            )

        val resize = mutableStateOf(2f)
        composeTestRule.setContent {
            ChanceTheme {
                PlayList(
                    plays = listOf(play),
                    playListData = PlayListData(setsWithImages = setsWithImages),
                    settings = Settings(resize = resize.value, elementDescription = true),
                    listState = rememberLazyListState(),
                )
            }
        }

        val normalZoomTop =
            composeTestRule
                .onNodeWithText("Crit")
                .fetchSemanticsNode()
                .boundsInRoot.top
        composeTestRule.runOnIdle {
            resize.value = 3f
        }
        val enlargedZoomTop =
            composeTestRule
                .onNodeWithText("Crit")
                .fetchSemanticsNode()
                .boundsInRoot.top
        val expectedDifference = with(composeTestRule.density) { 64.dp.toPx() }

        assertEquals(expectedDifference, abs(enlargedZoomTop - normalZoomTop), 1f)
    }

    @Test
    fun playRowLabelsElementImageWhenDescriptionIsHidden() {
        val element =
            Element(
                uuid = "element-1",
                setUuid = "set",
                value = 1,
                imageUuid = "image-1",
                description = "Crit",
                valueOverride = 1,
            )
        val image = Image(uuid = "image-1", svg = "<svg viewBox=\"0 0 100 100\"/>")
        val play =
            Play(
                uuid = "play-1",
                epoch = 1630742400000L,
                turnIndex = 0,
                explodeIndex = 0,
                scoreAdjustment = 0,
                score = 1,
                elementUuid = element.uuid,
            )

        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play = play,
                    element = element,
                    image = image,
                    settings = Settings(elementSVG = true, elementDescription = false),
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Image for element 1").assertExists()
    }

    @Test
    fun playRowImagesShareARowAndWrapWhenNeeded() {
        val epochValue = 1630742400000L
        val elements =
            listOf(
                PlayRowElement(
                    element =
                        Element(
                            uuid = "element-1",
                            setUuid = "set",
                            value = 1,
                            imageUuid = "image-1",
                            description = "First",
                            valueOverride = 1,
                        ),
                    image = Image(uuid = "image-1", svg = "<svg viewBox=\"0 0 100 100\"/>"),
                ),
                PlayRowElement(
                    element =
                        Element(
                            uuid = "element-2",
                            setUuid = "set",
                            value = 2,
                            imageUuid = "image-2",
                            description = "Second",
                            valueOverride = 2,
                        ),
                    image = Image(uuid = "image-2", svg = "<svg viewBox=\"0 0 100 100\"/>"),
                ),
            )
        val width = mutableStateOf(360.dp)

        composeTestRule.setContent {
            ChanceTheme {
                Box(Modifier.width(width.value)) {
                    PlayRow(
                        play =
                            Play(
                                uuid = "play",
                                epoch = epochValue,
                                turnIndex = 0,
                                explodeIndex = 0,
                                scoreAdjustment = 0,
                                score = 0,
                                elementUuid = "element-1",
                            ),
                        elements = elements,
                        resize = 1.5f,
                        settings = Settings(elementDescription = true),
                    )
                }
            }
        }

        val firstDescription = composeTestRule.onNodeWithText("First")
        val secondDescription = composeTestRule.onNodeWithText("Second")
        val firstRowTop = firstDescription.fetchSemanticsNode().boundsInRoot.top
        val secondRowTop = secondDescription.fetchSemanticsNode().boundsInRoot.top
        assertEquals(firstRowTop, secondRowTop, 1f)

        composeTestRule.runOnIdle {
            width.value = 200.dp
        }
        composeTestRule.waitForIdle()
        val wrappedFirstTop = firstDescription.fetchSemanticsNode().boundsInRoot.top
        val wrappedSecondTop = secondDescription.fetchSemanticsNode().boundsInRoot.top
        assertTrue("first=$wrappedFirstTop, second=$wrappedSecondTop", wrappedSecondTop > wrappedFirstTop)
    }

    @Test
    fun playRowOrdersElementsByTurnInsteadOfValueOverride() {
        val elementHigh =
            PlayRowElement(
                element =
                    Element(
                        uuid = "element-high",
                        setUuid = "set",
                        value = 1,
                        description = "Ten",
                        valueOverride = 10,
                    ),
                image = null,
                turnIndex = 1,
            )
        val elementLow =
            PlayRowElement(
                element =
                    Element(
                        uuid = "element-low",
                        setUuid = "set",
                        value = 1,
                        description = "Two",
                        valueOverride = 2,
                    ),
                image = null,
                turnIndex = 0,
            )

        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play =
                        Play(
                            uuid = "play",
                            epoch = 1630742400000L,
                            turnIndex = 0,
                            explodeIndex = 0,
                            scoreAdjustment = 0,
                            score = 0,
                            elementUuid = "element-high",
                        ),
                    elements = listOf(elementHigh, elementLow),
                    settings = Settings(elementDescription = true),
                )
            }
        }

        val lowDescriptionLeft =
            composeTestRule
                .onNodeWithText("Two")
                .fetchSemanticsNode()
                .boundsInRoot.left
        val highDescriptionLeft =
            composeTestRule
                .onNodeWithText("Ten")
                .fetchSemanticsNode()
                .boundsInRoot.left

        assertTrue(lowDescriptionLeft < highDescriptionLeft)
    }

    @Test
    fun playRowOrdersSetsAndCollectionsBySetDisplayIndexWhenShuffleIsDisabled() {
        val setLater =
            PlayRowElement(
                element = Element(uuid = "el-set-later", setUuid = "set-later", value = 1, description = "SetLaterDesc", valueOverride = 1),
                image = null,
                setTitle = "SetLater",
                setDisplayIndex = 2,
            )
        val setEarlier =
            PlayRowElement(
                element = Element(uuid = "el-set-earlier", setUuid = "set-earlier", value = 1, description = "SetEarlierDesc", valueOverride = 1),
                image = null,
                setTitle = "SetEarlier",
                setDisplayIndex = 0,
            )
        val collectionLater =
            PlayRowElement(
                element = Element(uuid = "el-col-later", setUuid = "set-col-later", value = 1, description = "ColLaterDesc", valueOverride = 1),
                image = null,
                setTitle = "SetInColLater",
                collectionTitle = "ColLater",
                setDisplayIndex = 3,
                collectionDisplayIndex = 0,
            )
        val collectionEarlier =
            PlayRowElement(
                element = Element(uuid = "el-col-earlier", setUuid = "set-col-earlier", value = 1, description = "ColEarlierDesc", valueOverride = 1),
                image = null,
                setTitle = "SetInColEarlier",
                collectionTitle = "ColEarlier",
                setDisplayIndex = 1,
                collectionDisplayIndex = 1,
            )

        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play =
                        Play(
                            uuid = "play",
                            epoch = 1630742400000L,
                            turnIndex = 0,
                            explodeIndex = 0,
                            scoreAdjustment = 0,
                            score = 0,
                            elementUuid = "el-set-later",
                            collectionUuid = "collection",
                        ),
                    elements = listOf(collectionLater, collectionEarlier, setLater, setEarlier),
                    settings = Settings(elementDescription = true, setTitle = true, collectionTitle = true),
                )
            }
        }

        val setEarlierLeft =
            composeTestRule
                .onNodeWithText("SetEarlierDesc")
                .fetchSemanticsNode()
                .boundsInRoot.left
        val setLaterLeft =
            composeTestRule
                .onNodeWithText("SetLaterDesc")
                .fetchSemanticsNode()
                .boundsInRoot.left
        val colEarlierLeft =
            composeTestRule
                .onNodeWithText("ColEarlierDesc")
                .fetchSemanticsNode()
                .boundsInRoot.left
        val colLaterLeft =
            composeTestRule
                .onNodeWithText("ColLaterDesc")
                .fetchSemanticsNode()
                .boundsInRoot.left

        assertTrue(setEarlierLeft < setLaterLeft)
        assertTrue(setEarlierLeft < colEarlierLeft)
        assertTrue(colEarlierLeft < setLaterLeft)
        assertTrue(setLaterLeft < colLaterLeft)
    }

    @Test
    fun collectionSetsFollowSetDisplayOrderWhenShuffleIsEnabled() {
        val collectionLaterFirstTurn =
            rowElement("collection-later-first", value = 2)
                .copy(
                    setUuid = "collection-later",
                    setDisplayIndex = 2,
                    collectionUuid = "collection",
                    collectionDisplayIndex = 0,
                    turnIndex = 0,
                )
        val collectionLaterSecondTurn =
            collectionLaterFirstTurn.copy(playUuid = "collection-later-second", turnIndex = 1)
        val standaloneEarlier =
            rowElement("standalone-earlier", value = 1)
                .copy(setUuid = "standalone-earlier", setDisplayIndex = 0)
        val collectionMiddle =
            rowElement("collection-middle", value = 3)
                .copy(
                    setUuid = "collection-middle",
                    setDisplayIndex = 1,
                    collectionUuid = "collection",
                    collectionDisplayIndex = 3,
                )

        val shuffled =
            sortPlayRowElements(
                elements =
                    listOf(
                        collectionLaterSecondTurn,
                        collectionMiddle,
                        standaloneEarlier,
                        collectionLaterFirstTurn,
                    ),
                shuffle = true,
                secureRandom =
                    object : SecureRandom() {
                        override fun nextInt(bound: Int) = 0
                    },
            )

        assertEquals(
            listOf("collection-middle", "collection-later-first", "collection-later-second", "standalone-earlier"),
            shuffled.map { it.playUuid },
        )
    }

    @Test
    fun playRowDisplaysAllSetElementsWhenShuffleIsEnabled() {
        val setLaterSmallValue =
            PlayRowElement(
                element = Element(uuid = "el-later", setUuid = "set-later", value = 1, description = "SmallValue", valueOverride = 1),
                image = null,
                setTitle = "SetLater",
                setDisplayIndex = 1,
            )
        val setEarlierLargeValue =
            PlayRowElement(
                element = Element(uuid = "el-earlier", setUuid = "set-earlier", value = 1, description = "LargeValue", valueOverride = 10),
                image = null,
                setTitle = "SetEarlier",
                setDisplayIndex = 0,
            )

        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play =
                        Play(
                            uuid = "play",
                            epoch = 1630742400000L,
                            turnIndex = 0,
                            explodeIndex = 0,
                            scoreAdjustment = 0,
                            score = 0,
                            elementUuid = "el-earlier",
                        ),
                    elements = listOf(setLaterSmallValue, setEarlierLargeValue),
                    settings = Settings(elementDescription = true, shuffleSets = true),
                )
            }
        }

        composeTestRule.onNodeWithText("SmallValue").assertExists()
        composeTestRule.onNodeWithText("LargeValue").assertExists()
    }

    @Test
    fun enablingShuffleOnlyAffectsTheNextPlay() {
        fun plays(prefix: String) =
            (1..8).map { value ->
                Play(
                    uuid = "$prefix-$value",
                    epoch = 1L,
                    turnIndex = 0,
                    explodeIndex = 0,
                    scoreAdjustment = 0,
                    score = value,
                    elementUuid = "element-$value",
                )
            }

        fun elements(plays: List<Play>) =
            plays.mapIndexed { index, play ->
                val value = index + 1
                PlayRowElement(
                    element =
                        Element(
                            uuid = play.elementUuid,
                            setUuid = "set-$value",
                            value = value,
                            valueOverride = value,
                        ),
                    image = null,
                    setUuid = "set-$value",
                    setDisplayIndex = index,
                    playUuid = play.uuid,
                )
            }

        val currentPlays = mutableStateOf(plays("current"))
        val currentElements = mutableStateOf(elements(currentPlays.value))
        val settings = mutableStateOf(Settings(total = false, shuffleSets = false))
        val secureRandom =
            object : SecureRandom() {
                override fun nextInt(bound: Int) = 0
            }

        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play = currentPlays.value.first(),
                    plays = currentPlays.value,
                    elements = currentElements.value,
                    settings = settings.value,
                    secureRandom = secureRandom,
                )
            }
        }

        fun displayedValues() =
            (1..8)
                .map { value ->
                    value to composeTestRule.onNodeWithText(value.toString()).fetchSemanticsNode().boundsInRoot
                }.sortedWith(compareBy<Pair<Int, Rect>> { it.second.top }.thenBy { it.second.left })
                .map { it.first }

        val initialOrder = displayedValues()
        assertEquals((1..8).toList(), initialOrder)

        settings.value = settings.value.copy(shuffleSets = true)
        composeTestRule.waitForIdle()
        assertEquals(initialOrder, displayedValues())

        currentPlays.value = plays("replay")
        currentElements.value = elements(currentPlays.value)
        composeTestRule.waitForIdle()
        assertEquals(listOf(2, 3, 4, 5, 6, 7, 8, 1), displayedValues())
    }

    @Test
    @Config(qualifiers = "land")
    fun playRowLandscapeDisplaysScoreOnLeftAndElementsScrollable() {
        val element =
            Element(
                uuid = "element-uuid",
                setUuid = "set-uuid",
                value = 6,
                description = "LandscapeElement",
                valueOverride = 6,
            )
        composeTestRule.setContent {
            ChanceTheme {
                PlayRow(
                    play =
                        Play(
                            uuid = "uuid",
                            epoch = 1630742400000L,
                            turnIndex = 0,
                            explodeIndex = 0,
                            scoreAdjustment = 0,
                            score = 42,
                            elementUuid = "element-uuid",
                        ),
                    element = element,
                    settings = Settings(total = true, elementDescription = true),
                )
            }
        }

        val scoreLeft =
            composeTestRule
                .onNodeWithText("42")
                .fetchSemanticsNode()
                .boundsInRoot.left
        val elementLeft =
            composeTestRule
                .onNodeWithText("LandscapeElement")
                .fetchSemanticsNode()
                .boundsInRoot.left

        assertTrue(scoreLeft < elementLeft)
    }
}
