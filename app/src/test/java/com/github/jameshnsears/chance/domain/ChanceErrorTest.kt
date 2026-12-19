package com.github.jameshnsears.chance.domain

import com.github.jameshnsears.chance.R
import com.github.jameshnsears.chance.domain.error.AppErrors
import com.github.jameshnsears.chance.domain.error.ValidationError
import com.github.jameshnsears.chance.domain.error.toChanceError
import com.github.jameshnsears.chance.ui.common.error.ValidationErrorResources
import com.github.jameshnsears.chance.ui.common.error.errorMessageResourceId
import kotlinx.coroutines.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException
import java.sql.SQLException
import kotlin.test.fail

class ChanceErrorTest {
    @Test
    fun `SQLException maps to data error`() {
        val exception = SQLException("Database failure")
        val error = exception.toChanceError()
        assertEquals("data", error.code)
        assertEquals("Database failure", error.details)
    }

    @Test
    fun `Android SQLException maps to data error`() {
        val exception = android.database.SQLException("Android database failure")
        val error = exception.toChanceError()
        assertEquals("data", error.code)
        assertEquals(exception.message, error.details)
    }

    @Test
    fun `IOException maps to file_operation error`() {
        val exception = IOException("Network or file failure")
        val error = exception.toChanceError()
        assertEquals("file_operation", error.code)
        assertEquals("Network or file failure", error.details)
    }

    @Test
    fun `IllegalStateException maps to system error unless explicitly created as validation`() {
        val exception = IllegalStateException("Validation failed: error_validation_test")
        val error = exception.toChanceError()

        assertEquals("system", error.code)
        assertEquals("Validation failed: error_validation_test", error.details)
        assertEquals(emptyList<ValidationError>(), error.validationErrors)
    }

    @Test
    fun `IOException resolves to generic file operation message`() {
        val resourceId = IOException("Network or file failure").errorMessageResourceId()
        assertEquals(R.string.error_file_operation, resourceId)
    }

    @Test
    fun `File-version IOException resolves to import version message`() {
        val resourceId = IOException("File version 2 is newer than app version 1").errorMessageResourceId()
        assertEquals(R.string.error_import_version, resourceId)
    }

    @Test
    fun `File-version IOException maps to file_operation error`() {
        val exception = IOException("File version 2 is newer than app version 1")
        val error = exception.toChanceError()
        assertEquals("file_operation", error.code)
        assertEquals("File version 2 is newer than app version 1", error.details)
    }

    @Test
    fun `IllegalStateException maps to system error`() {
        val exception = IllegalStateException("Invalid state")
        val error = exception.toChanceError()
        assertEquals("system", error.code)
        assertEquals("Invalid state", error.details)
    }

    @Test
    fun `IllegalArgumentException maps to system error`() {
        val exception = IllegalArgumentException("Invalid argument")
        val error = exception.toChanceError()
        assertEquals("system", error.code)
        assertEquals("Invalid argument", error.details)
    }

    @Test
    fun `Unknown exception maps to system error`() {
        val exception = RuntimeException("Unknown failure")
        val error = exception.toChanceError()
        assertEquals("system", error.code)
        assertEquals("Unknown failure", error.details)
    }

    @Test
    fun `CancellationException is rethrown and not mapped`() {
        val exception = CancellationException("Operation cancelled")
        try {
            exception.toChanceError()
            fail("CancellationException should be rethrown")
        } catch (e: CancellationException) {
            assertEquals("Operation cancelled", e.message)
        }
    }

    @Test
    fun `validation error key resolves to string resource`() {
        val key = AppErrors.Set.INVALID_UUID_FORMAT.key
        val resourceId = ValidationErrorResources.resourceIdFor(key)
        assertEquals(R.string.error_validation_set_invalid_uuid_format, resourceId)
    }

    @Test
    fun `validation error key without mapping falls back to plain text`() {
        val resourceId = ValidationErrorResources.resourceIdFor("error_validation_unknown_key")
        assertEquals(null, resourceId)
    }

    @Test
    fun `validation error carries a typed key and arguments`() {
        val error = AppErrors.Set.INVALID_UUID_FORMAT.format("a-uuid")
        assertEquals("error_validation_set_invalid_uuid_format", error.key)
        assertEquals(listOf("a-uuid"), error.args)
    }

    @Test
    fun `validation error with Long arguments uses data class equality`() {
        val error1 = AppErrors.Play.INVALID_EPOCH.format("uuid", 0L)
        val error2 = AppErrors.Play.INVALID_EPOCH.format("uuid", 0L)

        assertEquals(error1, error2)
        assertEquals(error1.hashCode(), error2.hashCode())
    }

    @Test
    fun `validation issues resolve to legacy keys`() {
        val error = AppErrors.Set.BLANK_TITLE.format("set-uuid")

        assertEquals("error_validation_set_blank_title", error.key)
        assertEquals(listOf("set-uuid"), error.args)
    }

    @Test
    fun `validation rules expose central rule definitions`() {
        val error = AppErrors.Set.INVALID_UUID_FORMAT.format("set-uuid")

        assertEquals("error_validation_set_invalid_uuid_format", error.key)
    }

    @Test
    fun `SerializationException maps to json_parse error`() {
        val exception = kotlinx.serialization.SerializationException("Unexpected JSON token")
        val error = exception.toChanceError()
        assertEquals("json_parse", error.code)
        assertEquals("Unexpected JSON token", error.details)
    }
}
