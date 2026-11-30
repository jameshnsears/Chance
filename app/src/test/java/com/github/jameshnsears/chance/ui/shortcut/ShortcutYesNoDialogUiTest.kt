package com.github.jameshnsears.chance.ui.shortcut

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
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
class ShortcutYesNoDialogUiTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun showsYesDialogAndDismissesWhenClicked() {
        var dismissed = false

        composeTestRule.setContent {
            ChanceTheme {
                YesNoDialog(
                    isThumbDown = false,
                    contentDescription = "Yes",
                    onDismiss = { dismissed = true },
                )
            }
        }

        composeTestRule
            .onNodeWithContentDescription("Yes")
            .assertIsDisplayed()
            .performClick()

        assertTrue(dismissed)
    }

    @Test
    fun showsNoDialogAndDismissesWhenClicked() {
        var dismissed = false

        composeTestRule.setContent {
            ChanceTheme {
                YesNoDialog(
                    isThumbDown = true,
                    contentDescription = "No",
                    onDismiss = { dismissed = true },
                )
            }
        }

        composeTestRule
            .onNodeWithContentDescription("No")
            .assertIsDisplayed()
            .performClick()

        assertTrue(dismissed)
    }
}
