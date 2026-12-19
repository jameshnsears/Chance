package com.github.jameshnsears.chance.ui.common.error

import android.content.Intent
import android.database.SQLException
import com.github.jameshnsears.chance.domain.error.AppErrors
import com.github.jameshnsears.chance.domain.error.ChanceError
import kotlinx.serialization.SerializationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class ErrorShareIntentTest {
    @Test
    fun shareChooserShowsLocalizedImportErrorWithoutPrivateCauseDetails() {
        val error = ChanceError.importPersistence(SQLException("private table value"))
        val context = RuntimeEnvironment.getApplication()
        val chooser = createErrorShareChooserIntent(error, context, "Share error details")
        val sendIntent = chooser.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
        val sharedText = sendIntent?.getStringExtra(Intent.EXTRA_TEXT).orEmpty()

        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        assertEquals("Share error details", chooser.getStringExtra(Intent.EXTRA_TITLE))
        assertEquals(Intent.ACTION_SEND, sendIntent?.action)
        assertEquals("text/plain", sendIntent?.type)
        assertTrue(sharedText.contains("Import Failed"))
        assertTrue(sharedText.contains("Could read the .json file but could not store contents"))
        assertFalse(sharedText.contains("SQLException"))
        assertFalse(sharedText.contains("IllegalStateException"))
        assertFalse(sharedText.contains("private table value"))
    }

    @Test
    fun validationShareShowsAllFixableValidationDetails() {
        val error =
            ChanceError.validation(
                listOf(
                    AppErrors.Set.DUPLICATE_UUID,
                    AppErrors.Set.BLANK_TITLE.format("set-123"),
                    AppErrors.Element.REF_NONEXISTENT_SET.format("element-456", "missing-set"),
                ),
            )
        val context = RuntimeEnvironment.getApplication()
        val sharedText = error.toShareableDiagnostic(context)

        assertTrue(sharedText.contains("Validation failed, 3 errors"))
        assertTrue(sharedText.contains("Duplicate Set UUIDs found"))
        assertTrue(sharedText.contains("Set set-123 has a blank title"))
        assertTrue(sharedText.contains("Element element-456 references non-existent set missing-set"))
        assertFalse(sharedText.contains("IllegalStateException"))
    }

    @Test
    fun jsonParseShareIncludesParserDiagnostic() {
        val error = ChanceError.jsonParse(SerializationException("Missing field 'sets'"))
        val context = RuntimeEnvironment.getApplication()
        val sharedText = error.toShareableDiagnostic(context)

        assertTrue(sharedText.contains("The .json did not pass validation"))
        assertTrue(sharedText.contains("Missing field 'sets'"))
    }
}
