package com.github.jameshnsears.chance.ui.screens.collection

import androidx.activity.ComponentActivity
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
class CollectionScreenFabUiTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun testCollectionScreenFabClickAndEnabledState() {
        var clicked = false

        composeTestRule.setContent {
            ChanceTheme {
                CollectionScreenFab(
                    isAddEnabled = true,
                    onAddCollection = { clicked = true },
                )
            }
        }

        val fabNode = composeTestRule.onNodeWithContentDescription("New collection", useUnmergedTree = true)
        fabNode.assertExists()
        composeTestRule.onNodeWithText("New collection", useUnmergedTree = true).assertExists()
        fabNode.assert(isEnabled())
        fabNode.performClick()
        assertTrue(clicked)
    }

    @Test
    fun testCollectionScreenFabDisabledGuards() {
        var clicked = false

        composeTestRule.setContent {
            ChanceTheme {
                CollectionScreenFab(
                    isAddEnabled = false,
                    onAddCollection = { clicked = true },
                )
            }
        }

        val fabNode = composeTestRule.onNodeWithContentDescription("New collection", useUnmergedTree = true)
        fabNode.assertExists()
        fabNode.assert(isNotEnabled())
        fabNode.performClick()
        assertFalse(clicked)
    }
}
