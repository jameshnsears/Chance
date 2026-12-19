package com.github.jameshnsears.chance.ui.screens.set

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.ChanceSetWithImages
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.ui.common.AsyncState
import com.github.jameshnsears.chance.ui.theme.ChanceTheme
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SetScreenContentUiTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun importScrollShowsFirstSetRow() {
        val sets = testSets()
        val viewModel = mockk<SetViewModel>(relaxed = true)
        val uiState = MutableStateFlow<AsyncState<List<ChanceSetWithImages>>>(AsyncState.Success(sets))
        every { viewModel.uiState } returns uiState
        every { viewModel.isSaving } returns MutableStateFlow(false)
        every { viewModel.setAddedUuid } returns MutableStateFlow(null)
        every { viewModel.setUpdatedCount } returns MutableStateFlow(0)
        every { viewModel.uiEvents } returns flowOf(SetViewModel.SetsUiEvent.Imported)
        lateinit var listState: LazyListState

        composeTestRule.setContent {
            listState = rememberLazyListState(initialFirstVisibleItemIndex = sets.lastIndex)
            ChanceTheme {
                SetScreenContent(
                    setViewModel = viewModel,
                    modifier = Modifier.fillMaxSize(),
                    listState = listState,
                )
            }
        }

        composeTestRule.waitForIdle()

        assertEquals(0, listState.firstVisibleItemIndex)
        composeTestRule.onNodeWithText("Set 0").assertIsDisplayed()
        composeTestRule.onAllNodes(hasText("First row bottom"))[0].assertIsDisplayed()

        val rowTop =
            composeTestRule
                .onNodeWithText("Set 0")
                .fetchSemanticsNode()
                .boundsInRoot.top
        val rowBottom =
            composeTestRule
                .onAllNodes(hasText("First row bottom"))[0]
                .fetchSemanticsNode()
                .boundsInRoot.bottom
        val rootBounds = composeTestRule.onRoot().fetchSemanticsNode().boundsInRoot
        assertTrue(rowTop >= rootBounds.top)
        assertTrue(rowBottom <= rootBounds.bottom)
    }

    @Test
    fun successfulSetCreationScrollsListToTop() {
        val sets = testSets()
        val viewModel = mockk<SetViewModel>(relaxed = true)
        val uiState = MutableStateFlow<AsyncState<List<ChanceSetWithImages>>>(AsyncState.Success(sets))
        val addedUuid = MutableStateFlow<String?>(null)
        every { viewModel.uiState } returns uiState
        every { viewModel.isSaving } returns MutableStateFlow(false)
        every { viewModel.setAddedUuid } returns addedUuid
        every { viewModel.setUpdatedCount } returns MutableStateFlow(0)
        every { viewModel.uiEvents } returns emptyFlow()
        lateinit var listState: LazyListState

        composeTestRule.setContent {
            listState = rememberLazyListState(initialFirstVisibleItemIndex = sets.lastIndex)
            ChanceTheme {
                SetScreenContent(
                    setViewModel = viewModel,
                    modifier = Modifier.fillMaxSize(),
                    listState = listState,
                )
            }
        }

        composeTestRule.waitForIdle()
        assertTrue(listState.firstVisibleItemIndex > 0)

        composeTestRule.runOnIdle {
            addedUuid.value = "added-set"
        }
        composeTestRule.waitForIdle()

        assertTrue(listState.firstVisibleItemIndex > 0)
        composeTestRule.runOnIdle {
            uiState.value =
                AsyncState.Success(
                    listOf(
                        ChanceSetWithImages(
                            chanceSet = ChanceSet(uuid = "added-set", title = "New Set"),
                            images = emptyList(),
                            elements = emptyList(),
                        ),
                    ) + sets.map { it.copy(chanceSet = it.chanceSet.copy(displayIndex = it.chanceSet.displayIndex + 1)) },
                )
        }
        composeTestRule.waitForIdle()

        assertEquals(0, listState.firstVisibleItemIndex)
        composeTestRule.onNodeWithText("New Set").assertIsDisplayed()
    }

    private fun testSets() =
        (0..10).map { index ->
            ChanceSetWithImages(
                chanceSet = ChanceSet(uuid = "set-$index", title = "Set $index", displayIndex = index),
                images = emptyList(),
                elements =
                    if (index == 0) {
                        listOf(
                            Element(
                                uuid = "element-0",
                                setUuid = "set-0",
                                value = 1,
                                description = "First row bottom",
                                valueOverride = 1,
                            ),
                        )
                    } else {
                        emptyList()
                    },
            )
        }
}
