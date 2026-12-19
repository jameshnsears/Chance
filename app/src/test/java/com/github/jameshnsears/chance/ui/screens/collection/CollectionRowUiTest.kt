package com.github.jameshnsears.chance.ui.screens.collection

import androidx.activity.ComponentActivity
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.model.ChanceSet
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
class CollectionRowUiTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun testCollectionListOrdersByDisplayIndex() {
        val indexOne = ChanceCollection(uuid = "collection-1", name = "Index one", displayIndex = 1)
        val indexZero = ChanceCollection(uuid = "collection-0", name = "Index zero", displayIndex = 0)

        composeTestRule.setContent {
            ChanceTheme {
                CollectionList(
                    collections = listOf(indexOne, indexZero),
                    onEdit = {},
                    onDelete = {},
                    onClone = {},
                    onPersistReorder = {},
                    listState = rememberLazyListState(),
                )
            }
        }

        val indexZeroTop =
            composeTestRule
                .onNodeWithText("Index zero")
                .fetchSemanticsNode()
                .boundsInRoot.top
        val indexOneTop =
            composeTestRule
                .onNodeWithText("Index one")
                .fetchSemanticsNode()
                .boundsInRoot.top

        assertTrue(indexZeroTop < indexOneTop)
    }

    @Test
    fun testCollectionSetsSectionOrdersSetsByDisplayIndex() {
        val indexOne = ChanceSet(uuid = "set-1", title = "Index one", displayIndex = 1)
        val indexZero = ChanceSet(uuid = "set-0", title = "Index zero", displayIndex = 0)

        composeTestRule.setContent {
            ChanceTheme {
                CollectionSetsSection(
                    sets = listOf(indexOne, indexZero),
                    setInstances = mutableMapOf(),
                )
            }
        }

        val indexZeroTop =
            composeTestRule
                .onNodeWithText("Index zero")
                .fetchSemanticsNode()
                .boundsInRoot.top
        val indexOneTop =
            composeTestRule
                .onNodeWithText("Index one")
                .fetchSemanticsNode()
                .boundsInRoot.top

        assertTrue(indexZeroTop < indexOneTop)
    }

    @Test
    fun testCollectionRowEditClickTargetAndBounds() {
        var editCalled = false

        composeTestRule.setContent {
            ChanceTheme {
                CollectionRow(
                    collection = ChanceCollection(uuid = "col-1", name = "My Collection"),
                    onEdit = { editCalled = true },
                    onDelete = {},
                    onClone = {},
                )
            }
        }

        val nameNode = composeTestRule.onNodeWithText("My Collection")
        nameNode.assertExists()
        nameNode.assert(hasClickAction())
        nameNode.assertHeightIsAtLeast(48.dp)

        nameNode.performClick()
        assertTrue(editCalled)
    }

    @Test
    fun testCollectionRowOverflowActionPreserved() {
        var editCalled = false
        var cloneCalled = false

        composeTestRule.setContent {
            ChanceTheme {
                CollectionRow(
                    collection = ChanceCollection(uuid = "col-1", name = "My Collection"),
                    onEdit = { editCalled = true },
                    onDelete = {},
                    onClone = { cloneCalled = true },
                )
            }
        }

        val overflowButton = composeTestRule.onNodeWithContentDescription("Collection options")
        overflowButton.assertExists()
        overflowButton.assert(hasClickAction())
        overflowButton.performClick()

        assertFalse(editCalled)

        composeTestRule.onNodeWithText("Clone").assertExists().performClick()
        assertTrue(cloneCalled)
    }

    @Test
    fun testCollectionDeleteDialogShowsRelatedPlaysWarning() {
        composeTestRule.setContent {
            ChanceTheme {
                CollectionDeleteDialog(
                    collectionName = "My Collection",
                    onDismiss = {},
                    onConfirm = {},
                )
            }
        }

        composeTestRule.onNodeWithText("My Collection").assertExists()
        composeTestRule.onNodeWithText("This will influence related plays").assertExists()
    }
}
