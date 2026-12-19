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
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.ui.theme.ChanceTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CollectionDialogContentTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun saveRequiresNameAndAtLeastOneSetInstance() {
        showDialog()

        saveButton().assertIsNotEnabled()
        nameField().performTextInput("My collection")
        saveButton().assertIsNotEnabled()

        incrementButton().performClick()

        saveButton().assertIsEnabled()
    }

    @Test
    fun decrementingSetInstancesToZeroDisablesSave() {
        val savedCollections = mutableListOf<Triple<String, String?, Map<String, Int>>>()
        showDialog(
            sets =
                listOf(
                    ChanceSet(uuid = SET_UUID, title = SET_TITLE),
                    ChanceSet(uuid = SECOND_SET_UUID, title = SECOND_SET_TITLE),
                ),
        ) { name, notes, setInstances ->
            savedCollections += Triple(name, notes, setInstances.toMap())
        }
        nameField().performTextInput("My collection")

        incrementButton().performClick()
        incrementButton().performClick()
        composeTestRule.onNodeWithText("2").assertIsDisplayed()

        decrementButton().performClick()
        decrementButton().performClick()

        saveButton().assertIsNotEnabled()

        composeTestRule.onNodeWithTag("collection_increment_button_$SECOND_SET_UUID").performClick()
        saveButton().performClick()

        assertEquals(
            listOf(Triple("My collection", null, mapOf(SECOND_SET_UUID to 1))),
            savedCollections,
        )
    }

    @Test
    fun savingPassesNameNotesAndSetInstancesOnceThenDismisses() {
        val savedCollections = mutableListOf<Triple<String, String?, Map<String, Int>>>()
        showDialog { name, notes, setInstances ->
            savedCollections += Triple(name, notes, setInstances.toMap())
        }

        composeTestRule.onNodeWithText(SET_TITLE).assertIsDisplayed()
        nameField().performTextInput("My collection")
        incrementButton().performClick()
        incrementButton().performClick()

        saveButton().performClick()

        assertEquals(
            listOf(Triple("My collection", null, mapOf(SET_UUID to 2))),
            savedCollections,
        )
        composeTestRule.onAllNodesWithTag(SAVE_BUTTON_TAG).assertCountEquals(0)
    }

    @Test
    fun whitespaceOnlyNameRemainsInvalid() {
        showDialog()
        nameField().performTextInput("   ")
        incrementButton().performClick()

        saveButton().assertIsNotEnabled()
    }

    private fun showDialog(
        sets: List<ChanceSet> = listOf(ChanceSet(uuid = SET_UUID, title = SET_TITLE)),
        onSave: (String, String?, Map<String, Int>) -> Unit = { _, _, _ -> },
    ) {
        composeTestRule.setContent {
            var isDialogVisible by remember { mutableStateOf(true) }
            ChanceTheme {
                if (isDialogVisible) {
                    CollectionDialogContent(
                        title = "New collection",
                        initialName = "",
                        initialNotes = "",
                        sets = sets,
                        onDismiss = { isDialogVisible = false },
                        onSave = onSave,
                        isSaving = false,
                    )
                }
            }
        }
    }

    private fun nameField() = composeTestRule.onNodeWithTag("collection_name_field")

    private fun saveButton() = composeTestRule.onNodeWithTag(SAVE_BUTTON_TAG)

    private fun incrementButton() = composeTestRule.onNodeWithTag("collection_increment_button_$SET_UUID")

    private fun decrementButton() = composeTestRule.onNodeWithTag("collection_decrement_button_$SET_UUID")

    private companion object {
        const val SAVE_BUTTON_TAG = "collection_save_button"
        const val SET_UUID = "123e4567-e89b-12d3-a456-426614174000"
        const val SET_TITLE = "Visible test set"
        const val SECOND_SET_UUID = "123e4567-e89b-12d3-a456-426614174001"
        const val SECOND_SET_TITLE = "Second test set"
    }
}
