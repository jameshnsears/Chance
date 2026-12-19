package com.github.jameshnsears.chance.ui.screens.set

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.BottomSheetScaffoldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.github.jameshnsears.chance.ui.common.DismissSnackbarWhenBottomSheetLowered
import com.github.jameshnsears.chance.ui.theme.ChanceTheme
import kotlinx.coroutines.launch
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SetResetSnackbarUiTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @OptIn(ExperimentalMaterial3Api::class)
    @Test
    fun loweringBottomSheetDismissesCurrentSnackbar() {
        lateinit var snackbarHostState: SnackbarHostState
        lateinit var scaffoldState: BottomSheetScaffoldState
        lateinit var coroutineScope: kotlinx.coroutines.CoroutineScope

        composeTestRule.setContent {
            ChanceTheme {
                val state = rememberBottomSheetScaffoldState()
                val hostState = remember { SnackbarHostState() }
                val scope = rememberCoroutineScope()
                scaffoldState = state
                coroutineScope = scope
                snackbarHostState = hostState

                DismissSnackbarWhenBottomSheetLowered(
                    scaffoldState = state,
                    snackbarHostState = hostState,
                )

                BottomSheetScaffold(
                    scaffoldState = state,
                    sheetPeekHeight = 56.dp,
                    sheetContent = { Box(modifier = Modifier.fillMaxSize()) },
                    snackbarHost = { SnackbarHost(hostState = hostState) },
                ) {}
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.runOnIdle {
            coroutineScope.launch { scaffoldState.bottomSheetState.expand() }
        }
        composeTestRule.waitForIdle()

        composeTestRule.runOnIdle {
            coroutineScope.launch { snackbarHostState.showSnackbar("Notice") }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Notice").assertExists()

        composeTestRule.runOnIdle {
            coroutineScope.launch { scaffoldState.bottomSheetState.partialExpand() }
        }
        composeTestRule.waitForIdle()

        assertNull(snackbarHostState.currentSnackbarData)
        composeTestRule.onAllNodesWithText("Notice").assertCountEquals(0)
    }

    @Test
    fun resetDismissesCurrentSnackbar() {
        lateinit var snackbarHostState: SnackbarHostState

        composeTestRule.setContent {
            ChanceTheme {
                snackbarHostState = remember { SnackbarHostState() }
                LaunchedEffect(snackbarHostState) {
                    snackbarHostState.showSnackbar("Existing notice")
                }
                SnackbarHost(hostState = snackbarHostState)
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.runOnIdle {
            dismissCurrentSnackbar(snackbarHostState)
        }
        composeTestRule.waitForIdle()

        assertNull(snackbarHostState.currentSnackbarData)
    }
}
