package com.github.jameshnsears.chance.ui.common

import android.content.Intent
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class FreshSafContractsTest {
    @Test
    fun openDocumentCreatesFreshJsonIntent() {
        val context = RuntimeEnvironment.getApplication()
        val intent =
            FreshOpenDocumentContract().createIntent(
                context,
                arrayOf("application/json"),
            )

        assertEquals(Intent.ACTION_OPEN_DOCUMENT, intent.action)
        assertEquals("application/json", intent.type)
        assertTrue(intent.categories.contains(Intent.CATEGORY_OPENABLE))
        assertArrayEquals(arrayOf("application/json"), intent.getStringArrayExtra(Intent.EXTRA_MIME_TYPES))
        assertTrue(intent.flags and Intent.FLAG_ACTIVITY_NO_HISTORY != 0)
        assertEquals(0, intent.flags and Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
    }

    @Test
    fun openDocumentUsesWildcardTypeForMultipleMimeTypes() {
        val context = RuntimeEnvironment.getApplication()
        val intent =
            FreshOpenDocumentContract().createIntent(
                context,
                arrayOf("image/svg+xml", "*/*"),
            )

        assertEquals(Intent.ACTION_OPEN_DOCUMENT, intent.action)
        assertEquals("*/*", intent.type)
        assertArrayEquals(
            arrayOf("image/svg+xml", "*/*"),
            intent.getStringArrayExtra(Intent.EXTRA_MIME_TYPES),
        )
    }

    @Test
    fun openDocumentUsesWildcardForAllFiles() {
        val context = RuntimeEnvironment.getApplication()
        val intent =
            FreshOpenDocumentContract().createIntent(
                context,
                arrayOf("*/*"),
            )

        assertEquals("*/*", intent.type)
        assertArrayEquals(arrayOf("*/*"), intent.getStringArrayExtra(Intent.EXTRA_MIME_TYPES))
    }

    @Test
    fun openDocumentDefaultsToAllFilesWhenNoMimeTypesGiven() {
        val context = RuntimeEnvironment.getApplication()
        val intent = FreshOpenDocumentContract().createIntent(context, emptyArray())

        assertEquals("*/*", intent.type)
        assertArrayEquals(arrayOf("*/*"), intent.getStringArrayExtra(Intent.EXTRA_MIME_TYPES))
    }

    @Test
    fun createDocumentCreatesFreshNamedJsonIntent() {
        val context = RuntimeEnvironment.getApplication()
        val intent =
            FreshCreateDocumentContract("application/json").createIntent(
                context,
                "chance.json",
            )

        assertEquals(Intent.ACTION_CREATE_DOCUMENT, intent.action)
        assertEquals("application/json", intent.type)
        assertEquals("chance.json", intent.getStringExtra(Intent.EXTRA_TITLE))
        assertTrue(intent.categories.contains(Intent.CATEGORY_OPENABLE))
        assertArrayEquals(arrayOf("application/json"), intent.getStringArrayExtra(Intent.EXTRA_MIME_TYPES))
        assertTrue(intent.flags and Intent.FLAG_ACTIVITY_NO_HISTORY != 0)
    }

    @Test
    fun openDocumentCreatesFreshImageIntent() {
        val context = RuntimeEnvironment.getApplication()
        val intent =
            FreshOpenDocumentContract().createIntent(
                context,
                arrayOf("image/svg+xml", "*/*"),
            )

        assertEquals(Intent.ACTION_OPEN_DOCUMENT, intent.action)
        assertEquals("*/*", intent.type)
        assertArrayEquals(
            arrayOf("image/svg+xml", "*/*"),
            intent.getStringArrayExtra(Intent.EXTRA_MIME_TYPES),
        )
        assertTrue(intent.flags and Intent.FLAG_ACTIVITY_NO_HISTORY != 0)
    }
}
