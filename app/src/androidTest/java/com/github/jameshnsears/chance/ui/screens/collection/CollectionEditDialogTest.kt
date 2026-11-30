package com.github.jameshnsears.chance.ui.screens.collection

import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.model.ChanceCollection
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.ui.screens.collection.edit.CollectionEditDialog
import com.github.jameshnsears.chance.ui.theme.ChanceTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CollectionEditDialogTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun unchangedEditHasSaveDisabled() {
        showEditDialog()

        saveButton().assertIsNotEnabled()
    }

    @Test
    fun editingNotesEnablesSave() {
        showEditDialog()

        notesField().performScrollTo().performTextInput("Updated notes")

        saveButton().assertIsEnabled()
    }

    @Test
    fun changingSetInstanceCountEnablesSave() {
        showEditDialog()

        incrementButton(FIRST_SET_UUID).performClick()

        saveButton().assertIsEnabled()
    }

    @Test
    fun savingReportsOriginalCollectionAndEditedValues() {
        val savedEdits = mutableListOf<SavedEdit>()
        showEditDialog(onSave = savedEdits::add)
        nameField().performTextClearance()
        nameField().performTextInput(" Updated collection ")
        notesField().performScrollTo().performTextClearance()
        notesField().performTextInput(" Updated notes ")
        incrementButton(FIRST_SET_UUID).performClick()

        saveButton().performClick()

        assertEquals(1, savedEdits.size)
        val savedEdit = savedEdits.single()
        assertSame(COLLECTION, savedEdit.collection)
        assertEquals(" Updated collection ", savedEdit.name)
        assertEquals(" Updated notes ", savedEdit.notes)
        assertEquals(
            mapOf(FIRST_SET_UUID to 3, SECOND_SET_UUID to 2),
            savedEdit.setInstances,
        )
        composeTestRule.onAllNodesWithTag(SAVE_BUTTON_TAG).assertCountEquals(0)
    }

    @Test
    fun blankNotesAreSavedAsNull() {
        val savedEdits = mutableListOf<SavedEdit>()
        showEditDialog(onSave = savedEdits::add)
        notesField().performScrollTo().performTextClearance()
        notesField().performTextInput("   ")

        saveButton().performClick()

        assertEquals(1, savedEdits.size)
        assertEquals(null, savedEdits.single().notes)
    }

    @Test
    fun removingEverySetInstanceDisablesSave() {
        showEditDialog()

        repeat(2) { decrementButton(FIRST_SET_UUID).performClick() }
        repeat(2) { decrementButton(SECOND_SET_UUID).performClick() }

        saveButton().assertIsNotEnabled()
    }

    @Test
    fun clearingOrEnteringWhitespaceNameDisablesSave() {
        showEditDialog()
        nameField().performTextClearance()

        saveButton().assertIsNotEnabled()

        nameField().performTextInput("   ")

        saveButton().assertIsNotEnabled()
    }

    @Test
    fun closingDismissesWithoutSaving() {
        var dismissCount = 0
        val savedEdits = mutableListOf<SavedEdit>()
        showEditDialog(
            onDismiss = { dismissCount++ },
            onSave = savedEdits::add,
        )

        composeTestRule
            .onNodeWithContentDescription(composeTestRule.activity.getString(R.string.collection_edit_close))
            .performClick()

        assertEquals(1, dismissCount)
        assertEquals(emptyList<SavedEdit>(), savedEdits)
        composeTestRule.onAllNodesWithTag(SAVE_BUTTON_TAG).assertCountEquals(0)
    }

    private fun showEditDialog(
        onDismiss: () -> Unit = {},
        onSave: (SavedEdit) -> Unit = {},
    ) {
        composeTestRule.setContent {
            var isDialogVisible by remember { mutableStateOf(true) }
            ChanceTheme {
                if (isDialogVisible) {
                    CollectionEditDialog(
                        collection = COLLECTION,
                        sets = SETS,
                        initialSetInstances = INITIAL_SET_INSTANCES,
                        onDismiss = {
                            isDialogVisible = false
                            onDismiss()
                        },
                        onSave = { name, notes, setInstances ->
                            onSave(SavedEdit(COLLECTION, name, notes, setInstances.toMap()))
                        },
                        isSaving = false,
                    )
                }
            }
        }
    }

    private fun nameField() = composeTestRule.onNodeWithTag(NAME_FIELD_TAG)

    private fun notesField() = composeTestRule.onNodeWithTag(NOTES_FIELD_TAG)

    private fun saveButton() = composeTestRule.onNodeWithTag(SAVE_BUTTON_TAG)

    private fun incrementButton(setUuid: String) = composeTestRule.onNodeWithTag("collection_increment_button_$setUuid")

    private fun decrementButton(setUuid: String) = composeTestRule.onNodeWithTag("collection_decrement_button_$setUuid")

    private data class SavedEdit(
        val collection: ChanceCollection,
        val name: String,
        val notes: String?,
        val setInstances: Map<String, Int>,
    )

    private companion object {
        const val NAME_FIELD_TAG = "collection_name_field"
        const val NOTES_FIELD_TAG = "collection_notes_field"
        const val SAVE_BUTTON_TAG = "collection_save_button"
        const val FIRST_SET_UUID = "123e4567-e89b-12d3-a456-426614174000"
        const val SECOND_SET_UUID = "123e4567-e89b-12d3-a456-426614174001"

        val COLLECTION =
            ChanceCollection(
                uuid = "123e4567-e89b-12d3-a456-426614174010",
                name = "Original collection",
                notes = "Original notes",
            )
        val SETS =
            listOf(
                ChanceSet(uuid = FIRST_SET_UUID, title = "First set"),
                ChanceSet(uuid = SECOND_SET_UUID, title = "Second set"),
            )
        val INITIAL_SET_INSTANCES = mapOf(FIRST_SET_UUID to 2, SECOND_SET_UUID to 2)
    }
}
