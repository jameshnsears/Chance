package com.github.jameshnsears.chance.ui.screens.set.edit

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
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.Element
import com.github.jameshnsears.chance.domain.model.Image
import com.github.jameshnsears.chance.ui.theme.ChanceTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SetEditDialogContentTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun tabsSelectTheirCorrespondingEditors() {
        showEditDialog()

        composeTestRule.onNodeWithText("Set").assertIsDisplayed()
        composeTestRule.onNodeWithText("Elements").assertIsDisplayed()
        composeTestRule.onNodeWithText("Rules").assertIsDisplayed()
        composeTestRule.onNodeWithTag(TITLE_FIELD_TAG).assertIsDisplayed()
        composeTestRule.onNodeWithText("Elements").performClick()
        composeTestRule.onNodeWithTag(ELEMENT_VALUE_FIELD_TAG).performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithText("Rules").performClick()
        composeTestRule.onNodeWithTag(SCORE_MODIFIER_FIELD_TAG).performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithText("Set").performClick()
        composeTestRule.onNodeWithTag(TITLE_FIELD_TAG).assertIsDisplayed()
    }

    @Test
    fun validElementValueEnablesSave() {
        showEditDialog()

        composeTestRule.onNodeWithText("Elements").performClick()
        val elementValueField = composeTestRule.onNodeWithTag(ELEMENT_VALUE_FIELD_TAG).performScrollTo()
        elementValueField.performTextClearance()
        elementValueField.performTextInput("8")

        saveButton().assertIsEnabled()
    }

    @Test
    fun validRuleValueEnablesSave() {
        showEditDialog()

        composeTestRule.onNodeWithText("Rules").performClick()
        val scoreModifierField = composeTestRule.onNodeWithTag(SCORE_MODIFIER_FIELD_TAG).performScrollTo()
        scoreModifierField.performTextClearance()
        scoreModifierField.performTextInput("3")

        saveButton().assertIsEnabled()
    }

    @Test
    fun changedTitleElementAndRuleValuesEnableSaveAndReturnCompleteEdits() {
        val savedEdits = mutableListOf<SavedEdit>()
        showEditDialog(onSave = savedEdits::add)

        saveButton().assertIsNotEnabled()

        val titleField = composeTestRule.onNodeWithTag(TITLE_FIELD_TAG)
        titleField.performTextClearance()
        titleField.performTextInput("Updated set")
        saveButton().assertIsEnabled()

        composeTestRule.onNodeWithText("Elements").performClick()
        val elementValueField = composeTestRule.onNodeWithTag(ELEMENT_VALUE_FIELD_TAG).performScrollTo()
        elementValueField.performTextClearance()
        elementValueField.performTextInput("8")
        saveButton().assertIsEnabled()

        composeTestRule.onNodeWithText("Rules").performClick()
        val scoreModifierField = composeTestRule.onNodeWithTag(SCORE_MODIFIER_FIELD_TAG).performScrollTo()
        scoreModifierField.performTextClearance()
        scoreModifierField.performTextInput("3")
        saveButton().assertIsEnabled()

        saveButton().performClick()

        assertEquals(1, savedEdits.size)
        assertEquals(
            SET.copy(title = "Updated set", modifyScoreValue = 3),
            savedEdits.single().set,
        )
        assertEquals(
            listOf(
                Element(
                    uuid = FIRST_ELEMENT_UUID,
                    setUuid = SET_UUID,
                    value = 1,
                    description = "First element",
                    valueOverride = 8,
                ),
                Element(
                    uuid = SECOND_ELEMENT_UUID,
                    setUuid = SET_UUID,
                    value = 2,
                    description = "Second element",
                    valueOverride = 5,
                ),
            ),
            savedEdits.single().elements,
        )
        assertEquals(emptyList<Image>(), savedEdits.single().images)
    }

    @Test
    fun blankTitleKeepsSaveDisabled() {
        showEditDialog()
        saveButton().assertIsNotEnabled()

        val titleField = composeTestRule.onNodeWithTag(TITLE_FIELD_TAG)
        titleField.performTextInput("Updated set")
        saveButton().assertIsEnabled()

        titleField.performTextClearance()
        saveButton().assertIsNotEnabled()
    }

    @Test
    fun savingStateKeepsSaveDisabled() {
        showEditDialog(isSaving = true)
        composeTestRule.onNodeWithTag(TITLE_FIELD_TAG).performTextInput("Updated set")
        saveButton().assertIsNotEnabled()
    }

    @Test
    fun closeButtonDismissesWithoutSaving() {
        var dismissCount = 0
        val savedEdits = mutableListOf<SavedEdit>()
        showEditDialog(
            onDismiss = { dismissCount++ },
            onSave = savedEdits::add,
        )

        composeTestRule
            .onNodeWithContentDescription(composeTestRule.activity.getString(R.string.set_edit_close))
            .performClick()

        assertEquals(1, dismissCount)
        assertEquals(emptyList<SavedEdit>(), savedEdits)
        composeTestRule.onAllNodesWithTag(SAVE_BUTTON_TAG).assertCountEquals(0)
    }

    private fun showEditDialog(
        isSaving: Boolean = false,
        onDismiss: () -> Unit = {},
        onSave: (SavedEdit) -> Unit = {},
    ) {
        composeTestRule.setContent {
            var isDialogVisible by remember { mutableStateOf(true) }
            ChanceTheme {
                if (isDialogVisible) {
                    SetEditDialog(
                        set = SET,
                        elements = ELEMENTS,
                        images = emptyList(),
                        onDismiss = {
                            isDialogVisible = false
                            onDismiss()
                        },
                        onSave = { set, elements, images ->
                            onSave(SavedEdit(set, elements, images))
                        },
                        onRestoreSet = {},
                        isSaving = isSaving,
                    )
                }
            }
        }
    }

    private fun saveButton() = composeTestRule.onNodeWithTag(SAVE_BUTTON_TAG)

    private data class SavedEdit(
        val set: ChanceSet,
        val elements: List<Element>,
        val images: List<Image>,
    )

    private companion object {
        const val SAVE_BUTTON_TAG = "set_edit_save_button"
        const val TITLE_FIELD_TAG = "set_title_field"
        const val ELEMENT_VALUE_FIELD_TAG = "set_edit_element_value_field"
        const val SCORE_MODIFIER_FIELD_TAG = "set_edit_score_modifier_field"
        const val SET_UUID = "set-fixture"
        const val FIRST_ELEMENT_UUID = "element-first"
        const val SECOND_ELEMENT_UUID = "element-second"

        val SET =
            ChanceSet(
                uuid = SET_UUID,
                title = "Original set",
                selected = true,
                turns = 2,
                explode = false,
                explodeWhen = "=",
                explodeValue = 2,
                modifyScoreValue = 0,
                discard = false,
                recycle = true,
                displayIndex = 7,
            )
        val ELEMENTS =
            listOf(
                Element(
                    uuid = FIRST_ELEMENT_UUID,
                    setUuid = SET_UUID,
                    value = 1,
                    description = "First element",
                    valueOverride = 2,
                ),
                Element(
                    uuid = SECOND_ELEMENT_UUID,
                    setUuid = SET_UUID,
                    value = 2,
                    description = "Second element",
                    valueOverride = 5,
                ),
            )
    }
}
