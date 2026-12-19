package com.github.jameshnsears.chance.ui.screens.collection

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.ui.screens.collection.add.CollectionAddDialog
import com.github.jameshnsears.chance.ui.theme.ChanceTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CollectionAddDialogTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun savingReportsCollectionValuesAndDismissesDialog() {
        val savedCollections = mutableListOf<Triple<String, String?, Map<String, Int>>>()
        var dismissCount = 0
        showDialog(
            onDismiss = { dismissCount++ },
            onSave = { name, notes, setInstances ->
                savedCollections += Triple(name, notes, setInstances.toMap())
            },
        )

        composeTestRule.onNodeWithText(string(R.string.collections_add_title)).assertIsDisplayed()
        nameField().performTextInput(COLLECTION_NAME)
        notesField().performScrollTo().performTextInput(COLLECTION_NOTES)
        incrementButton().performClick()
        saveButton().assertIsEnabled().performClick()

        assertEquals(
            listOf(Triple(COLLECTION_NAME, COLLECTION_NOTES, mapOf(SET_UUID to 1))),
            savedCollections,
        )
        assertEquals(1, dismissCount)
        composeTestRule.onAllNodesWithTag(SAVE_BUTTON_TAG).assertCountEquals(0)
    }

    @Test
    fun saveIsDisabledWhileSaving() {
        val savedCollections = mutableListOf<Triple<String, String?, Map<String, Int>>>()
        showDialog(isSaving = true) { name, notes, setInstances ->
            savedCollections += Triple(name, notes, setInstances.toMap())
        }
        nameField().performTextInput(COLLECTION_NAME)
        incrementButton().performClick()

        saveButton().assertIsNotEnabled().performClick()

        assertEquals(emptyList<Triple<String, String?, Map<String, Int>>>(), savedCollections)
    }

    @Test
    fun closingDismissesWithoutSaving() {
        var dismissCount = 0
        val savedCollections = mutableListOf<Triple<String, String?, Map<String, Int>>>()
        showDialog(
            onDismiss = { dismissCount++ },
            onSave = { name, notes, setInstances ->
                savedCollections += Triple(name, notes, setInstances.toMap())
            },
        )

        composeTestRule.onNodeWithContentDescription(string(R.string.collection_edit_close)).performClick()

        assertEquals(1, dismissCount)
        assertEquals(emptyList<Triple<String, String?, Map<String, Int>>>(), savedCollections)
        composeTestRule.onAllNodesWithTag(SAVE_BUTTON_TAG).assertCountEquals(0)
    }

    private fun showDialog(
        isSaving: Boolean = false,
        onDismiss: () -> Unit = {},
        onSave: (String, String?, Map<String, Int>) -> Unit = { _, _, _ -> },
    ) {
        composeTestRule.setContent {
            var isDialogVisible by remember { mutableStateOf(true) }
            ChanceTheme {
                if (isDialogVisible) {
                    CollectionAddDialog(
                        sets = listOf(ChanceSet(uuid = SET_UUID, title = SET_TITLE)),
                        onDismiss = {
                            isDialogVisible = false
                            onDismiss()
                        },
                        onSave = onSave,
                        isSaving = isSaving,
                    )
                }
            }
        }
    }

    private fun string(resourceId: Int): String = composeTestRule.activity.getString(resourceId)

    private fun nameField() = composeTestRule.onNodeWithTag("collection_name_field")

    private fun notesField() = composeTestRule.onNodeWithTag("collection_notes_field")

    private fun incrementButton() = composeTestRule.onNodeWithTag("collection_increment_button_$SET_UUID")

    private fun saveButton() = composeTestRule.onNodeWithTag(SAVE_BUTTON_TAG)

    private companion object {
        const val SAVE_BUTTON_TAG = "collection_save_button"
        const val SET_UUID = "123e4567-e89b-12d3-a456-426614174000"
        const val SET_TITLE = "Dialog test set"
        const val COLLECTION_NAME = "Test collection"
        const val COLLECTION_NOTES = "Test notes"
    }
}
