package com.github.jameshnsears.chance.ui.screens.play

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.Settings
import com.github.jameshnsears.chance.ui.common.AsyncState
import com.github.jameshnsears.chance.ui.screens.play.settings.PlaySettingsCardGeneral
import com.github.jameshnsears.chance.ui.theme.ChanceTheme
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class PlayBottomSheetContentUiTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun displaysSetsAndCollectionsAndInteractions() {
        var toggleSetCalled = false
        var toggleCollectionCalled = false
        var undoCalled = false
        var allCalled = false
        var settingsCalled = false

        composeTestRule.setContent {
            ChanceTheme {
                PlayBottomSheetContent(
                    setsState =
                        AsyncState.Success(
                            listOf(
                                ChanceSet(uuid = "1", title = "D6", selected = true),
                            ),
                        ),
                    collectionsState =
                        AsyncState.Success(
                            listOf(
                                ChanceCollection(uuid = "2", name = "Collection 1", selected = false),
                            ),
                        ),
                    onToggleSetSelected = { toggleSetCalled = true },
                    onToggleCollectionSelected = { toggleCollectionCalled = true },
                    onSettingsClicked = { settingsCalled = true },
                    onUndoClicked = { undoCalled = true },
                    onAllClicked = { allCalled = true },
                    isUndoEnabled = true,
                )
            }
        }

        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("D6").assertIsDisplayed().performClick()
        assertTrue(toggleSetCalled)

        composeTestRule.onNodeWithText("Collection 1").assertIsDisplayed().performClick()
        assertTrue(toggleCollectionCalled)

        composeTestRule.onNodeWithText("Settings").assertIsDisplayed().performClick()
        assertTrue(settingsCalled)

        composeTestRule
            .onNodeWithText("Undo")
            .assertIsDisplayed()
            .assertIsEnabled()
            .performClick()
        assertTrue(undoCalled)

        composeTestRule
            .onNodeWithContentDescription("More undo options")
            .assertIsDisplayed()
        composeTestRule.onNodeWithTag("undo_dropdown_button").performClick()
        composeTestRule.onNodeWithText("Undo all").assertIsDisplayed().performClick()

        assertFalse(allCalled)
        composeTestRule
            .onNodeWithText(composeTestRule.activity.getString(R.string.plays_bottom_sheet_undo_all_cancel))
            .performClick()
        assertFalse(allCalled)

        composeTestRule.onNodeWithTag("undo_dropdown_button").performClick()
        composeTestRule.onNodeWithText("Undo all").performClick()
        composeTestRule
            .onNodeWithText(composeTestRule.activity.getString(R.string.plays_bottom_sheet_undo_all_confirm))
            .performClick()
        assertTrue(allCalled)
    }

    @Test
    fun historySettingExplainsOlderPlaysRemainSaved() {
        composeTestRule.setContent {
            ChanceTheme {
                PlaySettingsCardGeneral(
                    settings = Settings(history = false),
                    onUpdateSetting = {},
                )
            }
        }

        composeTestRule
            .onNodeWithText(composeTestRule.activity.getString(R.string.plays_settings_history))
            .assertIsDisplayed()
    }

    @Test
    fun undoDisabledWhenFlagFalse() {
        composeTestRule.setContent {
            ChanceTheme {
                PlayBottomSheetContent(
                    setsState = AsyncState.Success(emptyList()),
                    collectionsState = AsyncState.Success(emptyList()),
                    onToggleSetSelected = {},
                    onToggleCollectionSelected = {},
                    onSettingsClicked = {},
                    onUndoClicked = {},
                    onAllClicked = {},
                    isUndoEnabled = false,
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Undo").assertIsNotEnabled()
    }

    @Test
    fun settingsDisabledWhenThereAreNoSets() {
        composeTestRule.setContent {
            ChanceTheme {
                PlayBottomSheetContent(
                    setsState = AsyncState.Success(emptyList()),
                    collectionsState = AsyncState.Success(emptyList()),
                    onToggleSetSelected = {},
                    onToggleCollectionSelected = {},
                    onSettingsClicked = {},
                    onUndoClicked = {},
                    onAllClicked = {},
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Settings").assertIsNotEnabled()
    }

    @Test
    fun exhaustedDiscardSetIsDisabledUntilRestored() {
        val exhaustedSetUuids = mutableStateOf(setOf("1"))

        composeTestRule.setContent {
            ChanceTheme {
                PlayBottomSheetContent(
                    setsState =
                        AsyncState.Success(
                            listOf(ChanceSet(uuid = "1", title = "D6", discard = true)),
                        ),
                    collectionsState = AsyncState.Success(emptyList()),
                    exhaustedSetUuids = exhaustedSetUuids.value,
                    onToggleSetSelected = {},
                    onToggleCollectionSelected = {},
                    onSettingsClicked = {},
                    onUndoClicked = {},
                    onAllClicked = {},
                )
            }
        }

        composeTestRule.onNodeWithText("D6").assertIsNotEnabled()
        composeTestRule.runOnIdle { exhaustedSetUuids.value = emptySet() }
        composeTestRule.onNodeWithText("D6").assertIsEnabled()
    }

    @Test
    fun filterChipsAreDisabledWhileReplayIsActive() {
        var toggleCalled = false

        composeTestRule.setContent {
            ChanceTheme {
                PlayBottomSheetContent(
                    setsState =
                        AsyncState.Success(
                            listOf(ChanceSet(uuid = "set", title = "D6", selected = true)),
                        ),
                    collectionsState =
                        AsyncState.Success(
                            listOf(ChanceCollection(uuid = "collection", name = "Adventure", selected = true)),
                        ),
                    isReplayActive = true,
                    onToggleSetSelected = { toggleCalled = true },
                    onToggleCollectionSelected = { toggleCalled = true },
                    onSettingsClicked = {},
                    onUndoClicked = {},
                    onAllClicked = {},
                )
            }
        }

        composeTestRule.onNodeWithText("D6").assertIsNotEnabled()
        composeTestRule.onNodeWithText("Adventure").assertIsNotEnabled()
        assertFalse(toggleCalled)
    }
}
