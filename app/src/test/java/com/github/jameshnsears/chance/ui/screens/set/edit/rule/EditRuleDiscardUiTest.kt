package com.github.jameshnsears.chance.ui.screens.set.edit.rule

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.ui.screens.set.edit.SetEditDialogContent
import com.github.jameshnsears.chance.ui.screens.set.edit.SetEditState
import com.github.jameshnsears.chance.ui.theme.ChanceTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class EditRuleDiscardUiTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun restoreRadioIsDisabledWhenSetIsDecommissioned() {
        composeTestRule.setContent {
            ChanceTheme {
                EditRuleDiscard(
                    discard = true,
                    onDiscardChange = {},
                    recycle = false,
                    onRecycleChange = {},
                    onRestoreSet = {},
                    hasElementsToRestore = true,
                    isDecommissioned = true,
                )
            }
        }

        composeTestRule
            .onNodeWithText("Automatically restore the set")
            .assertExists()
            .assertIsNotEnabled()
    }

    @Test
    fun restoreSetButtonIsDisabledWithoutDiscardedElements() {
        composeTestRule.setContent {
            ChanceTheme {
                EditRuleDiscard(
                    discard = true,
                    onDiscardChange = {},
                    recycle = false,
                    onRecycleChange = {},
                    onRestoreSet = {},
                    hasElementsToRestore = false,
                )
            }
        }

        composeTestRule
            .onNodeWithText("Restore set")
            .assertExists()
            .assertIsNotEnabled()
    }

    @Test
    fun restoreSetButtonIsEnabledWhenDiscardedElementsExist() {
        composeTestRule.setContent {
            ChanceTheme {
                EditRuleDiscard(
                    discard = true,
                    onDiscardChange = {},
                    recycle = false,
                    onRecycleChange = {},
                    onRestoreSet = {},
                    hasElementsToRestore = true,
                )
            }
        }

        composeTestRule
            .onNodeWithText("Restore set")
            .assertExists()
            .assertIsEnabled()
    }

    @Test
    fun discardRulesExplainRepeatsExhaustionAndManualRestore() {
        composeTestRule.setContent {
            ChanceTheme {
                EditRuleDiscard(
                    discard = true,
                    onDiscardChange = {},
                    recycle = false,
                    onRecycleChange = {},
                    onRestoreSet = {},
                    hasElementsToRestore = true,
                )
            }
        }

        composeTestRule.onNodeWithText("Automatically restore the set").assertExists()
        composeTestRule.onNodeWithText("Disable the set").assertExists()
        composeTestRule.onNodeWithText("Explosions will discard elements").assertExists()

        composeTestRule.onNodeWithText("Restore set").performClick()
        composeTestRule.onNodeWithText("Restore set?").assertExists()
        composeTestRule.onNodeWithText("OK").assertExists()
        composeTestRule.onNodeWithText("Cancel").assertExists()
    }

    @Test
    fun restoringSetRestoresPreviousElementsToPlayValue() {
        var restoredTurns = ""

        composeTestRule.setContent {
            ChanceTheme {
                EditRuleElementsToPlay(
                    turns = "0",
                    onTurnsChange = { restoredTurns = it },
                    isTurnsValid = true,
                    availableElementCount = 6,
                    isDecommissioned = false,
                    turnsWhenRestored = 4,
                )
            }
        }

        composeTestRule.waitForIdle()

        assertEquals("4", restoredTurns)
    }

    @Test
    fun restoringDiscardedElementsPreservesElementsToPlayValue() {
        val turns = mutableStateOf("4")
        val availableElementCount = mutableStateOf(2)
        val isTurnsValid = mutableStateOf(false)
        var updatedTurns = ""

        composeTestRule.setContent {
            ChanceTheme {
                EditRuleElementsToPlay(
                    turns = turns.value,
                    onTurnsChange = { updatedTurns = it },
                    isTurnsValid = isTurnsValid.value,
                    availableElementCount = availableElementCount.value,
                    isDecommissioned = false,
                    turnsWhenRestored = 4,
                )
            }
        }

        composeTestRule.waitForIdle()
        assertEquals("", updatedTurns)

        availableElementCount.value = 6
        isTurnsValid.value = true
        composeTestRule.waitForIdle()

        assertEquals("", updatedTurns)
        composeTestRule.onNodeWithText("4").assertExists()
    }

    @Test
    fun restoringSetUpdatesAvailableElementCountText() {
        val elements =
            (1..4).map { value ->
                Element(
                    uuid = "e$value",
                    setUuid = "s1",
                    value = value,
                    valueOverride = value,
                )
            }
        val state =
            SetEditState(
                ChanceSet(uuid = "s1", title = "Set", turns = 4, discard = true, recycle = false),
                elements,
                discardedElementUuids = setOf("e1", "e2"),
            )

        composeTestRule.setContent {
            ChanceTheme {
                EditRuleElementsToPlay(
                    turns = state.turns,
                    onTurnsChange = { state.turns = it },
                    isTurnsValid = state.isTurnsValid,
                    availableElementCount = state.availableElementCount,
                    isDecommissioned = state.isSetDecommissioned,
                    turnsWhenRestored = state.turnsWhenRestored,
                )
            }
        }

        composeTestRule.onNodeWithText("1…2").assertExists()
        composeTestRule.runOnUiThread { state.restoreDiscardedElements() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("1…4").assertExists()
    }

    @Test
    fun disablingDiscardRuleShowsAllElementsAvailable() {
        val elements =
            (1..4).map { value ->
                Element(
                    uuid = "e$value",
                    setUuid = "s1",
                    value = value,
                    valueOverride = value,
                )
            }
        val state =
            SetEditState(
                ChanceSet(uuid = "s1", title = "Set", turns = 4, discard = true, recycle = false),
                elements,
                discardedElementUuids = setOf("e1", "e2"),
            )

        composeTestRule.setContent {
            ChanceTheme {
                EditRuleElementsToPlay(
                    turns = state.turns,
                    onTurnsChange = { state.turns = it },
                    isTurnsValid = state.isTurnsValid,
                    availableElementCount = state.availableElementCount,
                    isDecommissioned = state.isSetDecommissioned,
                    turnsWhenRestored = state.turnsWhenRestored,
                )
            }
        }

        composeTestRule.onNodeWithText("1…2").assertExists()
        composeTestRule.runOnUiThread { state.discard = false }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("1…4").assertExists()
    }

    @Test
    fun automaticallyRestoredRecycledSetShowsAllElementsAvailable() {
        val elements =
            (1..4).map { value ->
                Element(
                    uuid = "e$value",
                    setUuid = "s1",
                    value = value,
                    valueOverride = value,
                )
            }
        val state =
            SetEditState(
                ChanceSet(uuid = "s1", title = "Set", turns = 4, discard = true, recycle = true),
                elements,
                discardedElementUuids = setOf("e1", "e2", "e3", "e4"),
            )

        composeTestRule.setContent {
            ChanceTheme {
                EditRuleElementsToPlay(
                    turns = state.turns,
                    onTurnsChange = { state.turns = it },
                    isTurnsValid = state.isTurnsValid,
                    availableElementCount = state.availableElementCount,
                    isDecommissioned = state.isSetDecommissioned,
                    turnsWhenRestored = state.turnsWhenRestored,
                )
            }
        }

        composeTestRule.onNodeWithText("1…4").assertExists()
    }

    @Test
    fun externallyRestoredSetUpdatesAvailableElementCountText() {
        val elements =
            (1..4).map { value ->
                Element(
                    uuid = "e$value",
                    setUuid = "s1",
                    value = value,
                    valueOverride = value,
                )
            }
        val discardedElementUuids = mutableStateOf(setOf("e1", "e2"))
        val set = ChanceSet(uuid = "s1", title = "Set", turns = 4, discard = true, recycle = false)

        composeTestRule.setContent {
            ChanceTheme {
                SetEditDialogContent(
                    set = set,
                    elements = elements,
                    images = emptyList(),
                    onDismiss = {},
                    onSave = { _, _, _ -> },
                    onRestoreSet = {},
                    isSaving = false,
                    initialTabIndex = 2,
                    discardedElementUuids = discardedElementUuids.value,
                )
            }
        }

        composeTestRule.onNodeWithText("1…2").assertExists()
        composeTestRule.runOnUiThread { discardedElementUuids.value = emptySet() }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("1…4").assertExists()
    }
}
