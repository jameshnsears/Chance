package com.github.jameshnsears.chance.ui.screens.play

import androidx.activity.ComponentActivity
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.github.jameshnsears.chance.ui.theme.ChanceTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class PlayScreenFabUiTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun testPlayScreenFabClickAndEnabledState() {
        val actions = mutableListOf<String>()

        composeTestRule.setContent {
            val scaffoldState = rememberBottomSheetScaffoldState()
            ChanceTheme {
                PlayScreenFab(
                    scaffoldState = scaffoldState,
                    isEnabled = true,
                    onStopSpeech = { actions.add("stop") },
                ) { actions.add("play") }
            }
        }

        val fabNode = composeTestRule.onNodeWithContentDescription("Play", useUnmergedTree = true)
        fabNode.assertExists()
        composeTestRule.onNodeWithText("Play", useUnmergedTree = true).assertExists()
        fabNode.assert(isEnabled())
        fabNode.performClick()
        assertEquals(listOf("stop", "play"), actions)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun testPlayScreenFabUsesReplayLabelWhenLocked() {
        composeTestRule.setContent {
            val scaffoldState = rememberBottomSheetScaffoldState()
            ChanceTheme {
                PlayScreenFab(
                    scaffoldState = scaffoldState,
                    isEnabled = true,
                    playAction = PlayAction.REPLAY,
                    onStopSpeech = {},
                ) {}
            }
        }

        composeTestRule.onNodeWithContentDescription("Replay", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("Replay", useUnmergedTree = true).assertExists()
        composeTestRule.onAllNodesWithText("Play", useUnmergedTree = true).assertCountEquals(0)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun testPlayScreenFabUsesPlayLabel() {
        composeTestRule.setContent {
            val scaffoldState = rememberBottomSheetScaffoldState()
            ChanceTheme {
                PlayScreenFab(
                    scaffoldState = scaffoldState,
                    isEnabled = true,
                    playAction = PlayAction.PLAY,
                    onStopSpeech = {},
                ) {}
            }
        }

        composeTestRule.onNodeWithContentDescription("Play", useUnmergedTree = true).assertExists()
        composeTestRule.onNodeWithText("Play", useUnmergedTree = true).assertExists()
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun testPlayScreenFabDismissesSnackbarOnClick() {
        lateinit var snackbarHostState: SnackbarHostState

        composeTestRule.setContent {
            val scaffoldState = rememberBottomSheetScaffoldState()
            snackbarHostState = scaffoldState.snackbarHostState
            LaunchedEffect(snackbarHostState) {
                snackbarHostState.showSnackbar("Notice")
            }
            ChanceTheme {
                SnackbarHost(hostState = snackbarHostState)
                PlayScreenFab(
                    scaffoldState = scaffoldState,
                    isEnabled = true,
                    onStopSpeech = {},
                ) {}
            }
        }

        composeTestRule.onNodeWithText("Notice").assertExists()
        composeTestRule.onNodeWithContentDescription("Play", useUnmergedTree = true).performClick()
        composeTestRule.runOnIdle {
            assertNull(snackbarHostState.currentSnackbarData)
        }
        composeTestRule.onAllNodesWithText("Notice").assertCountEquals(0)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun testPlayScreenFabDisabledGuards() {
        var clicked = false

        composeTestRule.setContent {
            val scaffoldState = rememberBottomSheetScaffoldState()
            ChanceTheme {
                PlayScreenFab(
                    scaffoldState = scaffoldState,
                    isEnabled = false,
                    onStopSpeech = { clicked = true },
                ) { clicked = true }
            }
        }

        val fabNode = composeTestRule.onNodeWithContentDescription("Play", useUnmergedTree = true)
        fabNode.assertExists()
        fabNode.assert(isNotEnabled())
        fabNode.performClick()
        assertFalse(clicked)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun testPlayScreenFabSavingGuard() {
        var clicked = false

        composeTestRule.setContent {
            val scaffoldState = rememberBottomSheetScaffoldState()
            ChanceTheme {
                PlayScreenFab(
                    scaffoldState = scaffoldState,
                    isEnabled = false,
                    onStopSpeech = { clicked = true },
                ) { clicked = true }
            }
        }

        val fabNode = composeTestRule.onNodeWithContentDescription("Play", useUnmergedTree = true)
        fabNode.assertExists()
        fabNode.assert(isNotEnabled())
        fabNode.performClick()
        assertFalse(clicked)
    }
}
