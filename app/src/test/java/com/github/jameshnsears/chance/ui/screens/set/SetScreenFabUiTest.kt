package com.github.jameshnsears.chance.ui.screens.set

import androidx.activity.ComponentActivity
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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
class SetScreenFabUiTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun testSetScreenFabClickAndSavingState() {
        var clicked = false

        composeTestRule.setContent {
            val scaffoldState = rememberBottomSheetScaffoldState()
            ChanceTheme {
                SetScreenFab(
                    scaffoldState = scaffoldState,
                    isSaving = false,
                    onAddSet = { clicked = true },
                )
            }
        }

        val fabNode = composeTestRule.onNodeWithContentDescription("New set", useUnmergedTree = true)
        fabNode.assertExists()
        composeTestRule.onNodeWithText("New set", useUnmergedTree = true).assertExists()
        fabNode.assert(isEnabled())
        fabNode.performClick()
        assertTrue(clicked)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun testSetScreenFabSavingGuard() {
        var clicked = false

        composeTestRule.setContent {
            val scaffoldState = rememberBottomSheetScaffoldState()
            ChanceTheme {
                SetScreenFab(
                    scaffoldState = scaffoldState,
                    isSaving = true,
                    onAddSet = { clicked = true },
                )
            }
        }

        val fabNode = composeTestRule.onNodeWithContentDescription("New set", useUnmergedTree = true)
        fabNode.assertExists()
        fabNode.assert(isNotEnabled())
        fabNode.performClick()
        assertFalse(clicked)
    }
}
