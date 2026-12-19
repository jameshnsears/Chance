package com.github.jameshnsears.chance.ui.screens.set

import android.content.ClipboardManager
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.github.jameshnsears.chance.BuildConfig
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.ui.theme.ChanceTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowToast
import org.robolectric.util.ReflectionHelpers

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
    fun copiesVersionWithoutToastOnNonHyperOsAndroid13AndAbove() {
        setCopiedVersionContent()

        val versionText = "${BuildConfig.VERSION_NAME}-${BuildConfig.VARIANT}/${BuildConfig.GIT_HASH}"
        composeTestRule
            .onNodeWithText(versionText)
            .assertIsDisplayed()
            .performClick()

        assertVersionCopied(versionText, expectedToast = null)
    }

    @Test
    fun copiesVersionAndShowsToastOnHyperOs() {
        val originalManufacturer = Build.MANUFACTURER
        val originalBrand = Build.BRAND
        val originalIncremental = Build.VERSION.INCREMENTAL
        try {
            ReflectionHelpers.setStaticField(Build::class.java, "MANUFACTURER", "Xiaomi")
            ReflectionHelpers.setStaticField(Build::class.java, "BRAND", "Xiaomi")
            ReflectionHelpers.setStaticField(Build.VERSION::class.java, "INCREMENTAL", "OS3.0.302.0.WOCCNXM")
            setCopiedVersionContent()

            val versionText = "${BuildConfig.VERSION_NAME}-${BuildConfig.VARIANT}/${BuildConfig.GIT_HASH}"
            val copiedMessage = composeTestRule.activity.getString(R.string.sets_bottom_sheet_version_copied)
            composeTestRule.onNodeWithText(versionText).performClick()

            assertVersionCopied(versionText, copiedMessage)
        } finally {
            ReflectionHelpers.setStaticField(Build::class.java, "MANUFACTURER", originalManufacturer)
            ReflectionHelpers.setStaticField(Build::class.java, "BRAND", originalBrand)
            ReflectionHelpers.setStaticField(Build.VERSION::class.java, "INCREMENTAL", originalIncremental)
        }
    }

    @Test
    @Config(sdk = [32])
    fun showsCopiedToastOnAndroid12AndBelow() {
        composeTestRule.setContent {
            ChanceTheme {
                SetBottomSheetContent(
                    resize = 2.0f,
                    onResizeChanged = {},
                    onExport = {},
                    onImport = {},
                    onReset = {},
                    isDatabaseEmpty = false,
                )
            }
        }

        composeTestRule.waitForIdle()

        val versionText = "${BuildConfig.VERSION_NAME}-${BuildConfig.VARIANT}/${BuildConfig.GIT_HASH}"
        val copiedMessage = composeTestRule.activity.getString(R.string.sets_bottom_sheet_version_copied)
        composeTestRule.onNodeWithText(versionText).performClick()

        val clipboardManager = composeTestRule.activity.getSystemService(ClipboardManager::class.java)
        assertEquals(
            versionText,
            clipboardManager.primaryClip
                ?.getItemAt(0)
                ?.text
                ?.toString(),
        )
        assertEquals(copiedMessage, ShadowToast.getTextOfLatestToast())
    }

    private fun setCopiedVersionContent() {
        composeTestRule.setContent {
            ChanceTheme {
                SetBottomSheetContent(
                    resize = 2.0f,
                    onResizeChanged = {},
                    onExport = {},
                    onImport = {},
                    onReset = {},
                    isDatabaseEmpty = false,
                )
            }
        }
        composeTestRule.waitForIdle()
    }

    private fun assertVersionCopied(
        versionText: String,
        expectedToast: String?,
    ) {
        val clipboardManager = composeTestRule.activity.getSystemService(ClipboardManager::class.java)
        assertEquals(
            versionText,
            clipboardManager.primaryClip
                ?.getItemAt(0)
                ?.text
                ?.toString(),
        )
        assertEquals(expectedToast, ShadowToast.getTextOfLatestToast())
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
