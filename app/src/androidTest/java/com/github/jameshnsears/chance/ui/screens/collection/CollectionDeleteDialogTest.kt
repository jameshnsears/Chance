package com.github.jameshnsears.chance.ui.screens.collection

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.ui.theme.ChanceTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CollectionDeleteDialogTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun showsCollectionNameAndRelatedPlaysWarning() {
        showDialog()

        composeTestRule.onNodeWithText(string(R.string.collection_delete_title)).assertIsDisplayed()
        composeTestRule.onNodeWithText(COLLECTION_NAME).assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.delete_related_plays_warning)).assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.collection_delete_confirm)).assertIsDisplayed()
        composeTestRule.onNodeWithText(string(R.string.collection_delete_cancel)).assertIsDisplayed()
    }

    @Test
    fun confirmingDeleteInvokesConfirmCallbackAndDismissesDialog() {
        var confirmCount = 0
        var dismissCount = 0
        showDialog(
            onDismiss = { dismissCount++ },
            onConfirm = { confirmCount++ },
        )

        composeTestRule.onNodeWithText(string(R.string.collection_delete_confirm)).performClick()

        assertEquals(1, confirmCount)
        assertEquals(0, dismissCount)
        composeTestRule.onAllNodesWithText(string(R.string.collection_delete_title)).assertCountEquals(0)
    }

    @Test
    fun cancellingDeleteInvokesDismissCallbackAndDismissesDialog() {
        var dismissCount = 0
        showDialog(onDismiss = { dismissCount++ })

        composeTestRule.onNodeWithText(string(R.string.collection_delete_cancel)).performClick()

        assertEquals(1, dismissCount)
        composeTestRule.onAllNodesWithText(string(R.string.collection_delete_title)).assertCountEquals(0)
    }

    private fun showDialog(
        onDismiss: () -> Unit = {},
        onConfirm: () -> Unit = {},
    ) {
        composeTestRule.setContent {
            var isDialogVisible by remember { mutableStateOf(true) }
            ChanceTheme {
                if (isDialogVisible) {
                    CollectionDeleteDialog(
                        collectionName = COLLECTION_NAME,
                        onDismiss = {
                            isDialogVisible = false
                            onDismiss()
                        },
                        onConfirm = {
                            isDialogVisible = false
                            onConfirm()
                        },
                    )
                }
            }
        }
    }

    private fun string(resourceId: Int): String = composeTestRule.activity.getString(resourceId)

    private companion object {
        const val COLLECTION_NAME = "Test collection"
    }
}
