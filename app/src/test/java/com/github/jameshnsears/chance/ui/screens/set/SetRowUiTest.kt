package com.github.jameshnsears.chance.ui.screens.set

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.model.Image
import com.github.jameshnsears.chance.ui.theme.ChanceTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SetRowUiTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun testSetRowEditClickTargetAndBounds() {
        var editTab: Int? = null
        var editUuid: String? = null

        composeTestRule.setContent {
            ChanceTheme {
                SetRow(
                    set = ChanceSet(uuid = "set-1", title = "My Set"),
                    images = emptyList(),
                    onEdit = { tab, uuid ->
                        editTab = tab
                        editUuid = uuid
                    },
                    onDelete = {},
                    onClone = {},
                )
            }
        }

        val titleNode = composeTestRule.onNodeWithText("My Set")
        titleNode.assertExists()
        titleNode.assert(hasClickAction())
        titleNode.assertHeightIsAtLeast(48.dp)

        titleNode.performClick()
        assertEquals(0, editTab)
        assertEquals(null, editUuid)
    }

    @Test
    fun testSetRowOverflowActionPreserved() {
        var editCalled = false
        var cloneCalled = false

        composeTestRule.setContent {
            ChanceTheme {
                SetRow(
                    set = ChanceSet(uuid = "set-1", title = "My Set"),
                    images = emptyList(),
                    onEdit = { _, _ -> editCalled = true },
                    onDelete = {},
                    onClone = { cloneCalled = true },
                )
            }
        }

        val overflowButton = composeTestRule.onNodeWithContentDescription("Set options")
        overflowButton.assertExists()
        overflowButton.assert(hasClickAction())
        overflowButton.performClick()

        assertFalse(editCalled)

        composeTestRule.onNodeWithText("Clone").assertExists().performClick()
        assertTrue(cloneCalled)
    }

    @Test
    fun testSetDeleteDialogShowsRelatedPlaysWarning() {
        composeTestRule.setContent {
            ChanceTheme {
                SetDeleteDialog(
                    setTitle = "My Set",
                    onDismiss = {},
                    onConfirm = {},
                )
            }
        }

        composeTestRule.onNodeWithText("My Set").assertExists()
        composeTestRule.onNodeWithText("This will influence related plays").assertExists()
    }

    @Test
    fun testSetRowShowsElementValues() {
        val set = ChanceSet(uuid = "set-1", title = "My Set", turns = 1)
        val images = listOf(Image(uuid = "img-1", svg = "<svg></svg>"))
        val elements =
            listOf(
                Element(
                    uuid = "el-1",
                    setUuid = "set-1",
                    value = 3,
                    imageUuid = "img-1",
                    description = "Crit",
                    valueOverride = 5,
                ),
            )

        composeTestRule.setContent {
            ChanceTheme {
                SetRow(
                    set = set,
                    images = images,
                    elements = elements,
                    onEdit = { _, _ -> },
                    onDelete = {},
                    onClone = {},
                )
            }
        }

        composeTestRule.onAllNodesWithText("3").assertCountEquals(1)
        composeTestRule.onAllNodesWithText("Crit").assertCountEquals(1)
        composeTestRule.onNodeWithContentDescription("Value overridden").assertExists()
    }

    @Test
    fun testSetRowLabelsElementImageWithoutDescription() {
        composeTestRule.setContent {
            ChanceTheme {
                SetRow(
                    set = ChanceSet(uuid = "set-1", title = "My Set", turns = 1),
                    images = listOf(Image(uuid = "img-1", svg = "<svg></svg>")),
                    elements =
                        listOf(
                            Element(
                                uuid = "el-1",
                                setUuid = "set-1",
                                value = 3,
                                imageUuid = "img-1",
                                description = null,
                                valueOverride = 3,
                            ),
                        ),
                    onEdit = { _, _ -> },
                    onDelete = {},
                    onClone = {},
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Image for element 3").assertExists()
    }

    @Test
    fun testSetRowShowsElementValuesSameValue() {
        val set = ChanceSet(uuid = "set-1", title = "My Set", turns = 1)
        val images = listOf(Image(uuid = "img-1", svg = "<svg></svg>"))
        val elements =
            listOf(
                Element(
                    uuid = "el-1",
                    setUuid = "set-1",
                    value = 3,
                    imageUuid = "img-1",
                    description = "Normal",
                    valueOverride = 3,
                ),
            )

        composeTestRule.setContent {
            ChanceTheme {
                SetRow(
                    set = set,
                    images = images,
                    elements = elements,
                    onEdit = { _, _ -> },
                    onDelete = {},
                    onClone = {},
                )
            }
        }

        composeTestRule.onAllNodesWithText("3").assertCountEquals(1)
        composeTestRule.onAllNodesWithText("Normal").assertCountEquals(1)
    }

    @Test
    fun testSetRowShowsElementValuesWithoutImageOrDescription() {
        val set = ChanceSet(uuid = "set-1", title = "My Set", turns = 2)
        val elements =
            listOf(
                Element(
                    uuid = "el-1",
                    setUuid = "set-1",
                    value = 1,
                    imageUuid = null,
                    description = null,
                    valueOverride = 1,
                ),
                Element(
                    uuid = "el-2",
                    setUuid = "set-1",
                    value = 2,
                    imageUuid = null,
                    description = "",
                    valueOverride = 2,
                ),
            )

        composeTestRule.setContent {
            ChanceTheme {
                SetRow(
                    set = set,
                    images = emptyList(),
                    elements = elements,
                    onEdit = { _, _ -> },
                    onDelete = {},
                    onClone = {},
                )
            }
        }

        composeTestRule.onAllNodesWithText("1").assertCountEquals(1)
        composeTestRule.onAllNodesWithText("2").assertCountEquals(1)
    }
}
