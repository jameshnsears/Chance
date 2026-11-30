package com.github.jameshnsears.chance.ui.screens.set

import android.content.Intent
import android.database.SQLException
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.error.AppErrors
import com.github.jameshnsears.chance.domain.error.ChanceError
import com.github.jameshnsears.chance.domain.importexport.SnapshotLimitExceededException
import com.github.jameshnsears.chance.ui.theme.ChanceTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class SetErrorDialogUiTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun validationErrorShowsImportFailedTitleAndShareAction() {
        val validationErrors =
            listOf(
                AppErrors.Set.INVALID_UUID_FORMAT.format("uuid-1"),
                AppErrors.Set.BLANK_TITLE.format("uuid-2"),
                AppErrors.Set.ELEMENT_COUNT_RANGE.format("uuid-3"),
                AppErrors.Element.INVALID_UUID_FORMAT.format("uuid-4"),
            )
        val error = ChanceError.validation(validationErrors)

        var dismissed = false

        composeTestRule.setContent {
            ChanceTheme {
                SetErrorDialog(
                    error = error,
                    onDismiss = { dismissed = true },
                )
            }
        }

        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Import Failed").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Share error details").assertIsDisplayed()
        composeTestRule.onNodeWithText("Copy").assertDoesNotExist()
        composeTestRule.onNodeWithText("Restore defaults").assertDoesNotExist()
        composeTestRule.onNodeWithText("OK").assertIsDisplayed()
    }

    @Test
    fun validationErrorPrefixStaysOutsideScrollableErrorList() {
        val validationErrors =
            buildList {
                repeat(20) { index ->
                    add(AppErrors.Element.INVALID_UUID_FORMAT.format("element-$index"))
                }
                add(
                    AppErrors.Element.REF_NONEXISTENT_SET.format(
                        "element-with-a-very-long-unbroken-identifier",
                        "missing-set-with-a-very-long-unbroken-identifier",
                    ),
                )
            }
        val error = ChanceError.validation(validationErrors)

        composeTestRule.setContent {
            ChanceTheme {
                SetErrorDialog(error = error, onDismiss = {})
            }
        }

        composeTestRule.waitForIdle()
        val prefixBounds =
            composeTestRule
                .onNodeWithTag("import-validation-prefix")
                .assertIsDisplayed()
                .fetchSemanticsNode()
                .boundsInRoot
        val errorListBounds =
            composeTestRule
                .onNodeWithTag("import-error-content")
                .assert(hasScrollAction())
                .fetchSemanticsNode()
                .boundsInRoot

        assertTrue(prefixBounds.bottom <= errorListBounds.top)
        val maxErrorListHeightPx = with(composeTestRule.density) { 264.dp.toPx() }
        assertTrue(errorListBounds.height <= maxErrorListHeightPx)
        composeTestRule
            .onNodeWithText("missing-set-with-a-very-long-unbroken-identifier", substring = true)
            .assertExists()
    }

    @Test
    fun jsonParseErrorShowsSafeActionableMessageAndShareAction() {
        val error = ChanceError.jsonParse(kotlinx.serialization.SerializationException("Unexpected token"))

        composeTestRule.setContent {
            ChanceTheme {
                SetErrorDialog(
                    error = error,
                    onDismiss = {},
                )
            }
        }

        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Import Failed").assertIsDisplayed()
        composeTestRule
            .onNodeWithText(composeTestRule.activity.getString(R.string.error_import_json_parse))
            .assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Share error details").assertIsDisplayed()
        composeTestRule.onNodeWithText("Copy").assertDoesNotExist()
    }

    @Test
    fun shareIconIsLeftOfTheDialogActionRow() {
        composeTestRule.setContent {
            ChanceTheme {
                SetErrorDialog(
                    error = ChanceError.jsonParse(kotlinx.serialization.SerializationException("Unexpected token")),
                    onDismiss = {},
                )
            }
        }

        val shareLeft =
            composeTestRule
                .onNodeWithContentDescription("Share error details")
                .fetchSemanticsNode()
                .boundsInRoot
                .left
        val okLeft =
            composeTestRule
                .onNodeWithText("OK")
                .fetchSemanticsNode()
                .boundsInRoot
                .left

        assertTrue(shareLeft < okLeft)
    }

    @Test
    fun tappingShareIconLaunchesChooserWithSafeImportErrorDetails() {
        val error = ChanceError.importPersistence(SQLException("private table value"))

        composeTestRule.setContent {
            ChanceTheme {
                SetErrorDialog(
                    error = error,
                    onDismiss = {},
                )
            }
        }

        composeTestRule
            .onNodeWithContentDescription("Share error details")
            .performClick()

        val chooserIntent = shadowOf(composeTestRule.activity).nextStartedActivity
        assertEquals(Intent.ACTION_CHOOSER, chooserIntent.action)
        assertEquals(
            composeTestRule.activity.getString(R.string.sets_screen_share_chooser_title),
            chooserIntent.getStringExtra(Intent.EXTRA_TITLE),
        )

        val sendIntent = chooserIntent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        assertEquals(Intent.ACTION_SEND, sendIntent?.action)
        assertEquals("text/plain", sendIntent?.type)
        val sharedText = sendIntent?.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        assertTrue(sharedText.contains(composeTestRule.activity.getString(R.string.sets_screen_error_import_title)))
        assertTrue(sharedText.contains(composeTestRule.activity.getString(R.string.error_import_persistence)))
        assertFalse(sharedText.contains("private table value"))
    }

    @Test
    fun snapshotLimitErrorExplainsWhichLimitWasExceeded() {
        val error = ChanceError.importLimit(SnapshotLimitExceededException("sets", 1001, 1000))

        composeTestRule.setContent {
            ChanceTheme {
                SetErrorDialog(
                    error = error,
                    onDismiss = {},
                )
            }
        }

        composeTestRule
            .onNodeWithText(
                composeTestRule.activity.getString(R.string.error_import_limit, "sets", 1001, 1000),
            ).assertIsDisplayed()
    }

    @Test
    fun genericErrorShowsErrorTitleWithoutImportActions() {
        val error = ChanceError.system(IllegalStateException("Something went wrong"))

        composeTestRule.setContent {
            ChanceTheme {
                SetErrorDialog(
                    error = error,
                    onDismiss = {},
                )
            }
        }

        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("Error").assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription("Share error details").assertDoesNotExist()
        composeTestRule.onNodeWithText("Copy").assertDoesNotExist()
        composeTestRule.onNodeWithText("Restore defaults").assertDoesNotExist()
    }

    @Test
    fun databaseFailureWhileRestoringDefaultsOffersConfirmedRecreation() {
        val error = ChanceError.defaultsPersistence(SQLException("private SQL details"))
        var recreateRequested = false

        composeTestRule.setContent {
            ChanceTheme {
                SetErrorDialog(
                    error = error,
                    onDismiss = {},
                    onRecreateDatabase = { recreateRequested = true },
                )
            }
        }

        composeTestRule.waitForIdle()

        composeTestRule
            .onNodeWithText(composeTestRule.activity.getString(R.string.error_defaults_persistence))
            .assertIsDisplayed()
        composeTestRule.onNodeWithText("Restore defaults").assertDoesNotExist()
        composeTestRule.onNodeWithText("Recreate database").performClick()
        composeTestRule.onNodeWithText("Recreate database?").assertIsDisplayed()
        composeTestRule.onNodeWithText("Recreate").performClick()

        assert(recreateRequested)
    }

    @Test
    fun databaseFailureDuringJsonImportDoesNotOfferRestoreOrRecreation() {
        val error = ChanceError.importPersistence(SQLException("private SQL details"))

        composeTestRule.setContent {
            ChanceTheme {
                SetErrorDialog(
                    error = error,
                    onDismiss = {},
                )
            }
        }

        composeTestRule.onNodeWithText("Restore defaults").assertDoesNotExist()
        composeTestRule.onNodeWithText("Recreate database").assertDoesNotExist()
    }
}
