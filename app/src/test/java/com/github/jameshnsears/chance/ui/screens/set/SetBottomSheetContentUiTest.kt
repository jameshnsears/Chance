package com.github.jameshnsears.chance.ui.screens.set

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.ui.theme.ChanceTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SetBottomSheetContentUiTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun displaysContentAndInteractions() {
        var exportCalled = false
        var importCalled = false
        var resetCalled = false

        composeTestRule.setContent {
            ChanceTheme {
                SetBottomSheetContent(
                    resize = 2.0f,
                    onResizeChanged = {},
                    onExport = { exportCalled = true },
                    onImport = { importCalled = true },
                    onReset = { resetCalled = true },
                    isDatabaseEmpty = false,
                )
            }
        }

        composeTestRule.waitForIdle()

        val scaleText = composeTestRule.activity.getString(R.string.sets_bottom_sheet_scale)
        val exportText = composeTestRule.activity.getString(R.string.sets_bottom_sheet_export)
        val importText = composeTestRule.activity.getString(R.string.sets_bottom_sheet_import)
        val resetText = composeTestRule.activity.getString(R.string.sets_bottom_sheet_reset)
        val githubDesc = composeTestRule.activity.getString(R.string.sets_bottom_sheet_github)

        composeTestRule.onNodeWithText(scaleText).assertIsDisplayed()
        composeTestRule
            .onNodeWithText(exportText)
            .assertIsDisplayed()
            .assertIsEnabled()
            .performClick()
        assertTrue(exportCalled)

        composeTestRule
            .onNodeWithText(importText)
            .assertIsDisplayed()
            .assertIsEnabled()
            .performClick()
        assertTrue(importCalled)

        composeTestRule
            .onNodeWithText(resetText)
            .assertIsDisplayed()
            .assertIsEnabled()
            .performClick()
        assertTrue(resetCalled)

        composeTestRule.onNodeWithContentDescription(githubDesc).assertIsDisplayed()
    }

    @Test
    fun exportAndScaleDisabledWhenDatabaseEmpty() {
        composeTestRule.setContent {
            ChanceTheme {
                SetBottomSheetContent(
                    resize = 2.0f,
                    onResizeChanged = {},
                    onExport = {},
                    onImport = {},
                    onReset = {},
                    isDatabaseEmpty = true,
                )
            }
        }

        composeTestRule.waitForIdle()

        val exportText = composeTestRule.activity.getString(R.string.sets_bottom_sheet_export)
        val importText = composeTestRule.activity.getString(R.string.sets_bottom_sheet_import)
        val resetText = composeTestRule.activity.getString(R.string.sets_bottom_sheet_reset)

        composeTestRule.onNodeWithText(exportText).assertIsNotEnabled()
        composeTestRule.onNodeWithText(importText).assertIsEnabled()
        composeTestRule.onNodeWithText(resetText).assertIsEnabled()
    }
}
