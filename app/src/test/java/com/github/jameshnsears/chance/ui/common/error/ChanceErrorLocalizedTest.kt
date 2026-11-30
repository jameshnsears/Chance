package com.github.jameshnsears.chance.ui.common.error

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import com.github.jameshnsears.chance.domain.error.AppErrors
import com.github.jameshnsears.chance.domain.error.ChanceError
import com.github.jameshnsears.chance.domain.importexport.SnapshotLimitExceededException
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ChanceErrorLocalizedTest {
    @get:Rule
    val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun validationErrorLocalizedMessage() {
        val validationErrors =
            listOf(
                AppErrors.Set.DUPLICATE_UUID,
                AppErrors.Set.BLANK_TITLE.format("set-123"),
            )
        val error = ChanceError.validation(validationErrors)

        var localizedText = ""
        composeTestRule.setContent {
            localizedText = error.localizedMessage()
        }

        val expected =
            "Validation failed, 2 errors:\n\n" +
                "Duplicate Set UUIDs found\n" +
                "Set set-123 has a blank title"
        assertEquals(expected, localizedText)
    }

    @Test
    fun importLimitLocalizedMessage() {
        val error = ChanceError.importLimit(SnapshotLimitExceededException("Sets", 15, 10))

        var localizedText = ""
        composeTestRule.setContent {
            localizedText = error.localizedMessage()
        }

        assertEquals("The .json contains too many Sets (15; maximum 10)", localizedText)
    }

    @Test
    fun jsonParseLocalizedMessage() {
        val error = ChanceError.jsonParse(IllegalStateException("invalid json"))

        var localizedText = ""
        composeTestRule.setContent {
            localizedText = error.localizedMessage()
        }

        assertEquals("The .json did not pass validation", localizedText)
    }
}
