package com.github.jameshnsears.chance.ui.screens.collection

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.ui.common.AsyncState
import com.github.jameshnsears.chance.ui.theme.ChanceTheme
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class CollectionScreenContentUiTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun successfulCollectionCreationScrollsListToTop() {
        val collections =
            (0..10).map { index ->
                ChanceCollection(
                    uuid = "collection-$index",
                    name = "Collection $index",
                    displayIndex = index,
                )
            }
        val viewModel = mockk<CollectionViewModel>(relaxed = true)
        val uiState = MutableStateFlow<AsyncState<List<ChanceCollection>>>(AsyncState.Success(collections))
        val addedUuid = MutableStateFlow<String?>(null)
        every { viewModel.uiState } returns uiState
        every { viewModel.collectionAddedUuid } returns addedUuid
        lateinit var listState: LazyListState

        composeTestRule.setContent {
            listState = rememberLazyListState(initialFirstVisibleItemIndex = collections.lastIndex)
            ChanceTheme {
                CollectionScreenContent(
                    collectionViewModel = viewModel,
                    onEdit = {},
                    modifier = Modifier.fillMaxSize(),
                    listState = listState,
                )
            }
        }

        composeTestRule.waitForIdle()
        assertTrue(listState.firstVisibleItemIndex > 0)

        composeTestRule.runOnIdle {
            addedUuid.value = "new-collection"
        }
        composeTestRule.waitForIdle()

        assertTrue(listState.firstVisibleItemIndex > 0)
        composeTestRule.runOnIdle {
            uiState.value =
                AsyncState.Success(
                    listOf(
                        ChanceCollection(uuid = "new-collection", name = "New Collection"),
                    ) + collections.map { it.copy(displayIndex = it.displayIndex + 1) },
                )
        }
        composeTestRule.waitForIdle()

        assertEquals(0, listState.firstVisibleItemIndex)
        composeTestRule.onNodeWithText("New Collection").assertIsDisplayed()
    }
}
