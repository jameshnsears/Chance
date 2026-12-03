package com.github.jameshnsears.chance.ui.screens.set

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
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.config.AppConfig
import com.github.jameshnsears.chance.ui.screens.set.add.SetAddDialog
import com.github.jameshnsears.chance.ui.theme.ChanceTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SetAddDialogTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun saveIsDisabledForEmptyOrBlankTitle() {
        showDialog()

        saveButton().assertIsNotEnabled()

        composeTestRule.onNodeWithTag("set_title_field").performTextInput("   ")
        saveButton().assertIsNotEnabled()
    }

    @Test
    fun saveIsDisabledForInvalidElementCounts() {
        showDialog()
        composeTestRule.onNodeWithTag("set_title_field").performTextInput("Test set")
        val elementCountField = composeTestRule.onNodeWithTag("set_element_count_field")

        elementCountField.performTextClearance()
        elementCountField.performTextInput("1")
        saveButton().assertIsNotEnabled()

        elementCountField.performTextClearance()
        saveButton().assertIsNotEnabled()

        elementCountField.performTextInput("not a number")
        saveButton().assertIsNotEnabled()
    }

    @Test
    fun savingMinimumCountInvokesCallbackOnceAndDismissesDialog() {
        val savedSets = mutableListOf<Pair<String, Int>>()
        showDialog { title, count -> savedSets += title to count }
        composeTestRule.onNodeWithTag("set_title_field").performTextInput("Minimum set")
        replaceElementCount("2")

        saveButton().assertIsEnabled()
        saveButton().performClick()

        assertEquals(listOf("Minimum set" to 2), savedSets)
        composeTestRule.onAllNodesWithTag("set_save_button").assertCountEquals(0)
    }

    @Test
    fun decrementStepperStopsAtMinimumElementCount() {
        showDialog()
        val decreaseButton =
            composeTestRule.onNodeWithContentDescription(
                composeTestRule.activity.getString(R.string.collection_add_decrease),
            )
        val increaseButton =
            composeTestRule.onNodeWithContentDescription(
                composeTestRule.activity.getString(R.string.collection_add_increase),
            )

        increaseButton.performClick()
        decreaseButton.performClick()

        decreaseButton.assertIsNotEnabled()
        increaseButton.assertIsEnabled()
    }

    @Test
    fun maximumElementCountIsAccepted() {
        val savedSets = mutableListOf<Pair<String, Int>>()
        showDialog { title, count -> savedSets += title to count }
        composeTestRule.onNodeWithTag("set_title_field").performTextInput("Maximum set")
        replaceElementCount(AppConfig.MAX_SET_ELEMENT_COUNT.toString())

        saveButton().assertIsEnabled()
        saveButton().performClick()

        assertEquals(listOf("Maximum set" to AppConfig.MAX_SET_ELEMENT_COUNT), savedSets)
    }

    @Test
    fun elementCountAboveMaximumIsRejected() {
        val savedSets = mutableListOf<Pair<String, Int>>()
        showDialog { title, count -> savedSets += title to count }
        composeTestRule.onNodeWithTag("set_title_field").performTextInput("Too large")
        replaceElementCount((AppConfig.MAX_SET_ELEMENT_COUNT + 1).toString())

        saveButton().assertIsNotEnabled()
        saveButton().performClick()
        assertEquals(emptyList<Pair<String, Int>>(), savedSets)
    }

    @Test
    fun saveIsDisabledWhileSaving() {
        val savedSets = mutableListOf<Pair<String, Int>>()
        showDialog(isSaving = true) { title, count -> savedSets += title to count }
        composeTestRule.onNodeWithTag("set_title_field").performTextInput("Saving set")
        replaceElementCount("2")

        saveButton().assertIsNotEnabled()
        saveButton().performClick()
        assertEquals(emptyList<Pair<String, Int>>(), savedSets)
    }

    private fun showDialog(
        isSaving: Boolean = false,
        onSave: (String, Int) -> Unit = { _, _ -> },
    ) {
        composeTestRule.setContent {
            ChanceTheme {
                var isDialogVisible by remember { mutableStateOf(true) }
                if (isDialogVisible) {
                    SetAddDialog(
                        onDismiss = { isDialogVisible = false },
                        onSave = onSave,
                        isSaving = isSaving,
                    )
                }
            }
        }
    }

    private fun replaceElementCount(value: String) {
        val elementCountField = composeTestRule.onNodeWithTag("set_element_count_field")
        elementCountField.performTextClearance()
        elementCountField.performTextInput(value)
    }

    private fun saveButton() = composeTestRule.onNodeWithTag("set_save_button")
}
