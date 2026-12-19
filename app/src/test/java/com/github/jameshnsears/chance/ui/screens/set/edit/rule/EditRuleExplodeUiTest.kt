package com.github.jameshnsears.chance.ui.screens.set.edit.rule

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.github.jameshnsears.chance.ui.theme.ChanceTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class EditRuleExplodeUiTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun controlsAppearWhenExplosionsAreEnabled() {
        val explode = mutableStateOf(false)
        var changedExplode: Boolean? = null

        composeTestRule.setContent {
            ChanceTheme {
                EditRuleExplode(
                    explode = explode.value,
                    onExplodeChange = {
                        changedExplode = it
                        explode.value = it
                    },
                    explodeWhen = "=",
                    onExplodeWhenChange = {},
                    explodeValue = "2",
                    onExplodeValueChange = {},
                    explodeValueOptions = listOf(1, 2, 3),
                )
            }
        }

        composeTestRule.onNodeWithText("Target range").assertDoesNotExist()
        composeTestRule.onNodeWithText("Explosions").performClick()

        composeTestRule.waitForIdle()
        assertEquals(true, changedExplode)
        composeTestRule.onNodeWithText("Target range").assertExists()
        composeTestRule.onNodeWithText("Target value").assertExists()
        composeTestRule.onNodeWithText("Maximum of 5 sequential explosions").assertExists()
    }

    @Test
    fun comparisonDropdownOnlyOffersSupportedComparisonsAndUpdatesSelection() {
        val changedComparisons = mutableListOf<String>()

        composeTestRule.setContent {
            ChanceTheme {
                EditRuleExplode(
                    explode = true,
                    onExplodeChange = {},
                    explodeWhen = "=",
                    onExplodeWhenChange = { changedComparisons.add(it) },
                    explodeValue = "1",
                    onExplodeValueChange = {},
                    explodeValueOptions = listOf(1, 3),
                )
            }
        }

        composeTestRule.onNodeWithText("Target range").performClick()
        composeTestRule.onNodeWithText(">").assertExists()
        composeTestRule.onNodeWithText("<").assertDoesNotExist()
        composeTestRule.onNodeWithText(">").performClick()

        assertEquals(listOf(">"), changedComparisons)
    }

    @Test
    fun selectingValueUpdatesItAndNormalizesAnUnsupportedComparison() {
        val explodeWhen = mutableStateOf(">")
        val explodeValue = mutableStateOf("1")
        val changedValues = mutableListOf<String>()
        val changedComparisons = mutableListOf<String>()

        composeTestRule.setContent {
            ChanceTheme {
                EditRuleExplode(
                    explode = true,
                    onExplodeChange = {},
                    explodeWhen = explodeWhen.value,
                    onExplodeWhenChange = {
                        changedComparisons.add(it)
                        explodeWhen.value = it
                    },
                    explodeValue = explodeValue.value,
                    onExplodeValueChange = {
                        changedValues.add(it)
                        explodeValue.value = it
                    },
                    explodeValueOptions = listOf(1, 3),
                )
            }
        }

        composeTestRule.onNodeWithText("Target value").performClick()
        composeTestRule.onNodeWithText("3").performClick()
        composeTestRule.waitForIdle()

        assertEquals(listOf("3"), changedValues)
        assertEquals(listOf("="), changedComparisons)
        assertEquals("=", explodeWhen.value)
    }
}
