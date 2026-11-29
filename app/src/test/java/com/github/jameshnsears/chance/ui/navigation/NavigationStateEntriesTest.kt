package com.github.jameshnsears.chance.ui.navigation

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class NavigationStateEntriesTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun toEntriesReturnsStableListInstanceOnRecomposition() {
        val startRoute: NavKey = SetRoute
        val topLevelRoutes = setOf(SetRoute, CollectionRoute, PlayRoute)
        val backStacks: Map<NavKey, NavBackStack<NavKey>> = topLevelRoutes.associateWith { key -> NavBackStack(key) }
        val navigationState =
            NavigationState(
                startRoute = startRoute,
                topLevelRoute = mutableStateOf(startRoute),
                backStacks = backStacks,
            )

        var recompositionTrigger by mutableIntStateOf(0)
        val capturedLists = mutableListOf<List<NavEntry<NavKey>>>()

        composeTestRule.setContent {
            recompositionTrigger.hashCode()

            val entries =
                navigationState.toEntries { key ->
                    NavEntry(key) {}
                }
            capturedLists.add(entries)
        }

        composeTestRule.runOnIdle {
            recompositionTrigger++
        }

        composeTestRule.runOnIdle {
            recompositionTrigger++
        }

        composeTestRule.runOnIdle {
            assertSame(3, capturedLists.size)
            assertSame("Expected identical list reference across recomposition turns", capturedLists[0], capturedLists[1])
            assertSame("Expected identical list reference across recomposition turns", capturedLists[1], capturedLists[2])
        }
    }
}
