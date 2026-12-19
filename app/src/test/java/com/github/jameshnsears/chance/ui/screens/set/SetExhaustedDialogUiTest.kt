package com.github.jameshnsears.chance.ui.screens.set

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.github.jameshnsears.chance.ui.theme.ChanceTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SetExhaustedDialogUiTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun showsSetExhaustedTitleAndOkButton() {
        var dismissed = false

        composeTestRule.setContent {
            ChanceTheme {
                SetExhaustedDialog(
                    setTitle = "D6",
                    onDismiss = { dismissed = true },
                )
            }
        }

        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Set discarded").assertIsDisplayed()
        composeTestRule.onNodeWithText("D6").assertIsDisplayed()
        composeTestRule.onNodeWithText("OK").assertIsDisplayed()

        composeTestRule.onNodeWithText("OK").performClick()
        assertTrue(dismissed)
    }
}
