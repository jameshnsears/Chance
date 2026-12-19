package com.github.jameshnsears.chance

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.navigation3.runtime.NavKey
import androidx.test.espresso.Espresso.pressBack
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.github.jameshnsears.chance.ui.navigation.CollectionRoute
import com.github.jameshnsears.chance.ui.navigation.NavigationStateSnapshot
import com.github.jameshnsears.chance.ui.navigation.NavigationStateStore
import com.github.jameshnsears.chance.ui.navigation.PlayRoute
import com.github.jameshnsears.chance.ui.navigation.SetRoute
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.BeforeClass
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityNavigationTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    private val navigationStore by lazy {
        NavigationStateStore(InstrumentationRegistry.getInstrumentation().targetContext)
    }

    @After
    fun restoreNavigationFixture() {
        runBlocking {
            navigationStore.save(
                NavigationStateSnapshot(
                    topLevelRoute = SetRoute,
                    backStacks = TOP_LEVEL_ROUTES.associateWith { listOf(it) },
                ),
            )
        }
    }

    @Test
    fun topLevelNavigationBackAndRestorationWork() {
        assertRoute("Sets", "New set")

        selectTab("Plays", "Play")
        selectTab("Collections", "New collection")
        waitForPersistedRoute(CollectionRoute)
        selectTab("Plays", "Play")
        waitForPersistedRoute(PlayRoute)

        pressBack()
        assertRoute("Sets", "New set")
        waitForPersistedRoute(SetRoute)

        selectTab("Plays", "Play")
        waitForPersistedRoute(PlayRoute)
        composeTestRule.activityRule.scenario.recreate()
        assertRoute("Plays", "Play")

        selectTab("Collections", "New collection")
        selectTab("Sets", "New set")
        selectTab("Plays", "Play")
    }

    private fun selectTab(
        tabLabel: String,
        screenContentDescription: String,
    ) {
        composeTestRule.waitUntil(timeoutMillis = UI_TIMEOUT_MILLIS) {
            composeTestRule.onAllNodes(tabMatcher(tabLabel)).fetchSemanticsNodes().isNotEmpty()
        }
        composeTestRule.onNode(tabMatcher(tabLabel)).performClick()
        assertRoute(tabLabel, screenContentDescription)
    }

    private fun assertRoute(
        tabLabel: String,
        screenContentDescription: String,
    ) {
        composeTestRule.waitUntil(timeoutMillis = UI_TIMEOUT_MILLIS) {
            composeTestRule.onAllNodes(tabMatcher(tabLabel)).fetchSemanticsNodes().isNotEmpty() &&
                composeTestRule
                    .onAllNodesWithContentDescription(screenContentDescription)
                    .fetchSemanticsNodes()
                    .isNotEmpty()
        }
        composeTestRule.onNode(tabMatcher(tabLabel)).assertIsDisplayed().assertIsSelected()
        composeTestRule
            .onNodeWithContentDescription(screenContentDescription)
            .assertIsDisplayed()
    }

    private fun tabMatcher(label: String) = hasText(label)

    private fun waitForPersistedRoute(route: NavKey) {
        composeTestRule.waitUntil(timeoutMillis = PERSISTENCE_TIMEOUT_MILLIS) {
            runBlocking {
                navigationStore.restore(TOP_LEVEL_ROUTES)?.topLevelRoute == route
            }
        }
    }

    companion object {
        private const val UI_TIMEOUT_MILLIS = 15_000L
        private const val PERSISTENCE_TIMEOUT_MILLIS = 15_000L
        private val TOP_LEVEL_ROUTES = setOf(SetRoute, CollectionRoute, PlayRoute)

        @BeforeClass
        @JvmStatic
        fun startWithSetsSelected() {
            val navigationStore =
                NavigationStateStore(InstrumentationRegistry.getInstrumentation().targetContext)
            runBlocking {
                navigationStore.save(
                    NavigationStateSnapshot(
                        topLevelRoute = SetRoute,
                        backStacks = TOP_LEVEL_ROUTES.associateWith { listOf(it) },
                    ),
                )
            }
        }
    }
}
