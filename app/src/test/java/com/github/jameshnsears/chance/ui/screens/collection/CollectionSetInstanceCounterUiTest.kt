package com.github.jameshnsears.chance.ui.screens.collection

import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.ui.screens.collection.common.CollectionSetInstanceCounter
import com.github.jameshnsears.chance.ui.theme.ChanceTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class CollectionSetInstanceCounterUiTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun tappingIncrementButtonChangesValueOnce() {
        val value = mutableIntStateOf(0)
        composeTestRule.setContent {
            ChanceTheme {
                CollectionSetInstanceCounter(
                    setUuid = "set",
                    setTitle = "First set",
                    value = value.intValue,
                    onValueChange = { value.intValue = it },
                )
            }
        }

        composeTestRule.onNodeWithTag("collection_increment_button_set").performClick()

        assertEquals(1, value.intValue)
    }

    @Test
    fun holdingIncrementButtonRepeatsUntilReleased() {
        val value = mutableIntStateOf(0)
        composeTestRule.setContent {
            ChanceTheme {
                CollectionSetInstanceCounter(
                    setUuid = "set",
                    setTitle = "First set",
                    value = value.intValue,
                    onValueChange = { value.intValue = it },
                )
            }
        }

        composeTestRule.onNodeWithTag("collection_increment_button_set").performTouchInput {
            down(center)
            advanceEventTime(1_000)
            up()
        }
        composeTestRule.waitForIdle()

        val valueOnRelease = value.intValue
        assertTrue("Holding should increment more than once", valueOnRelease > 1)

        composeTestRule.mainClock.advanceTimeBy(500)

        assertEquals(valueOnRelease, value.intValue)
    }

    @Test
    fun collectionQuantityShowsCopiesBaseDrawsAndContextualActions() {
        val setInstances = mutableStateMapOf<String, Int>()
        composeTestRule.setContent {
            ChanceTheme {
                CollectionSetsSection(
                    sets = listOf(ChanceSet(uuid = "set", title = "First set", turns = 3)),
                    setInstances = setInstances,
                )
            }
        }

        composeTestRule.onNodeWithText("0").assertExists()
        composeTestRule
            .onNodeWithContentDescription("Add one copy of First set")
            .performClick()

        composeTestRule.onNodeWithText("1").assertExists()
        composeTestRule
            .onNodeWithContentDescription("Remove one copy of First set")
            .assertExists()
    }
}
