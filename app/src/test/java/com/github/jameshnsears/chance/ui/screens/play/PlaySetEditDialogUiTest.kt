package com.github.jameshnsears.chance.ui.screens.play

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.model.ChanceSet
import com.github.jameshnsears.chance.domain.model.ChanceSetWithImages
import com.github.jameshnsears.chance.ui.screens.set.SetViewModel
import com.github.jameshnsears.chance.ui.theme.ChanceTheme
import io.mockk.every
import io.mockk.mockk
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class PlaySetEditDialogUiTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun opensRulesDialogOverPlayAndDismissesBackToPlay() {
        val set =
            ChanceSetWithImages(
                chanceSet = ChanceSet(uuid = "target-set", title = "Target set"),
                images = emptyList(),
                elements = emptyList(),
            )
        val setViewModel = mockk<SetViewModel>(relaxed = true)
        every { setViewModel.selectedSetElements } returns emptyList()
        every { setViewModel.selectedDiscardedElementUuids } returns emptySet()
        var showingDialog by mutableStateOf(true)
        var dismissed = false

        composeTestRule.setContent {
            ChanceTheme {
                Box {
                    Text("Play tab")
                    if (showingDialog) {
                        PlaySetEditDialog(
                            set = set,
                            setViewModel = setViewModel,
                            imageRepository = null,
                            isSaving = false,
                            onDismiss = {
                                dismissed = true
                                showingDialog = false
                            },
                        )
                    }
                }
            }
        }

        composeTestRule
            .onNodeWithText(composeTestRule.activity.getString(R.string.set_edit_tab_rules))
            .assertIsSelected()
        composeTestRule.onNodeWithText("Play tab").assertIsDisplayed()

        composeTestRule
            .onNodeWithContentDescription(composeTestRule.activity.getString(R.string.set_edit_close))
            .performClick()
        composeTestRule.waitForIdle()

        assertTrue(dismissed)
        composeTestRule.onNodeWithText("Play tab").assertIsDisplayed()
    }
}
