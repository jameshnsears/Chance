package com.github.jameshnsears.chance.ui.common

import androidx.activity.ComponentActivity
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import com.github.jameshnsears.chance.ui.theme.ChanceTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SwipeDismissSnackbarHostUiTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun swipingSnackbarDismissesIt() {
        lateinit var snackbarHostState: SnackbarHostState
        var result: SnackbarResult? = null

        composeTestRule.setContent {
            snackbarHostState = remember { SnackbarHostState() }
            LaunchedEffect(snackbarHostState) {
                result = snackbarHostState.showSnackbar("Dismissible message")
            }
            ChanceTheme {
                SwipeDismissSnackbarHost(hostState = snackbarHostState)
            }
        }

        composeTestRule
            .onNodeWithText("Dismissible message")
            .assertIsDisplayed()
            .performTouchInput { swipeLeft() }

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            result == SnackbarResult.Dismissed
        }
        assertEquals(SnackbarResult.Dismissed, result)
    }
}
