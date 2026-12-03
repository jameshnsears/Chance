package com.github.jameshnsears.chance.ui.shortcut

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import com.github.jameshnsears.chance.ui.theme.ChanceTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ShortcutYesNoDialogTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun yesImageIsDisplayedAndClickDismissesDialog() {
        verifyImageIsDisplayedAndClickDismissesDialog(
            isThumbDown = false,
            contentDescription = "Thumbs up",
        )
    }

    @Test
    fun noImageIsDisplayedAndClickDismissesDialog() {
        verifyImageIsDisplayedAndClickDismissesDialog(
            isThumbDown = true,
            contentDescription = "Thumbs down",
        )
    }

    @Test
    fun systemBackDismissesDialog() {
        var dismissCount = 0
        showDialog(isThumbDown = false, contentDescription = "Thumbs up") {
            dismissCount++
        }

        UiDevice.getInstance(InstrumentationRegistry.getInstrumentation()).pressBack()

        assertEquals(1, dismissCount)
        composeTestRule.onAllNodesWithContentDescription("Thumbs up").assertCountEquals(0)
    }

    private fun verifyImageIsDisplayedAndClickDismissesDialog(
        isThumbDown: Boolean,
        contentDescription: String,
    ) {
        var dismissCount = 0
        showDialog(isThumbDown, contentDescription) {
            dismissCount++
        }

        val image = composeTestRule.onNodeWithContentDescription(contentDescription)
        image.assertIsDisplayed()
        image.performClick()

        assertEquals(1, dismissCount)
        composeTestRule.onAllNodesWithContentDescription(contentDescription).assertCountEquals(0)
    }

    private fun showDialog(
        isThumbDown: Boolean,
        contentDescription: String,
        onDismiss: () -> Unit,
    ) {
        composeTestRule.setContent {
            var isDialogVisible by remember { mutableStateOf(true) }
            ChanceTheme {
                if (isDialogVisible) {
                    YesNoDialog(
                        isThumbDown = isThumbDown,
                        contentDescription = contentDescription,
                        onDismiss = {
                            isDialogVisible = false
                            onDismiss()
                        },
                    )
                }
            }
        }
    }
}
